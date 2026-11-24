package com.resumeforge.platform.resume.application.exception;


public class ResumeVersionNotFoundException extends RuntimeException{
    public ResumeVersionNotFoundException(){
        super("该简历版本不存在");
    }
}
