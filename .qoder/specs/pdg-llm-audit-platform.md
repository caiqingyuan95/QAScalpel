# PDG-LLM 智能测试审计平台 - 实现计划

## Context

基于技术方案文档，实现一个由三个微服务构成的智能测试审计平台：
- **Node.js 切片服务**：解析 Vue 3 源码，提取代码切片
- **Java Spring Boot 编排服务**：解析 Excel 用例、调度切片与 AI 审计、持久化结果
- **Ollama/Qwen 推理引擎**：已部署，作为外部依赖

## 环境现状

| 组件 | 状态 | 备注 |
|------|------|------|
| Java 17 | 已安装 | 17.0.18 |
| Maven 3.6.1 | 已安装 | 可用 |
| Node.js | **未安装** | 需要先安装 |
| Ollama | 已运行 | localhost:11434, qwen3.5-q4:latest |

## 项目结构

```
g:\code\cqy\auto-test\
├── .gitignore
├── slicer-service/                    # Node.js Express 切片服务
│   ├── package.json
│   ├── src/
│   │   ├── index.js                   # Express 入口
│   │   ├── routes/slicer.js           # POST /api/v1/slicer/vue
│   │   ├── services/vueParser.js      # AST 解析核心逻辑
│   │   └── utils/extractRelevant.js   # 上下文截取工具
│   └── test/
│       └── slicer.test.js
│
└── audit-service/                     # Java Spring Boot 编排服务
    ├── pom.xml
    ├── src/main/
    │   ├── java/com/pdg/audit/
    │   │   ├── AuditApplication.java
    │   │   ├── config/
    │   │   │   ├── RestTemplateConfig.java
    │   │   │   ├── AiServiceConfig.java
    │   │   │   └── AsyncConfig.java
    │   │   ├── controller/
    │   │   │   └── AuditController.java
    │   │   ├── service/
    │   │   │   ├── AuditAgent.java           # LangChain4j @AiService
    │   │   │   ├── AuditOrchestrator.java    # 核心编排
    │   │   │   └── TaskProgressTracker.java
    │   │   ├── model/
    │   │   │   ├── TestCase.java
    │   │   │   ├── AuditResult.java
    │   │   │   ├── NodeSliceResponse.java
    │   │   │   ├── SliceData.java
    │   │   │   ├── AuditTask.java            # JPA Entity
    │   │   │   └── AuditLog.java             # JPA Entity
    │   │   ├── repository/
    │   │   │   ├── AuditTaskRepository.java
    │   │   │   └── AuditLogRepository.java
    │   │   └── util/
    │   │       └── ExcelUtil.java
    │   └── resources/
    │       └── application.yml
    └── src/test/java/com/pdg/audit/
        ├── ExcelUtilTest.java
        └── AuditOrchestratorTest.java
```

## 实现步骤

### Step 1: 环境准备

- 安装 Node.js 18 LTS（通过 `winget install OpenJS.NodeJS`）
- 创建根目录 `.gitignore`

### Step 2: Node.js 切片服务 (slicer-service)

**创建文件：** package.json, index.js, slicer.js, vueParser.js, extractRelevant.js

核心逻辑：
1. Express 监听 3000 端口
2. `POST /api/v1/slicer/vue` 接收 `projectPath` + `keyword`
3. 使用 `fast-glob` 扫描 `${projectPath}/src/**/*.vue`
4. 使用 `@vue/compiler-sfc` 的 `parse()` 拆解 SFC
5. 提取匹配 keyword 的 template 片段（上下文各 10 行）和 script 完整内容
6. Windows 路径处理：`\` -> `/` 兼容 fast-glob

### Step 3: Java Spring Boot 编排服务 (audit-service)

**3a - Maven 项目骨架**
- pom.xml：Spring Boot 3.2.5 + LangChain4j 0.27.0 + POI 5.2.3 + H2
- application.yml：H2 文件数据库、Ollama 连接、切片服务地址

**3b - 数据模型**
- `TestCase`：Excel 行数据 POJO
- `AuditResult`：LLM 返回的审计结果（isPass, riskLevel, detailAnalysis）
- `NodeSliceResponse` / `SliceData`：切片服务响应映射
- `AuditTask`：JPA Entity，审计任务状态与进度
- `AuditLog`：JPA Entity，每条用例的审计记录

**3c - 配置层**
- `RestTemplateConfig`：RestTemplate Bean（超时配置）
- `AiServiceConfig`：手动构建 OllamaChatModel + AuditAgent 代理
- `AsyncConfig`：异步线程池（core=2, max=5）

**3d - 业务核心**
- `AuditAgent`：LangChain4j 声明式接口，@SystemMessage 定义 QA 专家角色
- `AuditOrchestrator`：核心编排 - Excel 解析 -> 切片请求 -> LLM 审计 -> 落库
- `TaskProgressTracker`：ConcurrentHashMap 内存进度追踪
- `ExcelUtil`：Apache POI 解析 .xlsx

**3e - REST API**
- `POST /api/audit/tasks`：提交审计任务，异步执行，立即返回 taskId
- `GET /api/audit/tasks/{id}/progress`：查询进度
- `GET /api/audit/reports/{id}`：获取审计报告

### Step 4: 验证

1. 启动切片服务并测试 `/health` 和 `/api/v1/slicer/vue`
2. 启动 Java 服务，检查 Spring Boot 启动无报错
3. 通过 `mvn compile` 确认编译通过
4. 通过 H2 Console 确认数据库表自动创建

## 关键设计决策

1. **LangChain4j 0.27.0 手动配置**：该版本自动装配有限，需手动创建 OllamaChatModel Bean 和 AiService 代理
2. **LLM 输出容错**：对 LangChain4j JSON 解析失败添加 try-catch，降级为原始文本记录
3. **H2 文件数据库**：`jdbc:h2:file:./data/audit-db`，开发阶段数据持久化
4. **异步任务**：@Async 执行审计，接口立即返回 taskId，前端轮询进度
5. **编码处理**：强制 UTF-8（JVM 参数 `-Dfile.encoding=UTF-8`），避免 Windows GBK 乱码

## 需创建文件清单（共 26 个）

根目录 1 个 + 切片服务 5 个 + Java 服务 19 个 + 测试 1 个（Java 编译验证）
