package rt.crashmere.server.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.plugins.pagination.PageDTO;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.web.bind.annotation.*;
import rt.crashmere.response.common.BaseResponse;
import rt.crashmere.response.common.ErrorCode;
import rt.crashmere.response.exception.BusinessException;
import rt.crashmere.response.utils.ResultUtils;
import rt.crashmere.server.model.VO.UserVO;
import rt.crashmere.server.model.domain.User;
import rt.crashmere.server.model.request.*;
import rt.crashmere.server.model.request.userRequest.*;
import rt.crashmere.server.service.UserService;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 用户管理 Controller
 *
 * <p>提供用户账户的完整管理功能，所有接口位于 {@code /user} 路径下。
 * 为保护用户隐私，返回给前端的用户数据均为脱敏后的 {@link UserVO}（不含密码、AK/SK 等敏感字段）。
 *
 * <p>接口分组：
 * <ul>
 *   <li><b>认证接口</b>：注册（{@code /register}）、登录（{@code /login}）、
 *       注销（{@code /logout}）、获取当前登录用户（{@code /get/login}）</li>
 *   <li><b>CRUD 操作</b>：创建（{@code /add}）、删除（{@code /delete}）、
 *       更新（{@code /update}）、查询单个（{@code /get/{id}}）、
 *       查询列表（{@code /list}）、分页查询（{@code /list/page}）</li>
 *   <li><b>内部接口</b>：{@code /secret} 用于 interface 模块的 Feign 调用，
 *       根据 accessKey 查询 secretKey（早期方案，现已由 Dubbo 替代）</li>
 * </ul>
 *
 * @author Lwh
 * @time 2023/01/24 15:56
 */
@RestController
@RequestMapping("/user")
public class UserController {

    /** 用户业务服务 */
    @Resource
    private UserService userService;

    // ==================== region 认证接口 ====================

    /**
     * 用户注册
     *
     * <p>流程：参数非空校验 → 调用 Service 层注册逻辑（账号长度、密码强度、账号唯一性校验、
     * MD5 加盐加密、自动生成 AK/SK、写入数据库）
     *
     * @param userRegisterRequest 注册请求体，包含账号、密码、确认密码
     * @return 新注册用户的 ID
     */
    @PostMapping("/register")
    public BaseResponse<Integer> userRegister(@RequestBody UserRegisterRequest userRegisterRequest) {
        if (userRegisterRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        String userAccount = userRegisterRequest.getUserAccount();
        String userPassword = userRegisterRequest.getUserPassword();
        String checkPassword = userRegisterRequest.getCheckPassword();
        // 前端参数粗校验（细校验由 Service 层完成）
        if (StringUtils.isAnyBlank(userAccount, userPassword, checkPassword)) {
            return null;
        }
        int result = userService.userRegister(userAccount, userPassword, checkPassword);
        return ResultUtils.success(result);
    }

    /**
     * 用户登录
     *
     * <p>登录成功后将用户信息存入 Session（{@code userLoginState} 键），
     * Session 由 Spring Session + Redis 持久化，前端通过 Cookie 携带 SessionID。
     * 返回脱敏的 {@link UserVO}（不含密码、AK/SK）。
     *
     * @param userLoginRequest 登录请求体，包含账号和密码
     * @param request          HTTP 请求，用于操作 Session
     * @return 脱敏的用户信息视图对象
     * @throws BusinessException 参数为空（PARAMS_ERROR）
     */
    @PostMapping("/login")
    public BaseResponse<UserVO> userLogin(@RequestBody UserLoginRequest userLoginRequest, HttpServletRequest request) {
        if (userLoginRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        String userAccount = userLoginRequest.getUserAccount();
        String userPassword = userLoginRequest.getUserPassword();
        if (StringUtils.isAnyBlank(userAccount, userPassword)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        User user = userService.userLogin(userAccount, userPassword, request);
        // 将完整 User 实体的安全字段拷贝到 UserVO（自动跳过不存在的字段，敏感字段因 VO 无对应字段而被丢弃）
        UserVO userVO = new UserVO();
        BeanUtils.copyProperties(user, userVO);
        return ResultUtils.success(userVO);
    }

    /**
     * 用户注销（退出登录）
     *
     * <p>清除 Session 中的登录状态（{@code userLoginState} 键），
     * 使当前 Session 的登录凭证失效。
     *
     * @param request HTTP 请求，用于操作 Session
     * @return 注销是否成功
     * @throws BusinessException 请求为空（PARAMS_ERROR）
     */
    @PostMapping("/logout")
    public BaseResponse<Boolean> userLogout(HttpServletRequest request) {
        if (request == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        boolean result = userService.userLogout(request);
        return ResultUtils.success(result);
    }

    /**
     * 获取当前登录用户信息
     *
     * <p>从 Session 中读取登录用户的 ID，再从数据库查询最新的用户信息（保证数据实时性）。
     * 返回脱敏的 {@link UserVO}。
     *
     * @param request HTTP 请求，用于读取 Session
     * @return 当前登录用户的脱敏信息
     */
    @GetMapping("/get/login")
    public BaseResponse<UserVO> getLoginUser(HttpServletRequest request) {
        User user = userService.getLoginUser(request);
        UserVO userVO = new UserVO();
        BeanUtils.copyProperties(user, userVO);
        return ResultUtils.success(userVO);
    }

    // ==================== endregion ====================

    // ==================== region 用户 CRUD 管理接口 ====================

    /**
     * 创建用户（管理员操作）
     *
     * <p>直接将请求体中的用户信息写入数据库，
     * 注意：此接口不会执行注册时的密码加盐加密和 AK/SK 自动生成逻辑，
     * 通常用于系统初始化或批量导入场景。
     *
     * @param userAddRequest 创建请求体，包含昵称、账号、头像、性别、角色、密码
     * @return 新创建用户的 ID
     * @throws BusinessException 参数为空或保存失败
     */
    @PostMapping("/add")
    public BaseResponse<Integer> addUser(@RequestBody UserAddRequest userAddRequest) {
        if (userAddRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        User user = new User();
        BeanUtils.copyProperties(userAddRequest, user);
        boolean result = userService.save(user);
        if (!result) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR);
        }
        return ResultUtils.success(user.getId());
    }

    /**
     * 删除用户（逻辑删除）
     *
     * <p>通过 MyBatis Plus 的 {@code removeById} 执行逻辑删除（{@code is_delete = 1}），
     * 记录在数据库中依然存在但后续查询会被自动过滤。
     *
     * @param deleteRequest 包含要删除的用户 ID
     * @return 删除是否成功
     * @throws BusinessException ID 无效或删除失败
     */
    @PostMapping("/delete")
    public BaseResponse<Boolean> deleteUser(@RequestBody DeleteRequest deleteRequest) {
        if (deleteRequest == null || deleteRequest.getId() <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        boolean result = userService.removeById(deleteRequest.getId());
        if (!result) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR);
        }
        return ResultUtils.success(true);
    }

    /**
     * 更新用户信息
     *
     * <p>MyBatis Plus 的 {@code updateById} 默认只更新非 null 字段，
     * 请求体中未传的字段不会清空原有值。
     *
     * @param userUpdateRequest 更新请求体，必须包含 id 字段
     * @return 更新是否成功
     * @throws BusinessException ID 为空（PARAMS_ERROR）
     */
    @PostMapping("/update")
    public BaseResponse<Boolean> updateUser(@RequestBody UserUpdateRequest userUpdateRequest) {
        if (userUpdateRequest == null || userUpdateRequest.getId() == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        User user = new User();
        BeanUtils.copyProperties(userUpdateRequest, user);
        boolean result = userService.updateById(user);
        return ResultUtils.success(result);
    }

    /**
     * 根据 ID 查询单个用户信息（返回脱敏视图）
     *
     * @param id 用户 ID（路径参数）
     * @return 脱敏的用户视图对象 {@link UserVO}
     * @throws BusinessException ID 无效（PARAMS_ERROR）
     */
    @GetMapping("/get/{id}")
    public BaseResponse<UserVO> getUserById(@PathVariable int id) {
        if (id <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        User user = userService.getById(id);
        UserVO userVO = new UserVO();
        BeanUtils.copyProperties(user, userVO);
        return ResultUtils.success(userVO);
    }

    /**
     * 获取用户列表（不分页）
     *
     * <p>根据传入的查询条件进行等值匹配，将结果转换为 {@link UserVO} 列表返回。
     * 使用 Stream API 批量将 User 实体转换为脱敏的 UserVO。
     *
     * @param userQueryRequest 查询条件（支持按 id、用户名、账号、角色等字段过滤）
     * @return 用户脱敏信息列表
     */
    @GetMapping("/list")
    public BaseResponse<List<UserVO>> listUser(UserQueryRequest userQueryRequest) {
        User userQuery = new User();
        if (userQueryRequest != null) {
            BeanUtils.copyProperties(userQueryRequest, userQuery);
        }
        QueryWrapper<User> queryWrapper = new QueryWrapper<>(userQuery);
        List<User> userList = userService.list(queryWrapper);
        // 将 User 实体列表转换为 UserVO 列表（自动脱敏敏感字段）
        List<UserVO> userVOList = userList.stream().map(user -> {
            UserVO userVO = new UserVO();
            BeanUtils.copyProperties(user, userVO);
            return userVO;
        }).collect(Collectors.toList());
        return ResultUtils.success(userVOList);
    }

    /**
     * 分页获取用户列表
     *
     * <p>使用 {@link PageDTO} 将 {@code Page<User>} 转换为 {@code Page<UserVO>}，
     * 复用分页元信息（当前页、每页大小、总数），并将记录列表替换为脱敏的 UserVO 列表。
     *
     * @param userQueryRequest 分页查询条件，继承 {@code PageRequest}
     * @return 分页结果（用户脱敏信息 + 分页元数据）
     */
    @GetMapping("/list/page")
    public BaseResponse<Page<UserVO>> listUserByPage(UserQueryRequest userQueryRequest) {
        long current = 1;
        long size = 10;
        User userQuery = new User();
        if (userQueryRequest != null) {
            BeanUtils.copyProperties(userQueryRequest, userQuery);
            current = userQueryRequest.getCurrent();
            size = userQueryRequest.getPageSize();
        }
        QueryWrapper<User> queryWrapper = new QueryWrapper<>(userQuery);
        // 执行分页查询，MyBatis Plus 自动追加 LIMIT 子句并查询总数
        Page<User> userPage = userService.page(new Page<>(current, size), queryWrapper);
        // 创建 UserVO 分页对象，复用原分页的 current、size、total 元数据
        Page<UserVO> userVOPage = new PageDTO<>(userPage.getCurrent(), userPage.getSize(), userPage.getTotal());
        // 将数据记录从 User 转换为 UserVO（脱敏处理）
        List<UserVO> userVOList = userPage.getRecords().stream().map(user -> {
            UserVO userVO = new UserVO();
            BeanUtils.copyProperties(user, userVO);
            return userVO;
        }).collect(Collectors.toList());
        userVOPage.setRecords(userVOList);
        return ResultUtils.success(userVOPage);
    }

    // ==================== endregion ====================

    /**
     * 根据 accessKey 查询对应的 secretKey（供 interface 模块 Feign 调用）
     *
     * <p>该接口是早期架构中 interface 模块通过 OpenFeign 进行 AK/SK 校验的方案。
     * 随着架构演进，此功能已由 gateway 模块通过 Dubbo RPC 直接调用 {@code UserProvider#getSecretKey}
     * 取代，本接口保留作为向后兼容或调试用途。
     *
     * <p>注意：此接口无鉴权保护，任何知道 accessKey 的请求都可以查询到对应的 secretKey，
     * 生产环境应添加适当的访问控制。
     *
     * @param accessKey 调用方的公钥标识（URL 参数）
     * @return 对应的 secretKey；若 accessKey 为空或不存在则返回 {@code null}
     */
    @GetMapping("/secret")
    public String getSecretKey(String accessKey) {
        if (StringUtils.isBlank(accessKey)) {
            return null;
        }
        QueryWrapper<User> wrapper = new QueryWrapper<>();
        wrapper.eq("access_key", accessKey);
        User user = userService.getOne(wrapper);
        if (user == null) {
            return null;
        }
        return user.getSecretKey();
    }
}
