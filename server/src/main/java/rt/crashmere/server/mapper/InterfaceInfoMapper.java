package rt.crashmere.server.mapper;

import rt.crashmere.server.model.domain.InterfaceInfo;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;

/**
 * 接口信息数据访问层（Mapper）
 *
 * <p>对应数据库表：{@code interface_info}（接口信息表）
 *
 * <p>通过继承 MyBatis Plus 的 {@link BaseMapper}，自动获得以下 CRUD 操作能力（无需编写 XML）：
 * <ul>
 *   <li>{@code insert(T entity)} / {@code insertBatchSomeColumn} - 插入</li>
 *   <li>{@code deleteById(id)} / {@code deleteBatchIds} / {@code delete(wrapper)} - 删除（逻辑删除）</li>
 *   <li>{@code updateById(entity)} / {@code update(entity, wrapper)} - 更新</li>
 *   <li>{@code selectById(id)} / {@code selectList(wrapper)} / {@code selectPage} - 查询</li>
 *   <li>{@code selectCount(wrapper)} - 统计</li>
 * </ul>
 *
 * <p>注意：由于实体类 {@link InterfaceInfo} 的 {@code isDelete} 字段标注了 {@code @TableLogic}，
 * 所有查询和删除操作会自动加上 {@code WHERE is_delete = 0} / 更新 {@code is_delete = 1} 的条件，
 * 实现透明的软删除。
 *
 * <p>该接口由 MyBatis Plus 在运行时生成代理实现类，通过 {@code @MapperScan} 注册为 Spring Bean，
 * 可直接通过 {@code @Resource} 或 {@code @Autowired} 注入使用。
 *
 * @author Lwh（MyBatis X 自动生成）
 * @see rt.crashmere.server.model.domain.InterfaceInfo
 */
public interface InterfaceInfoMapper extends BaseMapper<InterfaceInfo> {
    // 当前无自定义 SQL 方法，所有操作通过 BaseMapper 提供的方法完成
    // 如需复杂 SQL（如多表关联查询），可在此处声明方法并在对应的 XML 文件中编写 SQL
}
