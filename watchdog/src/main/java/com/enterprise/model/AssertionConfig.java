package com.enterprise.model;


// Konfiguracja warunkow sprawdzania, np. kod HTTP, tekst/SQL i maksymalny czas odpowiedzi.
public class AssertionConfig {
    private int expectedStatusCode;
    private String requiredText;
    private int maxLatencyMs;

    public AssertionConfig() {
    }

    public AssertionConfig(int expectedStatusCode, String requiredText, int maxLatencyMs) {
        this.expectedStatusCode = expectedStatusCode;
        this.requiredText = requiredText;
        this.maxLatencyMs = maxLatencyMs;
    }

    public int getExpectedStatusCode() {
        return expectedStatusCode;
    }

    public void setExpectedStatusCode(int expectedStatusCode) {
        this.expectedStatusCode = expectedStatusCode;
    }

    public String getRequiredText() {
        return requiredText;
    }

    public void setRequiredText(String requiredText) {
        this.requiredText = requiredText;
    }

    public int getMaxLatencyMs() {
        return maxLatencyMs;
    }

    public void setMaxLatencyMs(int maxLatencyMs) {
        this.maxLatencyMs = maxLatencyMs;
    }

    @Override
    public String toString() {
        return "status=" + expectedStatusCode + ", text=" + requiredText + ", latency=" + maxLatencyMs + "ms";
    }
}

