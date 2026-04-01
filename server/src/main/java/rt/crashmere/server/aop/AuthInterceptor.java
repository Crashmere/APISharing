package rt.crashmere.server.aop;

import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import rt.crashmere.response.common.ErrorCode;
import rt.crashmere.response.exception.BusinessException;
import rt.crashmere.server.annotation.AuthCheck;
import rt.crashmere.server.model.domain.User;
import rt.crashmere.server.service.UserService;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 权限校验 AOP 切面
 *
 * <p>拦截所有标注了 {@link AuthCheck} 注解的 Controller 方法，在方法执行前进行角色权限校验。
 * 利用 Spring AOP 的环绕通知（{@code @Around}），对被拦截方法形成"前置校验 → 执行 → 透传结果"的流程。
 *
 * <p>校验流程：
 * <ol>
 *   <li>读取 {@link AuthCheck} 注解上的 {@code anyRole} 和 {@code mustRole} 配置</li>
 *   <li>通过 {@link RequestContextHolder} 获取当前 HTTP 请求上下文</li>
 *   <li>调用 {@link UserService#getLoginUser(HttpServletRequest)} 获取当前 Session 中的登录用户
 *       （若未登录，该方法内部会抛出 {@code BusinessException(NO_LOGIN)}）</li>
 *   <li>校验 {@code anyRole}：若注解配置了任意角色列表，当前用户角色必须在列表中</li>
 *   <li>校验 {@code mustRole}：若注解配置了必须角色，当前用户角色必须与其完全一致</li>
 *   <li>所有校验通过后，调用 {@link ProceedingJoinPoint#proceed()} 执行原方法</li>
 * </ol>
 *
 * <p>权限不足时抛出 {@code BusinessException(NO_AUTH)}，由全局异常处理器捕获并返回标准错误响应。
 *
 * @author Lwh
 * @time 2023/01/24 16:42
 * @see AuthCheck
 * @see rt.crashmere.server.exception.GlobalExceptionHandler
 */
@Aspect
@Component
public class AuthInterceptor {

    /**
     * 用户服务，用于获取当前登录用户及其角色信息
     */
    @Resource
    private UserService userService;

    /**
     * 环绕通知：拦截所有标注了 {@link AuthCheck} 注解的方法并执行权限校验
     *
     * <p>通过 {@code @Around("@annotation(authCheck)")} 绑定到 {@link AuthCheck} 注解，
     * Spring AOP 会自动将注解实例作为 {@code authCheck} 参数传入，
     * 方便直接读取注解属性而无需通过反射。
     *
     * @param joinPoint 连接点，封装了被拦截方法的上下文（方法签名、参数等），
     *                  调用 {@link ProceedingJoinPoint#proceed()} 可继续执行原方法
     * @param authCheck 当前方法上的 {@link AuthCheck} 注解实例，包含权限配置
     * @return 原方法的返回值（权限校验通过后透传）
     * @throws Throwable 原方法抛出的任何异常，或权限不足时抛出的 {@link BusinessException}
     */
    @Around("@annotation(authCheck)")
    public Object doInterceptor(ProceedingJoinPoint joinPoint, AuthCheck authCheck) throws Throwable {
        // 过滤掉空字符串，得到有效的 anyRole 列表
        List<String> anyRole = Arrays.stream(authCheck.anyRole())
                .filter(StringUtils::isNotBlank)
                .collect(Collectors.toList());
        String mustRole = authCheck.mustRole();

        // 通过 Spring 的 RequestContextHolder 获取当前请求的 HttpServletRequest
        RequestAttributes requestAttributes = RequestContextHolder.currentRequestAttributes();
        HttpServletRequest request = ((ServletRequestAttributes) requestAttributes).getRequest();

        // 获取当前登录用户（未登录时内部会抛出 BusinessException(NO_LOGIN)）
        User user = userService.getLoginUser(request);

        // 校验 anyRole：若配置了 anyRole，当前用户的角色必须包含在允许列表中
        if (CollectionUtils.isNotEmpty(anyRole)) {
            String userRole = user.getUserRole();
            if (!anyRole.contains(userRole)) {
                throw new BusinessException(ErrorCode.NO_AUTH);
            }
        }

        // 校验 mustRole：若配置了 mustRole，当前用户的角色必须与指定角色完全匹配
        if (StringUtils.isNotBlank(mustRole)) {
            String userRole = user.getUserRole();
            if (!mustRole.equals(userRole)) {
                throw new BusinessException(ErrorCode.NO_AUTH);
            }
        }

        // 所有权限校验通过，执行被拦截的原始方法并返回其结果
        return joinPoint.proceed();
    }

}
