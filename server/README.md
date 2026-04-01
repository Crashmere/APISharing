# server 模块 — 核心业务后台

## 模块定位

server 是整个平台的**核心业务层**，负责用户管理、接口管理、调用关系管理三大业务域，同时作为 Dubbo 服务提供方，向网关暴露鉴权与计数所需的 RPC 接口。

```
前端 / Swagger UI
      ↓  HTTP
  server(:8080/server)
      ↓  Dubbo
  gateway（消费 RPC 服务）
```

---

## 功能列表

### 用户管理（`/user`）

| 接口 | 方法 | 权限 | 说明 |
|------|------|------|------|
| `/user/register` | POST | 无需登录 | 用户注册，自动生成 AK/SK |
| `/user/login` | POST | 无需登录 | 账密登录，写入 Session |
| `/user/logout` | POST | 已登录 | 注销，清除 Session |
| `/user/get/login` | GET | 已登录 | 获取当前登录用户（脱敏） |
| `/user/add` | POST | 已登录 | 管理员创建用户 |
| `/user/delete` | POST | 已登录 | 逻辑删除用户 |
| `/user/update` | POST | 已登录 | 更新用户信息 |
| `/user/get/{id}` | GET | 已登录 | 按 ID 查询用户（脱敏） |
| `/user/list` | GET | 已登录 | 用户列表（脱敏） |
| `/user/list/page` | GET | 已登录 | 分页用户列表（脱敏） |
| `/user/secret` | GET | 无鉴权 | 供 Feign 调用，按 AK 查 SK（旧方案） |

### 接口管理（`/interface`）

| 接口 | 方法 | 权限 | 说明 |
|------|------|------|------|
| `/interface/add` | POST | 已登录 | 创建接口（创建者绑定当前用户） |
| `/interface/delete` | POST | 已登录 | 删除（仅本人或管理员） |
| `/interface/update` | POST | 已登录 | 更新（仅本人或管理员） |
| `/interface/get/{id}` | GET | 已登录 | 按 ID 查询接口详情 |
| `/interface/list` | GET | **管理员** | 全量接口列表 |
| `/interface/list/page` | GET | 已登录 | 分页接口列表（description 支持模糊搜索） |
| `/interface/online` | POST | **管理员** | 发布接口（发布前验证可用性） |
| `/interface/offline` | POST | **管理员** | 下线接口 |
| `/interface/invoke` | POST | 已登录 | 在线测试调用（使用当前用户的 AK/SK） |

### 调用关系管理（`/relation`）

| 接口 | 方法 | 权限 | 说明 |
|------|------|------|------|
| `/relation/add` | POST | **管理员** | 为用户分配接口调用配额 |
| `/relation/delete` | POST | **管理员** | 删除调用关系 |
| `/relation/update` | POST | **管理员** | 调整配额或启用/禁用 |
| `/relation/get/{id}` | GET | **管理员** | 查询单条关系记录 |
| `/relation/list` | GET | **管理员** | 全量关系列表 |
| `/relation/list/page` | GET | **管理员** | 分页关系列表 |

---

## 技术架构

### 核心框架

| 组件 | 版本 | 用途 |
|------|------|------|
| Spring Boot | 2.6.11 | 基础框架 |
| MyBatis Plus | 3.5.2 | ORM、CRUD、分页、软删除 |
| Apache Dubbo | 3.0.7 | RPC 服务提供者 |
| Spring Cloud Alibaba Nacos | 2021.0.4.0 | 服务注册与发现 |
| Spring Session + Redis | — | 分布式 Session 持久化 |
| Swagger 2 + Knife4j | 3.0.3 | API 文档（dev 环境） |

### 权限体系

采用 **注解 + AOP 切面** 的声明式权限控制方案：

```java
// 仅管理员可访问
@AuthCheck(mustRole = UserConstant.ADMIN_ROLE)

// 拥有任意一个角色即可
@AuthCheck(anyRole = {"user", "admin"})
```

`AuthInterceptor`（`@Aspect`）拦截所有标注 `@AuthCheck` 的方法，从 Session 获取当前用户并对比角色，校验失败抛出 `BusinessException(NO_AUTH)`。

### 日志切面

`LogInterceptor` 对 `controller` 包下所有方法进行 Around 拦截，自动记录：
- 请求唯一 ID（UUID）
- 请求路径与来源 IP
- 请求参数（入参列表）
- 方法执行耗时（ms）

### AK/SK 自动生成

用户注册时自动生成唯一密钥对：

```
accessKey = MD5("123" + userAccount + 5位随机数)
secretKey = MD5("123" + userAccount + 8位随机数)
```

### Dubbo RPC 服务暴露

通过 `@DubboService` 注解暴露三个 RPC 服务，供网关远程调用：

| 服务接口（rpc 模块） | 实现类（server 模块） | 方法 |
|---|---|---|
| `UserProvider` | `UserServiceImpl` | `getSecretKey(ak)`、`getUserIdByAccessKey(ak)` |
| `InterfaceInfoProvider` | `InterfaceInfoServiceImpl` | `getInterfaceIdByPath(path)` |
| `UserInterfaceInfoProvider` | `UserInterfaceInfoServiceImpl` | `invokeCount(interfaceId, userId)` |

---

## 数据库设计

数据库名：`api`，共 3 张表，建表 SQL 见 [`sql/create.sql`](../sql/create.sql)。

### user 表

```sql
id            INT AUTO_INCREMENT PRIMARY KEY
user_name     VARCHAR(256)              -- 用户昵称
user_account  VARCHAR(256) UNIQUE       -- 账号（登录名，唯一）
user_password VARCHAR(512)              -- MD5 加盐密码
user_avatar   VARCHAR(1024)             -- 头像 URL
user_gender   TINYINT                   -- 性别
user_role     VARCHAR(256) DEFAULT 'user' -- 角色：user / admin
access_key    VARCHAR(512)              -- API 公钥（自动生成）
secret_key    VARCHAR(512)              -- API 私钥（自动生成）
create_time   DATETIME                  -- 注册时间
update_time   DATETIME                  -- 更新时间
is_delete     TINYINT DEFAULT 0         -- 逻辑删除标记
```

### interface_info 表

```sql
id              INT AUTO_INCREMENT PRIMARY KEY
name            VARCHAR(256)       -- 接口名称
description     VARCHAR(256)       -- 接口描述（支持模糊搜索）
url             VARCHAR(512)       -- 接口路径（网关鉴权匹配用）
request_params  TEXT               -- 请求参数说明（JSON）
request_header  TEXT               -- 请求头说明（JSON）
response_header TEXT               -- 响应头说明（JSON）
status          INT DEFAULT 0      -- 0-下线 1-上线
method          VARCHAR(256)       -- HTTP 方法
user_id         INT                -- 创建者 ID
create_time / update_time / is_delete
```

### user_interface_info 表

```sql
id                INT AUTO_INCREMENT PRIMARY KEY
user_id           INT     -- 关联 user.id
interface_info_id INT     -- 关联 interface_info.id
total_num         INT     -- 总调用配额
left_num          INT     -- 剩余次数（每次调用成功 -1）
status            INT     -- 0-正常 1-禁用
create_time / update_time / is_delete
```

---

## 配置说明

```yaml
# server/src/main/resources/application.yaml
server:
  port: 8080
  servlet:
    context-path: /server        # 所有接口路径前缀

spring:
  application:
    name: api-server             # Nacos 服务名
  cloud:
    nacos:
      discovery:
        server-addr: nacos:8848  # Nacos 地址（Docker 环境）
  datasource:
    url: jdbc:mysql://mysql80:3306/api
    username: root
    password: 123123

dubbo:
  protocol:
    name: dubbo
    port: -1                     # 自动从 20880 开始递增
  registry:
    address: nacos://nacos:8848
```

> 本地开发时将 `nacos:8848` 改为 `127.0.0.1:8848`，`mysql80:3306` 改为 `127.0.0.1:3306`。

---

## API 文档

启动后访问（仅 `dev` 环境激活）：

- Knife4j 增强 UI：`http://localhost:8080/server/doc.html`
- Swagger 原生 UI：`http://localhost:8080/server/swagger-ui.html`

---

## 目录结构

```
server/src/main/java/rt/crashmere/server/
├── ApiServerApplication.java          # 启动类
├── annotation/
│   └── AuthCheck.java                 # 权限校验注解
├── aop/
│   ├── AuthInterceptor.java           # 权限校验切面
│   └── LogInterceptor.java            # 请求日志切面
├── config/
│   ├── CorsConfig.java                # 跨域配置
│   ├── Knife4jConfig.java             # Swagger 文档配置
│   └── MyBatisPlusConfig.java         # MyBatis Plus + 分页插件
├── constant/
│   ├── CommonConstant.java            # 排序常量
│   └── UserConstant.java              # 用户角色、Session 键常量
├── controller/
│   ├── InterfaceInfoController.java   # 接口管理 REST 层
│   ├── UserController.java            # 用户管理 REST 层
│   └── UserInterfaceInfoController.java # 调用关系管理 REST 层
├── exception/
│   └── GlobalExceptionHandler.java    # 全局异常处理（@RestControllerAdvice）
├── mapper/
│   ├── InterfaceInfoMapper.java
│   ├── UserInterfaceInfoMapper.java
│   └── UserMapper.java
├── model/
│   ├── domain/                        # 数据库实体
│   ├── enums/                         # 接口状态枚举
│   ├── request/                       # 请求 DTO（按业务分包）
│   └── VO/                            # 脱敏视图对象
└── service/
    ├── InterfaceInfoService.java
    ├── UserInterfaceInfoService.java
    ├── UserService.java
    └── impl/                          # Service 实现（@DubboService 提供 RPC）
```
