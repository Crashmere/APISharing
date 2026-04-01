package rt.crashmere.server.model.request.userInterfaceInfoRequest;

import lombok.Data;

import java.io.Serializable;

/**
 * 更新用户-接口调用关系请求 DTO
 *
 * <p>用于 {@code POST /relation/update} 接口（仅管理员可调用），
 * 封装管理员调整用户接口调用配额或状态时需要传入的参数。
 *
 * <p>可更新的字段：totalNum（总配额）、leftNum（剩余次数）、status（启用/禁用）。
 * 与增加关系相比，此 DTO 不允许修改 userId 和 interfaceInfoId，
 * 保证关系的归属不会被篡改。
 *
 * <p>所有字段均为可选，未传的字段不会覆盖原有数据（MyBatis Plus updateById 忽略 null）。
 *
 * @author Lwh
 */
@Data
public class UserInterfaceInfoUpdateRequest implements Serializable {

    private static final long serialVersionUID = 5302545096705465458L;

    /**
     * 要更新的关系记录主键 ID（必须 > 0）
     */
    private Integer id;

    /**
     * 新的总调用配额次数
     */
    private Integer totalNum;

    /**
     * 新的剩余调用次数（不能小于 0，业务层校验）
     */
    private Integer leftNum;

    /**
     * 关系状态：0-正常（允许调用），1-禁用（禁止调用）
     * <p>管理员可通过设置 status=1 临时封禁某用户对某接口的访问
     */
    private Integer status;

}
