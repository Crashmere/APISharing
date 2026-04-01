package rt.crashmere.rpc.provider;

/**
 * 接口信息 Dubbo RPC 服务接口定义（rpc 模块）
 *
 * <p>该接口定义了与接口信息（interface_info 表）相关的 RPC 服务契约，
 * 位于公共 rpc 模块中，供消费方（网关）和提供方（server）共同依赖。
 *
 * <p>服务角色：
 * <ul>
 *   <li><b>提供方</b>：server 模块中的 {@code InterfaceInfoServiceImpl}
 *       通过 {@code @DubboService} 注解暴露本接口的实现</li>
 *   <li><b>消费方</b>：gateway 模块中的 {@code CustomGlobalFilter}
 *       通过 {@code @DubboReference} 注入并调用本接口</li>
 * </ul>
 *
 * <p>通信机制：Apache Dubbo 3.0.7，默认使用 Dubbo 协议，
 * 服务地址通过 Nacos 注册中心动态发现。
 *
 * @author Lwh
 * @time 2023/01/26 19:16
 */
public interface InterfaceInfoProvider {

    /**
     * 根据请求路径获取对应的接口 ID
     *
     * <p>网关在转发请求前调用此方法，验证当前请求路径（如 {@code /api/user/username}）
     * 在平台数据库中是否有注册的、已上线的接口记录。
     *
     * <p>实现逻辑（见 {@code InterfaceInfoServiceImpl}）：
     * 查询 {@code interface_info} 表中 {@code url} 字段等于传入 path 的记录，
     * 返回其 {@code id}；若不存在则返回 0。
     *
     * @param path 请求的完整路径字符串，例如 {@code /api/user/username}
     * @return 对应的接口 ID（正整数）；若接口不存在则返回 {@code 0}
     */
    int getInterfaceIdByPath(String path);
}
