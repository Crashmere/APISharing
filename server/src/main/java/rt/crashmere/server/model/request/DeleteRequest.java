package rt.crashmere.server.model.request;

import lombok.Data;

import java.io.Serializable;

/**
 * 通用删除请求 DTO
 *
 * <p>供多个 Controller 的删除接口复用，只需传入要删除记录的主键 ID。
 * 使用统一的删除请求对象，避免为每个模块单独定义相同结构的删除请求类。
 *
 * <p>使用场景：
 * <ul>
 *   <li>{@code InterfaceInfoController#deleteInterfaceInfo} - 删除接口信息</li>
 *   <li>{@code UserController#deleteUser} - 删除用户</li>
 *   <li>{@code UserInterfaceInfoController#deleteUserInterfaceInfo} - 删除调用关系记录</li>
 * </ul>
 *
 * @author Lwh
 * @time 2023/01/24 17:21
 */
@Data
public class DeleteRequest implements Serializable {

    private static final long serialVersionUID = -4476330241368741051L;

    /**
     * 要删除的记录主键 ID（必须 > 0）
     * <p>Controller 层会校验此值不为 null 且大于 0，防止误删或无效请求
     */
    private Integer id;
}
