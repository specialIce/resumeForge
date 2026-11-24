package com.resumeforge.platform.resume.export;

import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;
import tools.jackson.databind.JsonNode;

@Component
public class ResumeHtmlRenderer {

    public String render(JsonNode jsonContent, String caption) {
        ResumePdfContent content = ResumePdfContent.from(jsonContent);
        StringBuilder html = new StringBuilder("""
                <!doctype html>
                <html lang="zh-CN">
                <head>
                    <meta charset="UTF-8">
                    <meta name="viewport" content="width=device-width, initial-scale=1">
                    <meta http-equiv="Content-Security-Policy"
                          content="default-src 'none'; style-src 'unsafe-inline'; base-uri 'none'; form-action 'none'">
                    <title>简历预览</title>
                    <style>
                        body { margin: 0; background: #f1f4f8; color: #182235;
                               font: 15px/1.6 system-ui, sans-serif; overflow-wrap: anywhere; }
                        main { max-width: 720px; margin: 24px auto; padding: 32px;
                               background: #fff; }
                        header { padding-bottom: 16px; border-bottom: 1px solid #cbd5e1; }
                        h1 { margin: 4px 0; font-size: 30px; }
                        h2 { margin: 20px 0 6px; font-size: 17px; }
                        p { margin: 4px 0; }
                        small { color: #475569; }
                    </style>
                </head>
                <body>
                <main>
                <header>
                """);

        appendText(html, "small", caption);
        appendText(html, "h1", content.name());
        if (!content.contact().isBlank()) {
            appendText(html, "p", content.contact());
        }
        html.append("</header>\n");

        for (ResumePdfContent.Section section : content.sections()) {
            if (section.lines().isEmpty()) {
                continue;
            }
            html.append("<section>\n");
            appendText(html, "h2", section.title());
            for (String line : section.lines()) {
                appendText(html, "p", line);
            }
            html.append("</section>\n");
        }

        return html.append("</main>\n</body>\n</html>\n").toString();
    }

    private static void appendText(StringBuilder html, String tag, String text) {
        html.append('<').append(tag).append('>')
                .append(HtmlUtils.htmlEscape(text, "UTF-8"))
                .append("</").append(tag).append(">\n");
    }
}
