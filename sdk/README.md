# sdk 模块 — 客户端 SDK（Spring Boot Starter）

## 模块定位

sdk 是平台提供给第三方开发者的**客户端开发工具包**，封装了调用平台 API 所需的全部认证、签名、HTTP 通信逻辑。开发者只需引入依赖、配置三个属性，即可通过**一行代码**完成接口调用，无需手动处理 AK/SK 签名。

---

## 快速开始

### 1. 引入依赖

```xml
<dependency>
    <groupId>rt.crashmere</groupId>
    <artifactId>api-sdk</artifactId>
    <version>0.0.1-SNAPSHOT</version>
</dependency>
```

### 2. 配置 application.yml

```yaml
rt:
  api:
    client:
      access-key: 你的accessKey   # 平台分配的公钥
      secret-key: 你的secretKey   # 平台分配的私钥
      host: localhost             # API 网关地址（不含协议和端口）
```

### 3. 注入并调用

```java
@Resource
private ApiClient apiClient;

// 一行代码调用接口
String result = apiClient.getUsernameByJson("yourUsername");
```

就是这么简单。SDK 会自动完成签名、添加请求头、发送 HTTP 请求。

---

## 实现原理

### Spring Boot Starter 自动装配

SDK 遵循 Spring Boot Starter 规范，通过 `META-INF/spring.factories` 声明自动配置类：

```properties
# sdk/src/main/resources/META-INF/spring.factories
org.springframework.boot.autoconfigure.EnableAutoConfiguration=\
  rt.crashmere.sdk.ApiClientConfig
```

当使用方项目启动时，Spring Boot 自动加载 `ApiClientConfig`，将配置文件中 `rt.api.client.*` 的属性绑定到配置类字段，并将 `ApiClient` Bean 注册到容器中。

```
application.yml (rt.api.client.*)
         ↓ @ConfigurationProperties
  ApiClientConfig（读取 accessKey / secretKey / host）
         ↓ @Bean
    ApiClient（初始化完毕，可直接注入使用）
```

### 请求签名流程

每次调用接口时，SDK 自动在 HTTP 请求头中添加以下认证字段：

```
请求头字段      值                                 说明
accessKey    用户公钥                            标识调用者，明文传输
sign         SHA256(accessKey. + secretKey)    签名，证明持有私钥
nonce        10 位随机数字                       防重放
timestamp    当前 Unix 秒级时间戳               配合 5 分钟有效期
```

签名算法（`SignUtils.genSign`）：

```java
// 拼接所有参数，以 "." 分隔，末尾追加 secretKey，整体做 SHA256
String genSign(String secretKey, String... params) {
    StringBuilder body = new StringBuilder();
    for (String param : params) {
        body.append(param).append(".");
    }
    return DigestUtil.sha256Hex(body + secretKey);  // Hutool SHA256
}
```

实际调用场景：`genSign(secretKey, accessKey)` → `SHA256("accessKey." + secretKey)`

**安全性保证**：
- `secretKey` 仅参与本地计算，从不出现在网络传输中
- SHA256 不可逆，即使拦截到签名也无法反推私钥
- `nonce` + `timestamp` 组合防止重放攻击

---

## 模块结构

```
sdk/src/main/java/rt/crashmere/sdk/
├── ApiClientConfig.java          # 自动配置类（@Configuration + @ConfigurationProperties）
├── controller/
│   └── ApiClient.java            # API 调用客户端（对外 API）
├── model/
│   └── SDKUser.java              # 请求体模型（username 字段）
└── utils/
    └── SignUtils.java            # SHA256 签名工具
```

### 核心类说明

#### `ApiClientConfig` — 自动配置入口

```java
@Data
@Configuration
@ComponentScan                          // 扫描 SDK 包内组件
@ConfigurationProperties("rt.api.client")  // 绑定配置前缀
public class ApiClientConfig {
    private String accessKey;
    private String secretKey;
    private String host;

    @Bean
    public ApiClient apiClient() {      // 创建并注册 ApiClient Bean
        return new ApiClient(accessKey, secretKey, host);
    }
}
```

#### `ApiClient` — 调用客户端

```java
public class ApiClient {
    private final String GATEWAY_HOST;  // http://host
    private final String accessKey;
    private final String secretKey;

    // 调用 POST /api/user/username 接口
    public String getUsernameByJson(String username) { ... }

    // 构建认证请求头（每次调用动态生成 nonce 和 timestamp）
    private Map<String, String> getHeaderMap() { ... }
}
```

#### `SignUtils` — 签名工具

```java
public static String genSign(String secretKey, String... params)
// 示例：genSign("mySecret", "myAK") → SHA256("myAK.mySecret")
```

#### `SDKUser` — 请求体模型

```java
@Data @NoArgsConstructor @AllArgsConstructor
public class SDKUser {
    private String username;
}
// 序列化为 JSON：{"username": "xxx"}
```

---

## 依赖设计原则

SDK 刻意保持**最小依赖**，避免引入过多传递依赖影响使用方项目：

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter</artifactId>  <!-- 核心 -->
</dependency>
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-configuration-processor</artifactId>  <!-- 配置元数据 -->
</dependency>
<dependency>
    <groupId>cn.hutool</groupId>
    <artifactId>hutool-all</artifactId>  <!-- HTTP 请求 + 加密工具 -->
</dependency>
<dependency>
    <groupId>org.apache.commons</groupId>
    <artifactId>commons-lang3</artifactId>  <!-- 字符串工具 -->
</dependency>
```

**SDK 打包注意事项**：SDK 模块的 `pom.xml` 需删除 `<build>` 中的 `spring-boot-maven-plugin` 可执行 JAR 打包配置，改为普通 JAR，否则其他项目引入时会因可执行 JAR 格式而无法正常解析类。

---

## 对比：手动调用 vs SDK 调用

**不使用 SDK（约 20 行代码）**：
```java
// 手动构建签名
String sign = DigestUtil.sha256Hex(accessKey + "." + secretKey);
String nonce = RandomUtil.randomNumbers(10);
String timestamp = String.valueOf(System.currentTimeMillis() / 1000);

// 手动构建请求头
Map<String, String> headers = new HashMap<>();
headers.put("accessKey", accessKey);
headers.put("sign", sign);
headers.put("nonce", nonce);
headers.put("timestamp", timestamp);

// 手动发起请求
SDKUser user = new SDKUser(username);
String json = JSONUtil.toJsonStr(user);
HttpResponse response = HttpRequest.post("http://localhost/api/user/username")
        .addHeaders(headers).body(json).execute();
```

**使用 SDK（1 行代码）**：
```java
String result = apiClient.getUsernameByJson(username);
```

---

## 扩展建议

1. **新增接口方法**：在 `ApiClient` 中为每个新接口添加一个方法，保持单接口单方法的清晰映射
2. **泛型返回**：可将返回类型改为泛型 `<T>`，配合 Gson/Jackson 自动反序列化响应体
3. **异常处理**：当前非 200 返回 `null`，建议改为抛出自定义异常并携带响应码
4. **配置校验**：在 `ApiClientConfig` 中添加 `@Validated` + `@NotBlank` 校验必填配置项
