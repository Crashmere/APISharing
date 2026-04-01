package rt.crashmere.server.constant;

/**
 * 用户模块相关常量接口
 *
 * <p>集中定义用户模块中使用的魔法字符串和数值常量，避免硬编码分散在代码各处，
 * 便于统一维护和修改。
 *
 * <p>主要涵盖：
 * <ul>
 *   <li>Session 存储键名</li>
 *   <li>系统内置用户 ID</li>
 *   <li>用户角色枚举值</li>
 * </ul>
 *
 * @see rt.crashmere.server.model.domain.User#getUserRole()
 * @see rt.crashmere.server.annotation.AuthCheck
 */
public interface UserConstant {

    /**
     * 用户登录状态在 Session 中的存储键名
     *
     * <p>用户登录成功后，{@code UserServiceImpl#userLogin} 会将完整的 {@code User} 对象
     * 以此键名存入 HttpSession（底层由 Spring Session + Redis 实现持久化）。
     * 后续 {@code getLoginUser} 等方法通过此键名从 Session 中读取当前登录用户。
     */
    String USER_LOGIN_STATE = "userLoginState";

    /**
     * 系统用户 ID（虚拟用户）
     *
     * <p>ID 为 0 表示系统级别的虚拟用户，不对应数据库中的真实记录，
     * 可用于系统自动化操作的操作人标识（如定时任务触发的数据变更）。
     */
    long SYSTEM_USER_ID = 0;

    // region 用户角色常量

    /**
     * 普通用户角色标识
     *
     * <p>用户注册后默认分配此角色，对应 {@code user} 表中 {@code user_role} 字段的值。
     * 普通用户可以浏览接口、申请调用权限，但不能管理接口或用户。
     */
    String DEFAULT_ROLE = "user";

    /**
     * 管理员角色标识
     *
     * <p>拥有平台最高权限，可以发布/下线接口、管理用户信息等敏感操作。
     * 需要 {@link AuthCheck#mustRole()} 为 {@code "admin"} 的接口只允许此角色访问。
     */
    String ADMIN_ROLE = "admin";

    // endregion
}
