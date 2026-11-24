package com.resumeforge.platform.resume.api.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import tools.jackson.databind.node.ObjectNode;

import java.util.List;

public record RegenerateResumeHighlightsRequest(
        @NotNull(message = "请提交当前编辑中的简历") ObjectNode content,

        @NotNull(message = "请提交当前锁版本")
        @PositiveOrZero(message = "锁版本不能小于零")
        Long expectedLockVersion,

        @NotNull(message = "请选择区块") Section section,

        @NotNull(message = "请选择区块中的条目")
        @PositiveOrZero(message = "条目下标不能小于零")
        Integer index,

        @NotEmpty(message = "请至少提供一条已确认的事实")
        List<@NotNull @Valid HighlightFact> facts
) {
    public enum Section {
        PROJECTS("projects"),
        EXPERIENCES("experiences");

        private final String jsonField;

        Section(String jsonField) {
            this.jsonField = jsonField;
        }

        public String jsonField() {
            return jsonField;
        }
    }

    public record HighlightFact(
            @NotBlank(message = "请填写具体做过的工作") String action,
            String result
    ) {
    }
}
