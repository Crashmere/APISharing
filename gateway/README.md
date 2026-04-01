# gateway 模块 — API 网关

## 模块定位

gateway 是整个平台**对外暴露的唯一入口**，监听 80 端口。所有第三方调用者的 API 请求都必须先经过本网关进行安全校验，通过后才会被转发到真正提供接口的 interface 服务。

```
第三方调用者
     ↓  HTTP (port 80)
  gateway（鉴权 / 路由）
     ↓  lb://api-interface（Nacos 负载均衡）
  interface（真实接口服务）
     ↑  Dubbo RPC（鉴权验证 / 调用计数）
  server（核心业务）
```

---

## 核心功能

### 全局过滤流程（`CustomGlobalFilter`）

网关对每一个请求按顺序执行以下 **7 个步骤**：

```
请求进入网关
    ↓
① 打印请求日志（ID、路径、来源 IP、请求头、参数等）
    ↓
② IP 白名单校验（默认仅允许 127.0.0.1）
    ↓  失败 → 403
③ 签名参数完整性校验（accessKey / sign / nonce / timestamp 不能为空）
    ↓  失败 → 403
④ 时间戳有效期校验（请求时间距当前不超过 5 分钟）
    ↓  失败 → 403
⑤ 随机数校验（nonce 非空，TODO: Redis 去重待完善）
    ↓  失败 → 403
⑥ 签名合法性校验（Dubbo 查询 SK，重算签名并比对）
    ↓  失败 → 403
⑦ 接口存在性校验（Dubbo 按路径查询接口是否已注册）
    ↓  失败 → 403
请求转发 → interface 服务
    ↓
响应拦截（ServerHttpResponseDecorator）
    ↓  HTTP 200
调用计数 +1（Dubbo 更新 left_num）
打印响应日志
```

### 签名验证算法

客户端（SDK）在请求头中携带以下四个字段：

| 请求头字段 | 内容 | 说明 |
|---|---|---|
| `accessKey` | 用户公钥 | 明文传输，标识调用者身份 |
| `sign` | SHA256 签名 | `SHA256(accessKey. + secretKey)`，证明持有私钥 |
| `nonce` | 10 位随机数 | 防重放，每次请求随机生成 |
| `timestamp` | Unix 秒级时间戳 | 配合 5 分钟窗口限制，防请求截获后延时重放 |

网关验证逻辑：
1. 通过 Dubbo 调用 `UserProvider.getSecretKey(accessKey)` 从数据库查询私钥
2. 服务端用相同算法重新计算签名：`SHA256(accessKey. + secretKey)`
3. 将计算结果与请求头中的 `sign` 对比，不一致则拒绝

### 响应拦截与调用计数

使用 **`ServerHttpResponseDecorator` 装饰器模式**拦截响应体：

```java
// 重写 writeWith 方法，在后端接口响应写回时触发
@Override
public Mono<Void> writeWith(Publisher<? extends DataBuffer> body) {
    // 仅 HTTP 200 时计数
    if (body instanceof Flux) {
        return super.writeWith(fluxBody.map(dataBuffer -> {
            // 读取响应体 → 调用计数 +1 → 打印响应日志 → 重新封装响应体
            userInterfaceInfoProvider.invokeCount(interfaceId, userId);
            ...
        }));
    }
}
```

这一设计保证了**只有接口真正返回成功响应时才计数**，避免错误请求被误计。

---

## 技术细节

### 响应式编程（WebFlux）

Spring Cloud Gateway 基于 **Project Reactor / WebFlux** 构建，与传统 Servlet 模型不同：
- 所有操作返回 `Mono<Void>` 或 `Flux<T>`，不阻塞线程
- 过滤器通过 `chain.filter(exchange)` 传递请求到下一环节
- 响应体以 `DataBuffer` 流式传输，需通过 `DataBufferUtils.release()` 手动释放内存

### Dubbo RPC 消费

网关通过 `@DubboReference` 注入三个 RPC 服务：

```java
@DubboReference
private UserProvider userProvider;           // AK→SK 查询 / AK→userId 查询

@DubboReference
private InterfaceInfoProvider interfaceInfoProvider;   // 路径→接口ID 查询

@DubboReference
private UserInterfaceInfoProvider userInterfaceInfoProvider;  // 调用次数 +1
```

这些接口的定义在 `rpc` 模块，实现在 `server` 模块（`@DubboService` 提供），通过 Nacos 注册发现，无需硬编码地址。

### 路由配置

路由配置分两处：

**application.yaml（主路由）**
```yaml
spring:
  cloud:
    gateway:
      routes:
        - id: route1
          uri: lb://api-interface   # 负载均衡到 api-interface 服务
          predicates:
            - Path=/api/**          # 匹配所有 /api/ 开头的请求
```

**GatewayConfig.java（示例路由）**
```java
// 访问 /baidu 转发到 https://baidu.com（演示用）
.route("baidu", r -> r.path("/baidu").uri("https://baidu.com"))
```

> **注意**：路由 URI 必须使用 `lb://` 前缀（负载均衡协议），使用 `http://` 会因 Nacos 服务名无法 DNS 解析而报 `UnknownHostException`。
>
> 原因：Spring Cloud 2020+ 弃用了 Ribbon，需依赖 `spring-cloud-starter-loadbalancer` 实现 `lb://` 协议支持。详见 [`doc/gateway.md`](../doc/gateway.md)。

### 过滤器优先级

```java
@Override
public int getOrder() {
    return -1;  // 数值越小优先级越高，确保在所有内置过滤器之前执行
}
```

---

## 配置说明

```yaml
# gateway/src/main/resources/application.yaml
server:
  port: 80                          # 对外监听端口

spring:
  application:
    name: api-gateway               # Nacos 服务名
  cloud:
    nacos:
      discovery:
        server-addr: nacos:8848
    gateway:
      discovery:
        locator:
          enabled: true             # 启用基于服务名的自动路由

dubbo:
  application:
    name: api-gateway
  protocol:
    name: dubbo
    port: -1                        # 自动端口（从 20880 递增）
  registry:
    address: nacos://nacos:8848

logging:
  level:
    org.springframework.cloud.gateway: trace  # 输出网关详细路由日志
```

---

## 关键依赖

```xml
<!-- Spring Cloud Gateway 核心 -->
<dependency>
    <groupId>org.springframework.cloud</groupId>
    <artifactId>spring-cloud-starter-gateway</artifactId>
</dependency>

<!-- Nacos 服务发现 -->
<dependency>
    <groupId>com.alibaba.cloud</groupId>
    <artifactId>spring-cloud-starter-alibaba-nacos-discovery</artifactId>
</dependency>

<!-- 负载均衡（lb:// 协议支持，替代 Ribbon） -->
<dependency>
    <groupId>org.springframework.cloud</groupId>
    <artifactId>spring-cloud-starter-loadbalancer</artifactId>
</dependency>

<!-- Dubbo（RPC 消费方） -->
<dependency>
    <groupId>org.apache.dubbo</groupId>
    <artifactId>dubbo-spring-boot-starter</artifactId>
</dependency>
```

---

## 目录结构

```
gateway/src/main/java/rt/crashmere/
├── gateway/
│   ├── ApiGatewayMain.java              # 启动类（@EnableDiscoveryClient + @EnableDubbo）
│   ├── config/
│   │   └── GatewayConfig.java           # Java DSL 路由配置（示例路由）
│   └── filters/
│       └── CustomGlobalFilter.java      # 全局过滤器（核心鉴权与响应拦截）
└── provider/
    └── ProviderService.java             # 早期示例接口（未在生产链路使用）
```

---

## 已知问题与 TODO

| 问题 | 位置 | 说明 |
|------|------|------|
| nonce 去重未实现 | `CustomGlobalFilter.java:93` | 当前仅做非空检查，未接入 Redis 持久化去重，理论上存在重放攻击风险 |
| IP 白名单硬编码 | `CustomGlobalFilter.java:44` | 仅允许 127.0.0.1，生产环境应从配置中心动态加载 |
| 接口状态未校验 | `CustomGlobalFilter.java:104` | 仅校验接口路径是否存在，未校验接口是否已上线（status=1） |
