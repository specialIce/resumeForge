package com.resumeforge.platform.projectanalysis.application;

import com.resumeforge.platform.ai.AiGateway;
import com.resumeforge.platform.projectanalysis.api.ProjectAnalysisResponse;
import com.resumeforge.platform.projectanalysis.api.ProjectScriptResponse;
import com.resumeforge.platform.projectanalysis.domain.ProjectFact;
import com.resumeforge.platform.projectanalysis.domain.ProjectScriptGeneration;
import com.resumeforge.platform.projectanalysis.infrastructure.persistence.ProjectScriptGenerationJpaRepository;
import com.resumeforge.platform.shared.response.PageResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ProjectInterviewScriptService {
    private static final Logger log =
            LoggerFactory.getLogger(ProjectInterviewScriptService.class);

    private static final int MAX_FACTS = 6;
    private static final String PROMPT_VERSION = "project-interview-v1";

    private final ProjectAnalysisService analyses;
    private final Optional<AiGateway> gateway;
    private final JsonMapper jsonMapper;
    private final ProjectScriptGenerationJpaRepository generations;
    private final String systemPrompt;

    public ProjectInterviewScriptService(
            ProjectAnalysisService analyses,
            Optional<AiGateway> gateway,
            JsonMapper jsonMapper,
            ProjectScriptGenerationJpaRepository generations,
            @Value("classpath:prompts/" + PROMPT_VERSION + ".txt") Resource prompt
    ) throws IOException {
        this.analyses = analyses;
        this.gateway = gateway;
        this.jsonMapper = jsonMapper;
        this.generations = generations;
        this.systemPrompt = prompt.getContentAsString(StandardCharsets.UTF_8);
    }

    public ProjectScriptResponse generate(Long ownerId,UUID id,String targetRole){
        ProjectAnalysisResponse analysis = analyses.get(ownerId, id);
        Set<Integer> confirmed = Set.copyOf(analysis.confirmedLines());

        List<ProjectFact> facts = analysis.candidates().stream()
                .filter(fact -> confirmed.contains(fact.lineNumber()))
                .toList();

        if(facts.isEmpty()){
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "请先确认至少一条项目事实。"
            );
        }

        List<ProjectFact> template = facts.stream().limit(MAX_FACTS).toList();

        if(gateway.isEmpty()){
            return save(analysis,targetRole,facts,template,"TEMPLATE");
        }

        try {
            List<ProjectFact> selected = select(gateway.get(), facts, targetRole.strip());

            if(!selected.isEmpty()){
                return save(analysis, targetRole, facts, selected, "AI");
            }
            log.warn("模型返回了无效的项目事实行号");
        } catch (AiGateway.Failure ex) {
            log.warn("项目口述稿改用模板。{}", ex.getMessage());
        }
        return save(analysis, targetRole, facts, template, "TEMPLATE_FALLBACK");
    }

    @Transactional(readOnly = true)
    public PageResponse<ProjectScriptResponse> history(
            Long ownerId, UUID id, int page, int size
    ) {
        analyses.get(ownerId, id);

        return PageResponse.from(generations
                .findAllByAnalysisIdOrderByCreatedAtDescIdDesc(
                        id.toString(), PageRequest.of(page, size)
                )
                .map(this::toResponse));
    }

    @Transactional(readOnly = true)
    public ProjectScriptResponse findOne(
            Long ownerId, UUID id, UUID generationId
    ) {
        analyses.get(ownerId, id);

        ProjectScriptGeneration generation = generations
                .findByIdAndAnalysisId(generationId.toString(), id.toString())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "生成记录不存在。"
                ));

        return toResponse(generation);
    }


    private ProjectScriptResponse save(
            ProjectAnalysisResponse analysis,
            String targetRole,
            List<ProjectFact> confirmedFacts,
            List<ProjectFact> selected,
            String mode
    ){
        var snapshot = Map.of(
                "projectTitle", analysis.title(),
                "analysisVersion", analysis.version(),
                "confirmedFacts", confirmedFacts
        );

        ProjectScriptGeneration generation = new ProjectScriptGeneration(analysis.id(), targetRole.strip(), PROMPT_VERSION,
                jsonMapper.writeValueAsString(snapshot), jsonMapper.writeValueAsString(render(analysis, selected, mode))
        );

        return toResponse(generations.saveAndFlush(generation));
    }


    private ProjectScriptResponse toResponse(ProjectScriptGeneration generation){
        Script result = jsonMapper.readValue(generation.getResult(), Script.class);

        return new ProjectScriptResponse(
                generation.getId(),
                generation.getTargetRole(),
                generation.getPromptVersion(),
                generation.getCreatedAt(),
                result.mode(),
                result.analysisVersion(),
                result.usedLines(),
                result.text(),
                jsonMapper.readTree(generation.getInputSnapshot())
        );
    }

    private List<ProjectFact> select(
            AiGateway ai, List<ProjectFact> facts, String targetRole
    ) {
        ObjectNode input = jsonMapper.createObjectNode();
        input.put("targetRole", targetRole);
        var array = input.putArray("facts");

        for (ProjectFact fact : facts) {
            array.addObject()
                    .put("lineNumber", fact.lineNumber())
                    .put("field", fact.field().label())
                    .put("text", fact.text());
        }

        JsonNode lines = ai.generateJson(systemPrompt, input).path("lineNumbers");
        if (!lines.isArray() || lines.isEmpty() || lines.size() > MAX_FACTS) {
            return List.of();
        }

        var byLine = facts.stream()
                .collect(Collectors.toMap(
                        ProjectFact::lineNumber, Function.identity()
                ));

        Set<Integer> seen = new HashSet<>();
        List<ProjectFact> selected = new ArrayList<>();

        for (JsonNode line : lines) {
            if (!line.isInt()
                    || !seen.add(line.intValue())
                    || !byLine.containsKey(line.intValue())) {
                return List.of();
            }
            selected.add(byLine.get(line.intValue()));
        }

        return selected;
    }

    private static Script render(
            ProjectAnalysisResponse analysis, List<ProjectFact> facts, String mode
    ) {
        List<String> sentences = new ArrayList<>();
        sentences.add("我想介绍的项目是「" + analysis.title() + "」。");

        for (ProjectFact fact : facts) {
            String transition = switch (fact.field()) {
                case BACKGROUND -> "这个项目的背景是，";
                case RESPONSIBILITY -> "在个人职责方面，";
                case TECH_STACK -> "说到技术选型，";
                case CHALLENGE -> "关于这个项目遇到的难点，";
                case RESULT -> "在交付成果方面，";
            };

            String text = fact.text();
            if (!"。！？.!?".contains(text.substring(text.length() - 1))) {
                text += "。";
            }
            sentences.add(transition + text);
        }

        return new Script(
                mode,
                analysis.version(),
                facts.stream().map(ProjectFact::lineNumber).toList(),
                String.join("\n", sentences)
        );
    }

    public record Script(
            String mode,
            long analysisVersion,
            List<Integer> usedLines,
            String text
    ) {
    }
}
