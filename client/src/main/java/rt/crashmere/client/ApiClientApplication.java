package rt.crashmere.client;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * client 模块启动类
 *
 * <p>该模块是一个示例/测试客户端应用，用于演示如何在项目中使用 SDK（api-sdk 模块）调用平台接口。
 * 开发者可以在此模块中注入 {@code ApiClient} Bean，并通过它向 API 网关发送已签名的请求，
 * 以验证整个调用链路的正确性。
 *
 * <p>该模块本身不对外提供服务，仅作为集成测试与功能演示入口。
 *
 * @author Lwh
 */
@SpringBootApplication
public class ApiClientApplication {

    public static void main(String[] args) {
        SpringApplication.run(ApiClientApplication.class, args);
    }

}
