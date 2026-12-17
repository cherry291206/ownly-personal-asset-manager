package com.ownly.backend.repository;

import com.ownly.backend.model.AssetDocument;
import com.ownly.backend.model.enums.AssetDocumentCategory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AssetDocumentRepository extends MongoRepository<AssetDocument, String> {
    Optional<AssetDocument> findByIdAndUserId(String id, String userId);
    List<AssetDocument> findAllByUserIdOrderByUploadDateDesc(String userId);
    Page<AssetDocument> findAllByUserId(String userId, Pageable pageable);
    List<AssetDocument> findAllByUserIdAndAssetIdOrderByUploadDateDesc(String userId, String assetId);
    List<AssetDocument> findAllByUserIdAndCategoryOrderByUploadDateDesc(String userId, AssetDocumentCategory category);
    List<AssetDocument> findAllByUserIdAndExpiryDateBetweenOrderByExpiryDateAsc(String userId, LocalDate from, LocalDate to);
    List<AssetDocument> findTop5ByUserIdOrderByUploadDateDesc(String userId);
    long countByUserId(String userId);
    void deleteByUserId(String userId);
}
