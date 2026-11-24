package com.resumeforge.platform.resume.application.exception;

public class ResumeVersionConflictException extends RuntimeException{
    public ResumeVersionConflictException(){
        super("简历已被其他操作修改，请刷新后重试");
    }
}
