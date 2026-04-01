package rt.crashmere.server.model.request.userRequest;

import lombok.Data;

import java.io.Serializable;

/**
 * 用户注册请求 DTO
 *
 * <p>用于 {@code POST /user/register} 接口，封装新用户注册时提交的账号和密码信息。
 *
 * <p>注册流程（对应 {@code UserServiceImpl#userRegister}）：
 * <ol>
 *   <li>校验三个字段均非空</li>
 *   <li>账号长度 >= 4 位</li>
 *   <li>密码和确认密码长度均 >= 8 位</li>
 *   <li>密码与确认密码必须一致</li>
 *   <li>账号唯一性检查（数据库层面加锁）</li>
 *   <li>密码 MD5 加盐加密后存储</li>
 *   <li>自动生成 accessKey 和 secretKey</li>
 * </ol>
 *
 * @author Lwh
 * @time 2023/01/24 17:07
 */
@Data
public class UserRegisterRequest implements Serializable {

    private static final long serialVersionUID = 8408544249540550937L;

    /**
     * 用户账号（登录名，至少 4 位，全平台唯一）
     */
    private String userAccount;

    /**
     * 用户密码（明文，至少 8 位，服务端加盐加密后存储）
     */
    private String userPassword;

    /**
     * 确认密码（必须与 userPassword 完全一致，防止用户输入错误）
     */
    private String checkPassword;
}
