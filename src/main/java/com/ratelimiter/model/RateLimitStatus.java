package com.ratelimiter.model;

public class RateLimitStatus {

    private String apiKey;
    private long limit;
    private long remaining;
    private long reset;

    public RateLimitStatus() {
    }

    public RateLimitStatus(String apiKey, long limit, long remaining, long reset) {
        this.apiKey = apiKey;
        this.limit = limit;
        this.remaining = remaining;
        this.reset = reset;
    }

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    public long getLimit() {
        return limit;
    }

    public void setLimit(long limit) {
        this.limit = limit;
    }

    public long getRemaining() {
        return remaining;
    }

    public void setRemaining(long remaining) {
        this.remaining = remaining;
    }

    public long getReset() {
        return reset;
    }

    public void setReset(long reset) {
        this.reset = reset;
    }
}
