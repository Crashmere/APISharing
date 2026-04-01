package rt.crashmere.server.model.domain;

import com.baomidou.mybatisplus.annotation.*;

import java.io.Serializable;
import java.time.LocalDateTime;
import lombok.Data;

/**
 * 用户实体类
 *
 * <p>对应数据库表：{@code user}，存储平台所有注册用户的完整信息，
 * 包括账户凭证、个人信息、API 调用密钥及权限角色。
 *
 * <p>重要字段说明：
 * <ul>
 *   <li>{@code userPassword}：MD5 加盐（SALT="123"）后存储，原始密码不持久化</li>
 *   <li>{@code accessKey} / {@code secretKey}：用户注册时自动生成的 API 调用密钥对，
 *       用于 AK/SK 签名鉴权。accessKey 公开传输，secretKey 仅用于本地签名</li>
 *   <li>{@code userRole}：用户角色（{@code "user"} 或 {@code "admin"}），
 *       对应 {@link rt.crashmere.server.constant.UserConstant} 中的常量</li>
 * </ul>
 *
 * <p>安全注意事项：
 * <ul>
 *   <li>此实体包含 {@code userPassword}、{@code secretKey} 等敏感字段，
 *       不可直接返回给前端，需转换为 {@link rt.crashmere.server.model.VO.UserVO}</li>
 *   <li>Session 中存储的是完整 User 对象（含敏感字段），
 *       但通过 AOP 确保 Controller 层返回脱敏的 UserVO</li>
 * </ul>
 *
 * @author Lwh（MyBatis X 自动生成）
 * @TableName user
 */
@TableName(value = "user")
@Data
public class User implements Serializable {

    /**
     * 用户主键 ID，自增
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;

    /**
     * 用户昵称（展示名称，可重复）
     */
    @TableField(value = "user_name")
    private String userName;

    /**
     * 用户账号（登录名，全局唯一）
     * <p>数据库中有 {@code UNIQUE KEY} 约束，长度至少 4 位
     */
    @TableField(value = "user_account")
    private String userAccount;

    /**
     * 用户密码（MD5 加盐后的密文，不存储明文）
     * <p>加密方式：MD5("123" + 原始密码)，SALT = "123"
     * <p>该字段不应出现在任何响应体中，仅用于登录验证
     */
    @TableField(value = "user_password")
    private String userPassword;

    /**
     * 用户头像 URL
     * <p>指向头像图片的地址，可为空（使用默认头像）
     */
    @TableField(value = "user_avatar")
    private String userAvatar;

    /**
     * 用户性别：0-未知，1-男，2-女（具体编码视前端约定）
     */
    @TableField(value = "user_gender")
    private Integer userGender;

    /**
     * 用户角色：{@code "user"}（普通用户）或 {@code "admin"}（管理员）
     * <p>对应 {@link rt.crashmere.server.constant.UserConstant#DEFAULT_ROLE} 和
     * {@link rt.crashmere.server.constant.UserConstant#ADMIN_ROLE}
     */
    @TableField(value = "user_role")
    private String userRole;

    /**
     * API 调用公钥（Access Key）
     * <p>注册时由系统自动生成：MD5(SALT + userAccount + 5位随机数)
     * <p>可公开，用于标识调用者身份，在请求头中明文传输
     */
    @TableField(value = "access_key")
    private String accessKey;

    /**
     * API 调用私钥（Secret Key）
     * <p>注册时由系统自动生成：MD5(SALT + userAccount + 8位随机数)
     * <p>严格保密，仅用于本地生成签名，不可在网络中传输
     * <p>该字段不应出现在任何响应体中（UserVO 中无此字段）
     */
    @TableField(value = "secret_key")
    private String secretKey;

    /**
     * 记录创建时间（用户注册时间，由数据库自动填充）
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
     * <p>{@code @TableLogic} 使 MyBatis Plus 自动处理软删除：
     * 查询时自动过滤已删除用户；删除时仅将此字段置 1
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
