# 课堂听诊 · 课堂转写稿学情诊断与复习推荐工作台

> 代码说明文档（readme 形式）。按《智能系统开发》期末大作业要求第六节组织，共六部分。

## 一、基本信息与开发模式申报

| 项 | 内容 |
| --- | --- |
| 姓名 | 王博 |
| 学号 | 241411040101 |
| 作品名称 | 课堂听诊 · 课堂转写稿学情诊断与复习推荐工作台 |
| 申报轨道 | **轨道 B（AI 辅助开发）** |
| Git 仓库地址 | https://github.com/viggablaala/vigga |

系统选题聚焦真实课堂场景：语音转写稿只提供文本，教师仍需人工找重点、归因易错点、安排复习。本系统把知识点抽取、识别质量诊断、掌握度建模与个性化复习推荐串成一条业务链，智能能力是流程节点而非独立聊天窗口。

## 二、系统概述与创意亮点

核心业务流程：课时与转写稿入库 → 知识点抽取与错因归因 → WER / 错词统计驱动的识别质量诊断 → 掌握度聚合 → 薄弱点优先的复习任务 → 学情工作台展示与人工复核反馈。

主要创新点：

1. 复用 ASR 评测侧积累（`eval_wer.py`、`diagnose.py` 的错词 / WER 统计思路），把「识别质量」与「学情」两条线索合并诊断，而非只做文本展示。
2. 智能归因采用**可插拔 + 规则降级**设计：大模型 API 不可用或无 key 时自动切换术语词典与错因规则，页面显式标注当前解析模式，保证离线演示不中断。
3. 所有统计数字、掌握度、任务与错因分布均来自后端真实接口，无写死图表、无摆设按钮；打开系统直达业务工作台。

## 三、技术架构与目录结构

| 层 | 技术 |
| --- | --- |
| 后端 | Spring Boot 3.5.0、Spring MVC、MyBatis 3.0.4、MySQL 9.6 |
| 前端 | Vue 3 + Vite 6，自写 CSS（不使用现成 Admin 模板） |
| 构建 | Maven 3.9.16、npm 10.9.9 |

```
src/main/java/org/example/qimodazuoye/
  QimodazuoyeApplication.java     启动类，@MapperScan
  controller/                     Course/Lesson/Workbench/Analysis/Attribution/Mastery/ReviewTask/KnowledgePoint
  service/                        Course/Lesson/Workbench/Intelligence/Attribution/Mastery/Search/SegmentImport/ReviewTask/KnowledgePoint
  mapper/                         MyBatis 接口
  entity/                         与 7 张表一一对应
  dto/                            请求体定义与参数校验（@Valid）
  common/                         Result 统一返回体、业务异常、全局异常处理
  config/                         CORS 配置
src/main/resources/
  application.yml                 数据源、MyBatis、智能服务配置
  mapper/*.xml                    SQL 映射
  db/schema.sql                   建表脚本
  db/data.sql                     基础测试数据（确定性生成）
frontend/src/
  api/index.js                    接口封装（统一处理 Result.code）
  views/Workbench.vue             课时工作台：列表/转写稿/归因复核/批量导入
  views/Diagnostics.vue           诊断与复习：趋势/高频错因/掌握度/任务/检索
  styles/main.css                 全局样式
```

## 四、核心代码与设计说明

数据库共 7 张表：`course`、`lesson`、`transcript_segment`、`knowledge_point`、`segment_point`（归因 + 人工复核标志）、`mastery_record`、`review_task`。`segment_point` 通过 `(segment_id, point_id)` 唯一键保证归因幂等；`mastery_record` 通过 `(point_id, course_id)` 唯一键聚合掌握度。

- **Controller**：仅做参数接收与 `Result` 包装，不含业务逻辑。
- **Service**：`WorkbenchService.overview()` 聚合概览指标并按课程计算平均 WER；`diagnostics()` 按错因类型分组统计并给出识别质量标签；`IntelligenceService.extractAndPersist()` 解析归因并落库，规则降级路径与大模型接入点分离；`ReviewTaskService` 校验状态枚举（TODO / DONE / SKIPPED）。
- **Mapper**：XML 中 `findByCondition` 使用动态 `<where>` 实现课程与关键词筛选；`LessonMapper` 的 `resultMap` 处理下划线到驼峰映射及 `course_name` 联表字段；归因写入用 `ON DUPLICATE KEY UPDATE` 保证重复解析不产生脏数据。
- **业务闭环**：`SegmentImportService` 用单个事务完成转写稿批量导入（append / replace 两种模式，覆盖时级联清理旧归因），并同步维护 `lesson.segment_count`；`AttributionService` 提供人工复核，修正知识点与错因后标记 `reviewed=1`；`MasteryService.recompute()` 依据已落库归因（含复核修正）按「正确数 / (正确数 + 错误数 + 1)」重算掌握度，`generateTasks()` 对低于阈值的薄弱点按分数分档生成任务，同一知识点已有未完成任务则跳过，保证幂等。
- **诊断与检索**：`WorkbenchService.trend()` 基于 `lesson.wer` 序列做线性趋势外推并预测下一课时识别错误率；`highFrequencyErrors()` 由 Mapper 分组聚合得出高频错因；`SearchService` 先按名称/类别匹配知识点，再展开该知识点在转写稿中的真实片段。所有结果来自数据库查询，不做实时大模型调用。
- **前端**：`Workbench.vue` 三栏业务工作台与 `Diagnostics.vue` 诊断面板，含 Loading、空状态、错误提示、操作反馈（toast）、表单校验、弹层、任务状态流转与自绘 SVG 趋势图；所有统计数字来自后端接口。

## 五、环境配置与运行指南

| 环境 | 版本 |
| --- | --- |
| JDK | 21 及以上（本次开发使用 OpenJDK 26.0.2.1） |
| Maven | 3.9.16 |
| Node.js / npm | 22.23.4 / 10.9.9 |
| MySQL | 9.6.0 |

> 关于 Java 版本：使用 JDK 26 的 javac 编译与运行，但 `pom.xml` 中 `java.version=21`（编译目标 21）。原因是 Spring Boot 3.5.0 的 Maven 插件内置 ASM 9.7.1 无法解析 JDK 26 的 class major version 70，编译目标设 21 后 `spring-boot:run` 与打包均正常，且产物兼容 JDK 21+。

1. 导入数据库（会重建本项目的 `ketang_tingzhen` 库）：
   ```bash
   mysql -uroot -p --default-character-set=utf8mb4 < src/main/resources/db/schema.sql
   mysql -uroot -p --default-character-set=utf8mb4 < src/main/resources/db/data.sql
   ```
2. 修改 `src/main/resources/application.yml`：数据库连接账号密码默认 `${DB_USERNAME:root}` / `${DB_PASSWORD:123456}`，可用环境变量覆盖；服务端口 `9080`。
   > 注意：Windows 若启用了 Hyper-V/WSL，端口 8037–8136 可能被系统保留而无法绑定，故本项目使用 9080。
3. 启动后端（JDK 21+，推荐使用项目对应的 JDK 26 并设好 `JAVA_HOME`）：
   ```bash
   mvn spring-boot:run
   ```
4. 启动前端：
   ```bash
   cd frontend
   npm install
   npm run dev
   ```
   浏览器访问 `http://localhost:5173`，Vite 已把 `/api` 代理到 `http://localhost:9080`。

主要接口（统一返回 `{code, message, data}`）：

| 分组 | 接口 |
| --- | --- |
| 课程课时 | `GET /api/courses`、`GET /api/lessons?courseId=&kw=`、`POST /api/lessons`、`GET /api/lessons/{id}/segments` |
| 导入与归因 | `POST /api/lessons/{id}/segments/batch`、`POST /api/analysis/segments/{id}/extract`、`POST /api/analysis/lessons/{id}/extract` |
| 复核 | `GET /api/attributions?lessonId=`、`PUT /api/attributions/{id}/review`、`GET /api/knowledge-points` |
| 掌握度与任务 | `POST /api/mastery/recompute?courseId=`、`POST /api/review-tasks/generate?courseId=&threshold=`、`GET /api/review-tasks?status=`、`PATCH /api/review-tasks/{id}` |
| 诊断检索 | `GET /api/workbench/overview?courseId=`、`GET /api/workbench/diagnostics?lessonId=`、`GET /api/workbench/trend?courseId=`、`GET /api/workbench/high-frequency-errors`、`GET /api/workbench/search?kw=` |

## 六、相关功能截图

以下均为本地真实运行时直接截取，非设计原型图、非拼接图。运行环境：JDK 26.0.2.1、Spring Boot 3.5.0、MySQL 9.6.0、Vite 6，浏览器访问 `http://localhost:5173`，接口经 Vite 代理转发到 `http://localhost:9080`。

**图 1　后端启动日志（IDEA 运行窗口）**

![后端启动日志](docs/screenshots/01-backend-startup.png)

在 IntelliJ IDEA 中以 JDK 26 运行 `QimodazuoyeApplication`，日志显示 Spring Boot 3.5.0 启动、内嵌 Tomcat 10.1.41 监听 9080 端口、HikariPool 成功建立 MySQL 连接，应用启动耗时约 1.8 秒。此图用于说明后端可独立启动且不依赖前端。

**图 2　课时工作台（系统首页）**

![课时工作台](docs/screenshots/02-workbench.png)

打开系统即进入业务工作台，无宣传型首页。顶部四项概览指标（转写稿分段数、知识点数、掌握度记录数、平均识别错误率）与右上角「解析模式：规则解析」均由后端接口返回；左侧为课程/关键词筛选与 21 个课时列表，中间为转写稿与知识点归因区（未选课时时显示空态提示），右侧为诊断与复习入口及待复习任务。页面含新增课时、批量导入转写稿、解析本课时归因三个可操作入口。

**图 3　诊断与复习面板**

![诊断与复习面板](docs/screenshots/03-diagnostics.png)

顶部可设置掌握度阈值并执行「重算掌握度」「生成复习任务」；左栏为复习任务列表，支持按全部/已完成/已跳过筛选，每条任务可「跳过」或「完成」以流转状态；右栏为识别质量趋势折线图（数据来自 `lesson.wer`，虚线为下一课时预测，并给出趋势判断）、课时数与预测错误率，以及高频错因表（知识点、错因类型、次数、平均置信度）。所有数值来自后端聚合查询。

> 待补充截图：新增课时与批量导入弹层、归因标签的人工复核弹层、任务状态流转后的界面。当前版本为免登录的业务工作台（顶部导航切换两个视图），故无登录页截图；若后续加入登录与权限模块，需一并补上。

---

### 当前进度

已完成：工程骨架、7 张表与测试数据、后端分层与统一异常处理、规则降级智能归因、课时新增与转写稿批量导入、人工复核闭环、掌握度重算与复习任务生成、识别质量趋势预测、高频错因统计、知识点检索、课时工作台与诊断复习两个前端界面，接口与构建均已验证。
后续可选：报告导出、多课程对比、登录与权限、接入真实大模型 API（当前为规则降级模式，`intelligence.enabled=true` 且 `provider=llm` 时启用）。
