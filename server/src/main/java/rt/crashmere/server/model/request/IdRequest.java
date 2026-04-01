package rt.crashmere.server.model.request;

import lombok.Data;

import java.io.Serializable;

/**
 * 通用 ID 请求 DTO
 *
 * <p>用于只需传入一个主键 ID 的操作请求，与 {@link DeleteRequest} 结构相同但语义不同：
 * {@code IdRequest} 用于非删除操作（如发布/下线接口），语义更中性。
 *
 * <p>使用场景：
 * <ul>
 *   <li>{@code InterfaceInfoController#onlineInterfaceInfo} - 发布（上线）接口</li>
 *   <li>{@code InterfaceInfoController#offlineInterfaceInfo} - 下线接口</li>
 * </ul>
 *
 * @author Lwh
 */
@Data
public class IdRequest implements Serializable {

    private static final long serialVersionUID = -6695988277450480056L;

    /**
     * 目标记录的主键 ID（必须 > 0）
     */
    private Integer id;

}
