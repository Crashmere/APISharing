package rt.crashmere.gateway.config;

import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Spring Cloud Gateway 路由配置类
 *
 * <p>通过 Java DSL 方式（{@link RouteLocatorBuilder}）以编程形式定义路由规则，
 * 是对 application.yaml 中路由配置的补充或替代方案。
 *
 * <p>当前配置的路由规则：
 * <ul>
 *   <li>路由 ID：{@code baidu}
 *       <ul>
 *         <li>匹配条件：请求路径为 {@code /baidu}</li>
 *         <li>转发目标：{@code https://baidu.com}</li>
 *         <li>用途：演示/测试用途，验证网关转发能力</li>
 *       </ul>
 *   </li>
 * </ul>
 *
 * <p>实际的核心路由（{@code /api/**} → {@code lb://api-interface}）配置在
 * {@code application.yaml} 中，使用 Nacos 负载均衡路由到 interface 模块实例。
 *
 * @author Lwh
 * @time 2023/01/25 01:12
 */
@Configuration
public class GatewayConfig {

    /**
     * 注册自定义路由规则
     *
     * <p>使用 {@link RouteLocatorBuilder} 的链式 API 构建路由：
     * <ul>
     *   <li>{@code .route(id, fn)}：定义一条路由，id 用于标识路由，fn 为路由断言与目标的描述函数</li>
     *   <li>{@code r.path("/baidu")}：路径断言，仅当请求路径匹配时该路由生效</li>
     *   <li>{@code .uri("https://baidu.com")}：转发目标 URI</li>
     * </ul>
     *
     * @param builder Spring Cloud Gateway 提供的路由构建器，由容器注入
     * @return 包含所有自定义路由的 {@link RouteLocator}
     */
    @Bean
    public RouteLocator routeLocator(RouteLocatorBuilder builder) {
        return builder.routes()
                // 示例路由：访问 /baidu 时将请求转发到百度首页
                .route("baidu", r -> r.path("/baidu")
                        .uri("https://baidu.com"))
                .build();
    }

}
