package com.resumeforge.platform.resume.api;

import com.resumeforge.platform.account.security.CurrentAccountId;
import com.resumeforge.platform.resume.api.request.PreviewResumeRequest;
import com.resumeforge.platform.resume.api.response.ResumeVersionResponse;
import com.resumeforge.platform.resume.application.ResumeVersionService;
import com.resumeforge.platform.resume.export.ResumeHtmlRenderer;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/resumes")
public class ResumePreviewController {

    private final ResumeVersionService versionService;
    private final ResumeHtmlRenderer htmlRenderer;

    public ResumePreviewController(
            ResumeVersionService versionService,
            ResumeHtmlRenderer htmlRenderer
    ) {
        this.versionService = versionService;
        this.htmlRenderer = htmlRenderer;
    }

    @PostMapping("/preview")
    public ResponseEntity<String> previewDraft(
            @Valid @RequestBody PreviewResumeRequest request
    ) {
        return htmlResponse(htmlRenderer.render(request.content(), "未保存预览"));
    }

    @GetMapping("/{publicId}/versions/{versionNumber}/preview")
    public ResponseEntity<String> previewVersion(
            @CurrentAccountId Long ownerId,
            @PathVariable("publicId") UUID publicId,
            @PathVariable("versionNumber")
            @Positive(message = "版本号必须大于0") int versionNumber
    ) {
        ResumeVersionResponse version = versionService.findOne(ownerId, publicId, versionNumber);
        return htmlResponse(htmlRenderer.render(
                version.content(), "内容版本 " + version.versionNumber()
        ));
    }

    private static ResponseEntity<String> htmlResponse(String html) {
        return ResponseEntity.ok()
                .contentType(new MediaType("text", "html", StandardCharsets.UTF_8))
                .cacheControl(CacheControl.noStore())
                .body(html);
    }
}
