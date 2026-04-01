package rt.crashmere.server;

import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * Server 模块启动类（核心业务服务）
 *
 * <p>server 模块是整个平台的核心业务层，承担以下职责：
 * <ul>
 *   <li>用户管理：注册、登录、信息维护、AK/SK 管理</li>
 *   <li>接口管理：API 接口的增删改查、发布/下线、在线测试</li>
 *   <li>调用关系管理：维护用户与接口的调用配额记录</li>
 *   <li>Dubbo 服务提供方：向网关暴露 RPC 接口，支持鉴权与调用计数</li>
 * </ul>
 *
 * <p>服务监听 8080 端口，上下文路径为 {@code /server}。
 *
 * <p>注解说明：
 * <ul>
 *   <li>{@code @SpringBootApplication}：启用 Spring Boot 自动装配，
 *       扫描 {@code rt.crashmere.server} 包下的所有组件</li>
 *   <li>{@code @EnableDiscoveryClient}：向 Nacos 注册本服务（服务名：{@code api-server}），
 *       供 interface 模块的 Feign 客户端发现和调用</li>
 *   <li>{@code @EnableDubbo}：启用 Dubbo 服务提供者能力，将标注了 {@code @DubboService}
 *       的 Service 实现类（{@code UserServiceImpl}、{@code InterfaceInfoServiceImpl}、
 *       {@code UserInterfaceInfoServiceImpl}）注册为 Dubbo 服务，供网关通过 RPC 调用</li>
 * </ul>
 *
 * @author Lwh
 */
@SpringBootApplication
@EnableDiscoveryClient
@EnableDubbo
public class ApiServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(ApiServerApplication.class, args);
    }

}
