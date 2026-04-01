package rt.crashmere.server.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 权限校验自定义注解
 *
 * <p>标注在 Controller 方法上，由 {@link rt.crashmere.server.aop.AuthInterceptor}
 * 通过 AOP 切面拦截，在方法执行前校验当前登录用户是否具备所需权限。
 *
 * <p>使用示例：
 * <pre>{@code
 * // 要求当前用户必须是管理员
 * @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
 * @PostMapping("/online")
 * public BaseResponse<Boolean> onlineInterfaceInfo(...) { ... }
 *
 * // 要求当前用户拥有以下任意一个角色（user 或 admin 皆可）
 * @AuthCheck(anyRole = {"user", "admin"})
 * @GetMapping("/list")
 * public BaseResponse<List<...>> listXxx(...) { ... }
 * }</pre>
 *
 * <p>注解元信息：
 * <ul>
 *   <li>{@code @Target(ElementType.METHOD)}：只能标注在方法上</li>
 *   <li>{@code @Retention(RetentionPolicy.RUNTIME)}：运行时保留，AOP 可通过反射读取</li>
 * </ul>
 *
 * @author Lwh
 * @see rt.crashmere.server.aop.AuthInterceptor
 * @see rt.crashmere.server.constant.UserConstant
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface AuthCheck {

    /**
     * 拥有任意一个角色即可通过校验
     *
     * <p>当前用户的 {@code userRole} 只要匹配数组中的任意一个值，即认为有权限。
     * 默认为空字符串数组，表示此项不做限制。
     *
     * @return 允许访问的角色列表
     */
    String[] anyRole() default "";

    /**
     * 必须拥有该指定角色才能通过校验
     *
     * <p>当前用户的 {@code userRole} 必须与此值完全一致才认为有权限。
     * 常用于限制仅管理员可访问的敏感操作。
     * 默认为空字符串，表示此项不做限制。
     *
     * @return 必须具备的角色字符串，例如 {@code "admin"}
     */
    String mustRole() default "";

}
