package com.ownly.backend.repository;

import com.ownly.backend.model.Asset;
import com.ownly.backend.model.enums.AssetCategory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface AssetRepository extends MongoRepository<Asset, String> {
    Optional<Asset> findByIdAndUserId(String id, String userId);
    List<Asset> findAllByUserIdOrderByCreatedAtDesc(String userId);
    Page<Asset> findAllByUserId(String userId, Pageable pageable);
    Page<Asset> findAllByUserIdAndCategory(String userId, AssetCategory category, Pageable pageable);
    List<Asset> findTop5ByUserIdOrderByCreatedAtDesc(String userId);
    long countByUserId(String userId);
    void deleteByUserId(String userId);
}
