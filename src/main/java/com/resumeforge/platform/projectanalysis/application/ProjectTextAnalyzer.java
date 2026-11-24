package com.resumeforge.platform.projectanalysis.application;

import com.resumeforge.platform.projectanalysis.domain.ProjectFact;
import com.resumeforge.platform.projectanalysis.domain.ProjectFact.Field;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

@Component
public class ProjectTextAnalyzer {

    private static final Pattern HEADING = Pattern.compile("^#{1,6}\\s+(.+?)(?:\\s+#+)?$");
    private static final Pattern LABELED_LINE = Pattern.compile("^([^：:]+)[：:]\\s*(.*)$");
    private static final Pattern FENCE = Pattern.compile("^(`{3,}|~{3,})(.*)$");
    private static final Pattern BULLET = Pattern.compile("^(?:[-*+]|\\d+\\.)\\s+");

    public List<ProjectFact> analyze(String sourceText) {
        List<ProjectFact> facts = new ArrayList<>();
        Field section = null;
        String openFence = null;
        List<String> lines = sourceText.lines().toList();

        for (int index = 0; index < lines.size(); index++) {
            String quote = lines.get(index);
            String line = quote.strip();

            var fence = FENCE.matcher(line);
            if (fence.matches()) {
                if (openFence == null) {
                    openFence = fence.group(1);
                } else if (fence.group(1).startsWith(openFence) && fence.group(2).isBlank()) {
                    openFence = null;
                }
                continue;
            }
            if (openFence != null || line.isBlank()) {
                continue;
            }

            var heading = HEADING.matcher(line);
            if (heading.matches()) {
                section = findField(heading.group(1));
                continue;
            }

            String text = BULLET.matcher(line).replaceFirst("");
            Field field = section;
            var labeledLine = LABELED_LINE.matcher(text);
            if (labeledLine.matches()) {
                Field labeledField = findField(labeledLine.group(1));
                if (labeledField != null) {
                    field = labeledField;
                    text = labeledLine.group(2).strip();
                }
            }

            if (field != null && !text.isBlank()) {
                facts.add(new ProjectFact(field, text, index + 1, quote));
            }
        }

        return List.copyOf(facts);
    }

    private static Field findField(String heading) {
        return switch (heading.strip().toLowerCase(Locale.ROOT)) {
            case "背景", "项目背景", "简介", "项目简介", "overview", "introduction" -> Field.BACKGROUND;
            case "职责", "个人职责", "我的职责", "responsibilities", "my role" -> Field.RESPONSIBILITY;
            case "技术栈", "使用技术", "tech stack", "technologies" -> Field.TECH_STACK;
            case "难点", "技术难点", "challenges" -> Field.CHALLENGE;
            case "成果", "项目成果", "结果", "results", "outcomes" -> Field.RESULT;
            default -> null;
        };
    }
}

// ？？？
