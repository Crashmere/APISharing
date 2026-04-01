package rt.crashmere.server.service;

import com.baomidou.mybatisplus.extension.service.IService;
import rt.crashmere.rpc.provider.UserInterfaceInfoProvider;
import rt.crashmere.server.model.domain.UserInterfaceInfo;

/**
 * 用户-接口调用关系业务服务接口
 *
 * <p>通过多重继承整合两套能力：
 * <ul>
 *   <li>{@link IService}{@code <UserInterfaceInfo>}：
 *       MyBatis Plus 提供的完整 CRUD 操作能力</li>
 *   <li>{@link UserInterfaceInfoProvider}：
 *       Dubbo RPC 服务契约（{@code invokeCount}），使同一实现类既可作为本地 Service
 *       又可作为 Dubbo 服务提供者，供网关在每次接口调用成功后远程递增调用次数</li>
 * </ul>
 *
 * <p>实现类：{@link rt.crashmere.server.service.impl.UserInterfaceInfoServiceImpl}，
 * 标注了 {@code @DubboService} 注解，向 Nacos 注册为 Dubbo 服务。
 *
 * @author Lwh（MyBatis X 自动生成并扩展）
 * @see rt.crashmere.server.service.impl.UserInterfaceInfoServiceImpl
 */
public interface UserInterfaceInfoService extends IService<UserInterfaceInfo>, UserInterfaceInfoProvider {

    /**
     * 校验用户-接口调用关系数据的合法性
     *
     * <p>在创建或更新关系记录前调用：
     * <ul>
     *   <li>当 {@code add=true}（创建场景）：userId 和 interfaceInfoId 必须为正整数</li>
     *   <li>任何场景：leftNum（剩余次数）不能小于 0</li>
     * </ul>
     * 校验失败时抛出 {@code BusinessException(PARAMS_ERROR)}。
     *
     * @param userInterfaceInfo 待校验的关系实体
     * @param add               是否为创建操作（true=创建，false=更新）
     * @throws rt.crashmere.response.exception.BusinessException 校验失败时抛出
     */
    void validUserInterfaceInfo(UserInterfaceInfo userInterfaceInfo, boolean add);

}
