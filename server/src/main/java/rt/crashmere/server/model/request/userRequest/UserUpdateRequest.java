package rt.crashmere.server.model.request.userRequest;

import lombok.Data;

import java.io.Serializable;

/**
 * 更新用户信息请求 DTO
 *
 * <p>用于 {@code POST /user/update} 接口，封装更新用户信息时需要传入的参数。
 * 必须包含 {@code id} 字段以定位要更新的用户记录。
 *
 * <p>所有字段均为可选，未传的字段不会覆盖原有数据
 * （MyBatis Plus {@code updateById} 默认忽略 null 字段）。
 *
 * <p>注意：此接口不对密码更新做加密处理，如果传入新密码将以明文存储。
 * 生产环境应将密码更新单独处理（加密后存储）。
 *
 * @author Lwh
 * @time 2023/01/24 17:23
 */
@Data
public class UserUpdateRequest implements Serializable {

    private static final long serialVersionUID = 3170170404170110631L;

    /**
     * 要更新的用户主键 ID（必须非 null）
     */
    private Integer id;

    /** 用户昵称 */
    private String userName;

    /** 用户账号（修改后需保证全局唯一） */
    private String userAccount;

    /** 用户头像 URL */
    private String userAvatar;

    /** 用户性别 */
    private Integer gender;

    /**
     * 用户角色：{@code "user"} 或 {@code "admin"}
     * <p>管理员可通过此接口提升/降级用户权限
     */
    private String userRole;

    /**
     * 用户密码（注意：当前实现直接存储，无加密处理，实际应补充加密逻辑）
     */
    private String userPassword;
}
