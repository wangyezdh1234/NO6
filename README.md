# 医院管理系统通知模块

## 功能概述

本模块实现了医院管理系统的就诊通知功能，解决了原有系统中通知触发逻辑错误的问题。主要特性包括：

- ✅ 预约成功后立即发送所有后续提醒通知
- ✅ 用户接收状态判断和记录
- ✅ 通知发送失败的系统记录和自动重试机制
- ✅ 管理员后台查看和处理功能

## 核心功能

### 1. 预约成功后立即发送所有通知

**问题解决：** 修改了原有分时段发送通知的逻辑，现在预约成功后会立即创建并发送所有通知（包括预约成功通知、24小时提醒、2小时提醒、30分钟提醒）。

**实现位置：** [NotificationService.sendAllNotificationsAfterAppointment()](file:///c:\Users\xin\Documents\trae_projects\test\hospital_notification_system\src\main\java\com\hospital\service\NotificationService.java#L27-L42)

### 2. 用户接收状态判断

**功能说明：** 系统会判断用户是否接收到通知，并记录接收时间。

**实现位置：** [NotificationService.markAsReceived()](file:///c:\Users\xin\Documents\trae_projects\test\hospital_notification_system\src\main\java\com\hospital\service\NotificationService.java#L183-L195)

### 3. 通知发送失败记录和重试机制

**功能说明：**
- 自动记录发送失败的通知
- 支持最多3次自动重试
- 每5分钟自动检查并重试失败通知
- 详细记录每次发送的日志

**实现位置：** 
- [NotificationService.handleNotificationFailure()](file:///c:\Users\xin\Documents\trae_projects\test\hospital_notification_system\src\main\java\com\hospital\service\NotificationService.java#L155-L169)
- [NotificationRetryTask](file:///c:\Users\xin\Documents\trae_projects\test\hospital_notification_system\src\main\java\com\hospital\task\NotificationRetryTask.java)

### 4. 管理员后台查看和处理功能

**功能说明：** 管理员可以通过后台接口：
- 查看所有通知列表（支持分页和筛选）
- 查看通知详情
- 查看通知发送日志
- 查看失败通知列表
- 手动重试失败通知
- 批量重试所有失败通知
- 取消通知
- 查看通知统计数据

**实现位置：** [AdminNotificationController](file:///c:\Users\xin\Documents\trae_projects\test\hospital_notification_system\src\main\java\com\hospital\controller\AdminNotificationController.java)

## 数据库设计

### 通知表 (notification)

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT | 主键 |
| appointment_id | BIGINT | 预约ID |
| user_id | BIGINT | 用户ID |
| user_phone | VARCHAR | 用户手机号 |
| user_email | VARCHAR | 用户邮箱 |
| notification_type | ENUM | 通知类型 |
| status | ENUM | 通知状态 |
| content | TEXT | 通知内容 |
| send_time | DATETIME | 发送时间 |
| receive_time | DATETIME | 接收时间 |
| retry_count | INT | 重试次数 |
| max_retry | INT | 最大重试次数 |
| error_message | TEXT | 错误信息 |
| created_time | DATETIME | 创建时间 |
| updated_time | DATETIME | 更新时间 |

### 通知日志表 (notification_log)

| 字段 | 类型 | 说明 |
|------|------|------|
| id | BIGINT | 主键 |
| notification_id | BIGINT | 通知ID |
| appointment_id | BIGINT | 预约ID |
| user_id | BIGINT | 用户ID |
| notification_type | ENUM | 通知类型 |
| status | ENUM | 通知状态 |
| send_channel | VARCHAR | 发送渠道 |
| content | TEXT | 通知内容 |
| error_message | TEXT | 错误信息 |
| retry_count | INT | 重试次数 |
| operator_id | BIGINT | 操作员ID |
| operator_name | VARCHAR | 操作员姓名 |
| operation_type | VARCHAR | 操作类型 |
| remark | VARCHAR | 备注 |
| created_time | DATETIME | 创建时间 |

## 通知类型

- `APPOINTMENT_SUCCESS` - 预约成功通知
- `APPOINTMENT_REMINDER_24H` - 就诊前24小时提醒
- `APPOINTMENT_REMINDER_2H` - 就诊前2小时提醒
- `APPOINTMENT_REMINDER_30MIN` - 就诊前30分钟提醒
- `APPOINTMENT_CANCEL` - 预约取消通知
- `APPOINTMENT_CHANGE` - 预约变更通知

## 通知状态

- `PENDING` - 待发送
- `SENT` - 已发送
- `RECEIVED` - 已接收
- `FAILED` - 发送失败
- `RETRYING` - 重试中
- `CANCELLED` - 已取消

## API接口

### 管理员接口

#### 1. 查询通知列表
```
GET /api/admin/notifications/list
参数: page, size, sortBy, sortDirection, status, userId, appointmentId
```

#### 2. 查询通知详情
```
GET /api/admin/notifications/{id}
```

#### 3. 查询通知日志
```
GET /api/admin/notifications/logs
参数: page, size, sortBy, sortDirection, notificationId, appointmentId, userId, startTime, endTime
```

#### 4. 查询失败通知
```
GET /api/admin/notifications/failed
```

#### 5. 重试单个通知
```
POST /api/admin/notifications/retry/{id}
参数: operatorId, operatorName
```

#### 6. 批量重试失败通知
```
POST /api/admin/notifications/retry-all
参数: operatorId, operatorName
```

#### 7. 取消通知
```
POST /api/admin/notifications/cancel/{id}
参数: operatorId, operatorName
```

#### 8. 查询统计数据
```
GET /api/admin/notifications/statistics
参数: startTime, endTime
```

## 使用示例

### 创建预约并自动发送通知

```java
@Autowired
private AppointmentService appointmentService;

Appointment appointment = new Appointment();
appointment.setUserId(1L);
appointment.setDoctorId(1L);
appointment.setDepartmentId(1L);
appointment.setAppointmentTime(LocalDateTime.now().plusDays(1));

Appointment created = appointmentService.createAppointment(appointment);
// 预约成功后，系统会自动发送所有通知
```

### 管理员重试失败通知

```bash
# 重试单个通知
POST /api/admin/notifications/retry/123?operatorId=1&operatorName=admin

# 批量重试所有失败通知
POST /api/admin/notifications/retry-all?operatorId=1&operatorName=admin
```

## 配置说明

### 数据库配置

在 `application.properties` 中配置数据库连接：

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/hospital_db
spring.datasource.username=root
spring.datasource.password=root
```

### 定时任务配置

系统默认每5分钟自动重试失败通知，可在 [NotificationRetryTask](file:///c:\Users\xin\Documents\trae_projects\test\hospital_notification_system\src\main\java\com\hospital\task\NotificationRetryTask.java) 中调整。

## 项目结构

```
hospital_notification_system/
├── src/main/java/com/hospital/
│   ├── config/              # 配置类
│   ├── controller/          # 控制器
│   ├── dto/                 # 数据传输对象
│   ├── entity/              # 实体类
│   ├── repository/          # 数据访问层
│   ├── service/             # 服务层
│   │   └── impl/           # 服务实现
│   └── task/                # 定时任务
└── src/main/resources/
    └── application.properties
```

## 技术栈

- Spring Boot 2.7.14
- Spring Data JPA
- MySQL 8.0
- Lombok
- Maven

## 部署说明

1. 创建数据库 `hospital_db`
2. 修改 `application.properties` 中的数据库配置
3. 运行 `mvn spring-boot:run` 启动应用
4. 系统会自动创建所需的数据表

## 注意事项

1. 确保MySQL服务正常运行
2. 短信和邮件服务需要根据实际需求配置第三方服务
3. 当前短信和邮件服务为模拟实现，需要替换为实际的服务提供商
4. 管理员接口需要添加权限控制和认证机制