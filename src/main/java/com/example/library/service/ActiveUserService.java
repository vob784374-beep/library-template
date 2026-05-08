package com.example.library.service;

import com.example.library.entity.User;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ActiveUserService {
    
    // Track currently active sessions (sessionId -> User)
    private final Map<String, User> activeSessions = new ConcurrentHashMap<>();
    
    // Track sessionId by username (username -> sessionId)
    private final Map<String, String> userSessions = new ConcurrentHashMap<>();
    
    // Track all users who have logged in (username -> LastActiveInfo)
    private final Map<String, LastActiveInfo> userActivity = new ConcurrentHashMap<>();
    
    public void userLoggedIn(String sessionId, User user) {
        // Add to active sessions
        activeSessions.put(sessionId, user);
        
        // Store sessionId by username
        userSessions.put(user.getUsername(), sessionId);
        
        // Update last activity
        userActivity.put(user.getUsername(), new LastActiveInfo(user, new Date(), true));
    }
    
    public void userLoggedOut(String username) {
        // Get sessionId from username
        String sessionId = userSessions.get(username);
        
        // Remove from active sessions
        if (sessionId != null) {
            activeSessions.remove(sessionId);
        }
        
        // Remove from user sessions map
        userSessions.remove(username);
        
        // Update status to offline
        LastActiveInfo info = userActivity.get(username);
        if (info != null) {
            userActivity.put(username, new LastActiveInfo(info.getUser(), new Date(), false));
        }
    }
    
    public void updateActivity(String username) {
        LastActiveInfo info = userActivity.get(username);
        if (info != null) {
            info.setLastActive(new Date());
            info.setOnline(true);
        }
    }
    
    public void setUserOffline(String username) {
        userLoggedOut(username);
    }
    
    /**
     * Clean up stale sessions (call this periodically or on startup)
     * Marks users as offline if last activity was more than 30 minutes ago
     */
    public void cleanupStaleSessions() {
        long cutoff = System.currentTimeMillis() - (30 * 60 * 1000); // 30 minutes
        for (LastActiveInfo info : userActivity.values()) {
            if (info.isOnline() && info.getLastActive() != null && 
                info.getLastActive().getTime() < cutoff) {
                info.setOnline(false);
            }
        }
    }
    
    public List<LastActiveInfo> getAllUsersActivity() {
        return new ArrayList<>(userActivity.values());
    }
    
    public int getOnlineUserCount() {
        // Count users marked as online in activity tracking (more accurate)
        int count = 0;
        for (LastActiveInfo info : userActivity.values()) {
            if (info.isOnline()) {
                count++;
            }
        }
        return count;
    }
    
    public boolean isUserOnline(String username) {
        LastActiveInfo info = userActivity.get(username);
        return info != null && info.isOnline();
    }
    
    // Helper class to track user activity
    public static class LastActiveInfo {
        private final User user;
        private Date lastActive;
        private boolean online;
        
        public LastActiveInfo(User user, Date lastActive, boolean online) {
            this.user = user;
            this.lastActive = lastActive;
            this.online = online;
        }
        
        public User getUser() { return user; }
        public Date getLastActive() { return lastActive; }
        public void setLastActive(Date lastActive) { this.lastActive = lastActive; }
        public boolean isOnline() { return online; }
        public void setOnline(boolean online) { this.online = online; }
    }
}
