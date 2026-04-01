# rpc 模块 — Dubbo RPC 接口定义

## 模块定位

rpc 是一个**纯接口定义模块**（无任何实现代码），存放所有需要跨服务远程调用的接口契约。遵循 Dubbo 的最佳实践：将接口定义与实现分离，让服务消费方和提供方通过统一的接口模块作为"契约合同"进行通信。

```
       rpc 模块（接口定义）
      /                   \
 server 模块           gateway 模块
（@DubboService 实现）  （@DubboReference 消费）
```

---

## 设计思想

### 为什么需要独立的 rpc 模块？

在微服务架构中，多个子系统需要相互调用时，如果将接口定义直接放在 server 模块中，gateway 就需要依赖整个 server 模块，造成不必要的耦合（引入数据库、MyBatis 等大量无关依赖）。

通过独立的 rpc 模块：
1. **gateway 只依赖轻量的 rpc 模块**（仅接口定义，无任何框架依赖）
2. **server 实现接口**，通过 `@DubboService` 注册到 Nacos
3. **gateway 消费接口**，通过 `@DubboReference` 注入，Dubbo 自动发现实现

### 接口契约原则

- 接口方法的入参、出参类型应为基本类型、String 或可序列化的简单 POJO
- 避免在接口中使用框架特定类型（如 `HttpServletRequest`、MyBatis 实体等）
- 方法命名清晰表达业务语义

---

## 接口定义

### `UserProvider` — 用户服务

```java
public interface UserProvider {
    /**
     * 根据 accessKey 查询 secretKey
     * 用于网关验证签名：查到 SK 后服务端重算签名与请求头对比
     */
    String getSecretKey(String accessKey);

    /**
     * 根据 accessKey 查询用户 ID
     * 用于网关鉴权通过后，获取调用者 userId 用于调用计数
     */
    int getUserIdByAccessKey(String accessKey);
}
```

**调用链路**：
```
gateway.CustomGlobalFilter
    → Dubbo RPC
        → server.UserServiceImpl.getSecretKey(ak)
            → UserMapper.selectOne(wrapper.eq("access_key", ak))
                → MySQL user 表
```

### `InterfaceInfoProvider` — 接口信息服务

```java
public interface InterfaceInfoProvider {
    /**
     * 根据请求路径查询接口 ID
     * 返回 0 表示接口不存在，网关拒绝请求
     */
    int getInterfaceIdByPath(String path);
}
```

**调用链路**：
```
gateway.CustomGlobalFilter
    → Dubbo RPC
        → server.InterfaceInfoServiceImpl.getInterfaceIdByPath(path)
            → InterfaceInfoMapper.selectOne(wrapper.eq("url", path))
                → MySQL interface_info 表
```

### `UserInterfaceInfoProvider` — 调用计数服务

```java
public interface UserInterfaceInfoProvider {
    /**
     * 接口调用次数 +1
     * 仅在网关收到 HTTP 200 响应后调用，保证只统计成功调用
     */
    boolean invokeCount(int interfaceInfoId, int userId);
}
```

**调用链路**：
```
gateway.CustomGlobalFilter（响应 200 时）
    → Dubbo RPC
        → server.UserInterfaceInfoServiceImpl.invokeCount(interfaceId, userId)
            → UPDATE user_interface_info SET left_num = left_num - 1
                WHERE interface_info_id = ? AND user_id = ?
```

---

## 集成指南

详细的 Nacos + Dubbo 整合步骤见 [`doc/RPC.md`](../doc/RPC.md)，以下为核心配置摘要。

### 提供方（server 模块）配置

**pom.xml 依赖**：
```xml
<dependency>
    <groupId>rt.crashmere</groupId>
    <artifactId>api-rpc</artifactId>  <!-- 引入 rpc 模块 -->
</dependency>
<dependency>
    <groupId>org.apache.dubbo</groupId>
    <artifactId>dubbo-spring-boot-starter</artifactId>
</dependency>
```

**application.yaml**：
```yaml
dubbo:
  application:
    name: api-server
  protocol:
    name: dubbo
    port: -1          # 自动从 20880 开始递增
  registry:
    address: nacos://nacos:8848
```

**启动类**：
```java
@EnableDubbo  // 启用 Dubbo 服务提供者扫描
@SpringBootApplication
public class ApiServerApplication { ... }
```

**实现类**：
```java
@Service
@DubboService  // 将此类暴露为 Dubbo 服务，注册到 Nacos
public class UserServiceImpl extends ServiceImpl<UserMapper, User>
        implements UserProvider, UserService {
    // 注意：UserProvider 要写在 implements 的最前面
}
```

### 消费方（gateway 模块）配置

**application.yaml**：
```yaml
dubbo:
  application:
    name: api-gateway
  registry:
    address: nacos://nacos:8848
```

**启动类**：
```java
@EnableDubbo  // 启用 Dubbo 消费者扫描
@EnableDiscoveryClient
@SpringBootApplication
public class ApiGatewayMain { ... }
```

**注入使用**：
```java
@DubboReference
private UserProvider userProvider;

// 直接调用，Dubbo 自动处理序列化、网络传输、负载均衡
String secretKey = userProvider.getSecretKey(accessKey);
```

---

## 目录结构

```
rpc/src/main/java/rt/crashmere/rpc/
└── provider/
    ├── InterfaceInfoProvider.java      # 接口信息查询服务契约
    ├── UserInterfaceInfoProvider.java  # 调用计数服务契约
    └── UserProvider.java              # 用户查询服务契约
```

---

## 模块依赖关系

```
pom.xml 依赖关系
─────────────────────────────────────────────────
  server  ──depends on──▶  rpc  ◀──depends on──  gateway
           (实现接口)                              (消费接口)
```

rpc 模块本身**不依赖任何框架**（仅为纯 Java 接口），打包为普通 JAR 供其他模块引用。
