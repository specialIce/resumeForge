package com.resumeforge.platform.resume.generation;

import com.resumeforge.platform.resume.api.response.ResumeQuestionResponse;
import org.springframework.stereotype.Component;

import java.util.List;

import static com.resumeforge.platform.resume.api.response.ResumeQuestionResponse.InputType.*;

@Component
public class ResumeQuestionCatalog {
    private static final List<ResumeQuestionResponse> QUESTIONS = List.of(
            new ResumeQuestionResponse("fullName","你的姓名是什么？", TEXT, true),
            new ResumeQuestionResponse("email", "你的联系邮箱是什么？", EMAIL, false),
            new ResumeQuestionResponse("phone", "你的联系电话是什么？", TEXT, false),
            new ResumeQuestionResponse("summary", "用一两句话介绍你的求职方向和优势。", TEXTAREA, false),

            new ResumeQuestionResponse("school", "你就读的学校叫什么？", TEXT, false),
            new ResumeQuestionResponse("major", "你学的是什么专业？", TEXT, false),

            new ResumeQuestionResponse("company", "你工作或实习过的公司叫什么？", TEXT, false),
            new ResumeQuestionResponse("jobRole", "你担任什么岗位？", TEXT, false),
            new ResumeQuestionResponse("jobHighlights", "你完成了哪些工作？每行写一条。", TEXTAREA, false),

            new ResumeQuestionResponse("projectName", "你想介绍的项目叫什么？", TEXT, false),
            new ResumeQuestionResponse("projectRole", "你在项目中负责什么？", TEXT, false),
            new ResumeQuestionResponse("projectHighlights", "你实现了哪些功能或成果？每行写一条。", TEXTAREA, false),

            new ResumeQuestionResponse("skills", "你掌握哪些技能？每行写一项。", TEXTAREA, false)
    );


    public List<ResumeQuestionResponse> questions() {
        return QUESTIONS;
    }
}
