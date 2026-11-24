package com.resumeforge.platform.resume.application;

import com.resumeforge.platform.resume.api.request.RegenerateResumeHighlightsRequest;
import com.resumeforge.platform.resume.api.request.RegenerateResumeHighlightsRequest.HighlightFact;
import com.resumeforge.platform.resume.api.response.ResumeEditorContentResponse;
import com.resumeforge.platform.resume.api.response.ResumeReviewResponse;
import com.resumeforge.platform.resume.application.exception.ResumeVersionConflictException;
import com.resumeforge.platform.resume.review.ResumeReviewService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.util.UUID;

@Service
public class ResumeHighlightRegenerationService {

    private final ResumeVersionService versions;
    private final ResumeReviewService review;

    public ResumeHighlightRegenerationService(
            ResumeVersionService versions,
            ResumeReviewService review
    ) {
        this.versions = versions;
        this.review = review;
    }

    public HighlightPreview preview(
            Long ownerId,
            UUID publicId,
            RegenerateResumeHighlightsRequest request
    ) {
        ResumeEditorContentResponse current =
                versions.findCurrentContent(ownerId, publicId);

        if (current.lockVersion() != request.expectedLockVersion()) {
            throw new ResumeVersionConflictException();
        }

        ObjectNode content = request.content().deepCopy();
        String section = request.section().jsonField();
        int index = request.index();

        if (!(content.path(section).path(index) instanceof ObjectNode entry)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "所选条目不存在，请检查区块和下标。"
            );
        }

        JsonNode before = entry.get("highlights");
        if (before == null) {
            before = entry.arrayNode();
        }

        ArrayNode after = entry.putArray("highlights");
        for (HighlightFact fact : request.facts()) {
            after.add(formatFact(fact));
        }

        return new HighlightPreview(
                "content." + section + "[" + index + "].highlights",
                current.lockVersion(),
                before,
                after,
                content,
                review.review(content)
        );
    }

    private String formatFact(HighlightFact fact) {
        String action = fact.action().strip();
        String result = fact.result() == null ? "" : fact.result().strip();

        if (result.isEmpty()) {
            return action;
        }

        char last = action.charAt(action.length() - 1);
        if ("。！？.!?".indexOf(last) >= 0) {
            return action + result;
        }
        return action + "。" + result;
    }

    public record HighlightPreview(
            String field,
            long lockVersion,
            JsonNode beforeHighlights,
            ArrayNode afterHighlights,
            ObjectNode content,
            ResumeReviewResponse review
    ) {
    }
}
