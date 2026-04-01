# API 接口开放调用平台

基于 Spring Boot + Dubbo + Spring Cloud Gateway 的 **API 接口开放调用平台**。管理员可以接入并发布接口，可视化各接口调用情况；用户可以开通接口调用权限、浏览接口及在线调试，并通过客户端 SDK 轻松调用接口。

---

## 系统架构

```
┌─────────────────────────────────────────────────────────────┐
│                        调用方 / 前端                         │
└────────────────────────┬────────────────────────────────────┘
                         │ HTTP
                         ▼
┌─────────────────────────────────────────────────────────────┐
│              gateway 模块（port 80）                         │
│   IP 白名单 → 签名鉴权 → 接口存在性校验 → 路由转发           │
│                   ↕ Dubbo RPC                               │
└───────────┬─────────────────────────────────────────────────┘
            │ lb://api-interface（Nacos 负载均衡）
            ▼
┌──────────────────────┐       ┌──────────────────────────────┐
│  interface 模块      │       │       server 模块（port 8080）│
│  (port 8090/api)     │       │  用户管理 / 接口管理          │
│  真实接口提供方      │       │  调用关系管理 / AK/SK 生成    │
└──────────────────────┘       └──────────────────────────────┘

客户端开发者使用 sdk 模块（Spring Boot Starter）调用平台接口
rpc 模块定义 gateway ↔ server 之间的 Dubbo 接口契约
```

**职责划分**：

| 角色 | 模块 |
|------|------|
| 平台方（提供网关与管理能力） | [server](./server/README.md)、[gateway](./gateway/README.md) |
| 第三方接口提供方 | [interface](./interface/README.md)、[sdk](./sdk/README.md) |
| 跨服务通信契约 | [rpc](./rpc/README.md) |
| 调用示例 | [client](./client/README.md) |

---

## 子模块说明

| 模块 | 端口 | 说明 | 详细文档 |
|------|------|------|----------|
| **server** | 8080 | 核心业务后台，用户/接口/调用关系管理，Dubbo 服务提供方 | [查看](./server/README.md) |
| **gateway** | 80 | API 网关，统一鉴权、路由转发、调用计数 | [查看](./gateway/README.md) |
| **sdk** | — | 客户端 SDK（Spring Boot Starter），一行代码调用接口 | [查看](./sdk/README.md) |
| **rpc** | — | Dubbo RPC 接口定义（gateway 与 server 共享契约） | [查看](./rpc/README.md) |
| **interface** | 8090 | 模拟第三方 API 提供方，提供测试接口 | [查看](./interface/README.md) |
| **client** | — | 示例客户端，演示 SDK 集成与使用 | [查看](./client/README.md) |

---

## 技术栈

| 分类 | 技术 | 版本 |
|------|------|------|
| 基础框架 | Spring Boot | 2.6.11 |
| 微服务 | Spring Cloud | 2021.0.4 |
| 服务发现 | Spring Cloud Alibaba Nacos | 2021.0.4.0 |
| RPC 框架 | Apache Dubbo | 3.0.7 |
| API 网关 | Spring Cloud Gateway | — |
| ORM | MyBatis Plus + MyBatis X | 3.5.2 |
| 数据库 | MySQL | 8.0.31 |
| 分布式 Session | Spring Session + Redis | — |
| 分布式操作 | Redisson | 3.17.5 |
| API 文档 | Swagger 2 + Knife4j | 3.0.3 |
| 工具库 | Hutool、Apache Commons Lang3、Gson | — |

---

## 核心功能介绍

### 1. AK/SK 签名认证

为每个注册用户自动生成唯一的 `accessKey`（公钥）和 `secretKey`（私钥）。调用方在每次请求时需在 HTTP 请求头中携带签名：

```
accessKey  = 用户公钥（明文传输）
sign       = SHA256(accessKey. + secretKey)  ← 服务端重新计算并对比
nonce      = 10 位随机数（防重放）
timestamp  = Unix 秒级时间戳（5 分钟有效期）
```

**签名流程**：
```
客户端：sign = SHA256("accessKey." + secretKey)
网关：  从数据库查 SK → 重算 sign → 与请求头对比
```

secretKey 仅用于本地计算，**绝不出现在网络传输中**。

### 2. 客户端 SDK（Spring Boot Starter）

开发者**无需关心任何签名细节**，只需三步接入：

```yaml
# application.yml 配置
rt:
  api:
    client:
      access-key: your_access_key
      secret-key: your_secret_key
      host: localhost
```

```java
// 一行代码调用
String result = apiClient.getUsernameByJson("username");
```

SDK 通过 `META-INF/spring.factories` 自动装配，引入依赖即生效。详见 [sdk/README.md](./sdk/README.md)。

### 3. Spring Cloud Gateway 统一鉴权

网关作为**唯一对外入口**，集中处理所有安全校验：

```
请求 → IP 白名单 → 签名验证 → 接口注册校验 → 转发 → 响应拦截 → 调用计数
```

使用 `ServerHttpResponseDecorator` 装饰器模式拦截响应，**仅在 HTTP 200 时**更新调用次数，确保统计准确性。详见 [gateway/README.md](./gateway/README.md)。

### 4. Dubbo RPC 高性能跨服务调用

gateway 通过 Dubbo RPC 调用 server 完成鉴权与计数，比 HTTP 调用具有更低延迟：

```
gateway(@DubboReference) → Nacos 服务发现 → server(@DubboService)
```

接口契约统一定义在 [rpc](./rpc/README.md) 模块，消费方和提供方通过公共接口解耦。

---

## 数据库设计

数据库名：`api`，建表 SQL 见 [`sql/create.sql`](./sql/create.sql)。

```
user                          interface_info
─────────────────────        ────────────────────────
id (PK)                      id (PK)
user_account (UNIQUE)        name
user_password (MD5+盐)       url          ← 网关鉴权匹配字段
access_key   ← 网关鉴权用    status (0下线/1上线)
secret_key   ← 签名验证用    method
user_role                    user_id (FK → user.id)
...                          ...
        ↓                          ↓
        └──────── user_interface_info ────────┘
                  user_id (FK)
                  interface_info_id (FK)
                  total_num   ← 总配额
                  left_num    ← 剩余次数（每次调用 -1）
                  status (0正常/1禁用)
```

---

## 快速启动

### 前置依赖

| 服务 | 版本要求 | 默认地址 |
|------|----------|----------|
| MySQL | 8.0+ | localhost:3306 |
| Nacos | 2.x | localhost:8848 |
| Redis | 6.x+ | localhost:6379 |

### 启动顺序

```
1. 启动 MySQL、Nacos、Redis
2. 执行 sql/create.sql 创建数据库表
3. 启动 server 模块（port 8080）
4. 启动 interface 模块（port 8090）
5. 启动 gateway 模块（port 80）
6. （可选）启动 client 模块进行测试
```

### 本地开发配置修改

各模块的 `application.yaml` 中默认使用 Docker 服务名（如 `nacos:8848`、`mysql80:3306`），本地开发需替换为：

```yaml
nacos:8848     → 127.0.0.1:8848
mysql80:3306   → 127.0.0.1:3306
```

---

## 主要工作

1. 根据业务流程，将整个项目后端划分为 web 系统、模拟接口、公共模块、客户端 SDK、API 网关这 5 个子项目，并使用 Maven 进行多模块依赖管理和打包。
2. 使用自建 Spring Boot 项目模板快速构建初始 web 项目，并实现了前后端统一权限管理（AOP + 自定义注解）、多环境切换等基础能力。
3. 基于 MyBatis Plus 框架的 QueryWrapper 实现对 MySQL 数据库的灵活查询，并配合 MyBatis X 插件自动生成后端 CRUD 基础代码，减少重复工作。
4. 后端使用 Swagger + Knife4j 自动生成 OpenAPI 规范的接口文档（仅 dev 环境），前端在此基础上可使用插件自动生成接口请求代码，降低前后端协作成本。
5. 为防止接口被恶意调用，设计 AK/SK 签名认证算法（SHA256），为用户分配唯一密钥对以鉴权，保障调用的安全性与可溯源性（便于统计接口调用次数）。
6. 为解决开发者调用成本过高的问题（须自己使用 HTTP + 封装签名，约 20 行代码），基于 Spring Boot Starter 开发了客户端 SDK，**一行代码** 即可调用接口，提高开发体验。详见 [sdk/README.md](./sdk/README.md)。
7. 选用 Spring Cloud Gateway 作为 API 网关，实现了路由转发、访问控制、签名校验、请求参数校验、接口调用统计等业务逻辑，提高安全性的同时便于系统开发维护。详见 [gateway/README.md](./gateway/README.md)。（网关优势参考：<https://blog.csdn.net/guorui_java/article/details/124112897>）
8. 为解决多个子系统内代码大量重复的问题，抽象模型层和业务层代码为公共模块，并使用 Dubbo RPC 框架实现子系统间的高性能接口调用，大幅减少重复代码。Dubbo + Nacos 集成方式详见 [doc/RPC.md](./doc/RPC.md)。

---

## 技术文档

| 文档 | 内容 |
|------|------|
| [doc/gateway.md](./doc/gateway.md) | Nacos + Spring Cloud Gateway 整合指南（版本依赖、注意事项） |
| [doc/sdk.md](./doc/sdk.md) | Spring Boot Starter 开发步骤与示例代码 |
| [doc/RPC.md](./doc/RPC.md) | Nacos + Dubbo RPC 整合配置与代码示例 |

---

## 扩展思路

1. **接口多样化**：自主开发更多 API 接口并接入系统，积累调用数据，验证平台的实际可用性与稳定性（目标：99.9%+ 可用性）。
2. **SDK 增强**：补充泛型返回（自动反序列化）、异常封装、配置校验等能力；遵循最小依赖原则，避免依赖冲突。
3. **容器化部署**：编写 Dockerfile 和 docker-compose.yml，实现一键启动所有依赖（MySQL、Nacos、Redis）和应用服务。
4. **网关限流/熔断**：在网关层增加基于令牌桶/漏桶的限流保护，结合 Sentinel 实现熔断降级，提升平台稳定性。
5. **开放平台能力**：完善开发者接入流程（自助申请 AK/SK、配额自助购买），真正形成开放平台生态。
6. **Nginx 前置**：在微服务网关前搭建 Nginx，通过负载均衡支持更高并发，同时处理 HTTPS 卸载。
7. **离线统计**：数据量大时，使用 Spring Scheduler 定时任务离线聚合调用统计数据，替代实时查询，提升报表性能。
8. **nonce 去重完善**：当前网关的随机数防重放逻辑未完整实现（TODO），需接入 Redis 持久化 nonce 并设置 TTL。
