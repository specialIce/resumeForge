package com.resumeforge.platform.interview.application;

import com.resumeforge.platform.interview.api.InterviewSessionResponse;
import com.resumeforge.platform.interview.domain.InterviewSession;
import com.resumeforge.platform.interview.infrastructure.persistence.InterviewSessionJpaRepository;
import com.resumeforge.platform.resume.api.request.GenerateResumeDraftRequest.Answers;
import com.resumeforge.platform.resume.api.response.ResumeDraftResponse;
import com.resumeforge.platform.resume.api.response.ResumeQuestionResponse;
import com.resumeforge.platform.resume.generation.ResumeDraftGenerator;
import com.resumeforge.platform.resume.generation.ResumeQuestionCatalog;
import jakarta.validation.Validator;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.util.List;
import java.util.UUID;


@Service
@Transactional(readOnly = true)
public class InterviewSessionService {

    private static final int ACTIVE_QUESTIONNAIRE_VERSION = 1;

    private final InterviewSessionJpaRepository repository;
    private final ResumeQuestionCatalog questionCatalog;
    private final ResumeDraftGenerator draftGenerator;
    private final JsonMapper jsonMapper;
    private final Validator validator;

    public InterviewSessionService(
            InterviewSessionJpaRepository repository,
            ResumeQuestionCatalog questionCatalog,
            ResumeDraftGenerator draftGenerator,
            JsonMapper jsonMapper,
            Validator validator
    ) {
        this.repository = repository;
        this.questionCatalog = questionCatalog;
        this.draftGenerator = draftGenerator;
        this.jsonMapper = jsonMapper;
        this.validator = validator;
    }

    @Transactional
    public InterviewSessionResponse start(Long ownerId) {
        InterviewSession session = repository.save(
                InterviewSession.start(ownerId, ACTIVE_QUESTIONNAIRE_VERSION)
        );
        return toResponse(session, jsonMapper.createObjectNode());
    }

    public List<InterviewSessionResponse> recent(Long ownerId) {
        return repository.findTop20ByOwnerIdOrderByUpdatedAtDescIdDesc(ownerId)
                .stream()
                .map(session -> toResponse(session, readAnswers(session)))
                .toList();
    }

    public InterviewSessionResponse get(Long ownerId, UUID id) {
        InterviewSession session = findOwned(ownerId, id);
        return toResponse(session, readAnswers(session));
    }

    @Transactional
    public InterviewSessionResponse submit(
            Long ownerId, UUID id, String questionId, String answer
    ) {
        InterviewSession session = repository.findOwnedForUpdate(id.toString(), ownerId)
                .orElseThrow(InterviewSessionService::notFound);
        ObjectNode answers = readAnswers(session);
        ResumeQuestionResponse current = toResponse(session, answers).nextQuestion();

        if (current == null || !current.id().equals(questionId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "当前题目已变化，请刷新会话。"
            );
        }

        if (answer == null || answer.isBlank()) {
            if (current.required()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "当前题为必答题。");
            }
            answers.putNull(questionId);
        } else {
            var violations = validator.validateValue(Answers.class, questionId, answer.strip());
            if (!violations.isEmpty()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, violations.iterator().next().getMessage()
                );
            }
            answers.put(questionId, answer);
        }

        session.updateAnswers(answers.toString());
        return toResponse(session, answers);
    }

    public ResumeDraftResponse draft(Long ownerId, UUID id) {
        InterviewSession session = findOwned(ownerId, id);
        ObjectNode answers = readAnswers(session);

        if (toResponse(session, answers).nextQuestion() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "请先完成问答。");
        }

        Answers submittedAnswers = jsonMapper.treeToValue(answers, Answers.class);
        return new ResumeDraftResponse(draftGenerator.generate(submittedAnswers));
    }

    private InterviewSessionResponse toResponse(InterviewSession session, ObjectNode answers) {
        List<ResumeQuestionResponse> applicable = questionsFor(session)
                .stream()
                .filter(question -> isApplicable(question.id(), answers))
                .toList();

        int answered = 0;
        ResumeQuestionResponse next = null;

        for (ResumeQuestionResponse question : applicable) {
            if (answers.has(question.id())) {
                answered++;
            } else if (next == null) {
                next = question;
            }
        }

        var status = next == null
                ? InterviewSessionResponse.Status.COMPLETED
                : InterviewSessionResponse.Status.IN_PROGRESS;

        return new InterviewSessionResponse(
                session.getId(), session.getQuestionnaireVersion(), status,
                answered, applicable.size(), next, session.getUpdatedAt()
        );
    }

    private List<ResumeQuestionResponse> questionsFor(InterviewSession session) {
        return switch (session.getQuestionnaireVersion()) {
            case 1 -> questionCatalog.questions();
            default -> throw new IllegalStateException("未知的问答题库版本");
        };
    }

    private boolean isApplicable(String questionId, ObjectNode answers) {
        return switch (questionId) {
            case "jobRole", "jobHighlights" -> !answers.path("company").isNull();
            case "projectRole", "projectHighlights" -> !answers.path("projectName").isNull();
            default -> true;
        };
    }

    private ObjectNode readAnswers(InterviewSession session) {
        return jsonMapper.readValue(session.getAnswers(), ObjectNode.class);
    }

    private InterviewSession findOwned(Long ownerId, UUID id) {
        return repository.findByIdAndOwnerId(id.toString(), ownerId)
                .orElseThrow(InterviewSessionService::notFound);
    }

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "问答会话不存在。");
    }
}
