package com.healthsync.healthsync.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.healthsync.healthsync.entity.CareTask;

@Repository
public interface CareTaskRepository
        extends JpaRepository<CareTask, Long> {

    List<CareTask> findAllByOrderByDueDateAsc();

    List<CareTask> findByAssignedNurse_EmailOrderByDueDateAsc(
            String email);

    long countByStatus(String status);
}