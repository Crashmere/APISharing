package rt.crashmere.gateway;

import org.apache.dubbo.config.spring.context.annotation.EnableDubbo;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * API 网关启动类
 *
 * <p>网关模块是整个平台对外暴露的唯一入口（监听 80 端口），所有来自第三方调用者的 API 请求
 * 都必须先经过本网关，经过以下处理后才会被转发到后端真实接口服务：
 * <ol>
 *   <li>IP 白名单校验</li>
 *   <li>AK/SK 签名鉴权（SHA256）</li>
 *   <li>随机数（nonce）防重放检验</li>
 *   <li>时间戳有效性校验（±5 分钟窗口）</li>
 *   <li>接口合法性校验（该路径对应的接口是否存在且已上线）</li>
 *   <li>请求转发并在响应成功后统计调用次数</li>
 * </ol>
 *
 * <p>注解说明：
 * <ul>
 *   <li>{@code @SpringBootApplication}：Spring Boot 自动装配，启用组件扫描与配置加载</li>
 *   <li>{@code @EnableDiscoveryClient}：向 Nacos 注册本服务，并订阅其他服务的地址列表，
 *       从而支持负载均衡路由（lb://api-interface）</li>
 *   <li>{@code @EnableDubbo}：启用 Dubbo RPC 消费者能力，网关通过 Dubbo 远程调用
 *       server 模块中的 UserProvider、InterfaceInfoProvider、UserInterfaceInfoProvider
 *       完成鉴权与调用次数统计</li>
 * </ul>
 *
 * @author Lwh
 * @time 2023/01/25 01:03
 */
@SpringBootApplication
@EnableDiscoveryClient
@EnableDubbo
public class ApiGatewayMain {
    public static void main(String[] args) {
        SpringApplication.run(ApiGatewayMain.class, args);
    }

}
