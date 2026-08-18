package com.flames.model;

public class User {
    private String userId;
    private String username;
    private String passwordHash;
    private String profilePicture;
    private String defaultTheme;
    private long createdAt;
    private boolean isBot;

    public User() {
    }

    public User(String userId, String username, String passwordHash, String defaultTheme) {
        this.userId = userId;
        this.username = username;
        this.passwordHash = passwordHash;
        this.profilePicture = "";
        this.defaultTheme = defaultTheme;
        this.createdAt = System.currentTimeMillis();
        this.isBot = false;
    }

    public User(String userId, String username, String passwordHash, String defaultTheme, boolean isBot) {
        this.userId = userId;
        this.username = username;
        this.passwordHash = passwordHash;
        this.profilePicture = "";
        this.defaultTheme = defaultTheme;
        this.createdAt = System.currentTimeMillis();
        this.isBot = isBot;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getProfilePicture() {
        return profilePicture;
    }

    public void setProfilePicture(String profilePicture) {
        this.profilePicture = profilePicture;
    }

    public String getDefaultTheme() {
        return defaultTheme;
    }

    public void setDefaultTheme(String defaultTheme) {
        this.defaultTheme = defaultTheme;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }

    public boolean isBot() {
        return isBot;
    }

    public void setBot(boolean bot) {
        this.isBot = bot;
    }
}
