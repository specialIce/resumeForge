package com.resumeforge.platform.projectanalysis.domain;

public record ProjectFact(Field field, String text, int lineNumber, String quote) {

    public enum Field {
        BACKGROUND("项目背景", "项目面向谁，解决了什么问题？"),
        RESPONSIBILITY("个人职责", "你在项目中具体负责什么？"),
        TECH_STACK("技术栈", "项目用了哪些技术？"),
        CHALLENGE("技术难点", "遇到了什么难点，怎么解决的？"),
        RESULT("项目成果", "最终交付了什么，有哪些可说明的结果？");

        private final String label;
        private final String question;

        Field(String label, String question) {
            this.label = label;
            this.question = question;
        }

        public String label() {
            return label;
        }

        public String question() {
            return question;
        }
    }
}
