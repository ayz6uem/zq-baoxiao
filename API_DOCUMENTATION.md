# 差旅报销申请系统 API 文档

## 目录
1. [项目概述](#项目概述)
2. [报销状态流转](#报销状态流转)
3. [差旅标准配置](#差旅标准配置)
4. [票据 OCR 流程](#票据-ocr-流程)
5. [费用校验规则](#费用校验规则)
6. [API 接口列表](#api-接口列表)

---

## 项目概述

差旅报销申请系统是一个基于 **Spring Boot 3.x + Gradle 多模块 + React** 的企业级报销管理系统。

### 技术栈

#### 后端技术栈
| 技术 | 版本 | 说明 |
|------|------|------|
| Java | 17 | 编程语言 |
| Spring Boot | 3.2.x | 应用框架 |
| Spring Data JPA | - | 数据持久层 |
| Gradle | 8.5 | 构建工具（Kotlin DSL） |
| H2 Database | - | 开发环境数据库 |
| Flyway | - | 数据库迁移 |
| Apache POI | - | Excel 导出 |
| JUnit 5 | - | 单元测试 |
| Mockito | - | 测试 Mock 框架 |
| SpotBugs | - | 静态代码检查 |
| Checkstyle | - | 代码风格检查 |

#### 前端技术栈
| 技术 | 版本 | 说明 |
|------|------|------|
| React | 18.2.0 | UI 框架 |
| TypeScript | - | 类型系统 |
| Ant Design | 5.11.0 | UI 组件库 |
| React Router DOM | 6.20.0 | 路由管理 |
| React Query | - | 数据请求与缓存 |
| Vite | 5.0.0 | 构建工具 |
| Axios | - | HTTP 客户端 |
| Day.js | - | 日期处理 |

### 项目结构

```
zq-baoxiao/
├── common/                    # 公共模块
│   └── src/main/java/com/zq/baoxiao/common/
│       ├── dto/               # 数据传输对象
│       ├── entity/            # JPA 实体
│       ├── enums/             # 枚举类
│       ├── exception/         # 异常类
│       └── util/              # 工具类
├── service/                   # 业务服务模块
│   └── src/
│       ├── main/java/com/zq/baoxiao/service/
│       │   ├── repository/    # Repository 接口
│       │   └── service/       # Service 实现
│       └── test/java/com/zq/baoxiao/service/  # 单元测试
├── web/                       # Web 模块
│   └── src/main/
│       ├── java/com/zq/baoxiao/web/
│       │   ├── controller/    # Controller 层
│       │   └── exception/     # 全局异常处理
│       └── resources/
│           ├── application.yml # 配置文件
│           └── db/migration/  # Flyway 迁移脚本
├── frontend/                  # 前端 React 应用
│   └── src/
│       ├── api/               # API 服务
│       ├── pages/             # 页面组件
│       └── types/             # TypeScript 类型
├── config/checkstyle/         # Checkstyle 配置
├── build.gradle.kts           # 根构建配置
├── settings.gradle.kts        # 多模块配置
└── gradle/                    # Gradle Wrapper 配置
```

---

## 报销状态流转

### 状态枚举定义

| 状态 | 代码 | 说明 |
|------|------|------|
| 草稿 | DRAFT | 新建或修改中的报销单 |
| 已提交 | SUBMITTED | 员工已提交，等待进入审核 |
| 审核中 | UNDER_REVIEW | 财务正在审核 |
| 已通过 | APPROVED | 审核通过，等待打款 |
| 已驳回 | REJECTED | 审核驳回，流程结束 |
| 已打款 | REIMBURSED | 已完成打款，流程结束 |

### 状态流转图

```
                              ┌─────────────────────────────────────────┐
                              │                                         │
                              ▼                                         │
┌────────┐          ┌──────────────┐          ┌──────────────┐       │
│  DRAFT │ ───────▶ │  SUBMITTED   │ ───────▶ │ UNDER_REVIEW │ ──────┤
│ (草稿) │          │  (已提交)    │          │  (审核中)    │       │
└────────┘          └──────────────┘          └──────────────┘       │
     ▲                      ▲                      │    │              │
     │                      │                      │    │              │
     │                      └──────────────────────┘    │              │
     │                          退回修改 (RETURN)       │              │
     │                                                  │              │
     │                    ┌─────────────────────────────┘              │
     │                    ▼                                            │
     │           ┌──────────────┐                            ┌──────────┴─────────┐
     │           │  APPROVED    │                            │     REJECTED        │
     │           │  (已通过)    │                            │      (已驳回)        │
     │           └──────────────┘                            └────────────────────┘
     │                    │
     │                    ▼
     │           ┌──────────────┐
     └────────── │  REIMBURSED  │
       重新提交   │   (已打款)    │
                  └──────────────┘
```

### 流转规则表

| 当前状态 | 允许流转的目标状态 | 触发操作 | 说明 |
|----------|-------------------|----------|------|
| DRAFT | SUBMITTED | 提交报销 | 员工提交报销单 |
| DRAFT | DRAFT | 保存草稿 | 仅更新内容，状态不变 |
| SUBMITTED | UNDER_REVIEW | 开始审核 | 财务开始审核流程 |
| UNDER_REVIEW | APPROVED | 审批通过 | 财务审核通过 |
| UNDER_REVIEW | REJECTED | 审批驳回 | 财务驳回，流程结束 |
| UNDER_REVIEW | DRAFT | 退回修改 | 财务要求补充信息 |
| APPROVED | REIMBURSED | 标记打款 | 财务完成打款 |
| REJECTED | 无 | 无 | 终态，不可修改 |
| REIMBURSED | 无 | 无 | 终态，不可修改 |

---

## 差旅标准配置

### 配置模型

差旅标准按 **员工级别 × 交通类型** 进行配置，支持按生效日期管理。

#### 员工级别 (EmployeeLevel)

| 级别代码 | 级别名称 | 说明 |
|----------|----------|------|
| STAFF | 普通员工 | 基层员工 |
| MANAGER | 经理 | 部门经理 |
| DIRECTOR | 总监 | 部门总监 |
| VP | 副总裁 | 高级管理人员 |

#### 交通类型 (TransportType)

| 类型代码 | 类型名称 | 说明 |
|----------|----------|------|
| FLIGHT | 飞机 | 航空旅行 |
| TRAIN | 火车 | 铁路旅行 |
| BUS | 大巴 | 公路长途 |
| TAXI | 出租车 | 市内交通 |
| SELF_DRIVE | 自驾 | 私家车出行 |

### 默认配置表

系统启动时自动初始化以下默认差旅标准：

#### 普通员工 (STAFF)

| 交通类型 | 每日住宿上限 | 每日餐饮上限 | 交通费用上限 | 自驾补贴(元/公里) |
|----------|-------------|-------------|-------------|------------------|
| 飞机 | ¥300.00 | ¥100.00 | ¥1,500.00 | ¥0.00 |
| 火车 | ¥300.00 | ¥100.00 | ¥500.00 | ¥0.00 |
| 自驾 | ¥300.00 | ¥100.00 | ¥0.00 | ¥1.50 |

#### 经理 (MANAGER)

| 交通类型 | 每日住宿上限 | 每日餐饮上限 | 交通费用上限 | 自驾补贴(元/公里) |
|----------|-------------|-------------|-------------|------------------|
| 飞机 | ¥500.00 | ¥150.00 | ¥2,500.00 | ¥0.00 |
| 火车 | ¥500.00 | ¥150.00 | ¥800.00 | ¥0.00 |
| 自驾 | ¥500.00 | ¥150.00 | ¥0.00 | ¥2.00 |

#### 总监 (DIRECTOR)

| 交通类型 | 每日住宿上限 | 每日餐饮上限 | 交通费用上限 | 自驾补贴(元/公里) |
|----------|-------------|-------------|-------------|------------------|
| 飞机 | ¥800.00 | ¥200.00 | ¥5,000.00 | ¥0.00 |
| 火车 | ¥800.00 | ¥200.00 | ¥1,200.00 | ¥0.00 |

#### 副总裁 (VP)

| 交通类型 | 每日住宿上限 | 每日餐饮上限 | 交通费用上限 | 自驾补贴(元/公里) |
|----------|-------------|-------------|-------------|------------------|
| 飞机 | ¥1,500.00 | ¥300.00 | ¥10,000.00 | ¥0.00 |

### 费用计算规则

#### 住宿费用计算

```
住宿上限 = 每日住宿上限 × 出差天数
出差天数 = max(1, 返回日期 - 出发日期 + 1)
```

#### 餐饮费用计算

```
餐饮上限 = 每日餐饮上限 × 出差天数
```

#### 交通费用计算

- 非自驾：直接与交通费用上限比较
- 自驾：按公里数 × 自驾补贴标准计算

---

## 票据 OCR 流程

### 流程概述

票据 OCR 用于自动识别上传的发票/票据金额，减少人工录入工作量。系统采用 **模拟 OCR** 实现，基于文件名关键词进行智能识别。

### OCR 流程图

```
┌─────────────┐      ┌─────────────┐      ┌─────────────┐      ┌─────────────┐
│  上传票据    │ ───▶ │  计算文件Hash │ ───▶ │  重复检测    │ ───▶ │  OCR识别    │
│  (文件上传)  │      │  (SHA-256)  │      │  (去重校验)  │      │  (智能识别)  │
└─────────────┘      └─────────────┘      └─────────────┘      └─────────────┘
                                                                  │
                                                                  ▼
                                                         ┌─────────────┐
                                                         │  金额回填    │
                                                         │  (ocrAmount) │
                                                         └─────────────┘
```

### OCR 识别规则

系统根据文件名中的关键词自动识别票据类型和预估金额：

| 文件名关键词 | 票据类型 | 金额范围 (模拟) |
|-------------|----------|-----------------|
| flight、机票 | 机票 | ¥500 ~ ¥3,500 |
| hotel、住宿 | 酒店住宿 | ¥200 ~ ¥1,200 |
| train、火车 | 火车票 | ¥100 ~ ¥900 |
| taxi、打车 | 打车费 | ¥20 ~ ¥220 |
| meal、餐饮 | 餐饮发票 | ¥50 ~ ¥550 |
| 其他 | 通用票据 | ¥100 ~ ¥1,100 |

### 发票去重机制

#### 去重原理

每个上传的票据文件都会计算 **SHA-256 哈希值**，通过哈希值检测文件是否已在其他报销单中使用。

#### 去重流程图

```
上传票据
    │
    ▼
计算文件 SHA-256 Hash
    │
    ▼
查询数据库中是否存在相同 Hash
    │
    ├── 存在且属于其他报销单 ──▶ 抛出异常：票据已使用
    │
    └── 不存在或属于当前报销单 ──▶ 允许上传
```

#### 核心代码位置

- 文件 Hash 计算：`AttachmentService.calculateFileHash()` - `service/src/main/java/com/zq/baoxiao/service/service/AttachmentService.java:84`
- 去重检查：`AttachmentRepository.existsByFileHashExcludingReport()` - `service/src/main/java/com/zq/baoxiao/service/repository/ExpenseAttachmentRepository.java`

---

## 费用校验规则

### 校验总览

报销单提交前需要通过以下校验：

```
提交报销
    │
    ▼
┌────────────────────────────────────────┐
│           第一层：必填项校验              │
│  • 标题不能为空                         │
│  • 至少有一段行程                       │
│  • 每段行程必填字段完整                  │
└────────────────────────────────────────┘
    │
    ▼
┌────────────────────────────────────────┐
│           第二层：费用超标校验            │
│  • 交通费用 ≤ 交通费用上限              │
│  • 住宿费用 ≤ 每日住宿上限 × 天数       │
│  • 餐饮费用 ≤ 每日餐饮上限 × 天数       │
└────────────────────────────────────────┘
    │
    ▼
┌────────────────────────────────────────┐
│           第三层：票据完整性校验          │
│  • 至少上传一张票据                     │
│  • 票据核定金额 ≥ 报销总金额 × 80%      │
└────────────────────────────────────────┘
    │
    ▼
┌────────────────────────────────────────┐
│           第四层：发票去重校验            │
│  • 检查所有票据是否已在其他报销单中使用   │
└────────────────────────────────────────┘
    │
    ▼
  校验通过，状态变更为 SUBMITTED
```

### 校验规则详情表

| 校验类型 | 校验规则 | 错误提示 | 校验位置 |
|----------|----------|----------|----------|
| 标题校验 | 标题不能为空 | "标题不能为空" | `ValidationService:26` |
| 行程校验 | 至少添加一段行程 | "至少需要添加一段行程" | `ValidationService:29` |
| 出发城市 | 出发城市不能为空 | "出发城市不能为空" | `ValidationService:41` |
| 到达城市 | 到达城市不能为空 | "到达城市不能为空" | `ValidationService:44` |
| 出发日期 | 出发日期不能为空 | "出发日期不能为空" | `ValidationService:47` |
| 交通类型 | 交通类型不能为空 | "交通类型不能为空" | `ValidationService:50` |
| 交通费用超标 | 交通费用 ≤ 交通费用上限 | "交通费用超标，上限为：XXX" | `ValidationService:69` |
| 住宿费用超标 | 住宿费用 ≤ 每日住宿上限 × 天数 | "住宿费用超标，上限为：XXX" | `ValidationService:76` |
| 餐饮费用超标 | 餐饮费用 ≤ 每日餐饮上限 × 天数 | "餐饮费用超标，上限为：XXX" | `ValidationService:81` |
| 票据数量 | 至少上传一张票据 | "请上传至少一张票据" | `ValidationService:90` |
| 票据金额比例 | 票据金额 ≥ 报销总金额 × 80% | "票据金额需达到报销总金额的 80%" | `ValidationService:100` |
| 发票去重 | 票据未在其他报销单中使用 | "票据 XXX 已在其他报销单中使用" | `ExpenseReportService:248` |

### 金额计算规则

#### 行程段小计

```java
// TripSegment.getSegmentTotal()
segmentTotal = transportAmount + accommodationAmount + mealAmount + otherAmount
```

#### 报销单总金额

```java
// ExpenseReportService.updateReportTotalAmount()
totalAmount = sum(各段行程 segmentTotal)
```

#### 票据金额校验

```
票据金额要求 = 报销总金额 × 80%
票据核定金额总和 ≥ 票据金额要求  ✓ 通过
票据核定金额总和 < 票据金额要求    ✗ 驳回
```

---

## API 接口列表

### 报销单管理接口

#### 1. 创建报销单（草稿）

```http
POST /api/expense/reports
Content-Type: application/json

{
    "title": "北京出差报销",
    "applicantId": 1,
    "departmentId": 1,
    "tripPurpose": "商务洽谈",
    "segments": [
        {
            "departureCity": "北京",
            "arrivalCity": "上海",
            "departureDate": "2024-01-15",
            "returnDate": "2024-01-17",
            "transportType": "FLIGHT",
            "transportAmount": 1500.00,
            "accommodationAmount": 600.00,
            "mealAmount": 200.00,
            "otherAmount": 0.00
        }
    ]
}
```

**响应：**
```json
{
    "success": true,
    "data": {
        "id": 1,
        "title": "北京出差报销",
        "status": "DRAFT",
        "totalAmount": 2300.00,
        "createdAt": "2024-01-10T10:00:00"
    }
}
```

#### 2. 更新报销单

```http
PUT /api/expense/reports/{id}
Content-Type: application/json

{
    "title": "修改后的标题",
    "tripPurpose": "更新后的出差目的",
    "segments": [...]
}
```

#### 3. 提交报销

```http
POST /api/expense/reports/{id}/submit
```

#### 4. 审批通过

```http
PUT /api/expense/reports/{id}/approve
Content-Type: application/json

{
    "approverId": 2,
    "comment": "同意报销"
}
```

#### 5. 审批驳回

```http
PUT /api/expense/reports/{id}/reject
Content-Type: application/json

{
    "approverId": 2,
    "comment": "票据不全，请补充"
}
```

#### 6. 退回修改

```http
PUT /api/expense/reports/{id}/return
Content-Type: application/json

{
    "approverId": 2,
    "comment": "请补充行程说明"
}
```

#### 7. 批量审核通过

```http
POST /api/expense/reports/batch-approve
Content-Type: application/json

{
    "reportIds": [1, 2, 3],
    "approverId": 2
}
```

#### 8. 我的报销列表

```http
GET /api/expense/reports/mine?applicantId=1
```

#### 9. 待审核列表

```http
GET /api/expense/reports/pending
```

#### 10. 报销详情

```http
GET /api/expense/reports/{id}/detail
```

**响应：**
```json
{
    "success": true,
    "data": {
        "report": { ... },
        "segments": [ ... ],
        "attachments": [ ... ],
        "approvalRecords": [ ... ],
        "paymentRecord": { ... }
    }
}
```

---

### 附件管理接口

#### 1. 上传票据

```http
POST /api/expense/reports/{id}/attachments
Content-Type: multipart/form-data

Parameters:
- file: 票据文件
- segmentId: 关联行程段 ID (可选)
- fileType: 文件类型 (可选)
```

#### 2. 触发 OCR 识别

```http
POST /api/expense/attachments/{id}/ocr
```

#### 3. 财务核定票据金额

```http
PUT /api/expense/attachments/{id}/verify
Content-Type: application/json

{
    "verifiedAmount": 280.00,
    "comment": "核定金额为 280 元"
}
```

---

### 差旅标准接口

#### 1. 查询所有差旅标准

```http
GET /api/expense/policies
```

#### 2. 按员工级别查询

```http
GET /api/expense/policies/level/{level}
```

#### 3. 查询最新有效标准

```http
GET /api/expense/policies/latest?level=STAFF&type=FLIGHT
```

#### 4. 更新差旅标准

```http
PUT /api/expense/policies/{id}
Content-Type: application/json

{
    "maxDailyAccommodation": 400.00,
    "maxDailyMeal": 120.00,
    "maxTransportAmount": 2000.00
}
```

---

### 打款接口

#### 1. 发起打款

```http
POST /api/expense/reports/{id}/payment
Content-Type: application/json

{
    "amount": 2300.00,
    "paymentMethod": "BANK_TRANSFER",
    "accountInfo": "{\"bank\":\"ICBC\",\"account\":\"6222021234567890\"}"
}
```

#### 2. 标记已打款

```http
POST /api/expense/reports/{id}/payment/mark-paid
```

---

### 统计接口

#### 1. 月度统计

```http
GET /api/expense/stats
```

**响应：**
```json
{
    "success": true,
    "data": {
        "monthlyTotal": 125000.00,
        "totalReports": 45,
        "averagePerEmployee": 2777.78,
        "departmentBreakdown": {
            "1": 50000.00,
            "2": 40000.00,
            "3": 35000.00
        },
        "exceedRate": 8.5
    }
}
```

#### 2. 按时间段统计

```http
GET /api/expense/stats/period?startDate=2024-01-01&endDate=2024-01-31
```

#### 3. 导出 Excel

```http
GET /api/expense/stats/export?startDate=2024-01-01&endDate=2024-01-31
```

**响应：** Excel 文件流 (`application/vnd.openxmlformats-officedocument.spreadsheetml.sheet`)

---

## 附录

### 枚举类完整列表

| 枚举类 | 路径 | 说明 |
|--------|------|------|
| ExpenseStatus | common/enums/ExpenseStatus.java | 报销状态 |
| TransportType | common/enums/TransportType.java | 交通类型 |
| FileType | common/enums/FileType.java | 文件类型 |
| AttachmentStatus | common/enums/AttachmentStatus.java | 附件状态 |
| EmployeeLevel | common/enums/EmployeeLevel.java | 员工级别 |
| ApprovalAction | common/enums/ApprovalAction.java | 审批动作 |
| PaymentMethod | common/enums/PaymentMethod.java | 付款方式 |
| PaymentStatus | common/enums/PaymentStatus.java | 付款状态 |

### 核心实体类列表

| 实体类 | 路径 | 说明 |
|--------|------|------|
| ExpenseReport | common/entity/ExpenseReport.java | 报销单 |
| TripSegment | common/entity/TripSegment.java | 行程段 |
| ExpenseAttachment | common/entity/ExpenseAttachment.java | 费用附件 |
| ReimbursementPolicy | common/entity/ReimbursementPolicy.java | 差旅政策 |
| ApprovalRecord | common/entity/ApprovalRecord.java | 审批记录 |
| PaymentRecord | common/entity/PaymentRecord.java | 打款记录 |

### 单元测试覆盖场景

| 测试类 | 覆盖场景 |
|--------|----------|
| ValidationServiceTest | 状态流转校验、费用超标校验、必填项校验 |
| ExpenseReportServiceTest | 报销单 CRUD、提交审批、草稿保存 |
| AttachmentServiceTest | OCR 识别、发票去重、财务核定 |
| PolicyServiceTest | 差旅标准按级别区分、政策管理 |
| PaymentServiceTest | 打款状态更新、状态流转 |

---

**文档版本：** v1.0  
**最后更新：** 2024年1月
