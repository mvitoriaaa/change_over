package com.foxconn.smtchangeover.repository;

import com.foxconn.smtchangeover.model.Post;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.history.RevisionRepository;

public interface PostRepository extends
        JpaRepository<Post, Long>,
        RevisionRepository<Post, Long, Integer>,
        JpaSpecificationExecutor<Post> {
}
