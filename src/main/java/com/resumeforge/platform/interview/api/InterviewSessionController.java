package com.resumeforge.platform.interview.api;

import com.resumeforge.platform.account.security.CurrentAccountId;
import com.resumeforge.platform.interview.application.InterviewSessionService;
import com.resumeforge.platform.resume.api.response.ResumeDraftResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/interview-sessions")
public class InterviewSessionController {

    private final InterviewSessionService service;

    public InterviewSessionController(InterviewSessionService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<InterviewSessionResponse> start(@CurrentAccountId Long ownerId) {
        InterviewSessionResponse session = service.start(ownerId);
        URI location = URI.create("/api/v1/interview-sessions/" + session.id());
        return ResponseEntity.created(location).body(session);
    }

    @GetMapping
    public List<InterviewSessionResponse> recent(@CurrentAccountId Long ownerId) {
        return service.recent(ownerId);
    }

    @GetMapping("/{id}")
    public InterviewSessionResponse get(
            @CurrentAccountId Long ownerId,
            @PathVariable("id") UUID id
    ) {
        return service.get(ownerId, id);
    }

    @PostMapping("/{id}/answers")
    public InterviewSessionResponse submit(
            @CurrentAccountId Long ownerId,
            @PathVariable("id") UUID id,
            @Valid @RequestBody SubmitAnswerRequest request
    ) {
        return service.submit(ownerId, id, request.questionId(), request.answer());
    }

    @GetMapping("/{id}/draft")
    public ResumeDraftResponse draft(
            @CurrentAccountId Long ownerId,
            @PathVariable("id") UUID id
    ) {
        return service.draft(ownerId, id);
    }

    public record SubmitAnswerRequest(
            @NotBlank(message = "题目 ID 不能为空")
            @Size(max = 64, message = "题目 ID 不能超过 64 个字符")
            String questionId,

            @Size(max = 4000, message = "答案不能超过 4000 个字符")
            String answer
    ) {
    }
}