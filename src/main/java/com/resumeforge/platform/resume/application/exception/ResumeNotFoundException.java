package com.resumeforge.platform.resume.application.exception;

public class ResumeNotFoundException extends RuntimeException{
    public ResumeNotFoundException(){
        super("简历不存在，或你无权访问");
    }
}
