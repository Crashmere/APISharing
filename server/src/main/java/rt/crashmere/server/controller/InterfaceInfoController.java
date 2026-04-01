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
import rt.crashmere.sdk.controller.ApiClient;
import rt.crashmere.server.annotation.AuthCheck;
import rt.crashmere.server.constant.CommonConstant;
import rt.crashmere.server.constant.UserConstant;
import rt.crashmere.server.model.domain.InterfaceInfo;
import rt.crashmere.server.model.domain.User;
import rt.crashmere.server.model.enums.InterfaceInfoStatusEnum;
import rt.crashmere.server.model.request.DeleteRequest;
import rt.crashmere.server.model.request.IdRequest;
import rt.crashmere.server.model.request.interfaceInfoRequest.InterfaceInfoAddRequest;
import rt.crashmere.server.model.request.interfaceInfoRequest.InterfaceInfoInvokeRequest;
import rt.crashmere.server.model.request.interfaceInfoRequest.InterfaceInfoQueryRequest;
import rt.crashmere.server.model.request.interfaceInfoRequest.InterfaceInfoUpdateRequest;
import rt.crashmere.server.service.InterfaceInfoService;
import rt.crashmere.server.service.UserService;

import javax.annotation.Resource;
import javax.servlet.http.HttpServletRequest;
import java.util.List;

/**
 * 接口信息管理 Controller
 *
 * <p>提供 API 接口（{@code interface_info} 表）的完整 CRUD 操作，
 * 以及接口的发布/下线管理和在线测试调用功能。
 * 所有接口均位于 {@code /interface} 路径下（上下文路径 {@code /server} + {@code /interface}）。
 *
 * <p>接口分组：
 * <ul>
 *   <li><b>CRUD 操作</b>（{@code /add}、{@code /delete}、{@code /update}、{@code /get/{id}}、
 *       {@code /list}、{@code /list/page}）：对接口信息进行基本的增删改查</li>
 *   <li><b>发布/下线</b>（{@code /online}、{@code /offline}）：仅管理员可操作，
 *       控制接口的上线/下线状态</li>
 *   <li><b>测试调用</b>（{@code /invoke}）：登录用户可使用自己的 AK/SK 对指定接口发起测试调用</li>
 * </ul>
 *
 * <p>权限说明：
 * <ul>
 *   <li>删除、更新：仅接口创建者本人或管理员可操作</li>
 *   <li>获取全量列表（{@code /list}）：仅管理员</li>
 *   <li>发布/下线（{@code /online}、{@code /offline}）：仅管理员</li>
 * </ul>
 *
 * @author Lwh
 * @time 2023/01/24 17:45
 */
@Slf4j
@RestController
@RequestMapping("/interface")
public class InterfaceInfoController {

    /** 接口信息业务服务 */
    @Resource
    private InterfaceInfoService interfaceInfoService;

    /** 用户业务服务，用于获取登录态和权限校验 */
    @Resource
    private UserService userService;

    /**
     * API 客户端（SDK），用于在发布接口前验证接口可用性
     * <p>由 {@link rt.crashmere.sdk.ApiClientConfig} 自动装配，携带系统级别的 AK/SK
     */
    @Resource
    private ApiClient apiClient;

    // ==================== region 增删改查 ====================

    /**
     * 创建新接口信息
     *
     * <p>流程：参数校验 → 业务校验（名称非空、长度限制）→ 绑定创建人 ID → 持久化
     *
     * @param interfaceInfoAddRequest 创建请求体，包含接口名称、URL、请求参数、请求头等信息
     * @param request                 HTTP 请求，用于获取当前登录用户（绑定为接口创建者）
     * @return 新创建的接口 ID
     * @throws BusinessException 参数为空（PARAMS_ERROR）或持久化失败（OPERATION_ERROR）
     */
    @PostMapping("/add")
    public BaseResponse<Integer> addInterfaceInfo(@RequestBody InterfaceInfoAddRequest interfaceInfoAddRequest,
                                                   HttpServletRequest request) {
        if (interfaceInfoAddRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        InterfaceInfo interfaceInfo = new InterfaceInfo();
        // 将请求 DTO 的字段拷贝到实体对象（同名字段自动赋值）
        BeanUtils.copyProperties(interfaceInfoAddRequest, interfaceInfo);
        // 业务校验：名称非空、长度不超过 50 字符等
        interfaceInfoService.validInterfaceInfo(interfaceInfo, true);
        // 将当前登录用户设置为接口的创建者（userId 字段）
        User loginUser = userService.getLoginUser(request);
        interfaceInfo.setUserId(loginUser.getId());
        boolean result = interfaceInfoService.save(interfaceInfo);
        if (!result) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR);
        }
        int newInterfaceInfoId = interfaceInfo.getId();
        return ResultUtils.success(newInterfaceInfoId);
    }

    /**
     * 删除接口信息（逻辑删除）
     *
     * <p>权限：仅接口创建者本人或管理员可删除。
     * MyBatis Plus 的 {@code removeById} 配合 {@code @TableLogic} 注解执行逻辑删除，
     * 实际将 {@code is_delete} 字段置为 1，数据不会物理删除。
     *
     * @param deleteRequest 包含要删除的接口 ID
     * @param request       HTTP 请求，用于权限校验
     * @return 删除是否成功
     * @throws BusinessException ID 无效、记录不存在、无权限或操作失败
     */
    @PostMapping("/delete")
    public BaseResponse<Boolean> deleteInterfaceInfo(@RequestBody DeleteRequest deleteRequest,
                                                      HttpServletRequest request) {
        if (deleteRequest == null || deleteRequest.getId() <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        User user = userService.getLoginUser(request);
        long id = deleteRequest.getId();
        // 验证接口记录是否存在
        InterfaceInfo oldInterfaceInfo = interfaceInfoService.getById(id);
        if (oldInterfaceInfo == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR);
        }
        // 权限校验：仅创建者本人或管理员可删除
        if (!oldInterfaceInfo.getUserId().equals(user.getId()) && userService.isNotAdmin(request)) {
            throw new BusinessException(ErrorCode.NO_AUTH);
        }
        boolean result = interfaceInfoService.removeById(id);
        if (!result) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR);
        }
        return ResultUtils.success(true);
    }

    /**
     * 更新接口信息
     *
     * <p>权限：仅接口创建者本人或管理员可更新。
     * 只更新请求体中包含的字段，空字段不会覆盖原有数据（MyBatis Plus 的 updateById 默认忽略 null）。
     *
     * @param interfaceInfoUpdateRequest 更新请求体，必须包含 id 字段
     * @param request                    HTTP 请求，用于权限校验
     * @return 更新是否成功
     * @throws BusinessException 参数无效、记录不存在、无权限或操作失败
     */
    @PostMapping("/update")
    public BaseResponse<Boolean> updateInterfaceInfo(@RequestBody InterfaceInfoUpdateRequest interfaceInfoUpdateRequest,
                                                      HttpServletRequest request) {
        if (interfaceInfoUpdateRequest == null || interfaceInfoUpdateRequest.getId() <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        InterfaceInfo interfaceInfo = new InterfaceInfo();
        BeanUtils.copyProperties(interfaceInfoUpdateRequest, interfaceInfo);
        // 更新时做业务校验（add=false 时名称允许为空，仅在非空时校验长度）
        interfaceInfoService.validInterfaceInfo(interfaceInfo, false);
        User user = userService.getLoginUser(request);
        long id = interfaceInfoUpdateRequest.getId();
        // 验证接口记录是否存在
        InterfaceInfo oldInterfaceInfo = interfaceInfoService.getById(id);
        if (oldInterfaceInfo == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR);
        }
        // 权限校验：仅创建者本人或管理员可修改
        if (!oldInterfaceInfo.getUserId().equals(user.getId()) && userService.isNotAdmin(request)) {
            throw new BusinessException(ErrorCode.NO_AUTH);
        }
        boolean result = interfaceInfoService.updateById(interfaceInfo);
        if (!result) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR);
        }
        return ResultUtils.success(true);
    }

    /**
     * 根据 ID 查询接口详情
     *
     * @param id 接口 ID（路径参数）
     * @return 完整的接口信息实体
     * @throws BusinessException ID 无效（PARAMS_ERROR）
     */
    @GetMapping("/get/{id}")
    public BaseResponse<InterfaceInfo> getInterfaceInfoById(@PathVariable int id) {
        if (id <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        InterfaceInfo interfaceInfo = interfaceInfoService.getById(id);
        return ResultUtils.success(interfaceInfo);
    }

    /**
     * 获取接口列表（不分页，仅管理员可使用）
     *
     * <p>返回所有符合查询条件的接口信息，数量不受限制。
     * 由于可能返回大量数据，该接口仅对管理员开放，防止被普通用户或爬虫滥用。
     *
     * @param interfaceInfoQueryRequest 查询条件（所有字段均为精确匹配）
     * @return 接口信息列表
     */
    @GetMapping("/list")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)  // 仅管理员可访问
    public BaseResponse<List<InterfaceInfo>> listInterfaceInfo(InterfaceInfoQueryRequest interfaceInfoQueryRequest) {
        InterfaceInfo interfaceInfoQuery = new InterfaceInfo();
        if (interfaceInfoQueryRequest != null) {
            BeanUtils.copyProperties(interfaceInfoQueryRequest, interfaceInfoQuery);
        }
        // 使用 QueryWrapper 构建等值查询条件（非空字段作为 WHERE 条件）
        QueryWrapper<InterfaceInfo> queryWrapper = new QueryWrapper<>(interfaceInfoQuery);
        List<InterfaceInfo> interfaceInfoList = interfaceInfoService.list(queryWrapper);
        return ResultUtils.success(interfaceInfoList);
    }

    /**
     * 分页获取接口列表（支持模糊搜索和排序）
     *
     * <p>功能特性：
     * <ul>
     *   <li>{@code description} 字段支持模糊查询（LIKE）</li>
     *   <li>支持按任意字段排序（升序/降序）</li>
     *   <li>每页最多返回 50 条记录，防止大量数据请求（防爬虫）</li>
     * </ul>
     *
     * @param interfaceInfoQueryRequest 分页查询条件，继承 {@code PageRequest}（current、pageSize、sortField、sortOrder）
     * @return 分页结果，包含数据列表和总数
     * @throws BusinessException 参数为空或 pageSize > 50
     */
    @GetMapping("/list/page")
    public BaseResponse<Page<InterfaceInfo>> listInterfaceInfoByPage(InterfaceInfoQueryRequest interfaceInfoQueryRequest) {
        if (interfaceInfoQueryRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        InterfaceInfo interfaceInfoQuery = new InterfaceInfo();
        BeanUtils.copyProperties(interfaceInfoQueryRequest, interfaceInfoQuery);
        long current = interfaceInfoQueryRequest.getCurrent();
        long size = interfaceInfoQueryRequest.getPageSize();
        String sortField = interfaceInfoQueryRequest.getSortField();
        String sortOrder = interfaceInfoQueryRequest.getSortOrder();
        // 暂存 description，并清除实体中的 description（避免精确匹配覆盖模糊查询）
        String description = interfaceInfoQuery.getDescription();
        interfaceInfoQuery.setDescription(null);
        // 防爬虫：限制单页最大返回条数
        if (size > 50) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        QueryWrapper<InterfaceInfo> queryWrapper = new QueryWrapper<>(interfaceInfoQuery);
        // description 使用 LIKE 模糊查询（仅在非空时追加条件）
        queryWrapper.like(StringUtils.isNotBlank(description), "description", description);
        // 排序：仅在 sortField 非空时追加 ORDER BY 子句
        queryWrapper.orderBy(StringUtils.isNotBlank(sortField),
                sortOrder.equals(CommonConstant.SORT_ORDER_ASC), sortField);
        Page<InterfaceInfo> interfaceInfoPage = interfaceInfoService.page(new Page<>(current, size), queryWrapper);
        return ResultUtils.success(interfaceInfoPage);
    }

    // ==================== endregion ====================

    // ==================== region 发布、下线、测试调用 ====================

    /**
     * 发布接口（将接口状态改为上线）
     *
     * <p>发布前会先通过系统级 {@link ApiClient} 发起一次真实调用，
     * 验证接口确实可以正常响应，避免将不可用接口发布给用户。
     * 仅管理员可执行此操作。
     *
     * @param idRequest 包含要发布的接口 ID
     * @return 发布是否成功
     * @throws BusinessException ID 无效、接口不存在、接口验证失败或更新失败
     */
    @PostMapping("/online")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)  // 仅管理员可发布接口
    public BaseResponse<Boolean> onlineInterfaceInfo(@RequestBody IdRequest idRequest) {
        if (idRequest == null || idRequest.getId() <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        int id = idRequest.getId();
        // 判断接口是否存在
        InterfaceInfo oldInterfaceInfo = interfaceInfoService.getById(id);
        if (oldInterfaceInfo == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR);
        }
        // 使用系统 SDK（携带系统级 AK/SK）发起一次测试调用，验证接口可用性
        // 此处硬编码调用了 /api/user/username 接口，实际应根据接口配置动态调用
        String username = apiClient.getUsernameByJson("test");
        if (StringUtils.isBlank(username)) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "接口验证失败");
        }
        // 仅更新 status 字段，避免影响其他字段
        InterfaceInfo interfaceInfo = new InterfaceInfo();
        interfaceInfo.setId(id);
        interfaceInfo.setStatus(InterfaceInfoStatusEnum.ONLINE.getValue());  // 置为上线状态（1）
        boolean result = interfaceInfoService.updateById(interfaceInfo);
        if (!result) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR);
        }
        return ResultUtils.success(true);
    }

    /**
     * 下线接口（将接口状态改为关闭）
     *
     * <p>下线后该接口将不再对外提供调用，网关会在转发前检查接口状态，
     * 但当前实现中网关仅校验接口路径是否存在，不检查状态值，下线逻辑主要在业务层生效。
     * 仅管理员可执行此操作。
     *
     * @param idRequest 包含要下线的接口 ID
     * @return 下线是否成功
     * @throws BusinessException ID 无效、接口不存在或更新失败
     */
    @PostMapping("/offline")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)  // 仅管理员可下线接口
    public BaseResponse<Boolean> offlineInterfaceInfo(@RequestBody IdRequest idRequest) {
        if (idRequest == null || idRequest.getId() <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        int id = idRequest.getId();
        // 判断接口是否存在
        InterfaceInfo oldInterfaceInfo = interfaceInfoService.getById(id);
        if (oldInterfaceInfo == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR);
        }
        // 仅更新 status 字段为下线（0）
        InterfaceInfo interfaceInfo = new InterfaceInfo();
        interfaceInfo.setId(id);
        interfaceInfo.setStatus(InterfaceInfoStatusEnum.OFFLINE.getValue());  // 置为下线状态（0）
        boolean result = interfaceInfoService.updateById(interfaceInfo);
        if (!result) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR);
        }
        return ResultUtils.success(true);
    }

    /**
     * 在线测试调用接口
     *
     * <p>允许已登录用户使用自己账号绑定的 AK/SK 对指定接口发起一次真实调用，
     * 用于验证接口功能或调试接口参数。调用会经过网关鉴权（计入调用次数）。
     *
     * <p>当前实现固定调用 {@code /api/user/username} 接口，将 {@code userRequestParams}
     * 作为 username 参数传入。实际应根据接口的 URL 和 method 动态选择调用方式。
     *
     * @param interfaceInfoInvokeRequest 调用请求，包含接口 ID 和用户请求参数
     * @param request                    HTTP 请求，用于获取当前用户的 AK/SK
     * @return 接口响应内容
     * @throws BusinessException 参数无效、接口不存在、接口已下线
     */
    @PostMapping("/invoke")
    public BaseResponse<Object> invokeInterfaceInfo(@RequestBody InterfaceInfoInvokeRequest interfaceInfoInvokeRequest,
                                                     HttpServletRequest request) {
        if (interfaceInfoInvokeRequest == null || interfaceInfoInvokeRequest.getId() <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        int id = interfaceInfoInvokeRequest.getId();
        String userRequestParams = interfaceInfoInvokeRequest.getUserRequestParams();
        // 判断接口是否存在
        InterfaceInfo oldInterfaceInfo = interfaceInfoService.getById(id);
        if (oldInterfaceInfo == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR);
        }
        // 接口已下线时拒绝调用
        if (oldInterfaceInfo.getStatus() == InterfaceInfoStatusEnum.OFFLINE.getValue()) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "接口已关闭");
        }
        // 获取当前登录用户的 AK/SK，使用其身份发起调用（调用次数计入该用户）
        User loginUser = userService.getLoginUser(request);
        String accessKey = loginUser.getAccessKey();
        String secretKey = loginUser.getSecretKey();
        // 临时创建一个使用当前用户凭证的 ApiClient 实例（指向本地网关）
        ApiClient tempClient = new ApiClient(accessKey, secretKey, "localhost");
        String usernameByPost = tempClient.getUsernameByJson(userRequestParams);
        return ResultUtils.success(usernameByPost);
    }

    // ==================== endregion ====================

}
