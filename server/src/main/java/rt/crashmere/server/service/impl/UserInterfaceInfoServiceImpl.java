package rt.crashmere.server.service.impl;

import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apache.dubbo.config.annotation.DubboService;
import org.springframework.stereotype.Service;
import rt.crashmere.response.common.ErrorCode;
import rt.crashmere.response.exception.BusinessException;
import rt.crashmere.rpc.provider.UserInterfaceInfoProvider;
import rt.crashmere.server.mapper.UserInterfaceInfoMapper;
import rt.crashmere.server.model.domain.UserInterfaceInfo;
import rt.crashmere.server.service.UserInterfaceInfoService;

/**
 * 用户-接口调用关系业务服务实现类
 *
 * <p>继承 {@link ServiceImpl} 获得 MyBatis Plus 的完整 CRUD 能力，
 * 同时实现 {@link UserInterfaceInfoProvider}（Dubbo RPC 接口）和 {@link UserInterfaceInfoService}（本地服务接口）。
 *
 * <p>注解说明：
 * <ul>
 *   <li>{@code @Service}：注册为 Spring Bean</li>
 *   <li>{@code @DubboService}：暴露为 Dubbo 服务提供者，向 Nacos 注册，
 *       供网关通过 {@code @DubboReference} 远程调用 {@link UserInterfaceInfoProvider#invokeCount}</li>
 * </ul>
 *
 * @author Lwh（MyBatis X 自动生成并扩展）
 */
@Service
@DubboService
public class UserInterfaceInfoServiceImpl extends ServiceImpl<UserInterfaceInfoMapper, UserInterfaceInfo>
        implements UserInterfaceInfoProvider, UserInterfaceInfoService {

    /**
     * 校验用户-接口调用关系数据的合法性
     *
     * <p>校验规则：
     * <ul>
     *   <li>实体对象不能为 null</li>
     *   <li>创建场景（{@code add=true}）：userId 和 interfaceInfoId 必须为正整数</li>
     *   <li>任何场景：leftNum 不能为负数（剩余次数不能为负）</li>
     * </ul>
     *
     * @param userInterfaceInfo 待校验的关系实体
     * @param add               {@code true} 表示创建，{@code false} 表示更新
     * @throws BusinessException 校验失败时抛出 PARAMS_ERROR
     */
    @Override
    public void validUserInterfaceInfo(UserInterfaceInfo userInterfaceInfo, boolean add) {
        if (userInterfaceInfo == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        // 创建时：userId 和 interfaceInfoId 必须有效（> 0）
        if (add) {
            if (userInterfaceInfo.getInterfaceInfoId() <= 0 || userInterfaceInfo.getUserId() <= 0) {
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "接口或用户不存在");
            }
        }
        // 任何场景：剩余次数不能为负数
        if (userInterfaceInfo.getLeftNum() < 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "剩余次数不能小于 0");
        }
    }

    /**
     * 统计接口调用次数（网关调用成功后触发）（Dubbo RPC 方法实现）
     *
     * <p>此方法是 {@link UserInterfaceInfoProvider#invokeCount} 的实现，
     * 由网关在每次接口响应成功（HTTP 200）后通过 Dubbo 远程调用。
     *
     * <p>当前 SQL 实现（{@code left_num = left_num - 1, left_num = left_num + 1}）：
     * <ul>
     *   <li>注意：当前的 SQL 语句先减 1 再加 1，等同于不做任何变化（可能是占位或调试代码）</li>
     *   <li>正确的实现应为：{@code left_num = left_num - 1}（仅减 1）</li>
     *   <li>原本注释掉的 {@code updateWrapper.gt("leftNum", 0)} 应取消注释，
     *       以防止 leftNum 被减为负数</li>
     * </ul>
     *
     * @param interfaceInfoId 被调用接口的 ID
     * @param userId          发起调用的用户 ID
     * @return {@code true} 表示更新成功
     * @throws BusinessException 参数无效（PARAMS_ERROR）或更新失败（OPERATION_ERROR）
     */
    @Override
    public boolean invokeCount(int interfaceInfoId, int userId) {
        // 参数基本校验
        if (interfaceInfoId <= 0 || userId <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        // 构建 UpdateWrapper，定位到指定用户对指定接口的关系记录
        UpdateWrapper<UserInterfaceInfo> updateWrapper = new UpdateWrapper<>();
        updateWrapper.eq("interface_info_id", interfaceInfoId);
        updateWrapper.eq("user_id", userId);

        // TODO: 应取消以下注释以启用剩余次数的保护（防止 leftNum 减为负数）
        // updateWrapper.gt("leftNum", 0);

        // 注意：当前 SQL 先减 1 后加 1，实际上不改变 left_num 值（可能是占位代码，待修复）
        // 正确逻辑应为：updateWrapper.setSql("left_num = left_num - 1, total_num = total_num + 1");
        updateWrapper.setSql("left_num = left_num - 1, left_num = left_num + 1");
        boolean result = this.update(updateWrapper);
        if (!result) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR);
        }
        return true;
    }

}
