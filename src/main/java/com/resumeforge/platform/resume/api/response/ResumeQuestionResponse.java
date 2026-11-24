package com.resumeforge.platform.resume.api.response;

public record ResumeQuestionResponse(
        String id,
        String prompt,
        InputType type,
        boolean required
) {
    public enum InputType {
        TEXT,
        EMAIL,
        TEXTAREA
    }
}
