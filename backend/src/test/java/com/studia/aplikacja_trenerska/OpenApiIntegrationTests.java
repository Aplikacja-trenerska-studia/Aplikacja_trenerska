package com.studia.aplikacja_trenerska;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OpenApiIntegrationTests {
    private static final Set<String> PUBLIC = Set.of("GET /api/health", "POST /api/auth/register",
            "POST /api/auth/login", "POST /api/auth/confirm", "POST /api/auth/resend-confirmation",
            "POST /api/auth/forgot-password", "POST /api/auth/reset-password", "POST /api/auth/confirm-deletion");
    @Autowired MockMvc mvc;
    @Autowired @Qualifier("requestMappingHandlerMapping") RequestMappingHandlerMapping mappings;
    @MockitoBean JavaMailSender mailSender;
    private JsonNode spec;

    @BeforeEach
    void specification() throws Exception {
        String body = mvc.perform(get("/api-docs")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        spec = JsonMapper.builder().build().readTree(body);
    }

    @Test
    void everyRuntimeApiOperationHasDocumentationAndCorrectPublicOrBearerAccess() {
        Set<String> runtime = new HashSet<>();
        mappings.getHandlerMethods().forEach((mapping, handler) -> {
            if (!handler.getBeanType().getPackageName().startsWith("com.studia.aplikacja_trenerska")) return;
            for (String path : mapping.getPatternValues()) {
                if (!path.startsWith("/api/")) continue;
                mapping.getMethodsCondition().getMethods().forEach(method -> runtime.add(method.name() + " " + path));
            }
        });
        Set<String> documented = new HashSet<>();
        Set<String> operationIds = new HashSet<>();
        spec.path("paths").properties().forEach(path -> path.getValue().properties().forEach(entry -> {
            if (!Set.of("get", "post", "put", "patch", "delete").contains(entry.getKey())) return;
            String key = entry.getKey().toUpperCase() + " " + path.getKey();
            JsonNode operation = entry.getValue();
            documented.add(key);
            assertThat(operation.path("summary").asString()).as(key).isNotBlank();
            assertThat(operation.path("description").asString()).as(key).isNotBlank();
            assertThat(operation.path("tags").size()).as(key).isEqualTo(1);
            assertThat(operationIds.add(operation.path("operationId").asString())).as("unique operationId: " + key).isTrue();
            if (PUBLIC.contains(key)) {
                assertThat(operation.path("security").size()).as(key).isZero();
            } else {
                assertThat(operation.path("security").path(0).has("bearerAuth")).as(key).isTrue();
                assertThat(operation.path("responses").has("401")).as(key).isTrue();
                assertThat(operation.path("responses").has("403")).as(key).isTrue();
            }
            for (JsonNode parameter : operation.path("parameters")) {
                assertThat(parameter.path("name").asString()).as("hidden principal: " + key)
                        .isNotIn("principal", "user", "username", "authorities", "password");
            }
        }));
        assertThat(documented).containsExactlyInAnyOrderElementsOf(runtime);
        assertThat(documented).isNotEmpty();
        assertThat(spec.at("/components/securitySchemes/bearerAuth/type").asString()).isEqualTo("http");
        assertThat(spec.at("/components/securitySchemes/bearerAuth/scheme").asString()).isEqualTo("bearer");
    }

    @Test
    void createdResponsesErrorsAndOptionalCompletionBodyMatchRuntime() {
        for (String path : new String[] {"/api/plans", "/api/groups", "/api/schedule", "/api/shared-plans/{token}/copy"}) {
            JsonNode responses = spec.path("paths").path(path).path("post").path("responses");
            assertThat(responses.has("201")).as(path).isTrue();
            assertThat(responses.has("200")).as(path).isFalse();
            assertThat(responses.path("201").path("headers").has("Location")).as(path).isTrue();
            assertThat(responses.path("201").path("content").has("application/json")).as(path).isTrue();
        }
        JsonNode error = operation("/api/plans", "post").path("responses").path("400")
                .path("content").path("application/json").path("schema");
        assertThat(error.path("$ref").asString()).isEqualTo("#/components/schemas/ApiError");
        JsonNode errorShape = spec.at("/components/schemas/ApiError");
        assertThat(errorShape.path("type").asString()).isEqualTo("object");
        assertThat(errorShape.path("required").toString()).contains("message").doesNotContain("errors");
        JsonNode fieldErrors = errorShape.path("properties").path("errors");
        assertThat(fieldErrors.path("type").asString()).isEqualTo("object");
        assertThat(fieldErrors.path("additionalProperties").path("type").asString()).isEqualTo("string");
        JsonNode completionBody = operation("/api/schedule/{id}/complete", "post").path("requestBody");
        assertThat(completionBody.path("content").has("application/json")).isTrue();
        assertThat(completionBody.path("required").asBoolean()).isFalse();
        assertThat(operation("/api/plans/{id}", "delete").path("responses").path("204").has("content")).isFalse();
    }

    @Test
    void profileAndAdministratorSchemasStaySeparateAndNewFeaturesHaveStructuredResponses() {
        JsonNode profile = responseSchema("/api/users/me", "get");
        JsonNode administrator = responseSchema("/api/admin/users/{id}/role", "patch");
        assertThat(profile.path("$ref").asString()).isNotEqualTo(administrator.path("$ref").asString());
        assertThat(resolve(profile).path("properties").propertyNames())
                .containsExactlyInAnyOrder("id", "email", "displayName", "role");
        assertThat(resolve(administrator).path("properties").propertyNames())
                .contains("enabled", "blocked", "createdAt");
        JsonNode assessment = resolve(responseSchema("/api/plans/{id}/assessment", "get"));
        assertThat(assessment.path("properties").propertyNames())
                .contains("algorithmVersion", "scope", "totals", "components", "movementBalance", "findings");
        JsonNode exercise = resolve(responseSchema("/api/exercises/{id}", "get"));
        assertThat(exercise.path("properties").has("guide")).isTrue();
        assertThat(operation("/api/plans/{id}/assessment", "get").path("responses").has("404")).isTrue();
    }

    private JsonNode operation(String path, String method) { return spec.path("paths").path(path).path(method); }
    private JsonNode responseSchema(String path, String method) {
        return operation(path, method).path("responses").path("200").path("content").path("application/json").path("schema");
    }
    private JsonNode resolve(JsonNode schema) {
        return schema.has("$ref") ? spec.at(schema.path("$ref").asString().substring(1)) : schema;
    }
}
