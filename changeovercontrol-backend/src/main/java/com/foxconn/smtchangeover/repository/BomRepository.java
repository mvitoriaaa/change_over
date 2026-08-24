package com.foxconn.smtchangeover.repository;

import com.foxconn.smtchangeover.model.Bom;
import org.jetbrains.annotations.NotNull;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.history.RevisionRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BomRepository extends
        JpaRepository<Bom, Long>,
        RevisionRepository<Bom, Long, Integer>,
        JpaSpecificationExecutor<Bom> {

    @NotNull
    Page<Bom> findAll(Specification<Bom> spec, @NotNull Pageable pageable);

    Optional<Bom> findByExternalIdBom(Long externalIdBom);

    List<Bom> findByPartNumber(String partNumber);

    List<Bom> findByPartNumberOrderByCreateUserAsc(String partNumber);

    List<Bom> findByPartNumberOrderByUploadedAtDesc(String partNumber);

    @Query("SELECT DISTINCT b.partNumber FROM Bom b ORDER BY b.partNumber")
    List<String> findDistinctPartNumbers();

    @Query("SELECT DISTINCT b.partNumber FROM Bom b WHERE LOWER(b.partNumber) LIKE %:query% ORDER BY b.partNumber")
    List<String> findPartNumbersContaining(@Param("query") String query);


    @Query("SELECT b FROM Bom b WHERE b.partNumber LIKE %:search% " +
            "OR b.bomRevision LIKE %:search% " +
            "OR b.file.name LIKE %:search%")
    List<Bom> searchByPartNumberOrBomRevisionOrFileName(@Param("search") String search);

    @Query("""
                SELECT b FROM Bom b
                WHERE b.partNumber = :partNumber
                AND b.uploadedAt = (
                    SELECT MIN(nextF.bom.uploadedAt)
                    FROM FeederList nextF
                    WHERE nextF.bom.partNumber = :partNumber
                    AND nextF.bom.uploadedAt > (
                         SELECT currF.bom.uploadedAt
                         FROM FeederList currF
                         WHERE currF.id = :currentFeederId
                    )
                )
                ORDER BY b.uploadedAt DESC LIMIT 1
            """)
    Optional<Bom> findNextBom(@Param("currentFeederId") Long feederId, @Param("partNumber") String partNumber);

    @Query("""
    SELECT b FROM Bom b
    WHERE b.partNumber = :partNumber
    AND b.uploadedAt < (
        SELECT current.uploadedAt FROM Bom current WHERE current.id = :currentBomId
    )
    ORDER BY b.uploadedAt DESC
""")
    Optional<Bom> findPreviousBom(@Param("currentBomId") Long currentBomId, @Param("partNumber") String partNumber);
}