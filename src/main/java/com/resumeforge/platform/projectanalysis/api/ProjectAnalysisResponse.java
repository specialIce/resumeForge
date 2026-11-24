package com.resumeforge.platform.projectanalysis.api;

import com.resumeforge.platform.projectanalysis.domain.ProjectFact;

import java.util.List;

public record ProjectAnalysisResponse(
        String id,
        String title,
        String sourceText,
        long version,
        List<ProjectFact> candidates,
        List<Integer> confirmedLines,
        List<String> missingQuestions
) {
}
