package com.resumeforge.platform.resume.review;

import com.resumeforge.platform.resume.api.response.ResumeReviewResponse;
import com.resumeforge.platform.resume.api.response.ResumeReviewResponse.Issue;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;

import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

import static com.resumeforge.platform.resume.api.response.ResumeReviewResponse.Severity.SUGGESTION;
import static com.resumeforge.platform.resume.api.response.ResumeReviewResponse.Severity.WARNING;

@Service
public class ResumeReviewService {

    public ResumeReviewResponse review(JsonNode content) {
        List<Issue> issues = new ArrayList<>();

        checkBasics(content, issues);
        checkEntries(content, "education", "school", false, issues);
        checkEntries(content, "experiences", "company", true, issues);
        checkEntries(content, "projects", "name", true, issues);

        if (!hasTextItem(content.path("skills"))) {
            issues.add(new Issue(
                    "SKILLS_MISSING", "content.skills",
                    SUGGESTION, "添加与目标岗位相关的技能。"
            ));
        }

        return new ResumeReviewResponse(List.copyOf(issues));
    }

    private static void checkBasics(JsonNode content, List<Issue> issues) {
        JsonNode basics = content.path("basics");

        if (!hasText(basics.path("fullName"))
                && !hasText(content.path("basic").path("name"))) {
            issues.add(new Issue(
                    "NAME_MISSING", "content.basics.fullName",
                    WARNING, "请填写姓名。"
            ));
        }

        if (!hasText(basics.path("email")) && !hasText(basics.path("phone"))) {
            issues.add(new Issue(
                    "CONTACT_MISSING", "content.basics",
                    SUGGESTION, "建议填写邮箱或联系电话，方便招聘方联系。"
            ));
        }
    }

    private static void checkEntries(
            JsonNode content,
            String sectionName,
            String nameField,
            boolean suggestHighlights,
            List<Issue> issues
    ) {
        JsonNode entries = content.path(sectionName);
        if (!entries.isArray()) {
            return;
        }

        for (int index = 0; index < entries.size(); index++) {
            JsonNode entry = entries.path(index);
            String field = "content." + sectionName + "[" + index + "]";

            if (suggestHighlights && hasText(entry.path(nameField))
                    && !hasTextItem(entry.path("highlights"))) {
                issues.add(new Issue(
                        "HIGHLIGHTS_MISSING", field + ".highlights", SUGGESTION,
                        "补充你负责的具体工作，以及可以确认的结果。"
                ));
            }

            YearMonth start = parseMonth(entry.path("startDate"), field + ".startDate", issues);
            YearMonth end = parseMonth(entry.path("endDate"), field + ".endDate", issues);

            if (start != null && end != null && end.isBefore(start)) {
                issues.add(new Issue(
                        "DATE_RANGE_INVALID", field + ".endDate",
                        WARNING, "结束年月不能早于开始年月。"
                ));
            }
        }
    }

    private static YearMonth parseMonth(JsonNode value, String field, List<Issue> issues) {
        if (value.isMissingNode() || value.isNull()) {
            return null;
        }

        if (value.isString()) {
            String text = value.asString().strip();
            if (text.isEmpty()) {
                return null;
            }

            if (text.matches("[0-9]{4}-[0-9]{2}")) {
                try {
                    return YearMonth.parse(text);
                } catch (DateTimeParseException ignored) {
                    // 例如 2025-13，统一交给下面的格式提示。
                }
            }
        }

        issues.add(new Issue(
                "DATE_FORMAT_INVALID", field,
                WARNING, "请填写有效的年月，例如 2025-06。"
        ));
        return null;
    }

    private static boolean hasTextItem(JsonNode node) {
        if (node.isArray()) {
            for (JsonNode item : node) {
                if (hasText(item)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean hasText(JsonNode node) {
        return node.isString() && !node.asString().isBlank();
    }
}
