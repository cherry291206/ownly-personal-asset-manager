package com.ownly.backend.service;

import com.ownly.backend.model.ActivityLog;
import com.ownly.backend.repository.ActivityLogRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Service
public class AuditLogService {

    private final ActivityLogRepository activityLogRepository;

    public AuditLogService(ActivityLogRepository activityLogRepository) {
        this.activityLogRepository = activityLogRepository;
    }

    public void record(String userId, String action, String resourceType, String resourceId, String summary, String ipAddress) {
        ActivityLog log = new ActivityLog();
        log.setUserId(userId);
        log.setAction(action);
        log.setResourceType(resourceType);
        log.setResourceId(resourceId);
        log.setSummary(summary);
        log.setIpAddress(ipAddress);
        activityLogRepository.save(log);
    }

    public Page<ActivityLog> listForUser(String userId, Pageable pageable) {
        return activityLogRepository.findAllByUserIdOrderByCreatedAtDesc(userId, pageable);
    }
}
