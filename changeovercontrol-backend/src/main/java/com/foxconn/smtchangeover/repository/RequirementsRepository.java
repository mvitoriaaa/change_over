package com.foxconn.smtchangeover.repository;

import com.foxconn.smtchangeover.model.ChecklistItens;
import com.foxconn.smtchangeover.model.Requirements;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.history.RevisionRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RequirementsRepository extends
        JpaRepository<Requirements, Long>,
        RevisionRepository<Requirements, Long, Integer>,
        JpaSpecificationExecutor<Requirements> {


    @Query("SELECT r FROM Requirements r WHERE r.blockedChecklistItem.id = :blockedChecklistItemId AND r.requiredChecklistItem.id = :requiredChecklistItemId")
    Optional<Requirements> findByBlockedChecklistItemIdAndRequiredChecklistItemId(
            @Param("blockedChecklistItemId") Long blockedChecklistItemId,
            @Param("requiredChecklistItemId") Long requiredChecklistItemId);

    boolean existsByBlockedChecklistItemAndRequiredChecklistItem(ChecklistItens blockedChecklistItem, ChecklistItens requiredChecklistItem);

    List<Requirements> findAllByBlockedChecklistItem(ChecklistItens startId);

    /**
     * DELETE explícito por id (bulk JPQL) em vez de delete(entity): o repositório é gerado pela
     * factory de revisão do Spring Data Envers (RevisionRepository), cujo delete(entity) padrão
     * estava fazendo no-op silencioso para Requirements (nenhum DELETE era emitido, confirmado via
     * log de SQL). O DELETE via @Modifying ignora esse caminho e força a emissão do SQL.
     */
    @Modifying
    @Query("DELETE FROM Requirements r WHERE r.id = :id")
    void deleteRequirementById(@Param("id") Long id);
}