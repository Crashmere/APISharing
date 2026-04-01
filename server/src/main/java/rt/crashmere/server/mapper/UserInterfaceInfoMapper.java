package rt.crashmere.server.mapper;

import rt.crashmere.server.model.domain.UserInterfaceInfo;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

/**
 * 用户-接口调用关系数据访问层（Mapper）
 *
 * <p>对应数据库表：{@code user_interface_info}（用户调用接口关系表）
 *
 * <p>通过继承 MyBatis Plus 的 {@link BaseMapper}，自动获得完整的 CRUD 操作能力。
 * 结合 {@link UserInterfaceInfo#isDelete} 字段的 {@code @TableLogic} 注解，
 * 所有操作均支持软删除。
 *
 * <p>重要业务场景：
 * <ul>
 *   <li>调用次数统计：在 {@code UserInterfaceInfoServiceImpl#invokeCount} 中，
 *       通过 {@code UpdateWrapper} 更新此表的 {@code left_num} 字段，
 *       底层 SQL 由 MyBatis Plus 动态生成并由本 Mapper 执行</li>
 * </ul>
 *
 * <p>该接口由 MyBatis Plus 在运行时生成代理实现类，通过 {@code @MapperScan} 注册为 Spring Bean。
 *
 * @author Lwh（MyBatis X 自动生成）
 * @see rt.crashmere.server.model.domain.UserInterfaceInfo
 */
public interface UserInterfaceInfoMapper extends BaseMapper<UserInterfaceInfo> {
    // 当前无自定义 SQL 方法，调用次数更新等复杂操作通过 UpdateWrapper 动态构建 SQL 实现
}
