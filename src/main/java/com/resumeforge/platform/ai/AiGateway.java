package com.resumeforge.platform.ai;

import tools.jackson.databind.JsonNode;

public interface AiGateway {

    JsonNode generateJson(String systemPrompt, JsonNode input);

    class Failure extends RuntimeException {

        public Failure(String message) {
            super(message);
        }
    }
}
