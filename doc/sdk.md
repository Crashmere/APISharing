# starter

## steps



- 依赖引入`spring-boot-configuration-processor`
- 删除原本的启动类，测试类（或者build跳过测试）
- pom删除`<build>...</build>`部分
- `resources`目录下新建目录`META-INF`，目录下新建文件`spring.factories`，输入：

```properties
# spring boot starter
org.springframework.boot.autoconfigure.EnableAutoConfiguration= # 配置类路径
```

- 创建`ClientConfig`配置类代替原本的启动类

## example

- `spring.factories`

```properties
# spring boot starter
org.springframework.boot.autoconfigure.EnableAutoConfiguration=rt.crashmere.apisdk.ApiClientConfig
```

- `ApiClient`

```java
public class ApiClient {
    private static final String GATEWAY_HOST = "http://localhost:8090";

    /*
     * 属性通过用户配置注入
     */
    //公钥
    private final String accessKey;
	//私钥
    private final String secretKey;

    //构造器，用于属性注入
    public ApiClient(String accessKey, String secretKey) {
        this.accessKey = accessKey;
        this.secretKey = secretKey;
    }

    //提供给用户调用api的接口
    public String getUsernameByPost(String username) {
        User user = new User(username);
        String json = JSONUtil.toJsonStr(user);
        //Hutool工具包发送Http请求
        HttpResponse response = HttpRequest.post(GATEWAY_HOST + "/api/user/username")
                .addHeaders(getHeaderMap())
                .body(json)
                .execute();
        int status = response.getStatus();
        if (status == 200) {
            return response.body();
        }
        return null;
    }

    //获取api签名认证请求头信息
    private Map<String, String> getHeaderMap() {
        Map<String, String> map = new HashMap<>();
        map.put("accessKey", accessKey);
        map.put("sign", SignUtils.genSign(secretKey, accessKey));
        map.put("nonce", RandomUtil.randomNumbers(10));
        map.put("timestamp", String.valueOf(System.currentTimeMillis() / 1000));
        return map;
    }

}
```

- `ApiClientConfig`

```java
@Data
@Configuration
@ComponentScan
@ConfigurationProperties("rt.api.client") //配置前缀
public class ApiClientConfig {

    private String accessKey; //不可为final

    private String secretKey;

    //Bean注入所有的Client
    @Bean
    public ApiClient apiClient() {
        return new ApiClient(accessKey,secretKey);
    }

}
```

- `SignUtils`

```java
public class SignUtils {
    
    //生成签名sign的方法，需要和server端保持一致
    public static String genSign(String secretKey, String... params) {
        StringBuilder body = new StringBuilder();
        for (String param : params) {
            body.append(param).append(".");
        }
        return DigestUtil.sha256Hex(body + secretKey);
    }
}
```

