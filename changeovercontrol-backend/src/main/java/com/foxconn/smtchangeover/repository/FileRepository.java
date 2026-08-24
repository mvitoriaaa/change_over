package com.foxconn.smtchangeover.repository;

import com.foxconn.smtchangeover.model.File;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FileRepository extends JpaRepository<File, Long> {
}