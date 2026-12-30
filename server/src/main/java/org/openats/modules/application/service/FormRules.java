package org.openats.modules.application.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.*;

/** Rules are declarative. Resolve each field only after its parent, independent of display order. */
final class FormRules {
    private FormRules() {}
    private static final Set<String> TYPES = Set.of("SHORT","LONG","NUMBER","DATE","SINGLE","MULTI");
    private static final Set<String> LANGUAGES = Set.of("zh_CN","zh_TW","en_US");

    private static void check(boolean valid) {
        if (!valid) throw new IllegalArgumentException("请检查表单字段、选项和联动条件");
    }

    private static void keys(JsonNode object, Set<String> allowed) {
        check(object.isObject());
        object.fieldNames().forEachRemaining(key -> check(allowed.contains(key)));
    }

    private static String code(JsonNode node) {
        check(node.isTextual() && node.textValue().matches("[A-Z][A-Z0-9_]{0,31}"));
        return node.textValue();
    }

    private static void translation(JsonNode label, int max) {
        keys(label, LANGUAGES);
        for (String language : LANGUAGES) {
            var text = label.path(language).textValue();
            check(text != null && !text.isBlank() && text.length() <= max && !text.contains("<")
                    && text.indexOf(0)<0);
        }
    }

    static void definition(String kind, JsonNode input) {
        check(input != null && input.toString().length() <= 65536);
        if ("APPLICATION".equals(kind)) {
            keys(input,Set.of("notice","fields"));
            translation(input.path("notice"),2000);
        } else keys(input,Set.of("fields"));
        var fields = input.path("fields");
        check(fields.isArray() && fields.size()<=40);
        var byKey = new LinkedHashMap<String,JsonNode>();
        for (JsonNode field : fields) {
            keys(field,Set.of("key","type","label","required","options","maxLength","when"));
            String key = code(field.path("key"));
            check(byKey.put(key,field)==null);
            String type = field.path("type").asText();
            check(TYPES.contains(type) && field.path("required").isBoolean());
            translation(field.path("label"),120);
            if ("SHORT".equals(type) || "LONG".equals(type)) {
                var limit = field.path("maxLength");
                check(limit.isIntegralNumber() && limit.canConvertToInt() && limit.asInt()>0
                        && limit.asInt()<=("SHORT".equals(type) ? 250 : 4000));
            } else check(!field.has("maxLength"));
            if (choice(field)) {
                var options = field.path("options");
                check(options.isArray() && !options.isEmpty() && options.size()<=40);
                var codes = new HashSet<String>();
                for (var item : options) {
                    keys(item,Set.of("key","label","disabled"));
                    check(codes.add(code(item.path("key"))));
                    translation(item.path("label"),120);
                    check(!item.has("disabled") || item.get("disabled").isBoolean());
                }
                check(!enabled(field).isEmpty());
            } else check(!field.has("options"));
        }
        for (var entry : byKey.entrySet()) {
            var visited = new HashSet<String>();
            JsonNode node = entry.getValue();
            while (node.has("when")) {
                var rule = node.get("when");
                keys(rule,Set.of("key","is"));
                String parent = code(rule.path("key"));
                node = byKey.get(parent);
                check(node != null && visited.add(parent) && choice(node) && enabled(node).contains(code(rule.path("is"))));
            }
        }
    }

    private static boolean choice(JsonNode field) {
        return Set.of("SINGLE","MULTI").contains(field.path("type").asText());
    }

    private static Set<String> enabled(JsonNode field) {
        var result = new HashSet<String>();
        for (var item : field.path("options"))
            if (!item.path("disabled").asBoolean()) result.add(item.path("key").asText());
        return result;
    }

    private static boolean visible(JsonNode field,ObjectNode answers) {
        if (!field.has("when")) return true;
        var rule = field.get("when");
        var parent = answers.get(rule.get("key").asText());
        if (parent == null) return false;
        if (!parent.isArray()) return parent.equals(rule.get("is"));
        for (var selected : parent) if (selected.equals(rule.get("is"))) return true;
        return false;
    }

    /** A projection is only a suggestion to the owner. Never coerce or silently project a write. */
    static ObjectNode project(JsonNode definition,JsonNode input,boolean submit,boolean strict) {
        check(input != null && input.isObject() && input.size()<=40 && input.toString().length()<=180000);
        var remaining = new LinkedHashMap<String, JsonNode>();
        for (var field : definition.path("fields")) remaining.put(field.path("key").asText(),field);
        if (strict) keys(input,remaining.keySet());
        var result = JsonNodeFactory.instance.objectNode();
        while (!remaining.isEmpty()) {
            int size = remaining.size();
            var entries = remaining.entrySet().iterator();
            while (entries.hasNext()) {
                var entry = entries.next();
                var key = entry.getKey();
                var field = entry.getValue();
                if (remaining.containsKey(field.path("when").path("key").asText())) continue;
                boolean shown = visible(field,result);
                var answer = input.get(key);
                if (shown && answer!=null && valid(field,answer)) result.set(key,answer);
                else if (strict && (answer!=null || shown && submit && field.path("required").asBoolean()))
                    throw new IllegalArgumentException("请检查表单字段 · " + key);
                entries.remove();
            }
            check(remaining.size()<size);
        }
        return result;
    }

    private static boolean valid(JsonNode field,JsonNode value) {
        return switch (field.path("type").asText()) {
            case "SHORT","LONG" -> value.isTextual() && !value.textValue().isBlank()
                    && value.textValue().indexOf(0)<0 && value.textValue().length()<=field.path("maxLength").asInt()
                    && ("LONG".equals(field.path("type").asText()) || !value.textValue().contains("\n") && !value.textValue().contains("\r"));
            case "NUMBER" -> value.isNumber() && Double.isFinite(value.asDouble())
                    && value.decimalValue().precision() <= 15 && value.decimalValue().scale()<=6
                    && value.decimalValue().abs().compareTo(java.math.BigDecimal.valueOf(999999999999999L))<=0;
            case "DATE" -> {
                if (!value.isTextual() || !value.textValue().matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")) yield false;
                try { yield LocalDate.parse(value.textValue()).getYear()>0; }
                catch (DateTimeParseException invalid) { yield false; }
            }
            case "SINGLE" -> value.isTextual() && enabled(field).contains(value.textValue());
            case "MULTI" -> {
                var options = enabled(field);
                boolean ok = value.isArray() && !value.isEmpty() && value.size()<=options.size();
                if (ok) for (var item : value) ok &= item.isTextual() && options.remove(item.textValue());
                yield ok;
            }
            default -> false;
        };
    }

    static JsonNode canonical(JsonNode input) {
        if (input.isArray()) {
            var array = JsonNodeFactory.instance.arrayNode();
            input.forEach(value -> array.add(canonical(value)));
            return array;
        }
        if (!input.isObject()) return input;
        var object = JsonNodeFactory.instance.objectNode();
        var keys = new TreeSet<String>();
        input.fieldNames().forEachRemaining(keys::add);
        keys.forEach(key -> object.set(key,canonical(input.get(key))));
        return object;
    }
}
