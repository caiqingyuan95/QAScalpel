package com.pdg.audit.service;

import com.pdg.audit.model.*;
import com.pdg.audit.repository.AuditLogRepository;
import com.pdg.audit.repository.AuditTaskRepository;
import com.pdg.audit.util.ExcelUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class AuditOrchestrator {

    private static final Logger log = LoggerFactory.getLogger(AuditOrchestrator.class);

    private final AuditAgent auditAgent;
    private final RestTemplate restTemplate;
    private final AuditTaskRepository taskRepository;
    private final AuditLogRepository logRepository;
    private final TaskProgressTracker tracker;

    @Value("${slicer.base-url}")
    private String slicerBaseUrl;

    public AuditOrchestrator(AuditAgent auditAgent,
                             RestTemplate restTemplate,
                             AuditTaskRepository taskRepository,
                             AuditLogRepository logRepository,
                             TaskProgressTracker tracker) {
        this.auditAgent = auditAgent;
        this.restTemplate = restTemplate;
        this.taskRepository = taskRepository;
        this.logRepository = logRepository;
        this.tracker = tracker;
    }

    public String submitTask(String excelPath, String vueProjectPath) {
        AuditTask task = new AuditTask();
        task.setId(UUID.randomUUID().toString());
        task.setExcelPath(excelPath);
        task.setVueProjectPath(vueProjectPath);
        task.setStatus("PENDING");
        taskRepository.save(task);
        tracker.registerTask(task);

        executeAuditAsync(task, excelPath, vueProjectPath);

        return task.getId();
    }

    @Async("auditTaskExecutor")
    public void executeAuditAsync(AuditTask task, String excelPath, String vueProjectPath) {
        try {
            task.setStatus("RUNNING");
            taskRepository.save(task);

            List<TestCase> cases = ExcelUtil.parse(excelPath);
            task.setTotalCases(cases.size());
            taskRepository.save(task);

            int passCount = 0;

            for (int i = 0; i < cases.size(); i++) {
                TestCase tc = cases.get(i);
                tracker.updateProgress(task.getId(), i, tc.getTargetComponent());

                // 路径规范化：Windows 反斜杠 -> 正斜杠，兼容 Node.js fast-glob
                String normalizedPath = vueProjectPath.replace("\\", "/");

                Map<String, String> requestData = new HashMap<>();
                requestData.put("projectPath", normalizedPath);
                requestData.put("keyword", tc.getTargetComponent());

                AuditLog auditLog = new AuditLog();
                auditLog.setTaskId(task.getId());
                auditLog.setTestCaseId(tc.getId());
                auditLog.setTestCaseDesc(tc.getFullDescription());

                try {
                    NodeSliceResponse response = restTemplate.postForObject(
                            slicerBaseUrl + "/api/v1/slicer/vue",
                            requestData,
                            NodeSliceResponse.class
                    );

                    if (response != null && "success".equals(response.getStatus())) {
                        SliceData slice = response.getData();
                        auditLog.setCodeFile(slice.getFile());
                        auditLog.setTemplateSnippet(slice.getTemplateSlice());
                        auditLog.setScriptSnippet(slice.getScriptSlice());

                        // 限制发送给 LLM 的代码长度，防止 OOM
                        String templateCode = truncate(slice.getTemplateSlice(), 3000);
                        String scriptCode = truncate(slice.getScriptSlice(), 3000);

                        try {
                            AuditResult result = auditAgent.analyzeCodeSlice(
                                    tc.getFullDescription(),
                                    templateCode,
                                    scriptCode
                            );
                            auditLog.setPass(result.isPass());
                            auditLog.setRiskLevel(result.getRiskLevel());
                            auditLog.setDetailAnalysis(result.getDetailAnalysis());
                            if (result.isPass()) passCount++;
                        } catch (Exception llmEx) {
                            log.warn("LLM 解析失败, taskId={}, caseId={}: {}", task.getId(), tc.getId(), llmEx.getMessage());
                            auditLog.setPass(false);
                            auditLog.setRiskLevel("HIGH");
                            auditLog.setDetailAnalysis("LLM 解析异常: " + llmEx.getMessage());
                        }
                    } else {
                        auditLog.setPass(false);
                        auditLog.setRiskLevel("HIGH");
                        auditLog.setDetailAnalysis("未找到匹配的代码切片, keyword: " + tc.getTargetComponent());
                    }
                } catch (Exception slicerEx) {
                    log.error("切片服务调用失败, caseId={}: {}", tc.getId(), slicerEx.getMessage());
                    auditLog.setPass(false);
                    auditLog.setRiskLevel("HIGH");
                    auditLog.setDetailAnalysis("切片服务调用失败: " + slicerEx.getMessage());
                }

                logRepository.save(auditLog);
                task.setProcessedCases(i + 1);
                taskRepository.save(task);
            }

            String passRate = cases.isEmpty() ? "0%" :
                    String.format("%.1f%%", (passCount * 100.0) / cases.size());
            task.setPassRate(passRate);
            task.setStatus("COMPLETED");
            task.setCompletedAt(LocalDateTime.now());
            taskRepository.save(task);
            tracker.updateProgress(task.getId(), cases.size(), "完成");

        } catch (Exception e) {
            log.error("审计任务执行失败, taskId={}: {}", task.getId(), e.getMessage(), e);
            task.setStatus("FAILED");
            task.setCompletedAt(LocalDateTime.now());
            taskRepository.save(task);
        }
    }

    private String truncate(String text, int maxLength) {
        if (text == null) return "";
        return text.length() <= maxLength ? text : text.substring(0, maxLength) + "\n// ... truncated";
    }
}
