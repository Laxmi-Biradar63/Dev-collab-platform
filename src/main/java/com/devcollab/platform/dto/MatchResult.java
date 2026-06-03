package com.devcollab.platform.dto;

import com.devcollab.platform.entity.User;

public class MatchResult {
    private User user;
    private int matchScore; // Percentage 0-100

    public MatchResult() {}

    public MatchResult(User user, int matchScore) {
        this.user = user;
        this.matchScore = matchScore;
    }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public int getMatchScore() { return matchScore; }
    public void setMatchScore(int matchScore) { this.matchScore = matchScore; }
}
