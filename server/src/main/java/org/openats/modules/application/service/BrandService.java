package org.openats.modules.application.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.StreamReadFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.apache.commons.codec.digest.DigestUtils;
import org.openats.common.enums.UserErrorCodeEnum;
import org.openats.common.model.CurrentStaff;
import org.openats.common.response.ApiResponse;
import org.openats.modules.application.dto.BrandDTO;
import org.openats.modules.application.mapper.BrandMapper;
import org.openats.modules.recruiting.api.ConfigurationAccess;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BrandService {
    private static final JsonMapper JSON = JsonMapper.builder().enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION).build();
    private static final Set<String> KEYS = Set.of("name","nameEn","nameTw","headline","headlineEn","headlineTw",
            "intro","introEn","introTw","about","aboutEn","aboutTw","footer","footerEn","footerTw",
            "website","privacy","logo","hero","accent","contact","registration");
    private final CurrentStaff staff;
    private final ConfigurationAccess access;
    private final BrandMapper mapper;

    @Value("${openats.brand.company-id:0}") private long owner;
    @Value("${openats.brand.trusted-origins:}") private String origins;

    public record Snapshot(String digest, Map<String,String> site) {}

    private boolean valid(String key, String value) {
        if (!KEYS.contains(key) || value == null || value.length() > (key.startsWith("about") ? 2000 : 512)) return false;
        if (value.isBlank()) return true;
        if (key.equals("accent")) return value.matches("#[0-9a-fA-F]{6}");
        if (key.equals("contact")) return value.matches("[^\\s?&#@]+@[^\\s?&#@]+\\.[^\\s?&#@]+");
        boolean image = key.equals("logo") || key.equals("hero");
        if (!(image || key.equals("website") || key.equals("privacy"))) return true;
        try {
            URI uri = URI.create(value);
            if (uri.getRawUserInfo() != null || value.contains("..") || value.contains("%")
                    || uri.getRawFragment() != null || uri.getRawQuery() != null) return false;
            if (uri.isAbsolute()) {
                if (!"https".equals(uri.getScheme()) || uri.getHost() == null || Arrays.stream(origins.split(","))
                        .map(String::strip).noneMatch(("https://" + uri.getRawAuthority())::equalsIgnoreCase)) return false;
            } else if (!value.startsWith("/") || value.startsWith("//")) return false;
            String path = uri.getPath();
            if (image) return path.matches("/(?:careers|brand)/[A-Za-z0-9/_-]+\\.(?:png|jpe?g|webp)");
            return !path.toLowerCase(Locale.ROOT).matches("/(?:api|portal)(/.*)?");
        } catch (IllegalArgumentException invalid) {
            return false;
        }
    }

    private Snapshot parse(List<String> values) throws JsonProcessingException {
        if (values.size() > 1) throw new IllegalArgumentException();
        String raw = values.isEmpty() ? "" : values.get(0);
        if (raw.getBytes(StandardCharsets.UTF_8).length > 60000) throw new IllegalArgumentException();
        var data = new TreeMap<String,String>();
        if (!values.isEmpty()) {
            var node = JSON.readTree(raw);
            if (!node.isObject()) throw new IllegalArgumentException();
            node.fields().forEachRemaining(e -> {
                if (!e.getValue().isTextual() || !valid(e.getKey(),e.getValue().textValue())) throw new IllegalArgumentException();
                data.put(e.getKey(),e.getValue().textValue().strip());
            });
        }
        return new Snapshot(DigestUtils.sha256Hex(raw),data);
    }

    public Map<String,String> publicSite() {
        try {
            return new HashMap<>(parse(mapper.values(false)).site());
        } catch (JsonProcessingException | IllegalArgumentException invalid) {
            return new HashMap<>();
        }
    }

    private boolean owns(long company) {
        return owner > 0 ? owner == company : Objects.equals(mapper.soleCompany(),company);
    }

    public ApiResponse<Snapshot> read(long company) {
        if (access.configurationGrant(company,"BRAND_CONFIG") == null || !owns(company))
            return ApiResponse.error(UserErrorCodeEnum.NO_PERMISSION);
        try {
            return ApiResponse.ok(parse(mapper.values(false)));
        } catch (JsonProcessingException | IllegalArgumentException invalid) {
            return ApiResponse.userErrorParam("请核对官网品牌配置");
        }
    }

    @Transactional
    public ApiResponse<String> publish(BrandDTO.Publish input) {
        long company = input.companyId();
        Long grant = access.lockConfigurationGrant(company,"BRAND_CONFIG");
        if (grant == null || !owns(company)) return ApiResponse.error(UserErrorCodeEnum.NO_PERMISSION);
        long actor = staff.currentStaffId();
        String encoded;
        Snapshot current;
        List<String> values = mapper.values(true);
        try {
            current = parse(values);
            encoded = JSON.writeValueAsString(new TreeMap<>(input.site()));
            parse(List.of(encoded));
        } catch (JsonProcessingException | IllegalArgumentException invalid) {
            return ApiResponse.userErrorParam("请核对官网品牌配置");
        }
        String command = DigestUtils.sha256Hex(input.digest() + encoded);
        String previous = mapper.receipt(company,actor,input.requestId());
        String next = DigestUtils.sha256Hex(encoded);
        if (previous != null) return previous.equals(command) ? ApiResponse.ok(next)
                : ApiResponse.userErrorParam("请求编号已使用");
        if (!current.digest().equals(input.digest())) return new ApiResponse<>(UserErrorCodeEnum.PARAM_ERROR,
                false,"品牌已更新，请重新加载",current.digest());
        if ((values.isEmpty() ? mapper.add(encoded) : mapper.update(encoded)) != 1) throw new IllegalStateException();
        mapper.remember(company,actor,input.requestId(),command,grant);
        return ApiResponse.ok(next);
    }
}
