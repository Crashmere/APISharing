package rt.crashmere.provider;

/**
 * 早期示例用 Provider 接口（当前未在生产链路中使用）
 *
 * <p>该接口是项目初始阶段学习 Dubbo 时留下的示例代码，定义了一个简单的
 * {@code sayHello} 方法，用于验证 Dubbo 服务提供者/消费者的基本通信流程。
 *
 * <p>实际项目中的 RPC 接口定义已迁移至 {@code rpc} 模块的
 * {@code rt.crashmere.rpc.provider} 包下，包括：
 * <ul>
 *   <li>{@code UserProvider} - 用户相关远程服务</li>
 *   <li>{@code InterfaceInfoProvider} - 接口信息相关远程服务</li>
 *   <li>{@code UserInterfaceInfoProvider} - 用户接口调用计数远程服务</li>
 * </ul>
 *
 * @deprecated 仅作示例保留，生产代码不应依赖此接口
 */
public interface ProviderService {

    /**
     * 简单问候方法，用于 Dubbo 基本通信测试
     *
     * @param name 传入的名称字符串
     * @return 包含问候语的字符串，例如 "Hello, world"
     */
    String sayHello(String name);
}
