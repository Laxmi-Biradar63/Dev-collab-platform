package com.devcollab.platform.dto;

public class CodeExecutionRequest {
    private String language;
    private String code;

    public CodeExecutionRequest() {}

    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
}
