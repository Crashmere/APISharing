package rt.crashmere.server.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import springfox.documentation.builders.ApiInfoBuilder;
import springfox.documentation.builders.PathSelectors;
import springfox.documentation.builders.RequestHandlerSelectors;
import springfox.documentation.spi.DocumentationType;
import springfox.documentation.spring.web.plugins.Docket;
import springfox.documentation.swagger2.annotations.EnableSwagger2;

/**
 * Knife4j（Swagger2）API 文档配置
 *
 * <p>Knife4j 是基于 Swagger2 的增强型 API 文档工具，提供了更美观的 UI 界面和更多实用功能。
 * 配置完成后，可通过以下地址访问：
 * <ul>
 *   <li>Swagger UI：{@code http://localhost:8080/server/swagger-ui.html}</li>
 *   <li>Knife4j 增强 UI：{@code http://localhost:8080/server/doc.html}</li>
 * </ul>
 *
 * <p>{@code @Profile("dev")} 注解确保 Swagger 文档只在开发环境（dev profile）下生效，
 * 防止在生产环境中暴露 API 文档（泄露接口结构、参数格式等敏感信息）。
 *
 * @author Lwh
 */
@Configuration
@EnableSwagger2
@Profile("dev")  // 仅在 dev 环境激活，生产环境不加载此配置
public class Knife4jConfig {

    /**
     * 创建 Swagger2 文档配置 Bean（Docket）
     *
     * <p>Docket 是 Springfox（Swagger2 的 Java 实现）的核心配置对象，
     * 指定了文档类型、API 基本信息以及扫描范围。
     *
     * <p>配置说明：
     * <ul>
     *   <li>{@code DocumentationType.SWAGGER_2}：使用 Swagger 2.0 规范生成文档</li>
     *   <li>{@code apiInfo}：设置文档的元数据（标题、描述、版本号等）</li>
     *   <li>{@code RequestHandlerSelectors.basePackage}：仅扫描指定包下的 Controller，
     *       避免将框架内部接口混入文档</li>
     *   <li>{@code PathSelectors.any()}：不过滤路径，将扫描到的所有接口都纳入文档</li>
     * </ul>
     *
     * @return 配置好的 {@link Docket} 文档生成器实例
     */
    @Bean
    public Docket defaultApi2() {
        return new Docket(DocumentationType.SWAGGER_2)
                .apiInfo(new ApiInfoBuilder()
                        .title("project-backend")        // 文档标题，显示在页面顶部
                        .description("project-backend")  // 文档描述
                        .version("1.0")                  // API 版本号
                        .build())
                .select()
                // 指定扫描的 Controller 包路径，只有此包下的接口会出现在文档中
                .apis(RequestHandlerSelectors.basePackage("rt.crashmere.server.controller"))
                .paths(PathSelectors.any())  // 不限制路径，所有接口均包含
                .build();
    }
}
