package com.ownly.backend.repository;

import com.ownly.backend.model.MaintenanceRecord;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface MaintenanceRecordRepository extends MongoRepository<MaintenanceRecord, String> {
    Optional<MaintenanceRecord> findByIdAndUserId(String id, String userId);
    List<MaintenanceRecord> findAllByUserIdOrderByServiceDateDesc(String userId);
    List<MaintenanceRecord> findAllByUserIdAndAssetIdOrderByServiceDateDesc(String userId, String assetId);
    void deleteByUserId(String userId);
}
