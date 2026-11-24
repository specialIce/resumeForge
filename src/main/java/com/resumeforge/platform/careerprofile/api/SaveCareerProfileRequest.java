package com.resumeforge.platform.careerprofile.api;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import tools.jackson.databind.JsonNode;

public record SaveCareerProfileRequest(
        @PositiveOrZero(message = "档案版本不能小于 0")
        Long expectedVersion,

        @NotNull(message = "请提交档案内容")
        JsonNode content
) {
    @AssertTrue(message = "档案应包含 V1 的基础信息、经历列表和技能列表")
    public boolean isContentShapeValid() {
        if (content == null) {
            return true;
        }

        JsonNode schemaVersion = content.path("schemaVersion");
        return content.isObject()
                && schemaVersion.isInt()
                && schemaVersion.intValue() == 1
                && content.path("basics").isObject()
                && isObjectArray(content.path("education"))
                && isObjectArray(content.path("experiences"))
                && isObjectArray(content.path("projects"))
                && isStringArray(content.path("skills"));
    }

    private static boolean isObjectArray(JsonNode array) {
        if (!array.isArray()) {
            return false;
        }
        for (JsonNode item : array) {
            if (!item.isObject()) {
                return false;
            }
        }
        return true;
    }

    private static boolean isStringArray(JsonNode array) {
        if (!array.isArray()) {
            return false;
        }
        for (JsonNode item : array) {
            if (!item.isString()) {
                return false;
            }
        }
        return true;
    }
}
