package rt.crashmere.gateway.filters;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.dubbo.config.annotation.DubboReference;
import org.jetbrains.annotations.NotNull;
import org.reactivestreams.Publisher;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferFactory;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.RequestPath;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.http.server.reactive.ServerHttpResponseDecorator;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import rt.crashmere.rpc.provider.InterfaceInfoProvider;
import rt.crashmere.rpc.provider.UserInterfaceInfoProvider;
import rt.crashmere.rpc.provider.UserProvider;
import rt.crashmere.sdk.utils.SignUtils;

import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * 网关全局过滤器（核心鉴权与请求处理组件）
 *
 * <p>本过滤器实现了 {@link GlobalFilter} 与 {@link Ordered} 接口，会对所有经过网关的请求生效。
 * 执行顺序为 {@code -1}（数值越小优先级越高），确保在其他过滤器之前执行。
 *
 * <p>过滤器的完整处理流程如下：
 * <ol>
 *   <li><b>请求日志</b>：打印请求 ID、请求头、Cookie、请求方法、参数、来源地址、路径等信息</li>
 *   <li><b>IP 白名单</b>：仅允许白名单中的 IP 访问（当前默认只允许 127.0.0.1）</li>
 *   <li><b>签名鉴权</b>：
 *     <ul>
 *       <li>从请求头中提取 {@code accessKey}、{@code sign}、{@code nonce}、{@code timestamp}</li>
 *       <li>校验时间戳，拒绝 5 分钟前的请求（防重放）</li>
 *       <li>校验 nonce 随机数（TODO：暂未实现持久化去重）</li>
 *       <li>通过 Dubbo 远程调用 server 查询该 AK 对应的 SK，并用 {@link SignUtils#genSign} 验证签名</li>
 *     </ul>
 *   </li>
 *   <li><b>接口存在性校验</b>：通过 Dubbo 调用 server 确认请求路径对应的接口已在库中注册</li>
 *   <li><b>请求转发 + 响应处理</b>：使用装饰器模式（{@link ServerHttpResponseDecorator}）
 *       拦截响应体，在响应 HTTP 200 时通过 Dubbo 远程调用递增该用户的接口调用次数</li>
 * </ol>
 *
 * <p>技术要点：
 * <ul>
 *   <li>Spring Cloud Gateway 基于 WebFlux 响应式编程模型，所有操作需返回 {@link Mono} 或 {@link Flux}</li>
 *   <li>通过 {@link ServerHttpResponseDecorator} 重写 {@code writeWith} 方法实现响应体拦截，
 *       此时接口已调用完毕，可安全地执行计数操作</li>
 *   <li>通过 {@code @DubboReference} 注入 RPC 服务，实现与 server 模块的高性能通信</li>
 * </ul>
 *
 * @author Lwh
 */
@Slf4j
@Component
public class CustomGlobalFilter implements GlobalFilter, Ordered {

    /**
     * IP 白名单列表
     * <p>只有来自白名单 IP 的请求才被允许通过网关。
     * 当前仅允许本机回环地址（127.0.0.1），适合开发/测试环境。
     * 生产环境应将此列表配置化，支持从配置中心动态加载。
     */
    public static final List<String> IP_WHITE_LIST = Collections.singletonList("127.0.0.1");

    /**
     * 用户 RPC 服务（通过 Dubbo 远程调用 server 模块）
     * <p>用于根据 accessKey 查询 secretKey 及 userId
     */
    @DubboReference
    private UserProvider userProvider;

    /**
     * 接口信息 RPC 服务（通过 Dubbo 远程调用 server 模块）
     * <p>用于根据请求路径查询对应的接口 ID，验证接口是否存在
     */
    @DubboReference
    private InterfaceInfoProvider interfaceInfoProvider;

    /**
     * 用户接口调用关系 RPC 服务（通过 Dubbo 远程调用 server 模块）
     * <p>用于在接口调用成功后递增该用户的调用次数计数
     */
    @DubboReference
    private UserInterfaceInfoProvider userInterfaceInfoProvider;

    /**
     * 全局过滤器核心处理方法
     *
     * <p>按顺序执行各项校验，任一校验失败则立即返回 403 Forbidden 响应。
     * 所有校验通过后，调用 {@link #handleResponse} 执行请求转发并处理响应。
     *
     * @param exchange 封装了请求和响应的 Web 交换对象（响应式）
     * @param chain    过滤器链，调用 {@code chain.filter(exchange)} 将请求传递给下一个过滤器
     * @return {@link Mono<Void>} 响应式返回值，表示异步处理完成信号
     */
    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        ServerHttpResponse response = exchange.getResponse();
        HttpHeaders headers = request.getHeaders();
        RequestPath path = request.getPath();

        // ===== 1. 统一请求日志 =====
        // 打印完整请求信息，便于链路追踪与问题排查
        log.info("请求id：" + request.getId());
        log.info("请求头：" + headers);
        log.info("请求Cookies：" + request.getCookies());
        log.info("请求类型：" + request.getMethodValue());
        log.info("请求参数：" + request.getQueryParams());
        log.info("请求源地址：" + request.getRemoteAddress());
        log.info("请求路径：" + path);
        log.info("请求URI：" + request.getURI());

        // ===== 2. IP 白名单校验 =====
        // 获取客户端真实 IP（如果有反向代理，需注意 X-Forwarded-For 等 Header 处理）
        String hostName = Objects.requireNonNull(request.getRemoteAddress()).getHostString();
        if (!IP_WHITE_LIST.contains(hostName)) {
            log.info("forbidden for: 该IP不在白名单中");
            return forbidden(response);
        }

        // ===== 3. AK/SK 签名鉴权 =====
        // 客户端需在请求头中携带以下四个字段：
        //   accessKey  - 平台分配给用户的公钥，唯一标识调用者身份
        //   sign       - 由客户端使用 secretKey 生成的签名，用于证明其持有合法的 secretKey
        //   nonce      - 随机数，用于防止相同请求被重复提交（防重放）
        //   timestamp  - 请求发出时的 Unix 时间戳（秒），用于限制请求有效时间窗口
        String accessKey = headers.getFirst("accessKey");
        String sign = headers.getFirst("sign");
        String nonce = headers.getFirst("nonce");
        String timestamp = headers.getFirst("timestamp");
        if (StringUtils.isAnyBlank(accessKey, sign, nonce, timestamp)) {
            log.info("forbidden for: API签名参数含空");
            return forbidden(response);
        }

        // 时间戳校验：拒绝 5 分钟前发出的请求，防止请求被截获后延时重放
        long currentTime = System.currentTimeMillis() / 1000;
        long FIVE_MINUTE = 60 * 5L;
        if ((currentTime - Long.parseLong(Objects.requireNonNull(timestamp))) >= FIVE_MINUTE) {
            log.info("forbidden for: 请求发出时间间隔过久");
            return forbidden(response);
        }

        // TODO: 验证随机数是否重复
        // 正式实现应将 nonce 存入 Redis 并设置 TTL（与时间窗口一致），
        // 若 Redis 中已存在该 nonce，则说明是重放攻击，直接拒绝。
        // 当前实现仅做非空检查，尚未完成去重逻辑。
        if (StringUtils.isBlank(nonce)) {
            log.info("forbidden for: 随机数已存在");
            return forbidden(response);
        }

        // 通过 Dubbo 从数据库中查询该 accessKey 对应的 secretKey
        // 再用相同算法在服务端重新生成签名，与请求中的 sign 对比
        String secretKey = userProvider.getSecretKey(accessKey);
        if (StringUtils.isBlank(secretKey) || !SignUtils.genSign(secretKey, accessKey).equals(sign)) {
            log.info("forbidden for: API签名非法");
            return forbidden(response);
        }

        // ===== 4. 判断请求的接口是否存在 =====
        // 通过 Dubbo 查询数据库，检查该请求路径在 interface_info 表中是否有对应记录
        int interfaceId = interfaceInfoProvider.getInterfaceIdByPath(path.toString());
        if (interfaceId == 0) {
            log.info("forbidden for: 请求接口不存在");
            return forbidden(response);
        }
        // 根据 accessKey 查询调用者的 userId，用于后续计数
        int userId = userProvider.getUserIdByAccessKey(accessKey);

        // ===== 5. 请求转发，调用真实接口 + 响应日志 =====
        return handleResponse(exchange, chain, userId, interfaceId);
    }

    /**
     * 处理请求转发与响应拦截
     *
     * <p>使用 {@link ServerHttpResponseDecorator} 装饰器模式对原始响应进行增强：
     * 重写 {@code writeWith} 方法，在响应数据写出前拦截响应体，完成以下操作：
     * <ul>
     *   <li>读取响应体内容并打印响应日志</li>
     *   <li>当响应状态码为 200（调用成功）时，通过 Dubbo 远程调用递增该用户的调用次数</li>
     *   <li>若调用次数更新失败，抛出运行时异常</li>
     * </ul>
     *
     * <p>注意：由于 WebFlux 的响应式特性，响应体是以 {@link Flux} 形式流式传输的，
     * 需要通过 {@code fluxBody.map} 逐块处理数据。处理完毕后需通过 {@link DataBufferUtils#release}
     * 释放内存，避免内存泄漏。
     *
     * @param exchange    Web 交换对象
     * @param chain       过滤器链
     * @param userId      调用者用户 ID（用于更新调用次数）
     * @param interfaceId 被调用的接口 ID（用于更新调用次数）
     * @return {@link Mono<Void>} 异步处理完成信号
     */
    public Mono<Void> handleResponse(ServerWebExchange exchange, GatewayFilterChain chain,
                                     int userId, int interfaceId) {
        try {
            ServerHttpResponse originalResponse = exchange.getResponse();
            // DataBufferFactory 用于创建新的 DataBuffer（响应体容器）
            DataBufferFactory bufferFactory = originalResponse.bufferFactory();
            // 获取响应状态码
            HttpStatus statusCode = originalResponse.getStatusCode();

            if (statusCode == HttpStatus.OK) {
                // 创建响应装饰器，增强原始响应的能力
                ServerHttpResponseDecorator decoratedResponse = new ServerHttpResponseDecorator(originalResponse) {
                    /**
                     * 重写 writeWith 方法：当后端接口响应数据写回时触发
                     * <p>此时接口已调用完毕，可以安全地执行后置处理逻辑（计数、日志等）
                     *
                     * @param body 响应体数据流（Publisher 形式）
                     * @return 处理后的写出信号
                     */
                    @NotNull
                    @Override
                    public Mono<Void> writeWith(@NotNull Publisher<? extends DataBuffer> body) {
                        log.info("body instanceof Flux: {}", (body instanceof Flux));
                        if (body instanceof Flux) {
                            // 将 Publisher 转换为 Flux 以支持流式数据处理
                            Flux<? extends DataBuffer> fluxBody = Flux.from(body);
                            return super.writeWith(
                                    fluxBody.map(dataBuffer -> {
                                        // 读取响应体字节内容
                                        byte[] content = new byte[dataBuffer.readableByteCount()];
                                        dataBuffer.read(content);
                                        // 释放原始 DataBuffer 占用的内存，防止内存泄漏
                                        DataBufferUtils.release(dataBuffer);

                                        // ===== 6. 调用成功，接口调用次数 +1 =====
                                        // 通过 Dubbo 远程调用 server 更新 user_interface_info 表中的计数
                                        try {
                                            userInterfaceInfoProvider.invokeCount(interfaceId, userId);
                                        } catch (Exception e) {
                                            log.info("更新调用次数失败");
                                            throw new RuntimeException("更新调用次数失败");
                                        }

                                        // ===== 7. 打印响应日志 =====
                                        String data = new String(content, StandardCharsets.UTF_8);
                                        log.info("响应结果：" + data);

                                        // 将字节数组重新包装为 DataBuffer 供框架继续写出
                                        return bufferFactory.wrap(content);
                                    })
                            );
                        } else {
                            // ===== 8. 调用失败，记录异常状态码 =====
                            // 当响应体不是 Flux 类型时（非流式响应），直接透传原始响应
                            log.error("<--- {} 响应code异常", getStatusCode());
                            return super.writeWith(body);
                        }
                    }
                };
                // 将 exchange 中的 response 替换为装饰过的版本，继续执行过滤器链
                return chain.filter(exchange.mutate().response(decoratedResponse).build());
            }
            // 响应非 200 时，降级处理，直接放行原始响应
            return chain.filter(exchange);
        } catch (Exception e) {
            log.error("网关处理响应异常" + e);
            return chain.filter(exchange);
        }
    }

    /**
     * 返回 403 Forbidden 响应
     *
     * <p>设置响应状态码为 {@link HttpStatus#FORBIDDEN}（HTTP 403），
     * 并通过 {@code setComplete()} 立即结束响应，不再继续执行过滤器链。
     *
     * @param response 当前请求的响应对象
     * @return 表示响应完成的 {@link Mono<Void>}
     */
    private static Mono<Void> forbidden(ServerHttpResponse response) {
        response.setStatusCode(HttpStatus.FORBIDDEN);
        return response.setComplete();
    }

    /**
     * 指定过滤器执行顺序
     *
     * <p>返回 {@code -1}，使本过滤器在内置过滤器（如路由过滤器，优先级通常为 0 或正数）
     * 之前执行，保证鉴权逻辑最先运行。
     *
     * @return 过滤器优先级，数值越小越先执行
     */
    @Override
    public int getOrder() {
        return -1;
    }
}
