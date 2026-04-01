package rt.crashmere.server.model.VO;

import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 用户视图对象（脱敏后的用户信息）
 *
 * <p>VO（View Object）是专为前端展示设计的数据传输对象，
 * 相较于完整的 {@link rt.crashmere.server.model.domain.User} 实体，
 * 本类刻意移除了以下敏感字段，保证用户隐私安全：
 * <ul>
 *   <li>{@code userPassword}（用户密码 MD5 密文）</li>
 *   <li>{@code accessKey}（API 公钥，避免泄露后被冒用）</li>
 *   <li>{@code secretKey}（API 私钥，绝对不可暴露）</li>
 *   <li>{@code isDelete}（逻辑删除标记，前端无需知道）</li>
 * </ul>
 *
 * <p>使用场景：
 * <ul>
 *   <li>{@code UserController#userLogin}：登录成功后返回脱敏用户信息</li>
 *   <li>{@code UserController#getLoginUser}：获取当前登录用户信息</li>
 *   <li>{@code UserController#listUser} / {@code listUserByPage}：用户列表查询</li>
 * </ul>
 *
 * <p>转换方式：通常使用 {@code BeanUtils.copyProperties(user, userVO)} 完成字段拷贝，
 * VO 中不存在的字段（敏感字段）会被自动忽略。
 *
 * @author Lwh
 * @time 2023/01/24 17:12
 */
@Data
public class UserVO implements Serializable {

    private static final long serialVersionUID = 724403237512571068L;

    /**
     * 用户 ID
     */
    private Long id;

    /**
     * 用户昵称（展示名）
     */
    private String userName;

    /**
     * 用户账号（登录名）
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
     * 用户角色：{@code "user"}（普通用户）或 {@code "admin"}（管理员）
     * <p>前端可根据此字段控制页面元素的显隐（如管理员按钮）
     */
    private String userRole;

    /**
     * 账户创建时间（注册时间）
     */
    private LocalDateTime createTime;

    /**
     * 信息最后更新时间
     */
    private LocalDateTime updateTime;
}
