package rt.crashmere.server.model.domain;

import com.baomidou.mybatisplus.annotation.*;

import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 接口信息实体类
 *
 * <p>对应数据库表：{@code interface_info}，存储平台上所有已注册的 API 接口元数据。
 * 每条记录代表平台管理的一个可调用接口，包含接口的地址、请求方式、参数描述及上线状态。
 *
 * <p>该实体在以下场景中使用：
 * <ul>
 *   <li>接口管理：管理员通过 {@code InterfaceInfoController} 进行增删改查、发布/下线</li>
 *   <li>网关鉴权：网关通过 Dubbo 调用 {@code InterfaceInfoServiceImpl#getInterfaceIdByPath}，
 *       根据请求路径查询此表，验证接口是否已注册</li>
 *   <li>调用统计：与 {@link UserInterfaceInfo} 表通过 {@code id} 关联，记录每个用户对每个接口的调用次数</li>
 * </ul>
 *
 * <p>MyBatis Plus 注解说明：
 * <ul>
 *   <li>{@code @TableName}：指定对应的数据库表名</li>
 *   <li>{@code @TableId(type = IdType.AUTO)}：主键自增策略，由数据库生成</li>
 *   <li>{@code @TableField}：指定字段与数据库列的映射关系（驼峰 → 下划线）</li>
 *   <li>{@code @TableLogic}：逻辑删除标记字段，{@code removeById} 时将此字段置为 1 而非物理删除</li>
 *   <li>{@code @TableField(exist = false)}：{@code serialVersionUID} 不是数据库字段，
 *       加此注解避免 MyBatis Plus 将其映射到 SQL 中</li>
 * </ul>
 *
 * @author Lwh（MyBatis X 自动生成）
 * @TableName interface_info
 */
@TableName(value = "interface_info")
@Data
public class InterfaceInfo implements Serializable {

    /**
     * 接口主键 ID，自增
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;

    /**
     * 接口名称（必填，长度不超过 50 字符）
     * <p>例如：获取用户名（JSON方式）
     */
    @TableField(value = "name")
    private String name;

    /**
     * 接口描述（可选）
     * <p>对接口功能、适用场景等的简要说明，支持分页查询时的模糊搜索
     */
    @TableField(value = "description")
    private String description;

    /**
     * 接口地址（请求路径）
     * <p>例如：{@code /api/user/username}
     * <p>网关通过此字段匹配接口是否存在（{@code WHERE url = ?}）
     */
    @TableField(value = "url")
    private String url;

    /**
     * 请求参数描述（JSON 格式字符串）
     * <p>描述该接口需要传入的参数名称、类型等信息，供前端展示
     * <p>例如：{@code [{"name": "username", "type": "string"}]}
     */
    @TableField(value = "request_params")
    private String requestParams;

    /**
     * 请求头描述（JSON 格式字符串）
     * <p>描述调用该接口时需要携带的 HTTP 请求头信息
     */
    @TableField(value = "request_header")
    private String requestHeader;

    /**
     * 响应头描述（JSON 格式字符串）
     * <p>描述接口响应中包含的 HTTP 响应头信息
     */
    @TableField(value = "response_header")
    private String responseHeader;

    /**
     * 接口状态：0-关闭（下线），1-开启（上线）
     * <p>对应 {@link rt.crashmere.server.model.enums.InterfaceInfoStatusEnum} 枚举值
     * <p>仅上线（status=1）的接口才能被用户正常调用
     */
    @TableField(value = "status")
    private Integer status;

    /**
     * HTTP 请求方法
     * <p>例如：{@code GET}、{@code POST}、{@code PUT}、{@code DELETE}
     */
    @TableField(value = "method")
    private String method;

    /**
     * 接口创建者的用户 ID
     * <p>关联 {@link User#getId()}，用于权限控制（仅创建者和管理员可修改/删除）
     */
    @TableField(value = "user_id")
    private Integer userId;

    /**
     * 记录创建时间（由数据库自动填充）
     */
    @TableField(value = "create_time")
    private LocalDateTime createTime;

    /**
     * 记录最后更新时间（由数据库自动更新）
     */
    @TableField(value = "update_time")
    private LocalDateTime updateTime;

    /**
     * 逻辑删除标记：0-未删除，1-已删除
     * <p>{@code @TableLogic} 使 MyBatis Plus 自动处理软删除逻辑：
     * 查询时自动过滤 {@code is_delete = 1} 的记录；
     * 删除时执行 {@code UPDATE SET is_delete = 1} 而非 {@code DELETE}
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
