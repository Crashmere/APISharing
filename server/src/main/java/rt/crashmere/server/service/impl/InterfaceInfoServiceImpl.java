package rt.crashmere.server.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apache.commons.lang3.StringUtils;
import org.apache.dubbo.config.annotation.DubboService;
import org.springframework.stereotype.Service;
import rt.crashmere.response.common.ErrorCode;
import rt.crashmere.response.exception.BusinessException;
import rt.crashmere.rpc.provider.InterfaceInfoProvider;
import rt.crashmere.server.mapper.InterfaceInfoMapper;
import rt.crashmere.server.model.domain.InterfaceInfo;
import rt.crashmere.server.service.InterfaceInfoService;

/**
 * 接口信息业务服务实现类
 *
 * <p>继承 {@link ServiceImpl} 获得 MyBatis Plus 的完整 CRUD 能力，
 * 同时实现 {@link InterfaceInfoProvider}（Dubbo RPC 接口）和 {@link InterfaceInfoService}（本地服务接口）。
 *
 * <p>注解说明：
 * <ul>
 *   <li>{@code @Service}：注册为 Spring Bean，支持本地依赖注入</li>
 *   <li>{@code @DubboService}：将此类暴露为 Dubbo 服务提供者，向 Nacos 注册，
 *       供网关通过 {@code @DubboReference} 远程调用 {@link InterfaceInfoProvider#getInterfaceIdByPath}</li>
 * </ul>
 *
 * @author Lwh（MyBatis X 自动生成并扩展）
 */
@Service
@DubboService
public class InterfaceInfoServiceImpl extends ServiceImpl<InterfaceInfoMapper, InterfaceInfo>
        implements InterfaceInfoProvider, InterfaceInfoService {

    /**
     * 校验接口信息的合法性
     *
     * <p>校验规则：
     * <ul>
     *   <li>接口信息对象不能为 null</li>
     *   <li>创建场景（{@code add=true}）：接口名称（name）不能为空</li>
     *   <li>任何场景：名称非空时长度不超过 50 字符</li>
     * </ul>
     *
     * @param interfaceInfo 待校验的接口信息实体
     * @param add           {@code true} 表示创建操作（严格校验），{@code false} 表示更新操作（宽松校验）
     * @throws BusinessException 参数不合法时抛出 PARAMS_ERROR
     */
    @Override
    public void validInterfaceInfo(InterfaceInfo interfaceInfo, boolean add) {
        if (interfaceInfo == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        String name = interfaceInfo.getName();
        // 创建时：名称为必填项，不能为空
        if (add) {
            if (StringUtils.isAnyBlank(name)) {
                throw new BusinessException(ErrorCode.PARAMS_ERROR);
            }
        }
        // 任何场景：名称存在时长度不能超过 50 字符
        if (StringUtils.isNotBlank(name) && name.length() > 50) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "名称过长");
        }
    }

    /**
     * 根据请求路径查询对应的接口 ID（Dubbo RPC 方法实现）
     *
     * <p>此方法是 {@link InterfaceInfoProvider} 接口的实现，供网关通过 Dubbo 远程调用。
     * 网关在收到 API 请求后，用请求路径查询此方法，验证该路径是否在平台中已注册。
     *
     * <p>查询逻辑：精确匹配 {@code interface_info} 表中的 {@code url} 字段
     * （软删除过滤由 MyBatis Plus 的 {@code @TableLogic} 自动处理）。
     *
     * @param path 请求路径，例如 {@code /api/user/username}
     * @return 对应接口的 ID（正整数）；路径为空或不存在时返回 {@code 0}
     */
    @Override
    public int getInterfaceIdByPath(String path) {
        if (StringUtils.isBlank(path)) {
            return 0;
        }
        // 精确匹配 url 字段
        QueryWrapper<InterfaceInfo> wrapper = new QueryWrapper<>();
        wrapper.eq("url", path);
        InterfaceInfo interfaceInfo = this.getOne(wrapper);
        if (interfaceInfo == null) {
            return 0;
        }
        return interfaceInfo.getId();
    }
}
