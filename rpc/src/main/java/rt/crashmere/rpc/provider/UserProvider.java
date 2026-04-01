package rt.crashmere.rpc.provider;

/**
 * 用户 Dubbo RPC 服务接口定义（rpc 模块）
 *
 * <p>该接口定义了与用户（user 表）相关的 RPC 服务契约，
 * 位于公共 rpc 模块中，供消费方（网关）和提供方（server）共同依赖。
 *
 * <p>服务角色：
 * <ul>
 *   <li><b>提供方</b>：server 模块中的 {@code UserServiceImpl}
 *       通过 {@code @DubboService} 注解暴露本接口的实现</li>
 *   <li><b>消费方</b>：gateway 模块中的 {@code CustomGlobalFilter}
 *       通过 {@code @DubboReference} 注入并调用本接口，完成 AK/SK 鉴权</li>
 * </ul>
 *
 * <p>设计说明：将用户查询拆分为两个方法（{@code getSecretKey} 和 {@code getUserIdByAccessKey}），
 * 遵循最小数据暴露原则，避免通过 RPC 传输完整的用户实体对象。
 *
 * @author Lwh
 * @time 2023/01/26 19:15
 */
public interface UserProvider {

    /**
     * 根据 accessKey（公钥）查询对应的 secretKey（私钥）
     *
     * <p>网关在收到请求后，从请求头中取出 {@code accessKey}，
     * 调用此方法在数据库中找到对应的 {@code secretKey}，
     * 然后用相同算法重新生成签名并与请求头中的 {@code sign} 对比，完成鉴权。
     *
     * @param accessKey 调用方的公钥标识（唯一，存储在 user 表的 access_key 字段）
     * @return 对应的 secretKey 字符串；若用户不存在则返回 {@code null}
     */
    String getSecretKey(String accessKey);

    /**
     * 根据 accessKey（公钥）查询对应的用户 ID
     *
     * <p>网关鉴权通过后，通过此方法获取调用者的 userId，
     * 用于后续在 {@code user_interface_info} 表中记录本次调用（计数）。
     *
     * @param accessKey 调用方的公钥标识
     * @return 对应的用户 ID（正整数）；若用户不存在则返回 {@code 0}
     */
    int getUserIdByAccessKey(String accessKey);
}
