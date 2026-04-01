package rt.crashmere.server.aop;

import cn.hutool.core.date.StopWatch;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;
import java.util.UUID;

/**
 * 请求响应日志记录 AOP 切面
 *
 * <p>拦截 {@code rt.crashmere.server.controller} 包下所有 Controller 方法，
 * 在方法执行前后自动记录请求和响应的关键信息，无需在每个 Controller 中手动添加日志代码。
 *
 * <p>记录内容包括：
 * <ul>
 *   <li>请求唯一 ID（UUID，用于关联同一请求的请求日志和响应日志）</li>
 *   <li>请求路径（URI）</li>
 *   <li>客户端 IP 地址</li>
 *   <li>请求参数（方法入参列表）</li>
 *   <li>请求处理耗时（毫秒，用于性能监控）</li>
 * </ul>
 *
 * <p>切点表达式 {@code execution(* rt.crashmere.server.controller.*.*(..))} 说明：
 * <ul>
 *   <li>第一个 {@code *}：返回类型任意</li>
 *   <li>{@code rt.crashmere.server.controller.*}：controller 包下的所有类</li>
 *   <li>第二个 {@code *}：所有方法名</li>
 *   <li>{@code (..)}：任意数量、任意类型的方法参数</li>
 * </ul>
 *
 * @author Lwh
 * @time 2023/01/24 16:43
 */
@Aspect
@Component
@Slf4j
public class LogInterceptor {

    /**
     * 环绕通知：在 Controller 方法执行前后记录请求与响应日志
     *
     * <p>使用 Hutool 的 {@link StopWatch} 精确计量方法执行时间；
     * 使用 UUID 为每次请求分配唯一 ID，便于在分布式日志中追踪完整的请求生命周期。
     *
     * @param point 连接点，封装被拦截方法的信息，调用 {@code proceed()} 执行原方法
     * @return 原方法的返回值（透传，不修改）
     * @throws Throwable 原方法执行过程中抛出的任何异常（不在此处捕获，交由上层处理）
     */
    @Around("execution(* rt.crashmere.server.controller.*.*(..))")
    public Object doInterceptor(ProceedingJoinPoint point) throws Throwable {
        // 启动计时器，记录方法开始执行时间
        StopWatch stopWatch = new StopWatch();
        stopWatch.start();

        // 从 Spring 请求上下文中获取当前 HTTP 请求对象
        RequestAttributes requestAttributes = RequestContextHolder.currentRequestAttributes();
        HttpServletRequest httpServletRequest = ((ServletRequestAttributes) requestAttributes).getRequest();

        // 生成本次请求的唯一标识，用于关联请求日志和响应日志
        String requestId = UUID.randomUUID().toString();
        String url = httpServletRequest.getRequestURI();

        // 获取方法的所有入参，用逗号拼接后打印，便于排查参数相关问题
        Object[] args = point.getArgs();
        String reqParam = "[" + StringUtils.join(args, ", ") + "]";

        // 打印请求日志：包含请求 ID、路径、客户端 IP、请求参数
        log.info("request start，id: {}, path: {}, ip: {}, params: {}", requestId, url,
                httpServletRequest.getRemoteHost(), reqParam);

        // 执行被拦截的原始 Controller 方法
        Object result = point.proceed();

        // 停止计时，获取总耗时
        stopWatch.stop();
        long totalTimeMillis = stopWatch.getTotalTimeMillis();

        // 打印响应日志：包含请求 ID 和处理耗时（毫秒）
        log.info("request end, id: {}, cost: {}ms", requestId, totalTimeMillis);
        return result;
    }
}
