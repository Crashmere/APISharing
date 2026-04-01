package rt.crashmere.server.service.impl;

import cn.hutool.core.util.RandomUtil;
import cn.hutool.crypto.digest.DigestUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.dubbo.config.annotation.DubboService;
import org.springframework.stereotype.Service;
import org.springframework.util.DigestUtils;
import rt.crashmere.response.common.ErrorCode;
import rt.crashmere.response.exception.BusinessException;
import rt.crashmere.rpc.provider.UserProvider;
import rt.crashmere.server.mapper.UserMapper;
import rt.crashmere.server.model.domain.User;
import rt.crashmere.server.service.UserService;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;

import static rt.crashmere.server.constant.UserConstant.ADMIN_ROLE;
import static rt.crashmere.server.constant.UserConstant.USER_LOGIN_STATE;

/**
 * 用户业务服务实现类
 *
 * <p>继承 {@link ServiceImpl} 获得 MyBatis Plus 的完整 CRUD 能力，
 * 同时实现 {@link UserProvider}（Dubbo RPC 接口）和 {@link UserService}（本地服务接口）。
 *
 * <p>注解说明：
 * <ul>
 *   <li>{@code @Service}：注册为 Spring Bean</li>
 *   <li>{@code @Slf4j}：注入 Lombok 日志对象</li>
 *   <li>{@code @DubboService}：暴露为 Dubbo 服务提供者，向 Nacos 注册，
 *       供网关通过 {@code @DubboReference} 远程调用 {@link UserProvider} 中定义的方法</li>
 * </ul>
 *
 * @author Lwh（MyBatis X 自动生成并扩展）
 */
@Service
@Slf4j
@DubboService
public class UserServiceImpl extends ServiceImpl<UserMapper, User>
        implements UserProvider, UserService {

    /**
     * 注入 UserMapper，用于需要直接操作 Mapper 的场景
     * <p>通常直接通过继承自 ServiceImpl 的 this.baseMapper 操作，
     * 此处显式注入是因为部分方法需要调用 {@code selectCount} 等特定方法
     */
    @Resource
    private UserMapper userMapper;

    /**
     * 密码加密盐值
     * <p>与用户密码拼接后再做 MD5，防止彩虹表攻击。
     * 注意：生产环境应使用更安全的盐值（随机生成并存储），
     * 当前使用固定盐值降低了安全性。
     */
    private static final String SALT = "123";

    /**
     * 用户注册
     *
     * <p>完整流程：
     * <ol>
     *   <li>参数非空校验</li>
     *   <li>账号长度 >= 4 位校验</li>
     *   <li>密码和确认密码长度 >= 8 位校验</li>
     *   <li>密码与确认密码一致性校验</li>
     *   <li>账号唯一性校验（使用 synchronized 锁定账号字符串，防止并发注册相同账号）</li>
     *   <li>密码 MD5 加盐加密</li>
     *   <li>生成 accessKey：MD5(SALT + 账号 + 5位随机数)</li>
     *   <li>生成 secretKey：MD5(SALT + 账号 + 8位随机数)</li>
     *   <li>写入数据库</li>
     * </ol>
     *
     * @param userAccount   账号（>= 4位）
     * @param userPassword  密码（>= 8位）
     * @param checkPassword 确认密码（必须与 userPassword 相同）
     * @return 新用户 ID
     */
    @Override
    public int userRegister(String userAccount, String userPassword, String checkPassword) {
        // 1. 基本参数校验
        if (StringUtils.isAnyBlank(userAccount, userPassword, checkPassword)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "参数为空");
        }
        if (userAccount.length() < 4) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户账号过短");
        }
        if (userPassword.length() < 8 || checkPassword.length() < 8) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户密码过短");
        }
        // 密码和确认密码必须一致
        if (!userPassword.equals(checkPassword)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "两次输入的密码不一致");
        }

        // 2. 账号唯一性校验（同步块防止并发注册相同账号）
        // 使用 String.intern() 确保相同账号字符串共享锁对象，不同账号不会互相阻塞
        synchronized (userAccount.intern()) {
            QueryWrapper<User> queryWrapper = new QueryWrapper<>();
            queryWrapper.eq("user_account", userAccount);
            long count = userMapper.selectCount(queryWrapper);
            if (count > 0) {
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "账号重复");
            }

            // 3. 密码 MD5 加盐加密（Spring 的 DigestUtils）
            String encryptPassword = DigestUtils.md5DigestAsHex((SALT + userPassword).getBytes());

            // 4. 生成 AK/SK 密钥对（Hutool 的 DigestUtil 和 RandomUtil）
            // accessKey：公钥，用 5位随机数增加唯一性
            String accessKey = DigestUtil.md5Hex(SALT + userAccount + RandomUtil.randomNumbers(5));
            // secretKey：私钥，用 8位随机数增加安全性
            String secretKey = DigestUtil.md5Hex(SALT + userAccount + RandomUtil.randomNumbers(8));

            // 5. 构建用户实体并写入数据库
            User user = new User();
            user.setUserAccount(userAccount);
            user.setUserPassword(encryptPassword);
            user.setAccessKey(accessKey);
            user.setSecretKey(secretKey);
            boolean saveResult = this.save(user);
            if (!saveResult) {
                throw new BusinessException(ErrorCode.SYSTEM_ERROR, "注册失败，数据库错误");
            }
            return user.getId();
        }
    }

    /**
     * 用户登录
     *
     * <p>登录流程：
     * <ol>
     *   <li>参数非空校验</li>
     *   <li>账号长度 >= 4 位、密码长度 >= 8 位校验</li>
     *   <li>对传入密码进行相同的 MD5 加盐加密</li>
     *   <li>查询 user_account 和加密后的 user_password 都匹配的用户记录</li>
     *   <li>将完整 User 对象存入 Session（键：{@code userLoginState}）</li>
     * </ol>
     *
     * @param userAccount  账号
     * @param userPassword 密码（明文，服务端加密后比对）
     * @param request      HTTP 请求，用于操作 Session
     * @return 完整的用户实体（Controller 层应转为 UserVO 后返回）
     */
    @Override
    public User userLogin(String userAccount, String userPassword, HttpServletRequest request) {
        // 1. 基本参数校验
        if (StringUtils.isAnyBlank(userAccount, userPassword)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "参数为空");
        }
        if (userAccount.length() < 4) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "账号错误");
        }
        if (userPassword.length() < 8) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "密码错误");
        }

        // 2. 对传入密码进行相同的 MD5 加盐加密，用于数据库比对
        String encryptPassword = DigestUtils.md5DigestAsHex((SALT + userPassword).getBytes());

        // 3. 根据账号和加密后的密码查询用户（双重匹配确保账密正确）
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("user_account", userAccount);
        queryWrapper.eq("user_password", encryptPassword);
        User user = userMapper.selectOne(queryWrapper);
        // 账号不存在或密码错误时均返回相同的错误信息（防止枚举攻击）
        if (user == null) {
            log.info("user login failed, userAccount cannot match userPassword");
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "用户不存在或密码错误");
        }

        // 4. 将完整用户对象存入 Session，后续请求通过此 Session 识别登录状态
        // Session 由 Spring Session + Redis 持久化，跨请求有效
        request.getSession().setAttribute(USER_LOGIN_STATE, user);
        return user;
    }

    /**
     * 获取当前登录用户
     *
     * <p>从 Session 中取出登录用户 ID，再从数据库查询最新数据（保证实时性）。
     * 相比直接返回 Session 中缓存的用户对象，此方式能反映用户信息的最新变更。
     * 如果对性能要求高，可注释掉数据库查询，直接使用 Session 中的缓存数据。
     *
     * @param request HTTP 请求
     * @return 当前登录用户的完整实体
     * @throws BusinessException 未登录（NO_LOGIN）
     */
    @Override
    public User getLoginUser(HttpServletRequest request) {
        // 先检查 Session 中是否有登录状态
        Object userObj = request.getSession().getAttribute(USER_LOGIN_STATE);
        User currentUser = (User) userObj;
        if (currentUser == null || currentUser.getId() == null) {
            throw new BusinessException(ErrorCode.NO_LOGIN);
        }
        // 从数据库查询最新数据（追求性能的话可以注释此段，直接走 Session 缓存）
        long userId = currentUser.getId();
        currentUser = this.getById(userId);
        if (currentUser == null) {
            throw new BusinessException(ErrorCode.NO_LOGIN);
        }
        return currentUser;
    }

    /**
     * 判断当前用户是否不是管理员
     *
     * <p>从 Session 中读取用户对象，判断其角色是否为管理员。
     * 不调用数据库，直接使用 Session 缓存（性能优先，角色变更不实时生效）。
     *
     * @param request HTTP 请求
     * @return {@code true} 表示不是管理员（user 或未登录）；{@code false} 表示是管理员
     */
    @Override
    public boolean isNotAdmin(HttpServletRequest request) {
        Object userObj = request.getSession().getAttribute(USER_LOGIN_STATE);
        User user = (User) userObj;
        // user 为 null（未登录）或角色不是 "admin" 时，均视为非管理员
        return user == null || !ADMIN_ROLE.equals(user.getUserRole());
    }

    /**
     * 用户注销（退出登录）
     *
     * <p>清除 Session 中的 {@code userLoginState} 属性，
     * 使当前 Session 的登录凭证立即失效。
     * Spring Session + Redis 会同步清除 Redis 中对应的 Session 数据。
     *
     * @param request HTTP 请求
     * @return {@code true} 表示注销成功
     * @throws BusinessException 用户本未登录（OPERATION_ERROR）
     */
    @Override
    public boolean userLogout(HttpServletRequest request) {
        if (request.getSession().getAttribute(USER_LOGIN_STATE) == null) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "未登录");
        }
        // 移除 Session 中的登录状态键，使登录凭证失效
        request.getSession().removeAttribute(USER_LOGIN_STATE);
        return true;
    }

    /**
     * 根据 accessKey 查询对应的 secretKey（Dubbo RPC 方法实现）
     *
     * <p>此方法是 {@link UserProvider#getSecretKey} 的实现，由网关通过 Dubbo 远程调用，
     * 用于在收到 API 请求时验证请求头中 sign 字段的正确性（服务端重新计算签名并对比）。
     *
     * @param accessKey 调用方的公钥标识
     * @return 对应的 secretKey；不存在时返回 {@code null}
     */
    @Override
    public String getSecretKey(String accessKey) {
        if (StringUtils.isBlank(accessKey)) {
            return null;
        }
        QueryWrapper<User> wrapper = new QueryWrapper<>();
        wrapper.eq("access_key", accessKey);
        User user = this.getOne(wrapper);
        if (user == null) {
            return null;
        }
        return user.getSecretKey();
    }

    /**
     * 根据 accessKey 查询对应的用户 ID（Dubbo RPC 方法实现）
     *
     * <p>此方法是 {@link UserProvider#getUserIdByAccessKey} 的实现，由网关通过 Dubbo 远程调用，
     * 用于在鉴权通过后获取调用者的 userId，以便后续在 {@code user_interface_info} 表中
     * 准确地更新该用户的调用次数。
     *
     * @param accessKey 调用方的公钥标识
     * @return 对应的用户 ID（正整数）；不存在时返回 {@code 0}
     */
    @Override
    public int getUserIdByAccessKey(String accessKey) {
        if (StringUtils.isBlank(accessKey)) {
            return 0;
        }
        QueryWrapper<User> wrapper = new QueryWrapper<>();
        wrapper.eq("access_key", accessKey);
        User user = this.getOne(wrapper);
        if (user == null) {
            return 0;
        }
        return user.getId();
    }
}
