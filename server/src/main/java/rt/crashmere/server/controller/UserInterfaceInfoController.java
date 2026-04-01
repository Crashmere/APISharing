package rt.crashmere.server.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.web.bind.annotation.*;
import rt.crashmere.response.common.BaseResponse;
import rt.crashmere.response.common.ErrorCode;
import rt.crashmere.response.exception.BusinessException;
import rt.crashmere.response.utils.ResultUtils;
import rt.crashmere.server.annotation.AuthCheck;
import rt.crashmere.server.constant.CommonConstant;
import rt.crashmere.server.constant.UserConstant;
import rt.crashmere.server.model.domain.User;
import rt.crashmere.server.model.domain.UserInterfaceInfo;
import rt.crashmere.server.model.request.DeleteRequest;
import rt.crashmere.server.model.request.userInterfaceInfoRequest.UserInterfaceInfoAddRequest;
import rt.crashmere.server.model.request.userInterfaceInfoRequest.UserInterfaceInfoQueryRequest;
import rt.crashmere.server.model.request.userInterfaceInfoRequest.UserInterfaceInfoUpdateRequest;
import rt.crashmere.server.service.UserInterfaceInfoService;
import rt.crashmere.server.service.UserService;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.List;

/**
 * 用户-接口调用关系管理 Controller
 *
 * <p>负责管理 {@code user_interface_info} 表中的数据，即用户与接口之间的调用权限和配额关系。
 * 该表记录了每个用户对每个接口的调用配额（总次数 {@code totalNum}、
 * 剩余次数 {@code leftNum}）和状态（正常/禁用）。
 *
 * <p>所有接口均位于 {@code /relation} 路径下，且全部要求管理员权限（{@code @AuthCheck(mustRole = "admin")}），
 * 普通用户无法直接操作调用关系记录，防止用户自行修改调用配额。
 *
 * <p>典型使用场景：
 * <ul>
 *   <li>管理员为用户分配某个接口的调用配额（调用 {@code /add}）</li>
 *   <li>管理员查看某用户的接口使用情况（调用 {@code /list} 或 {@code /list/page}）</li>
 *   <li>管理员调整用户的剩余调用次数（调用 {@code /update}）</li>
 * </ul>
 *
 * @author Lwh
 * @time 2023/01/24 18:13
 */
@Slf4j
@RestController
@RequestMapping("/relation")
public class UserInterfaceInfoController {

    /** 用户接口关系业务服务 */
    @Resource
    private UserInterfaceInfoService userInterfaceInfoService;

    /** 用户业务服务，用于获取登录态和权限校验 */
    @Resource
    private UserService userService;

    // ==================== region 增删改查 ====================

    /**
     * 创建用户-接口调用关系（为用户分配接口调用配额）
     *
     * <p>创建一条用户与接口的关联记录，记录该用户对该接口的总调用配额和剩余次数。
     * 仅管理员可操作。
     *
     * @param userInterfaceInfoAddRequest 创建请求体，包含 userId、interfaceInfoId、totalNum、leftNum
     * @param request                     HTTP 请求，用于获取操作人（登录用户 ID）
     * @return 新创建记录的 ID
     * @throws BusinessException 参数为空、用户或接口 ID 无效、持久化失败
     */
    @PostMapping("/add")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)  // 仅管理员可创建关系记录
    public BaseResponse<Integer> addUserInterfaceInfo(@RequestBody UserInterfaceInfoAddRequest userInterfaceInfoAddRequest,
                                                       HttpServletRequest request) {
        if (userInterfaceInfoAddRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        UserInterfaceInfo userInterfaceInfo = new UserInterfaceInfo();
        BeanUtils.copyProperties(userInterfaceInfoAddRequest, userInterfaceInfo);
        // 业务校验：userId 和 interfaceInfoId 必须为正整数，leftNum 不能为负
        userInterfaceInfoService.validUserInterfaceInfo(userInterfaceInfo, true);
        // 记录当前操作人（管理员）的 userId（注意：此处覆盖了请求体中的 userId）
        User loginUser = userService.getLoginUser(request);
        userInterfaceInfo.setUserId(loginUser.getId());
        boolean result = userInterfaceInfoService.save(userInterfaceInfo);
        if (!result) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR);
        }
        int newUserInterfaceInfoId = userInterfaceInfo.getId();
        return ResultUtils.success(newUserInterfaceInfoId);
    }

    /**
     * 删除用户-接口调用关系（逻辑删除）
     *
     * <p>权限：仅关系创建者本人或管理员可删除。
     * 逻辑删除后该用户对该接口的配额记录将不再生效（{@code is_delete = 1}）。
     * 仅管理员可操作。
     *
     * @param deleteRequest 包含要删除的关系记录 ID
     * @param request       HTTP 请求，用于权限校验
     * @return 删除是否成功
     * @throws BusinessException ID 无效、记录不存在、无权限或操作失败
     */
    @PostMapping("/delete")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)  // 仅管理员可删除关系记录
    public BaseResponse<Boolean> deleteUserInterfaceInfo(@RequestBody DeleteRequest deleteRequest,
                                                          HttpServletRequest request) {
        if (deleteRequest == null || deleteRequest.getId() <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        User user = userService.getLoginUser(request);
        int id = deleteRequest.getId();
        // 验证记录是否存在
        UserInterfaceInfo oldUserInterfaceInfo = userInterfaceInfoService.getById(id);
        if (oldUserInterfaceInfo == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR);
        }
        // 权限校验：仅关系的 userId 本人或管理员可删除
        if (!oldUserInterfaceInfo.getUserId().equals(user.getId()) && userService.isNotAdmin(request)) {
            throw new BusinessException(ErrorCode.NO_AUTH);
        }
        boolean result = userInterfaceInfoService.removeById(id);
        if (!result) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR);
        }
        return ResultUtils.success(true);
    }

    /**
     * 更新用户-接口调用关系（调整配额或状态）
     *
     * <p>可更新的字段：{@code totalNum}（总配额）、{@code leftNum}（剩余次数）、
     * {@code status}（启用/禁用）。仅管理员可操作。
     *
     * @param userInterfaceInfoUpdateRequest 更新请求体，必须包含 id 字段
     * @param request                        HTTP 请求，用于权限校验
     * @return 更新是否成功
     * @throws BusinessException 参数无效、记录不存在、无权限、剩余次数为负或操作失败
     */
    @PostMapping("/update")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)  // 仅管理员可修改关系记录
    public BaseResponse<Boolean> updateUserInterfaceInfo(
            @RequestBody UserInterfaceInfoUpdateRequest userInterfaceInfoUpdateRequest,
            HttpServletRequest request) {
        if (userInterfaceInfoUpdateRequest == null || userInterfaceInfoUpdateRequest.getId() <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        UserInterfaceInfo userInterfaceInfo = new UserInterfaceInfo();
        BeanUtils.copyProperties(userInterfaceInfoUpdateRequest, userInterfaceInfo);
        // 更新时校验：leftNum 不能为负数
        userInterfaceInfoService.validUserInterfaceInfo(userInterfaceInfo, false);
        User user = userService.getLoginUser(request);
        int id = userInterfaceInfoUpdateRequest.getId();
        // 验证记录是否存在
        UserInterfaceInfo oldUserInterfaceInfo = userInterfaceInfoService.getById(id);
        if (oldUserInterfaceInfo == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR);
        }
        // 权限校验：仅关系的 userId 本人或管理员可修改
        if (!oldUserInterfaceInfo.getUserId().equals(user.getId()) && userService.isNotAdmin(request)) {
            throw new BusinessException(ErrorCode.NO_AUTH);
        }
        boolean result = userInterfaceInfoService.updateById(userInterfaceInfo);
        if (!result) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR);
        }
        return ResultUtils.success(true);
    }

    /**
     * 根据 ID 查询用户-接口调用关系详情（仅管理员）
     *
     * @param id 关系记录 ID（路径参数）
     * @return 用户-接口调用关系实体
     * @throws BusinessException ID 无效或记录不存在
     */
    @GetMapping("/get/{id}")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)  // 仅管理员可查询
    public BaseResponse<UserInterfaceInfo> getUserInterfaceInfoById(@PathVariable int id) {
        if (id <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        UserInterfaceInfo userInterfaceInfo = userInterfaceInfoService.getById(id);
        if (userInterfaceInfo == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR);
        }
        return ResultUtils.success(userInterfaceInfo);
    }

    /**
     * 获取用户-接口调用关系列表（不分页，仅管理员）
     *
     * <p>返回所有符合查询条件的关系记录。
     * 若结果为空则抛出 {@code NOT_FOUND_ERROR}（与其他列表接口不同，此处做了空集合判断）。
     *
     * @param userInterfaceInfoQueryRequest 查询条件（等值匹配）
     * @return 调用关系列表
     * @throws BusinessException 结果为空（NOT_FOUND_ERROR）
     */
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)  // 仅管理员可访问
    @GetMapping("/list")
    public BaseResponse<List<UserInterfaceInfo>> listUserInterfaceInfo(
            UserInterfaceInfoQueryRequest userInterfaceInfoQueryRequest) {
        UserInterfaceInfo userInterfaceInfoQuery = new UserInterfaceInfo();
        if (userInterfaceInfoQueryRequest != null) {
            BeanUtils.copyProperties(userInterfaceInfoQueryRequest, userInterfaceInfoQuery);
        }
        QueryWrapper<UserInterfaceInfo> queryWrapper = new QueryWrapper<>(userInterfaceInfoQuery);
        List<UserInterfaceInfo> userInterfaceInfoList = userInterfaceInfoService.list(queryWrapper);
        if (userInterfaceInfoList.isEmpty()) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR);
        }
        return ResultUtils.success(userInterfaceInfoList);
    }

    /**
     * 分页获取用户-接口调用关系列表（仅管理员）
     *
     * <p>支持按任意字段排序，每页最多返回 50 条记录。
     *
     * @param userInterfaceInfoQueryRequest 分页查询条件
     * @return 分页结果（调用关系记录 + 分页元数据）
     * @throws BusinessException 参数为空或 pageSize > 50
     */
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)  // 仅管理员可访问
    @GetMapping("/list/page")
    public BaseResponse<Page<UserInterfaceInfo>> listUserInterfaceInfoByPage(
            UserInterfaceInfoQueryRequest userInterfaceInfoQueryRequest) {
        if (userInterfaceInfoQueryRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        UserInterfaceInfo userInterfaceInfoQuery = new UserInterfaceInfo();
        BeanUtils.copyProperties(userInterfaceInfoQueryRequest, userInterfaceInfoQuery);
        long current = userInterfaceInfoQueryRequest.getCurrent();
        long size = userInterfaceInfoQueryRequest.getPageSize();
        String sortField = userInterfaceInfoQueryRequest.getSortField();
        String sortOrder = userInterfaceInfoQueryRequest.getSortOrder();
        // 防爬虫：限制单页最大返回条数
        if (size > 50) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        QueryWrapper<UserInterfaceInfo> queryWrapper = new QueryWrapper<>(userInterfaceInfoQuery);
        // 动态排序：仅在 sortField 非空时追加 ORDER BY 子句
        queryWrapper.orderBy(StringUtils.isNotBlank(sortField),
                sortOrder.equals(CommonConstant.SORT_ORDER_ASC), sortField);
        Page<UserInterfaceInfo> userInterfaceInfoPage = userInterfaceInfoService.page(
                new Page<>(current, size), queryWrapper);
        return ResultUtils.success(userInterfaceInfoPage);
    }

    // ==================== endregion ====================
}
