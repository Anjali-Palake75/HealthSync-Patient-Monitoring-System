package com.healthsync.healthsync.dto;

import java.time.LocalDateTime;

import com.healthsync.healthsync.entity.Notification;

public class NotificationResponse {

    private Long id;
    private String message;
    private String targetUrl;
    private boolean read;
    private LocalDateTime createdAt;

    public NotificationResponse() {
    }

    public NotificationResponse(
            Long id,
            String message,
            String targetUrl,
            boolean read,
            LocalDateTime createdAt) {

        this.id = id;
        this.message = message;
        this.targetUrl = targetUrl;
        this.read = read;
        this.createdAt = createdAt;
    }

    public static NotificationResponse from(
            Notification notification) {

        return new NotificationResponse(
                notification.getId(),
                notification.getMessage(),
                notification.getTargetUrl(),
                notification.isRead(),
                notification.getCreatedAt());
    }

    public Long getId() {
        return id;
    }

    public String getMessage() {
        return message;
    }

    public String getTargetUrl() {
        return targetUrl;
    }

    public boolean isRead() {
        return read;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}