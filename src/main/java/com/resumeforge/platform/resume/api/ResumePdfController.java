package com.resumeforge.platform.resume.api;

import com.resumeforge.platform.resume.api.response.ResumeVersionResponse;
import com.resumeforge.platform.resume.application.ResumeVersionService;
import com.resumeforge.platform.resume.export.ResumePdfRenderer;
import jakarta.validation.constraints.Positive;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import com.resumeforge.platform.account.security.CurrentAccountId;

import java.io.IOException;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/resumes")
public class ResumePdfController {
    private final ResumeVersionService versionService;
    private final ResumePdfRenderer pdfRenderer;

    public ResumePdfController(
            ResumeVersionService versionService,
            ResumePdfRenderer pdfRenderer
    ){
        this.versionService=versionService;
        this.pdfRenderer=pdfRenderer;
    }

    @GetMapping("/{publicId}/versions/{versionNumber}/pdf")
    public ResponseEntity<byte[]> download(
            @CurrentAccountId Long ownerId,

            @PathVariable("publicId")
            UUID publicId,

            @PathVariable("versionNumber")
            @Positive(message = "版本号必须大于0")
            int versionNumber
    ) throws IOException {
        ResumeVersionResponse version =
                versionService.findOne(ownerId, publicId, versionNumber);

        byte[] pdf = pdfRenderer.render(version.content(), versionNumber);

        ContentDisposition attachment = ContentDisposition.attachment()
                .filename("resume-v" + version.versionNumber() + ".pdf")
                .build();

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, attachment.toString())
                .cacheControl(CacheControl.noStore())
                .body(pdf);
    }
}
