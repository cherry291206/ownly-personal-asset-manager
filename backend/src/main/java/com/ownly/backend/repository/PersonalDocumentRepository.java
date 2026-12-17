package com.ownly.backend.repository;

import com.ownly.backend.model.PersonalDocument;
import com.ownly.backend.model.enums.PersonalDocumentCategory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface PersonalDocumentRepository extends MongoRepository<PersonalDocument, String> {
    Optional<PersonalDocument> findByIdAndUserId(String id, String userId);
    List<PersonalDocument> findAllByUserIdOrderByCreatedAtDesc(String userId);
    Page<PersonalDocument> findAllByUserId(String userId, Pageable pageable);
    List<PersonalDocument> findAllByUserIdAndCategoryOrderByCreatedAtDesc(String userId, PersonalDocumentCategory category);
    List<PersonalDocument> findAllByUserIdAndExpiryDateBetweenOrderByExpiryDateAsc(String userId, LocalDate from, LocalDate to);
    long countByUserId(String userId);
    void deleteByUserId(String userId);
}
