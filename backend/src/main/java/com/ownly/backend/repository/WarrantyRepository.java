package com.ownly.backend.repository;

import com.ownly.backend.model.Warranty;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface WarrantyRepository extends MongoRepository<Warranty, String> {
    Optional<Warranty> findByIdAndUserId(String id, String userId);
    List<Warranty> findAllByUserIdOrderByExpirationDateAsc(String userId);
    List<Warranty> findAllByUserIdAndAssetIdOrderByExpirationDateAsc(String userId, String assetId);
    void deleteByUserId(String userId);
}
