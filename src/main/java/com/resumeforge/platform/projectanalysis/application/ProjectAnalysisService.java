package com.resumeforge.platform.projectanalysis.application;

import com.resumeforge.platform.projectanalysis.api.ProjectAnalysisResponse;
import com.resumeforge.platform.projectanalysis.domain.ProjectAnalysis;
import com.resumeforge.platform.projectanalysis.domain.ProjectFact;
import com.resumeforge.platform.projectanalysis.domain.ProjectFact.Field;
import com.resumeforge.platform.projectanalysis.infrastructure.persistence.ProjectAnalysisJpaRepository;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional(readOnly = true)
public class ProjectAnalysisService {

    private static final TypeReference<List<ProjectFact>> FACTS = new TypeReference<>() {};
    private static final TypeReference<List<Integer>> LINES = new TypeReference<>() {};

    private final ProjectAnalysisJpaRepository repository;
    private final ProjectTextAnalyzer analyzer;
    private final JsonMapper jsonMapper;

    public ProjectAnalysisService(
            ProjectAnalysisJpaRepository repository, ProjectTextAnalyzer analyzer, JsonMapper jsonMapper
    ) {
        this.repository = repository;
        this.analyzer = analyzer;
        this.jsonMapper = jsonMapper;
    }

    @Transactional
    public ProjectAnalysisResponse create(Long ownerId, String title, String sourceText) {
        List<ProjectFact> candidates = analyzer.analyze(sourceText);
        ProjectAnalysis analysis = new ProjectAnalysis(
                ownerId, title.strip(), sourceText, jsonMapper.writeValueAsString(candidates)
        );
        return toResponse(repository.saveAndFlush(analysis));
    }

    public ProjectAnalysisResponse get(Long ownerId, UUID id) {
        return toResponse(findOwned(ownerId, id));
    }

    @Transactional
    public ProjectAnalysisResponse confirm(
            Long ownerId, UUID id, long expectedVersion, Set<Integer> confirmedLines
    ) {
        ProjectAnalysis analysis = findOwned(ownerId, id);
        if (analysis.getVersion() != expectedVersion) {
            throw new OptimisticLockingFailureException("解析记录已更新");
        }

        Set<Integer> availableLines = jsonMapper.readValue(analysis.getCandidates(), FACTS)
                .stream().map(ProjectFact::lineNumber).collect(Collectors.toSet());
        if (!availableLines.containsAll(confirmedLines)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "只能确认当前记录中的候选条目。"
            );
        }

        analysis.confirm(jsonMapper.writeValueAsString(confirmedLines.stream().sorted().toList()));
        repository.flush();
        return toResponse(analysis);
    }

    public String introduction(Long ownerId, UUID id) {
        ProjectAnalysis analysis = findOwned(ownerId, id);
        Set<Integer> confirmed = Set.copyOf(jsonMapper.readValue(analysis.getConfirmedLines(), LINES));
        if (confirmed.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "请先确认至少一条项目事实。");
        }

        String sections = jsonMapper.readValue(analysis.getCandidates(), FACTS).stream()
                .filter(fact -> confirmed.contains(fact.lineNumber()))
                .map(fact -> fact.field().label() + "：" + fact.text())
                .collect(Collectors.joining("\n"));

        return analysis.getTitle() + "\n" + sections;
    }

    private ProjectAnalysis findOwned(Long ownerId, UUID id) {
        return repository.findByIdAndOwnerId(id.toString(), ownerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "项目解析记录不存在。"
                ));
    }

    private ProjectAnalysisResponse toResponse(ProjectAnalysis analysis) {
        List<ProjectFact> candidates = jsonMapper.readValue(analysis.getCandidates(), FACTS);
        Set<Field> covered = candidates.stream().map(ProjectFact::field).collect(Collectors.toSet());
        List<String> missingQuestions = Arrays.stream(Field.values())
                .filter(field -> !covered.contains(field))
                .map(Field::question)
                .toList();

        return new ProjectAnalysisResponse(
                analysis.getId(), analysis.getTitle(), analysis.getSourceText(), analysis.getVersion(),
                candidates, jsonMapper.readValue(analysis.getConfirmedLines(), LINES), missingQuestions
        );
    }
}
