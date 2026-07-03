package com.roxy.store.common.validator;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.networknt.schema.JsonSchema;
import com.networknt.schema.JsonSchemaFactory;
import com.networknt.schema.SpecVersion;
import com.networknt.schema.ValidationMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.util.Set;
import java.util.stream.Collectors;

@Component
@Slf4j
public class JsonSchemaValidator {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final JsonSchemaFactory schemaFactory = JsonSchemaFactory.getInstance(SpecVersion.VersionFlag.V7);

    /**
     * 校验 JSON 字符串
     */
    public void validate(String json, String schemaPath) {
        try {
            JsonNode jsonNode = objectMapper.readTree(stripUtf8Bom(json));
            JsonSchema schema = loadSchema(schemaPath);

            Set<ValidationMessage> errors = schema.validate(jsonNode);

            if (!errors.isEmpty()) {
                String errorMessage = errors.stream()
                        .map(ValidationMessage::getMessage)
                        .collect(Collectors.joining("; "));
                throw new RuntimeException("Schema 校验失败: " + errorMessage);
            }
        } catch (Exception e) {
            log.error("Schema 校验异常", e);
            throw new RuntimeException("Schema 校验失败: " + e.getMessage());
        }
    }

    private String stripUtf8Bom(String json) {
        if (json != null && !json.isEmpty() && json.charAt(0) == '\uFEFF') {
            return json.substring(1);
        }
        return json;
    }

    /**
     * 加载 Schema 文件
     */
    private JsonSchema loadSchema(String schemaPath) {
        try {
            ClassPathResource resource = new ClassPathResource(schemaPath);
            try (InputStream inputStream = resource.getInputStream()) {
                JsonNode schemaNode = objectMapper.readTree(inputStream);
                return schemaFactory.getSchema(schemaNode);
            }
        } catch (Exception e) {
            log.error("加载 Schema 失败: {}", schemaPath, e);
            throw new RuntimeException("加载 Schema 失败: " + e.getMessage());
        }
    }
}
