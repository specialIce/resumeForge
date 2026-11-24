package com.resumeforge.platform.resume.api;

import com.resumeforge.platform.resume.api.request.GenerateResumeDraftRequest;
import com.resumeforge.platform.resume.api.response.ResumeDraftResponse;
import com.resumeforge.platform.resume.api.response.ResumeQuestionResponse;
import com.resumeforge.platform.resume.generation.ResumeDraftGenerator;
import com.resumeforge.platform.resume.generation.ResumeQuestionCatalog;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/resume-generation")
public class ResumeGenerationController {
    private final ResumeQuestionCatalog questionCatalog;
    private final ResumeDraftGenerator draftGenerator;

    public ResumeGenerationController(
            ResumeQuestionCatalog questionCatalog,
            ResumeDraftGenerator draftGenerator
    ){
        this.questionCatalog=questionCatalog;
        this.draftGenerator=draftGenerator;
    }

    @GetMapping("/questions")
    public List<ResumeQuestionResponse> questions(){
        return questionCatalog.questions();
    }

    @PostMapping("/draft")
    public ResumeDraftResponse draft(
            @Valid
            @RequestBody
            GenerateResumeDraftRequest request
    ){
        return new ResumeDraftResponse(draftGenerator.generate(request.answers()));
    }
}
