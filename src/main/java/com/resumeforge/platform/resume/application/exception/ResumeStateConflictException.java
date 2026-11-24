package com.resumeforge.platform.resume.application.exception;

public class ResumeStateConflictException extends RuntimeException{
    public ResumeStateConflictException(String message){
        super(message);
    }
}
