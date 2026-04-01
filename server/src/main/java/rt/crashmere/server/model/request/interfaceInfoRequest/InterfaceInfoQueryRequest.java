package rt.crashmere.server.model.request.interfaceInfoRequest;

import lombok.Data;
import lombok.EqualsAndHashCode;
import rt.crashmere.server.model.request.PageRequest;

import java.io.Serializable;

/**
 * 接口信息分页查询请求 DTO
 *
 * <p>用于 {@code GET /interface/list} 和 {@code GET /interface/list/page} 接口，
 * 封装查询接口列表时的过滤条件和分页/排序参数。
 *
 * <p>通过继承 {@link PageRequest} 获得分页能力（current、pageSize、sortField、sortOrder）。
 * 此类中的字段作为额外的查询过滤条件：
 * <ul>
 *   <li>大多数字段使用精确匹配（{@code WHERE field = ?}）</li>
 *   <li>{@code description} 字段使用模糊匹配（{@code WHERE description LIKE '%?%'}），
 *       在 Controller 层特殊处理</li>
 * </ul>
 *
 * <p>{@code @EqualsAndHashCode(callSuper = true)}：
 * 确保 equals/hashCode 计算时包含父类 {@link PageRequest} 的字段
 *
 * @author Lwh
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class InterfaceInfoQueryRequest extends PageRequest implements Serializable {

    private static final long serialVersionUID = -571019057773359616L;

    /** 接口 ID（精确匹配） */
    private Integer id;

    /** 接口名称（精确匹配） */
    private String name;

    /**
     * 接口描述（模糊匹配）
     * <p>Controller 层会将此字段提取后单独构建 LIKE 条件，
     * 不使用 QueryWrapper 的等值匹配
     */
    private String description;

    /** 接口请求路径（精确匹配） */
    private String url;

    /** 请求头描述（精确匹配） */
    private String requestHeader;

    /** 响应头描述（精确匹配） */
    private String responseHeader;

    /** 接口状态（0-下线，1-上线，精确匹配） */
    private Integer status;

    /** HTTP 请求方法（如 GET、POST，精确匹配） */
    private String method;

    /** 接口创建者用户 ID（精确匹配） */
    private Long userId;

}
