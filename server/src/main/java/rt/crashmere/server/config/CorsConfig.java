package rt.crashmere.server.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * 跨域资源共享（CORS）全局配置
 *
 * <p>解决前端页面（通常运行在不同端口或域名下）向 server 服务发起 Ajax 请求时，
 * 浏览器因同源策略（Same-Origin Policy）拦截请求的问题。
 *
 * <p>当前配置为全量开放策略，适合开发/测试环境：
 * <ul>
 *   <li>允许所有来源（{@code allowedOriginPatterns("*")}）</li>
 *   <li>允许携带 Cookie/Session（{@code allowCredentials(true)}）</li>
 *   <li>允许所有 HTTP 方法（GET、POST、PUT、DELETE 等）</li>
 *   <li>预检请求（OPTIONS）结果缓存 3600 秒（1 小时），减少预检请求次数</li>
 * </ul>
 *
 * <p>注意：生产环境应将 {@code allowedOriginPatterns} 替换为实际前端域名，
 * 避免因过于宽泛的 CORS 策略引发安全风险（如 CSRF 攻击）。
 *
 * <p>实现方式：实现 {@link WebMvcConfigurer} 接口并重写 {@code addCorsMappings} 方法，
 * 是 Spring MVC 推荐的全局 CORS 配置方式，优先级高于注解级别的 {@code @CrossOrigin}。
 */
@Configuration
public class CorsConfig implements WebMvcConfigurer {

    /**
     * 配置全局跨域映射规则
     *
     * @param registry CORS 注册表，通过链式调用添加规则
     */
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**")             // 对所有路径生效（/** 通配符）
                .allowedOriginPatterns("*")    // 允许所有来源（含通配符，兼容 allowCredentials）
                .allowCredentials(true)        // 允许跨域携带凭证（Cookie、Authorization 头等）
                .allowedMethods("*")           // 允许所有 HTTP 请求方法
                .maxAge(3600);                 // 预检请求（OPTIONS）的结果缓存时间（秒）
    }
}
