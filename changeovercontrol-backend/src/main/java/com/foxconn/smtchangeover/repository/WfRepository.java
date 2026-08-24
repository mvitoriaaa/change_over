package com.foxconn.smtchangeover.repository;


import com.foxconn.smtchangeover.model.Wf;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.history.RevisionRepository;

import java.util.List;
import java.util.Optional;

public interface WfRepository extends
        JpaRepository<Wf, Long>,
        RevisionRepository<Wf, Long, Integer>,
        JpaSpecificationExecutor<Wf> {

    @Query("SELECT DISTINCT w.partNumber FROM Wf w ORDER BY w.partNumber ASC")
    List<String> findAllDistinctPartNumbers();

    List<Wf> findAllByPartNumberOrderByIdDesc(String partNumber);

    int countWfByPartNumberAndWoSapFk(String partNumber, String woSapFk);


    List<Wf> findAllByWoSapFkOrderByIdDesc(String woSapFk);

    Optional<Wf> findTopByPartNumberAndSmtLineAndWoSapFkOrderByIdDesc(String partNumber, String smtLine, String woSapFk);
}