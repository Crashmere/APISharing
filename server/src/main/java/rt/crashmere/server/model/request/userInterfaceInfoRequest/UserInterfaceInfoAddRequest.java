package rt.crashmere.server.model.request.userInterfaceInfoRequest;

import lombok.Data;

import java.io.Serializable;

/**
 * 创建用户-接口调用关系请求 DTO
 *
 * <p>用于 {@code POST /relation/add} 接口（仅管理员可调用），
 * 封装为用户分配接口调用配额时需要传入的参数。
 *
 * <p>与 {@link rt.crashmere.server.model.domain.UserInterfaceInfo} 相比，
 * 去除了服务端自动管理的字段（id、status、createTime、updateTime、isDelete）。
 *
 * <p>注意：Controller 层会用当前登录用户（管理员）的 ID 覆盖请求体中的 userId，
 * 因此请求体中的 userId 实际上是被分配配额的目标用户 ID。
 *
 * @author Lwh
 */
@Data
public class UserInterfaceInfoAddRequest implements Serializable {

    private static final long serialVersionUID = -9152810375190590672L;

    /**
     * 被分配配额的用户 ID（目标用户）
     * <p>注意：Controller 层会用管理员 ID 覆盖此字段，需修正该逻辑以正确设置目标用户 ID
     */
    private Integer userId;

    /**
     * 要分配配额的接口 ID
     * <p>必须为正整数，且对应接口必须存在（业务层校验）
     */
    private Integer interfaceInfoId;

    /**
     * 总调用配额次数
     * <p>该用户对该接口的最大允许调用次数
     */
    private Integer totalNum;

    /**
     * 剩余调用次数（通常初始值等于 totalNum）
     * <p>不能小于 0（业务层校验）
     */
    private Integer leftNum;

}
