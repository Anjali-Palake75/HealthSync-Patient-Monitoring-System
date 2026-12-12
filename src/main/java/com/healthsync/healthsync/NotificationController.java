package com.healthsync.healthsync;

import java.util.List;
import java.util.Map;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.healthsync.healthsync.dto.NotificationResponse;

@RestController
@RequestMapping("/nurse/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(
            NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    // Fetch the latest 50 notifications for the logged-in nurse.
    @GetMapping("/recent")
    public ResponseEntity<List<NotificationResponse>> getRecentNotifications(
            Authentication authentication) {

        String email = authentication.getName();

        return ResponseEntity.ok(
                notificationService.getRecentNotifications(email));
    }

    // Get the unread notification count.
    @GetMapping("/unread-count")
    public ResponseEntity<Map<String, Long>> getUnreadCount(
            Authentication authentication) {

        String email = authentication.getName();

        long count = notificationService.getUnreadCount(email);

        return ResponseEntity.ok(Map.of("count", count));
    }

    // Receive real-time notifications using Server-Sent Events.
    @GetMapping(value = "/stream",
            produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter subscribe(Authentication authentication) {

        String email = authentication.getName();

        return notificationService.subscribe(email);
    }

    // Mark a notification as read.
    @PostMapping("/{id}/read")
    public ResponseEntity<Map<String, String>> markAsRead(
            @PathVariable("id") Long id,
            Authentication authentication) {

        String email = authentication.getName();

        boolean updated =
                notificationService.markAsRead(id, email);

        if (!updated) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(
                Map.of("message", "Notification marked as read"));
    }
}