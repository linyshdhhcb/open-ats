package org.openats.modules.application.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class FormRulesTest {
    private static final ObjectMapper JSON = new ObjectMapper();
    private static ObjectNode choice(String key) {
        var item = JSON.createObjectNode().put("key",key).put("type","MULTI").put("required",false);
        var label = item.putObject("label").put("zh_CN","标签").put("zh_TW","標籤").put("en_US","Label");
        var options = item.putArray("options");
        for (String code : List.of("A","B","C"))
            options.addObject().put("key",code).put("disabled","C".equals(code)).set("label",label);
        return item;
    }

    @Test
    void invalidGraphAndOptions() {
        var form = JSON.createObjectNode();
        var first = choice("FIRST");
        var second = choice("SECOND");
        form.putArray("fields").add(first).add(second);
        first.putObject("when").put("key","SECOND").put("is","A");
        FormRules.definition("INTERVIEW",form);
        second.putObject("when").put("key","FIRST").put("is","B");
        assertThrows(IllegalArgumentException.class,()->FormRules.definition("INTERVIEW",form));
        second.remove("when");
        ((ObjectNode)first.get("when")).put("is","C");
        assertThrows(IllegalArgumentException.class,()->FormRules.definition("INTERVIEW",form));
        first.remove("when");
        ((ObjectNode)second.at("/options/0")).put("key","B");
        assertThrows(IllegalArgumentException.class,()->FormRules.definition("INTERVIEW",form));
        ((ObjectNode)second.at("/options/0")).put("key","A");
        ((ObjectNode)first.at("/label")).put("en_US","<b>unsafe</b>");
        assertThrows(IllegalArgumentException.class,()->FormRules.definition("INTERVIEW",form));
    }

    @Test
    void projectionAndStrictSubmissionAreIndependentOfFieldOrder() {
        var parent = choice("PARENT");
        var child = choice("CHILD").put("required",true);
        child.putObject("when").put("key","PARENT").put("is","A");
        for (boolean reversed : new boolean[]{false,true}) {
            var form = JSON.createObjectNode();
            form.putArray("fields").add(reversed ? child : parent).add(reversed ? parent : child);
            FormRules.definition("INTERVIEW",form);
            for (String option : List.of("A","B","C","D")) {
                var input = JSON.createObjectNode();
                input.putArray("PARENT").add(option);
                input.putArray("CHILD").add("B");
                var suggested = FormRules.project(form,input,false,false);
                assertEquals(option.equals("A"),suggested.has("CHILD"));
                assertEquals(List.of("A","B").contains(option),suggested.has("PARENT"));
                assertEquals(suggested,FormRules.project(form,suggested,false,false));
                if (option.equals("A")) {
                    assertEquals(input,FormRules.project(form,input,true,true));
                    input.remove("CHILD");
                    assertThrows(IllegalArgumentException.class,()->FormRules.project(form,input,true,true));
                    assertEquals(input,FormRules.project(form,input,false,true));
                    input.putArray("CHILD").add("A").add("A");
                }
                assertThrows(IllegalArgumentException.class,()->FormRules.project(form,input,false,true));
            }
        }
    }

    @Test
    void typedValuesAndLimits() throws Exception {
        for (String[] sample : new String[][]{{"DATE","\"2028-02-29\"","\"2027-02-29\""},
                {"NUMBER","0","\"0\""},{"NUMBER","10.25","10.0000001"},{"SINGLE","\"A\"","\"C\""},
                {"LONG","\"ok\"","\"excess\""},{"SHORT","\"ok\"","\"x\\ny\""}}) {
            var field = choice("TEST").put("type",sample[0]);
            if (!sample[0].equals("SINGLE")) field.remove("options");
            if (List.of("LONG","SHORT").contains(sample[0])) field.put("maxLength",3);
            var form = JSON.createObjectNode();
            form.putArray("fields").add(field);
            FormRules.definition("INTERVIEW",form);
            JsonNode valid = JSON.createObjectNode().set("TEST",JSON.readTree(sample[1]));
            JsonNode invalid = JSON.createObjectNode().set("TEST",JSON.readTree(sample[2]));
            assertEquals(valid,FormRules.project(form,valid,true,true));
            assertThrows(IllegalArgumentException.class,()->FormRules.project(form,invalid,true,true));
        }
    }
}
