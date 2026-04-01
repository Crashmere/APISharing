package rt.crashmere.server.model.domain;

import com.baomidou.mybatisplus.annotation.*;

import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 用户-接口调用关系实体类
 *
 * <p>对应数据库表：{@code user_interface_info}，记录用户与接口之间的调用关系和配额信息。
 * 该表是平台实现 API 调用次数限制和统计的核心数据表。
 *
 * <p>业务语义：
 * <ul>
 *   <li>一条记录表示"用户 X 对接口 Y 拥有调用权限，总配额为 totalNum 次，还剩 leftNum 次"</li>
 *   <li>每次接口调用成功后，网关通过 Dubbo 调用 {@code UserInterfaceInfoServiceImpl#invokeCount}，
 *       将对应记录的 {@code left_num} 减 1</li>
 *   <li>当 {@code left_num} 耗尽或 {@code status = 1}（禁用）时，应拒绝该用户调用该接口
 *       （当前实现中此逻辑尚未完全落地，invokeCount 中注释了 leftNum > 0 的校验）</li>
 * </ul>
 *
 * <p>与其他表的关联：
 * <ul>
 *   <li>{@code userId} → {@link User#getId()} - 标识调用者</li>
 *   <li>{@code interfaceInfoId} → {@link InterfaceInfo#getId()} - 标识被调用的接口</li>
 * </ul>
 *
 * @author Lwh（MyBatis X 自动生成）
 * @TableName user_interface_info
 */
@TableName(value = "user_interface_info")
@Data
public class UserInterfaceInfo implements Serializable {

    /**
     * 主键 ID，自增
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;

    /**
     * 调用用户 ID
     * <p>关联 {@link User#getId()}，标识哪个用户拥有该接口的调用配额
     */
    @TableField(value = "user_id")
    private Integer userId;

    /**
     * 接口 ID
     * <p>关联 {@link InterfaceInfo#getId()}，标识该配额对应的接口
     */
    @TableField(value = "interface_info_id")
    private Integer interfaceInfoId;

    /**
     * 总调用次数（配额上限）
     * <p>管理员在分配权限时设置，表示该用户对该接口的最大调用次数
     */
    @TableField(value = "total_num")
    private Integer totalNum;

    /**
     * 剩余调用次数
     * <p>初始值等于 totalNum，每次成功调用后由网关触发 Dubbo 调用减 1。
     * 值不能小于 0（validUserInterfaceInfo 中有校验）
     */
    @TableField(value = "left_num")
    private Integer leftNum;

    /**
     * 关系状态：0-正常（可调用），1-禁用（禁止调用）
     * <p>管理员可通过更新此字段临时禁止某用户对某接口的访问
     */
    @TableField(value = "status")
    private Integer status;

    /**
     * 记录创建时间（关系建立时间）
     */
    @TableField(value = "create_time")
    private LocalDateTime createTime;

    /**
     * 记录最后更新时间（每次调用计数后自动更新）
     */
    @TableField(value = "update_time")
    private LocalDateTime updateTime;

    /**
     * 逻辑删除标记：0-未删除，1-已删除
     * <p>软删除后该用户对该接口的配额记录不再生效
     */
    @TableField(value = "is_delete")
    @TableLogic
    private Integer isDelete;

    /**
     * 序列化版本号（不映射到数据库）
     */
    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}
