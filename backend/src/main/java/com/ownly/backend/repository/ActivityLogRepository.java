package com.ownly.backend.repository;

import com.ownly.backend.model.ActivityLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface ActivityLogRepository extends MongoRepository<ActivityLog, String> {
    Page<ActivityLog> findAllByUserIdOrderByCreatedAtDesc(String userId, Pageable pageable);
    void deleteByUserId(String userId);
}
