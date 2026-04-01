package rt.crashmere.server.service;

import com.baomidou.mybatisplus.extension.service.IService;
import rt.crashmere.rpc.provider.InterfaceInfoProvider;
import rt.crashmere.server.model.domain.InterfaceInfo;

/**
 * 接口信息业务服务接口
 *
 * <p>通过多重继承整合两套能力：
 * <ul>
 *   <li>{@link IService}{@code <InterfaceInfo>}：
 *       MyBatis Plus 提供的完整 CRUD 操作能力（save、removeById、updateById、getById、list、page 等）</li>
 *   <li>{@link InterfaceInfoProvider}：
 *       Dubbo RPC 服务契约（{@code getInterfaceIdByPath}），使同一实现类既可作为本地 Service
 *       又可作为 Dubbo 服务提供者，避免代码重复</li>
 * </ul>
 *
 * <p>实现类：{@link rt.crashmere.server.service.impl.InterfaceInfoServiceImpl}，
 * 标注了 {@code @DubboService} 注解，向 Nacos 注册为 Dubbo 服务供网关远程调用。
 *
 * @author Lwh（MyBatis X 自动生成并扩展）
 * @see rt.crashmere.server.service.impl.InterfaceInfoServiceImpl
 */
public interface InterfaceInfoService extends IService<InterfaceInfo>, InterfaceInfoProvider {

    /**
     * 校验接口信息的合法性
     *
     * <p>在创建或更新接口信息前调用，检查必填字段和格式约束：
     * <ul>
     *   <li>当 {@code add=true}（创建场景）：接口名称（name）不能为空</li>
     *   <li>任何场景：名称长度不超过 50 字符</li>
     * </ul>
     * 校验失败时抛出 {@code BusinessException(PARAMS_ERROR)}。
     *
     * @param interfaceInfo 待校验的接口信息实体
     * @param add           是否为创建操作（true=创建，false=更新）
     * @throws rt.crashmere.response.exception.BusinessException 校验失败时抛出
     */
    void validInterfaceInfo(InterfaceInfo interfaceInfo, boolean add);

}
