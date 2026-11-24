package com.resumeforge.platform.resume.generation;

import com.resumeforge.platform.resume.api.request.GenerateResumeDraftRequest;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.util.List;

@Service
public class ResumeDraftGenerator {
    private final JsonMapper jsonMapper;

    public ResumeDraftGenerator(JsonMapper jsonMapper){
        this.jsonMapper=jsonMapper;
    }

    public ObjectNode generate(GenerateResumeDraftRequest.Answers answers){
        ObjectNode content = jsonMapper.createObjectNode();
        content.put("schemaVersion",1);

        ObjectNode basics = content.putObject("basics");
        putText(basics,"fullName", answers.fullName());
        putText(basics, "email", answers.email());
        putText(basics, "phone", answers.phone());
        putText(basics, "summary", answers.summary());

        ObjectNode education = jsonMapper.createObjectNode();
        putText(education, "school", answers.school());
        putText(education, "major", answers.major());
        addIfFilled(content.putArray("education"), education);

        ObjectNode experience = jsonMapper.createObjectNode();
        putText(experience, "company", answers.company());
        putText(experience, "role", answers.jobRole());
        putHighlights(experience, answers.jobHighlights());
        addIfFilled(content.putArray("experiences"), experience);

        ObjectNode project = jsonMapper.createObjectNode();
        putText(project, "name", answers.projectName());
        putText(project, "role", answers.projectRole());
        putHighlights(project, answers.projectHighlights());
        addIfFilled(content.putArray("projects"), project);

        ArrayNode skills = content.putArray("skills");
        splitLines(answers.skills()).forEach(skills::add);

        return content;
    }

    private static void putText(ObjectNode node, String field, String value) {
        if (value != null && !value.isBlank()) {
            node.put(field, value.strip());
        }
    }
    private static void putHighlights(ObjectNode node, String value) {
        List<String> highlights = splitLines(value);
        if (!highlights.isEmpty()) {
            ArrayNode array = node.putArray("highlights");
            highlights.forEach(array::add);
        }
    }
    private static void addIfFilled(ArrayNode array, ObjectNode entry) {
        if (!entry.isEmpty()) {
            array.add(entry);
        }
    }
    private static List<String> splitLines(String value) {
        if (value == null) {
            return List.of();
        }

        return value.lines()
                .map(String::strip)
                .filter(line -> !line.isBlank())
                .toList();
    }
}
