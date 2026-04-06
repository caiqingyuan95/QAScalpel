package com.pdg.audit.repository;

import com.pdg.audit.model.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    List<AuditLog> findByTaskId(String taskId);

    List<AuditLog> findByTaskIdAndPassFalse(String taskId);
}
