package com.pdg.audit.repository;

import com.pdg.audit.model.AuditTask;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface AuditTaskRepository extends JpaRepository<AuditTask, String> {
}
