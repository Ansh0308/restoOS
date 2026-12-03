package com.restoos.dining.service;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration properties for dining session join-code cryptography and cookies.
 * Override JOIN_CODE_PEPPER via environment variable in production.
 */
@ConfigurationProperties(prefix = "restoos.dining")
public class DiningProperties {

    private String joinCodePepper = "restoos-dev-only-join-code-pepper-change-in-prod-32bytes";
    private int joinCodeTtlMinutes = 15;
    private int maxJoinAttempts = 5;
    private boolean secureCookie = false;

    public String getJoinCodePepper() {
        return joinCodePepper;
    }

    public void setJoinCodePepper(String joinCodePepper) {
        this.joinCodePepper = joinCodePepper;
    }

    public int getJoinCodeTtlMinutes() {
        return joinCodeTtlMinutes;
    }

    public void setJoinCodeTtlMinutes(int joinCodeTtlMinutes) {
        this.joinCodeTtlMinutes = joinCodeTtlMinutes;
    }

    public int getMaxJoinAttempts() {
        return maxJoinAttempts;
    }

    public void setMaxJoinAttempts(int maxJoinAttempts) {
        this.maxJoinAttempts = maxJoinAttempts;
    }

    public boolean isSecureCookie() {
        return secureCookie;
    }

    public void setSecureCookie(boolean secureCookie) {
        this.secureCookie = secureCookie;
    }
}

