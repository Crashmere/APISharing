package rt.crashmere.server.model.request.userRequest;

import lombok.Data;

import java.io.Serializable;

/**
 * 用户登录请求 DTO
 *
 * <p>用于 {@code POST /user/login} 接口，封装用户登录时提交的账号和密码。
 *
 * <p>安全说明：密码在前端应以明文提交（依赖 HTTPS 传输加密），
 * 服务端会对其进行 MD5 加盐后再与数据库中的密文比对。
 *
 * @author Lwh
 * @time 2023/01/24 17:11
 */
@Data
public class UserLoginRequest implements Serializable {

    private static final long serialVersionUID = -7859468032089045249L;

    /**
     * 用户账号（登录名，至少 4 位）
     */
    private String userAccount;

    /**
     * 用户密码（明文，至少 8 位，服务端加盐加密后比对）
     */
    private String userPassword;
}
