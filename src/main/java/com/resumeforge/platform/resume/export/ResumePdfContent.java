package com.resumeforge.platform.resume.export;

import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;

record ResumePdfContent(String name, String contact, List<Section> sections) {
    record Section(String title, List<String> lines){
        Section{
            lines = lines.stream().filter(line -> !line.isBlank()).toList();
        }
    }

    static ResumePdfContent from(JsonNode content){
        JsonNode basics = content.path("basics");

        String name = text(basics.path("fullName"));
        if(name.isBlank()){
            name = text(content.path("basic").path("name"));
        }
        if (name.isBlank()){
            name = "未填写姓名";
        }

        String contact = join(" | ",
                text(basics.path("email")),
                text(basics.path("phone")));

        return new ResumePdfContent(name, contact, List.of(
                new Section("个人简介", List.of(text(basics.path("summary")))),
                new Section("教育经历", educationLines(content.path("education"))),
                new Section("工作经历", experienceLines(content.path("experiences"), "company")),
                new Section("项目经历", experienceLines(content.path("projects"), "name")),
                new Section("专业技能", List.of(String.join(" / ", strings(content.path("skills")))))
        ));
    }

    private static List<String> educationLines(JsonNode array){
        List<String> lines = new ArrayList<>();
        for(JsonNode entry : items(array)){
            lines.add(join(" | ",
                    text(entry.path("school")),
                    text(entry.path("major")),
                    text(entry.path("degree")),
                    period(entry)
            ));
        }
        return lines;
    }

    private static List<String> experienceLines(JsonNode array, String headingField){
        List<String> lines = new ArrayList<>();
        for(JsonNode entry : items(array)){
            lines.add(join(" | ",
                    text(entry.path(headingField)),
                    text(entry.path("role")),
                    period(entry)
            ));
            for (String highlight : strings(entry.path("highlights"))){
                lines.add("- " + highlight);
            }
        }
        return lines;
    }

    private static String period(JsonNode entry){
        String start = text(entry.path("startDate"));
        JsonNode endDate = entry.path("endDate");
        String end = !start.isBlank() && endDate.isNull() ? "至今" : text(endDate);
        return join(" - ", start, end);
    }

    private static Collection<JsonNode> items(JsonNode node) {
        return node.isArray() ? node.values() : List.of();
    }

    private static List<String> strings(JsonNode array){
        return items(array).stream()
                .map(ResumePdfContent::text)
                .filter(value -> !value.isBlank())
                .toList();
    }

    private static String text(JsonNode node) {
        return node.isString()
                ? node.asString().replaceAll("[\\p{Cc}\\p{Z}]+", " ").strip()
                : "";
    }

    private static String join(String delimiter, String... parts){
        return String.join(delimiter,
                Arrays.stream(parts).filter(part -> !part.isBlank()).toList());
    }
}
