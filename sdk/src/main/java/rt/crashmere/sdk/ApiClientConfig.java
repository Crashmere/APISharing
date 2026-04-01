package rt.crashmere.sdk;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import rt.crashmere.sdk.controller.ApiClient;

/**
 * SDK 自动配置类（Spring Boot Starter 核心配置）
 *
 * <p>本类是 api-sdk 模块作为 Spring Boot Starter 的核心自动配置入口。
 * 当其他 Spring Boot 项目引入 sdk 依赖后，通过 {@code META-INF/spring.factories}
 * 中的配置，Spring Boot 会自动加载本类并完成 {@link ApiClient} Bean 的创建与装配。
 *
 * <p>使用方只需在 {@code application.yml} 中配置以下属性即可：
 * <pre>{@code
 * rt:
 *   api:
 *     client:
 *       access-key: 你的accessKey
 *       secret-key: 你的secretKey
 *       host: 网关地址（例如 localhost 或 192.168.1.100）
 * }</pre>
 *
 * <p>注解说明：
 * <ul>
 *   <li>{@code @Configuration}：标记为 Spring 配置类，使 {@code @Bean} 方法生效</li>
 *   <li>{@code @ConfigurationProperties("rt.api.client")}：将配置文件中
 *       {@code rt.api.client.*} 前缀的属性自动绑定到本类的字段上</li>
 *   <li>{@code @ComponentScan}：扫描 sdk 包下的组件（如 {@link ApiClient}），
 *       使其可被 Spring 容器管理</li>
 *   <li>{@code @Data}（Lombok）：自动生成所有字段的 getter/setter，
 *       {@code @ConfigurationProperties} 绑定属性值需要 setter 方法</li>
 * </ul>
 *
 * @author Lwh
 * @time 2023/01/22 21:52
 */
@Data
@Configuration
@ComponentScan
@ConfigurationProperties("rt.api.client")
public class ApiClientConfig {

    /**
     * 平台分配给用户的公钥（Access Key）
     * <p>对应配置项：{@code rt.api.client.access-key}
     * <p>用于在请求头中标识调用方身份
     */
    private String accessKey;

    /**
     * 平台分配给用户的私钥（Secret Key）
     * <p>对应配置项：{@code rt.api.client.secret-key}
     * <p>用于在客户端生成签名，不会在网络中明文传输
     */
    private String secretKey;

    /**
     * API 网关的主机地址（不含协议前缀和端口）
     * <p>对应配置项：{@code rt.api.client.host}
     * <p>例如 {@code localhost} 或 {@code api.example.com}
     * <p>{@link ApiClient} 会自动补全为 {@code http://host}
     */
    private String host;

    /**
     * 创建并注册 {@link ApiClient} Bean
     *
     * <p>将从配置文件中读取的 accessKey、secretKey、host 传入 {@link ApiClient} 构造方法，
     * 创建一个已初始化好认证信息的客户端实例注册到 Spring 容器中。
     * 使用方可以直接通过 {@code @Autowired} 或 {@code @Resource} 注入使用。
     *
     * @return 配置好认证信息的 {@link ApiClient} 实例
     */
    @Bean
    public ApiClient apiClient() {
        return new ApiClient(accessKey, secretKey, host);
    }

}
