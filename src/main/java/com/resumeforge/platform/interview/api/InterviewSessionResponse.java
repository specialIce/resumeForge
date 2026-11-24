package com.resumeforge.platform.interview.api;

import com.resumeforge.platform.resume.api.response.ResumeQuestionResponse;

import java.time.Instant;

public record InterviewSessionResponse (
        String id,
        int questionnaireVersion,
        Status status,
        int answeredQuestions,
        int totalQuestions,
        ResumeQuestionResponse nextQuestion,
        Instant updatedAt
){
    public enum Status {
        IN_PROGRESS,
        COMPLETED
    }
}
