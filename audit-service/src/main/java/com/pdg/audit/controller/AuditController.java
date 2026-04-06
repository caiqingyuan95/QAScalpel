package com.pdg.audit.controller;

import com.pdg.audit.model.AuditLog;
import com.pdg.audit.model.AuditTask;
import com.pdg.audit.repository.AuditLogRepository;
import com.pdg.audit.repository.AuditTaskRepository;
import com.pdg.audit.service.AuditOrchestrator;
import com.pdg.audit.service.TaskProgressTracker;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/audit")
public class AuditController {

    private final AuditOrchestrator orchestrator;
    private final TaskProgressTracker tracker;
    private final AuditTaskRepository taskRepository;
    private final AuditLogRepository logRepository;

    public AuditController(AuditOrchestrator orchestrator,
                           TaskProgressTracker tracker,
                           AuditTaskRepository taskRepository,
                           AuditLogRepository logRepository) {
        this.orchestrator = orchestrator;
        this.tracker = tracker;
        this.taskRepository = taskRepository;
        this.logRepository = logRepository;
    }

    /**
     * 提交审计任务
     */
    @PostMapping("/tasks")
    public ResponseEntity<Map<String, String>> submitTask(@RequestBody Map<String, String> request) {
        String excelPath = request.get("excelPath");
        String vueProjectPath = request.get("vueProjectPath");

        if (excelPath == null || excelPath.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "excelPath is required"));
        }
        if (vueProjectPath == null || vueProjectPath.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "vueProjectPath is required"));
        }

        String taskId = orchestrator.submitTask(excelPath, vueProjectPath);

        Map<String, String> response = new HashMap<>();
        response.put("taskId", taskId);
        response.put("status", "PENDING");
        return ResponseEntity.accepted().body(response);
    }

    /**
     * 查询任务进度
     */
    @GetMapping("/tasks/{id}/progress")
    public ResponseEntity<Map<String, Object>> getProgress(@PathVariable String id) {
        AuditTask task = tracker.getProgress(id);
        if (task == null) {
            // 从数据库回查
            task = taskRepository.findById(id).orElse(null);
        }
        if (task == null) {
            return ResponseEntity.notFound().build();
        }

        Map<String, Object> response = new HashMap<>();
        response.put("taskId", task.getId());
        response.put("status", task.getStatus());
        response.put("total", task.getTotalCases());
        response.put("processed", task.getProcessedCases());
        response.put("current", task.getCurrentCase());
        return ResponseEntity.ok(response);
    }

    /**
     * 获取审计报告
     */
    @GetMapping("/reports/{id}")
    public ResponseEntity<?> getReport(@PathVariable String id) {
        AuditTask task = taskRepository.findById(id).orElse(null);
        if (task == null) {
            return ResponseEntity.notFound().build();
        }
        if (!"COMPLETED".equals(task.getStatus()) && !"FAILED".equals(task.getStatus())) {
            return ResponseEntity.status(409).body(Map.of(
                    "error", "任务尚未完成",
                    "status", task.getStatus()
            ));
        }

        List<AuditLog> failures = logRepository.findByTaskIdAndPassFalse(id);
        List<Map<String, String>> failureList = failures.stream().map(log -> {
            Map<String, String> item = new HashMap<>();
            item.put("case", log.getTestCaseDesc());
            item.put("reason", log.getDetailAnalysis());
            item.put("codeSnippet", log.getTemplateSnippet());
            item.put("riskLevel", log.getRiskLevel());
            return item;
        }).toList();

        Map<String, Object> report = new HashMap<>();
        report.put("taskId", id);
        report.put("status", task.getStatus());
        report.put("passRate", task.getPassRate());
        report.put("totalCases", task.getTotalCases());
        report.put("failures", failureList);
        return ResponseEntity.ok(report);
    }
}
