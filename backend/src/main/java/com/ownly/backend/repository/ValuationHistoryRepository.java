package com.ownly.backend.repository;

import com.ownly.backend.model.ValuationHistory;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface ValuationHistoryRepository extends MongoRepository<ValuationHistory, String> {
    Optional<ValuationHistory> findByIdAndUserId(String id, String userId);
    List<ValuationHistory> findAllByUserIdAndAssetIdOrderByValuationDateAsc(String userId, String assetId);
    void deleteByUserId(String userId);
}
