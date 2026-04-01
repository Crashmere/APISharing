package rt.crashmere.rpc.provider;

/**
 * 用户接口调用关系 Dubbo RPC 服务接口定义（rpc 模块）
 *
 * <p>该接口定义了与用户-接口调用关系（user_interface_info 表）相关的 RPC 服务契约，
 * 位于公共 rpc 模块中，供消费方（网关）和提供方（server）共同依赖。
 *
 * <p>服务角色：
 * <ul>
 *   <li><b>提供方</b>：server 模块中的 {@code UserInterfaceInfoServiceImpl}
 *       通过 {@code @DubboService} 注解暴露本接口的实现</li>
 *   <li><b>消费方</b>：gateway 模块中的 {@code CustomGlobalFilter}
 *       在每次接口调用成功（HTTP 200）后，通过 {@code @DubboReference} 调用本接口更新计数</li>
 * </ul>
 *
 * @author Lwh
 * @time 2023/01/26 19:16
 */
public interface UserInterfaceInfoProvider {

    /**
     * 将指定用户对指定接口的调用次数加一
     *
     * <p>该方法在网关拦截到成功的接口响应（HTTP 200）后被调用，
     * 用于记录 API 调用量，支持用量统计与配额控制。
     *
     * <p>实现逻辑（见 {@code UserInterfaceInfoServiceImpl#invokeCount}）：
     * 根据 {@code interfaceInfoId} 和 {@code userId} 定位 {@code user_interface_info} 表中的记录，
     * 执行 {@code left_num - 1}（扣减剩余次数）等更新操作。
     *
     * @param interfaceInfoId 被调用接口的 ID，对应 {@code interface_info.id}
     * @param userId          发起调用的用户 ID，对应 {@code user.id}
     * @return {@code true} 表示更新成功；若更新失败则抛出 {@code BusinessException}
     */
    boolean invokeCount(int interfaceInfoId, int userId);
}
