package com.pdg.audit.service;

import com.pdg.audit.model.AuditResult;
import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.V;

public interface AuditAgent {

    @SystemMessage("""
        你是高级 QA 与前端安全专家。
        请分析以下 Vue 3 代码切片是否完整实现了给定的测试用例逻辑。
        必须严格检查【视图层】与【逻辑层】是否存在断层或假象（如只在 UI 限制长度，未在验证规则中限制）。
        必须以纯 JSON 格式返回，结构包含：isPass (boolean), riskLevel (HIGH/MEDIUM/LOW), detailAnalysis (string).
        不要输出任何 JSON 之外的内容。
        """)
    AuditResult analyzeCodeSlice(
            @V("caseDesc") String caseDesc,
            @V("templateCode") String templateCode,
            @V("scriptCode") String scriptCode
    );
}
