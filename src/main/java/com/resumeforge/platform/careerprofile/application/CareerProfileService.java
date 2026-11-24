package com.resumeforge.platform.careerprofile.application;

import com.resumeforge.platform.careerprofile.api.CareerProfileResponse;
import com.resumeforge.platform.careerprofile.domain.CareerProfile;
import com.resumeforge.platform.careerprofile.infrastructure.persistence.CareerProfileJpaRepository;
import com.resumeforge.platform.resume.api.response.ResumeDraftResponse;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import java.util.Objects;

@Service
@Transactional(readOnly = true)
public class CareerProfileService {

    private final CareerProfileJpaRepository repository;
    private final JsonMapper jsonMapper;

    public CareerProfileService(CareerProfileJpaRepository repository, JsonMapper jsonMapper) {
        this.repository = repository;
        this.jsonMapper = jsonMapper;
    }

    public CareerProfileResponse get(Long ownerId) {
        return repository.findById(ownerId)
                .map(this::toResponse)
                .orElseGet(() -> new CareerProfileResponse(false, null, emptyContent(), null));
    }

    @Transactional
    public CareerProfileResponse save(Long ownerId, Long expectedVersion, JsonNode content) {
        CareerProfile profile = repository.findById(ownerId).orElse(null);
        Long currentVersion = profile == null ? null : profile.getVersion();

        if (!Objects.equals(expectedVersion, currentVersion)) {
            throw new OptimisticLockingFailureException("档案版本已变化");
        }

        if (profile == null) {
            return toResponse(insert(ownerId, content));
        }

        profile.replaceContent(content.toString());
        repository.flush();
        return toResponse(profile);
    }

    public ResumeDraftResponse draft(Long ownerId) {
        CareerProfile profile = repository.findById(ownerId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "请先保存职业档案。"
                ));

        return new ResumeDraftResponse(jsonMapper.readTree(profile.getContent()));
    }

    private CareerProfile insert(Long ownerId, JsonNode content) {
        try {
            return repository.saveAndFlush(CareerProfile.create(ownerId, content.toString()));
        } catch (DataIntegrityViolationException exception) {
            // career_profiles 的唯一约束是 owner_id 主键。
            for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
                if (cause instanceof ConstraintViolationException violation
                        && violation.getKind() == ConstraintViolationException.ConstraintKind.UNIQUE) {
                    throw new OptimisticLockingFailureException("档案已由另一请求创建", exception);
                }
            }
            throw exception;
        }
    }

    private CareerProfileResponse toResponse(CareerProfile profile) {
        return new CareerProfileResponse(
                true,
                profile.getVersion(),
                jsonMapper.readTree(profile.getContent()),
                profile.getUpdatedAt()
        );
    }

    private ObjectNode emptyContent() {
        ObjectNode content = jsonMapper.createObjectNode();
        content.put("schemaVersion", 1);
        content.putObject("basics");
        content.putArray("education");
        content.putArray("experiences");
        content.putArray("projects");
        content.putArray("skills");
        return content;
    }
}
