package com.pdg.audit.service;

import com.pdg.audit.model.AuditTask;
import org.springframework.stereotype.Service;

import java.util.concurrent.ConcurrentHashMap;

@Service
public class TaskProgressTracker {

    private final ConcurrentHashMap<String, AuditTask> progressMap = new ConcurrentHashMap<>();

    public void registerTask(AuditTask task) {
        progressMap.put(task.getId(), task);
    }

    public void updateProgress(String taskId, int processed, String currentCase) {
        AuditTask task = progressMap.get(taskId);
        if (task != null) {
            task.setProcessedCases(processed);
            task.setCurrentCase(currentCase);
        }
    }

    public AuditTask getProgress(String taskId) {
        return progressMap.get(taskId);
    }

    public void removeTask(String taskId) {
        progressMap.remove(taskId);
    }
}
