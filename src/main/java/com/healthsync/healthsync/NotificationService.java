package com.healthsync.healthsync;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import com.healthsync.healthsync.dto.NotificationResponse;
import com.healthsync.healthsync.entity.CareTask;
import com.healthsync.healthsync.entity.Notification;
import com.healthsync.healthsync.entity.User;
import com.healthsync.healthsync.repository.NotificationRepository;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;

    private final ConcurrentHashMap<String,
            CopyOnWriteArrayList<SseEmitter>> connectedNurses =
                    new ConcurrentHashMap<>();

    public NotificationService(
            NotificationRepository notificationRepository) {

        this.notificationRepository = notificationRepository;
    }

    // Save a notification when a doctor assigns a task.
    public Notification createTaskAssignedNotification(
            CareTask task) {

        User nurse = task.getAssignedNurse();

        Notification notification = new Notification();

        notification.setRecipient(nurse);
        notification.setMessage(
                "A doctor assigned you a new care task for patient "
                        + task.getPatient().getFullName()
                        + ". Task: " + task.getDescription()
                        + ". Due date: " + task.getDueDate() + ".");

        notification.setTargetUrl("/nurse/tasks");
        notification.setRead(false);

        Notification saved =
                notificationRepository.save(notification);

        // Send the saved notification to connected sessions.
        publishToNurse(
                nurse.getEmail(),
                NotificationResponse.from(saved));

        return saved;
    }

    public List<NotificationResponse> getRecentNotifications(
            String email) {

        return notificationRepository
                .findTop50ByRecipient_EmailOrderByCreatedAtDesc(email)
                .stream()
                .map(NotificationResponse::from)
                .toList();
    }

    public long getUnreadCount(String email) {
        return notificationRepository
                .countByRecipient_EmailAndReadFalse(email);
    }

    // Mark a notification as read only if it belongs to this nurse.
    public boolean markAsRead(Long notificationId, String email) {

        Notification notification =
                notificationRepository
                        .findByIdAndRecipient_Email(
                                notificationId, email)
                        .orElse(null);

        if (notification == null) {
            return false;
        }

        if (!notification.isRead()) {
            notification.setRead(true);
            notificationRepository.save(notification);
        }

        return true;
    }

    // Register a browser connection for real-time events.
    public SseEmitter subscribe(String email) {

        SseEmitter emitter = new SseEmitter(0L);

        connectedNurses.computeIfAbsent(
                email, key -> new CopyOnWriteArrayList<>())
                .add(emitter);

        Runnable removeEmitter = () -> remove(email, emitter);

        emitter.onCompletion(removeEmitter);
        emitter.onTimeout(removeEmitter);
        emitter.onError(error -> removeEmitter.run());

        try {
            emitter.send(SseEmitter.event()
                    .name("connected")
                    .data("Connected to HealthSync notifications"));
        } catch (IOException exception) {
            remove(email, emitter);
            emitter.completeWithError(exception);
        }

        return emitter;
    }

    private void publishToNurse(
            String email,
            NotificationResponse notification) {

        List<SseEmitter> emitters = connectedNurses.get(email);

        if (emitters == null) {
            return;
        }

        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(SseEmitter.event()
                        .name("notification")
                        .data(notification));
            } catch (IOException | IllegalStateException exception) {
                remove(email, emitter);
            }
        }
    }

    private void remove(String email, SseEmitter emitter) {

        CopyOnWriteArrayList<SseEmitter> emitters =
                connectedNurses.get(email);

        if (emitters != null) {
            emitters.remove(emitter);

            if (emitters.isEmpty()) {
                connectedNurses.remove(email, emitters);
            }
        }
    }
}