package com.ownly.backend.repository;

import com.ownly.backend.model.OwnershipHistory;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface OwnershipHistoryRepository extends MongoRepository<OwnershipHistory, String> {
    List<OwnershipHistory> findAllByUserIdAndAssetIdOrderByEventDateDesc(String userId, String assetId);
    void deleteByUserId(String userId);
}
