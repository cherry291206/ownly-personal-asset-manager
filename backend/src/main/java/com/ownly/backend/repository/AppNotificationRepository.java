package com.ownly.backend.repository;

import com.ownly.backend.model.AppNotification;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface AppNotificationRepository extends MongoRepository<AppNotification, String> {
    Optional<AppNotification> findByIdAndUserId(String id, String userId);
    List<AppNotification> findAllByUserIdOrderByCreatedAtDesc(String userId);
    void deleteByUserId(String userId);
}
