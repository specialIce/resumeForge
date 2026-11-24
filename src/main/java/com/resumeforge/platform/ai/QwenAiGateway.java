package com.resumeforge.platform.ai;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;

@Component
@ConditionalOnProperty(prefix = "app.ai", name = "enabled", havingValue = "true")
public class QwenAiGateway implements AiGateway {

    private final RestClient client;
    private final JsonMapper jsonMapper;
    private final URI endpoint;
    private final String model;

    public QwenAiGateway(
            JsonMapper jsonMapper,
            @Value("${app.ai.chat-completions-url}") String url,
            @Value("${app.ai.api-key}") String apiKey,
            @Value("${app.ai.model}") String model
    ) {
        if (url.isBlank() || apiKey.isBlank() || model.isBlank()) {
            throw new IllegalStateException("启用 AI 时请配置模型地址、API Key 和模型名称。");
        }

        this.endpoint = URI.create(url.strip());
        if (!"https".equalsIgnoreCase(endpoint.getScheme()) || endpoint.getHost() == null) {
            throw new IllegalStateException("模型请求地址必须是完整的 HTTPS URL。");
        }

        this.jsonMapper = jsonMapper;
        this.model = model.strip();

        HttpClient http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3))
                .build();
        var requestFactory = new JdkClientHttpRequestFactory(http);
        requestFactory.setReadTimeout(Duration.ofSeconds(20));

        this.client = RestClient.builder()
                .requestFactory(requestFactory)
                .defaultHeaders(headers -> headers.setBearerAuth(apiKey.strip()))
                .build();
    }

    @Override
    public JsonNode generateJson(String systemPrompt, JsonNode input) {
        try {
            var request = Map.of(
                    "model", model,
                    "messages", List.of(
                            Map.of("role", "system", "content", systemPrompt),
                            Map.of("role", "user", "content", input.toString())
                    ),
                    "enable_thinking", false,
                    "response_format", Map.of("type", "json_object"),
                    "max_tokens", 512
            );

            String response = client.post()
                    .uri(endpoint)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(jsonMapper.writeValueAsString(request))
                    .retrieve()
                    .body(String.class);

            if (response == null || response.isBlank()) {
                throw new Failure("模型服务返回空响应");
            }

            JsonNode choice = jsonMapper.readTree(response).path("choices").path(0);
            JsonNode content = choice.path("message").path("content");
            if (!"stop".equals(choice.path("finish_reason").asString())
                    || !content.isString() || content.asString().isBlank()) {
                throw new Failure("模型服务未返回完整内容");
            }

            return jsonMapper.readTree(content.asString());
        } catch (RestClientResponseException ex) {
            throw new Failure("模型服务返回 HTTP " + ex.getStatusCode().value());
        } catch (RestClientException | JacksonException ex) {
            throw new Failure("模型请求或响应解析失败 (" + ex.getClass().getSimpleName() + ")");
        }
    }
}
