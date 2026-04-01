# interface 模块 — 模拟 API 接口提供方

## 模块定位

interface 模拟"**第三方 API 提供方**"的角色，提供真实可访问的 HTTP 接口作为平台的被调用目标。在整个架构中，它是网关路由的**最终目标服务**，以 `api-interface` 服务名注册到 Nacos，由网关通过 `lb://api-interface` 负载均衡调用。

```
调用者
  ↓  HTTP (port 80)
gateway（鉴权通过后转发）
  ↓  Nacos 服务发现 + 负载均衡
interface(:8090/api)  ← 本模块
```

---

## 提供的接口

所有接口挂载在上下文路径 `/api` 下（`context-path: /api`），Controller 路径前缀为 `/user`。

### `GET /api/user/get`

**参数**：`name`（Query String）

**示例**：
```
GET http://localhost:8090/api/user/get?name=张三
→ 响应：GET your name: 张三
```

---

### `POST /api/user/post`

**参数**：`name`（RequestParam，表单或 Query String）

**示例**：
```
POST http://localhost:8090/api/user/post?name=张三
→ 响应：POST your name: 张三
```

---

### `POST /api/user/username`

**参数**：JSON Body，格式 `{"username": "xxx"}`（对应 `SDKUser` 模型）

**示例**：
```json
POST http://localhost:8090/api/user/username
Content-Type: application/json

{"username": "张三"}
→ 响应：Json your name: 张三
```

> 这是 SDK 中 `ApiClient.getUsernameByJson()` 默认调用的接口。

---

## 请求到达路径

以 `POST /api/user/username` 为例，完整请求链路：

```
1. 调用者携带 AK/SK 签名请求 → gateway(:80)/api/user/username
2. gateway 鉴权（IP 白名单、签名验证、接口存在性检查）
3. 鉴权通过 → lb://api-interface（Nacos 负载均衡选择实例）
4. 请求转发到本模块 → :8090/api/user/username
5. UserController.getUsername() 处理请求，返回响应
6. gateway 拦截响应（HTTP 200）→ Dubbo 调用计数 +1 → 响应返回调用者
```

---

## 技术说明

### 注解说明

```java
@SpringBootApplication
@EnableDiscoveryClient   // 向 Nacos 注册本服务（服务名：api-interface，端口：8090）
@EnableFeignClients      // 启用 OpenFeign，用于 UserFeignService 调用 server 模块
public class ApiInterfaceApplication { ... }
```

### UserFeignService（旧方案保留）

`UserFeignService` 是早期架构中通过 OpenFeign 调用 server 模块验证 AK/SK 的方案：

```java
@FeignClient("api-server")  // 通过 Nacos 发现 api-server 服务
public interface UserFeignService {
    @GetMapping("/user/secret")
    String getSecretKey(@RequestParam("accessKey") String accessKey);
}
```

随着架构演进，AK/SK 验证职责已迁移到 **gateway 层通过 Dubbo RPC** 完成，此 Feign 客户端目前未在主调用链路中使用，保留以备扩展。

### 与 sdk 模块的依赖

interface 模块依赖 sdk 模块的 `SDKUser` 类作为 `/api/user/username` 接口的请求体模型，实现了请求格式的统一（SDK 发送什么格式，接口就接收什么格式）。

---

## 配置说明

```yaml
# interface/src/main/resources/application.yaml
server:
  port: 8090
  servlet:
    context-path: /api              # 所有接口路径前缀为 /api

spring:
  application:
    name: api-interface             # Nacos 服务名（网关 lb://api-interface 中的名称）
  cloud:
    nacos:
      discovery:
        server-addr: nacos:8848
```

> 本地开发时将 `nacos:8848` 改为 `127.0.0.1:8848`。

---

## 扩展说明

实际生产中，此模块对应"真实的第三方 API 提供商"：

- 第三方公司开发自己的业务接口，部署在自己的服务器上
- 将服务注册到平台的 Nacos（或由平台网关代理）
- 平台管理员在 server 模块的后台录入接口信息（URL、方法、参数格式等）
- 平台对外统一提供鉴权入口，屏蔽底层实现细节

---

## 目录结构

```
interface/src/main/java/rt/crashmere/apiinterface/
├── ApiInterfaceApplication.java           # 启动类
├── controller/
│   └── UserController.java                # 三个测试接口（GET/POST/JSON）
└── service/
    └── UserFeignService.java              # Feign 客户端（早期方案，保留备用）
```
