package rt.crashmere.server.model.request.userRequest;

import lombok.Data;

import java.io.Serializable;

/**
 * 管理员创建用户请求 DTO
 *
 * <p>用于 {@code POST /user/add} 接口（管理员操作），封装直接创建用户账户所需的参数。
 *
 * <p>与用户自主注册（{@link UserRegisterRequest}）的区别：
 * <ul>
 *   <li>可以直接指定角色（{@code userRole}），普通注册默认为 {@code "user"}</li>
 *   <li>不需要确认密码（{@code checkPassword}）</li>
 *   <li>注意：此接口不会执行密码 MD5 加盐加密和 AK/SK 自动生成逻辑，
 *       密码将以明文形式存储（实际项目中应补充加密逻辑）</li>
 * </ul>
 *
 * @author Lwh
 * @time 2023/01/24 17:19
 */
@Data
public class UserAddRequest implements Serializable {

    private static final long serialVersionUID = -3210754620773590596L;

    /**
     * 用户昵称（展示名称）
     */
    private String userName;

    /**
     * 用户账号（登录名，应保证唯一）
     */
    private String userAccount;

    /**
     * 用户头像 URL
     */
    private String userAvatar;

    /**
     * 用户性别
     */
    private Integer gender;

    /**
     * 用户角色：{@code "user"} 或 {@code "admin"}
     * <p>管理员可在创建时直接指定角色，普通注册只能获得 "user" 角色
     */
    private String userRole;

    /**
     * 用户密码（注意：当前实现直接存储，无加密处理）
     */
    private String userPassword;
}
