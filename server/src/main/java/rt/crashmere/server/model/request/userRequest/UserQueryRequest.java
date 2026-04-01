package rt.crashmere.server.model.request.userRequest;

import lombok.Data;
import lombok.EqualsAndHashCode;
import rt.crashmere.server.model.request.PageRequest;

import java.io.Serializable;
import java.util.Date;

/**
 * 用户分页查询请求 DTO
 *
 * <p>用于 {@code GET /user/list} 和 {@code GET /user/list/page} 接口，
 * 封装查询用户列表时的过滤条件和分页/排序参数。
 *
 * <p>通过继承 {@link PageRequest} 获得分页能力。
 * 所有字段均使用精确匹配（等值查询），可组合使用实现多条件过滤。
 *
 * <p>{@code @EqualsAndHashCode(callSuper = true)}：
 * 确保 equals/hashCode 包含父类 {@link PageRequest} 的字段
 *
 * @author Lwh
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class UserQueryRequest extends PageRequest implements Serializable {

    private static final long serialVersionUID = -5530518569938105383L;

    /** 用户 ID（精确匹配） */
    private Integer id;

    /** 用户昵称（精确匹配） */
    private String userName;

    /** 用户账号（精确匹配） */
    private String userAccount;

    /** 用户头像 URL（精确匹配） */
    private String userAvatar;

    /** 用户性别（精确匹配） */
    private Integer gender;

    /**
     * 用户角色（精确匹配）
     * <p>有效值：{@code "user"}（普通用户）或 {@code "admin"}（管理员）
     */
    private String userRole;

    /**
     * 账号创建时间（精确匹配，Date 类型用于与前端传参格式兼容）
     */
    private Date createTime;

    /**
     * 信息更新时间（精确匹配）
     */
    private Date updateTime;

}
