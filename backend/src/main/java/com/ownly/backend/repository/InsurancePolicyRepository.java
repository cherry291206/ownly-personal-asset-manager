package com.ownly.backend.repository;

import com.ownly.backend.model.InsurancePolicy;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface InsurancePolicyRepository extends MongoRepository<InsurancePolicy, String> {
    Optional<InsurancePolicy> findByIdAndUserId(String id, String userId);
    List<InsurancePolicy> findAllByUserIdOrderByExpiryDateAsc(String userId);
    List<InsurancePolicy> findAllByUserIdAndAssetIdOrderByExpiryDateAsc(String userId, String assetId);
    void deleteByUserId(String userId);
}
