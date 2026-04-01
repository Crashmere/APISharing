package rt.crashmere.apiinterface.service;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 调用 server 模块的 Feign 声明式 HTTP 客户端（interface 模块内）
 *
 * <p>在早期架构中，interface 模块曾通过 Feign 调用 server 模块的接口来获取 secretKey，
 * 以完成自身的签名验证逻辑。随着架构演进，该职责已迁移到网关层（通过 Dubbo RPC 实现），
 * 本接口目前保留但不在主调用链路中使用。
 *
 * <p>Feign 客户端配置说明：
 * <ul>
 *   <li>{@code @FeignClient("api-server")}：指定目标服务名为 {@code api-server}，
 *       Feign 会通过 Nacos 服务发现获取该服务的实际地址，实现负载均衡调用</li>
 *   <li>接口方法的注解（{@code @GetMapping}、{@code @RequestParam}）描述了目标 HTTP 请求的形式</li>
 * </ul>
 *
 * @author Lwh
 * @time 2023/01/24 19:40
 */
@Component
@FeignClient("api-server")
public interface UserFeignService {

    /**
     * 根据 accessKey 查询对应的 secretKey
     *
     * <p>远程调用 server 模块的 {@code GET /user/secret?accessKey=xxx} 接口，
     * 返回该 accessKey 绑定的 secretKey，用于接口调用时的签名验证。
     *
     * @param accessKey 调用方的公钥标识
     * @return 对应的 secretKey，若不存在则返回 null
     */
    @GetMapping("/user/secret")
    String getSecretKey(@RequestParam("accessKey") String accessKey);

}
