package rt.crashmere.server.mapper;

import rt.crashmere.server.model.domain.User;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

/**
 * 用户数据访问层（Mapper）
 *
 * <p>对应数据库表：{@code user}（用户表）
 *
 * <p>通过继承 MyBatis Plus 的 {@link BaseMapper}，自动获得完整的 CRUD 操作能力。
 * 结合 {@link User#isDelete} 字段的 {@code @TableLogic} 注解，
 * 所有操作均支持软删除（逻辑删除）。
 *
 * <p>常用查询场景（通过 {@code QueryWrapper} 动态构建 SQL）：
 * <ul>
 *   <li>根据账号查询用户（注册时检查账号唯一性、登录时验证账密）</li>
 *   <li>根据 access_key 查询用户（AK/SK 鉴权、调用计数）</li>
 * </ul>
 *
 * <p>该接口由 MyBatis Plus 在运行时生成代理实现类，通过 {@code @MapperScan} 注册为 Spring Bean，
 * 在 {@code UserServiceImpl} 中通过 {@code @Resource} 注入使用。
 *
 * @author Lwh（MyBatis X 自动生成）
 * @see rt.crashmere.server.model.domain.User
 */
public interface UserMapper extends BaseMapper<User> {
    // 当前无自定义 SQL 方法，所有查询通过 QueryWrapper / LambdaQueryWrapper 动态构建
}
