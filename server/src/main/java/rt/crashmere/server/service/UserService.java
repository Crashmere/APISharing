package rt.crashmere.server.service;

import com.baomidou.mybatisplus.extension.service.IService;
import rt.crashmere.rpc.provider.UserProvider;
import rt.crashmere.server.model.domain.User;

import javax.servlet.http.HttpServletRequest;

/**
 * 用户业务服务接口
 *
 * <p>通过多重继承整合三套能力：
 * <ul>
 *   <li>{@link IService}{@code <User>}：
 *       MyBatis Plus 提供的完整 CRUD 操作能力</li>
 *   <li>{@link UserProvider}：
 *       Dubbo RPC 服务契约（{@code getSecretKey}、{@code getUserIdByAccessKey}），
 *       使同一实现类既可作为本地 Service 又可作为 Dubbo 服务提供者，
 *       供网关远程调用完成 AK/SK 鉴权</li>
 *   <li>本接口定义的用户特有业务方法</li>
 * </ul>
 *
 * <p>实现类：{@link rt.crashmere.server.service.impl.UserServiceImpl}，
 * 标注了 {@code @DubboService} 注解，向 Nacos 注册为 Dubbo 服务。
 *
 * @author Lwh（MyBatis X 自动生成并扩展）
 * @see rt.crashmere.server.service.impl.UserServiceImpl
 */
public interface UserService extends IService<User>, UserProvider {

    /**
     * 用户注册
     *
     * <p>完整注册流程：参数校验 → 账号唯一性检查（synchronized 加锁防并发重复）
     * → MD5 加盐加密密码 → 自动生成 AK/SK → 写入数据库
     *
     * @param userAccount   用户账号（至少 4 位，全平台唯一）
     * @param userPassword  用户密码（至少 8 位，明文传入，服务端加密存储）
     * @param checkPassword 确认密码（必须与 userPassword 一致）
     * @return 新用户的 ID
     * @throws rt.crashmere.response.exception.BusinessException 参数不合法或账号已存在
     */
    int userRegister(String userAccount, String userPassword, String checkPassword);

    /**
     * 用户登录
     *
     * <p>登录流程：参数校验 → MD5 加盐加密 → 数据库查询验证账密 → 存入 Session
     *
     * @param userAccount  用户账号
     * @param userPassword 用户密码（明文，服务端加密后与数据库对比）
     * @param request      HTTP 请求，用于将登录状态写入 Session
     * @return 完整的用户实体（含敏感字段，Controller 层应转为 UserVO 后返回）
     * @throws rt.crashmere.response.exception.BusinessException 账号或密码错误
     */
    User userLogin(String userAccount, String userPassword, HttpServletRequest request);

    /**
     * 获取当前已登录的用户信息
     *
     * <p>从 Session 中读取 {@code userLoginState} 键获取用户 ID，
     * 再从数据库查询最新的用户信息（保证数据实时性，避免 Session 中的数据过期）。
     *
     * @param request HTTP 请求，用于读取 Session
     * @return 当前登录用户的完整实体
     * @throws rt.crashmere.response.exception.BusinessException 用户未登录（NO_LOGIN）
     */
    User getLoginUser(HttpServletRequest request);

    /**
     * 判断当前请求用户是否不是管理员
     *
     * <p>从 Session 中获取当前用户的角色信息，判断其是否具备管理员权限。
     * 方法名为"isNotAdmin"（负向语义），使得调用处代码可读性更高：
     * {@code if (userService.isNotAdmin(request)) { throw new BusinessException(NO_AUTH); }}
     *
     * @param request HTTP 请求，用于读取 Session
     * @return {@code true} 表示不是管理员；{@code false} 表示是管理员
     */
    boolean isNotAdmin(HttpServletRequest request);

    /**
     * 用户注销（退出登录）
     *
     * <p>清除 Session 中的登录状态，使当前会话的登录凭证失效。
     *
     * @param request HTTP 请求，用于清除 Session
     * @return {@code true} 表示注销成功
     * @throws rt.crashmere.response.exception.BusinessException 用户未登录（OPERATION_ERROR）
     */
    boolean userLogout(HttpServletRequest request);

}
