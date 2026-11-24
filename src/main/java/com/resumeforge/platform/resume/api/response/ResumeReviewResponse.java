package com.resumeforge.platform.resume.api.response;

import java.util.List;

public record ResumeReviewResponse (
        List<Issue> issues
){
    public record Issue(
            String code,
            String field,
            Severity severity,
            String message
    ) {
    }

    public enum Severity {
        WARNING,
        SUGGESTION
    }
}
