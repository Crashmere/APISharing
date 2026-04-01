# client 模块 — 示例客户端应用

## 模块定位

client 是一个最小化的 **Spring Boot 应用**，用于演示如何在实际项目中集成并使用 sdk 模块调用平台 API。它模拟"第三方开发者接入平台"的视角，验证从引入 SDK 到成功调用接口的完整链路。

---

## 用途

| 用途 | 说明 |
|------|------|
| SDK 集成验证 | 验证 sdk 模块的 Spring Boot Starter 自动装配是否正常工作 |
| 端到端联调 | 配合 server + gateway + interface 模块，测试完整调用链路 |
| 示例参考 | 为第三方开发者提供接入平台的最小代码示例 |

---

## 使用方式

### 1. 在 pom.xml 中引入 sdk 依赖

```xml
<dependency>
    <groupId>rt.crashmere</groupId>
    <artifactId>api-sdk</artifactId>
    <version>0.0.1-SNAPSHOT</version>
</dependency>
```

### 2. 在 application.yml 中配置密钥

```yaml
rt:
  api:
    client:
      access-key: 从平台获取的accessKey
      secret-key: 从平台获取的secretKey
      host: localhost    # 网关地址（不含 http:// 和端口）
```

### 3. 注入 ApiClient 并调用

```java
@SpringBootApplication
public class ApiClientApplication {

    @Resource
    private ApiClient apiClient;

    public static void main(String[] args) {
        SpringApplication.run(ApiClientApplication.class, args);
    }

    // 示例：通过 CommandLineRunner 在启动后立即调用接口
    @Bean
    public CommandLineRunner runner() {
        return args -> {
            String result = apiClient.getUsernameByJson("测试用户");
            System.out.println("调用结果：" + result);
        };
    }
}
```

---

## 完整调用链路

```
client（调用 apiClient.getUsernameByJson("xxx")）
  ↓  SDK 自动添加签名请求头
  ↓  HTTP POST http://localhost/api/user/username
gateway(:80)（全局过滤器鉴权）
  ↓  Nacos 负载均衡
interface(:8090/api)（UserController.getUsername()）
  ↓  HTTP 200 响应
gateway（拦截响应 → Dubbo 调用计数）
  ↓  响应结果返回
client（打印结果）
```

---

## 依赖的其他模块

启动前确保以下服务均已运行：

| 依赖服务 | 端口 | 说明 |
|----------|------|------|
| Nacos | 8848 | 服务注册与发现中心 |
| MySQL | 3306 | 存储用户 AK/SK 数据 |
| server | 8080 | 提供 Dubbo RPC 服务 |
| gateway | 80 | API 网关（请求入口） |
| interface | 8090 | 被调用的接口服务 |

---

## 目录结构

```
client/src/main/java/rt/crashmere/client/
└── ApiClientApplication.java    # Spring Boot 启动类
```

> 该模块结构极简，核心逻辑均由引入的 sdk 模块提供，本模块仅作启动和演示用途。
