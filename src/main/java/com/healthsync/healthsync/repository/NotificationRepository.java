package com.healthsync.healthsync.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.healthsync.healthsync.entity.Notification;

@Repository
public interface NotificationRepository
        extends JpaRepository<Notification, Long> {

    List<Notification> findTop50ByRecipient_EmailOrderByCreatedAtDesc(
            String email);

    long countByRecipient_EmailAndReadFalse(String email);

    Optional<Notification> findByIdAndRecipient_Email(
            Long id, String email);
}