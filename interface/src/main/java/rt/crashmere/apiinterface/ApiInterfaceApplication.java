package rt.crashmere.apiinterface;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;

/**
 * 模拟接口服务启动类（interface 模块）
 *
 * <p>该模块模拟"第三方 API 提供方"的角色，提供若干测试用的真实 HTTP 接口。
 * 在整个平台架构中，它是网关路由的最终目标服务（通过 Nacos 以服务名 {@code api-interface} 注册）。
 *
 * <p>请求链路：
 * <pre>
 *   调用者 → API 网关（鉴权） → Nacos 服务发现 → api-interface 实例（本模块）
 * </pre>
 *
 * <p>注解说明：
 * <ul>
 *   <li>{@code @SpringBootApplication}：启用 Spring Boot 自动装配与组件扫描</li>
 *   <li>{@code @EnableDiscoveryClient}：向 Nacos 注册本服务（服务名：{@code api-interface}，端口：8090），
 *       供网关通过 {@code lb://api-interface} 负载均衡调用</li>
 *   <li>{@code @EnableFeignClients}：启用 OpenFeign 声明式 HTTP 客户端，
 *       用于 {@link rt.crashmere.apiinterface.service.UserFeignService} 调用 server 模块接口</li>
 * </ul>
 *
 * @author Lwh
 */
@SpringBootApplication
@EnableDiscoveryClient
@EnableFeignClients
public class ApiInterfaceApplication {

    public static void main(String[] args) {
        SpringApplication.run(ApiInterfaceApplication.class, args);
    }

}
