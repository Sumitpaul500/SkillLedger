package com.skilledger.mentor;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class MentorCardDto {
    private UUID id;
    private String fullName;
    private String headline;
    private String avatarUrl;
    private double ratingAverage;
    private int totalReviews;
    private double rankScore;
    private int hourlyCreditRate;
    private List<Map<String, Object>> teachingSkills;

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getHeadline() { return headline; }
    public void setHeadline(String headline) { this.headline = headline; }
    public String getAvatarUrl() { return avatarUrl; }
    public void setAvatarUrl(String avatarUrl) { this.avatarUrl = avatarUrl; }
    public double getRatingAverage() { return ratingAverage; }
    public void setRatingAverage(double ratingAverage) { this.ratingAverage = ratingAverage; }
    public int getTotalReviews() { return totalReviews; }
    public void setTotalReviews(int totalReviews) { this.totalReviews = totalReviews; }
    public double getRankScore() { return rankScore; }
    public void setRankScore(double rankScore) { this.rankScore = rankScore; }
    public int getHourlyCreditRate() { return hourlyCreditRate; }
    public void setHourlyCreditRate(int hourlyCreditRate) { this.hourlyCreditRate = hourlyCreditRate; }
    public List<Map<String, Object>> getTeachingSkills() { return teachingSkills; }
    public void setTeachingSkills(List<Map<String, Object>> teachingSkills) { this.teachingSkills = teachingSkills; }
}
