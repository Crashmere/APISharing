package rt.crashmere.server.model.request.userInterfaceInfoRequest;

import lombok.Data;
import lombok.EqualsAndHashCode;
import rt.crashmere.server.model.request.PageRequest;

import java.io.Serializable;

/**
 * 用户-接口调用关系分页查询请求 DTO
 *
 * <p>用于 {@code GET /relation/list} 和 {@code GET /relation/list/page} 接口（仅管理员可调用），
 * 封装查询用户-接口调用关系列表时的过滤条件和分页/排序参数。
 *
 * <p>通过继承 {@link PageRequest} 获得分页能力。
 * 所有字段均使用精确匹配（等值查询），通常用于以下场景：
 * <ul>
 *   <li>查询某用户的所有接口调用记录（按 userId 过滤）</li>
 *   <li>查询某接口的所有用户调用记录（按 interfaceInfoId 过滤）</li>
 *   <li>查询还有剩余次数的记录（按 leftNum 过滤）</li>
 * </ul>
 *
 * @author Lwh
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class UserInterfaceInfoQueryRequest extends PageRequest implements Serializable {

    private static final long serialVersionUID = -6583400293488163107L;

    /** 记录主键 ID（精确匹配） */
    private Integer id;

    /** 调用用户 ID（精确匹配） */
    private Integer userId;

    /** 接口 ID（精确匹配） */
    private Integer interfaceInfoId;

    /** 总调用次数（精确匹配） */
    private Integer totalNum;

    /** 剩余调用次数（精确匹配） */
    private Integer leftNum;

    /**
     * 关系状态（0-正常，1-禁用，精确匹配）
     */
    private Integer status;

}
