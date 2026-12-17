package com.ownly.backend.repository;

import com.ownly.backend.model.Reminder;
import com.ownly.backend.model.enums.DomainEnums.ReminderStatus;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface ReminderRepository extends MongoRepository<Reminder, String> {
    Optional<Reminder> findByIdAndUserId(String id, String userId);
    List<Reminder> findAllByUserIdOrderByDueDateAsc(String userId);
    List<Reminder> findAllByUserIdAndStatusOrderByDueDateAsc(String userId, ReminderStatus status);
    void deleteByUserId(String userId);
}
