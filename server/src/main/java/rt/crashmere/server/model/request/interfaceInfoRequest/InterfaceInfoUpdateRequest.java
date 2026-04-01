package rt.crashmere.server.model.request.interfaceInfoRequest;

import lombok.Data;

import java.io.Serializable;

/**
 * 更新接口信息请求 DTO
 *
 * <p>用于 {@code POST /interface/update} 接口，封装更新已有 API 接口信息时需要传入的参数。
 * 必须包含 {@code id} 字段以定位要更新的记录。
 *
 * <p>与 {@link InterfaceInfoAddRequest} 的区别：
 * <ul>
 *   <li>多了 {@code id} 字段（标识要更新的记录）</li>
 *   <li>多了 {@code status} 字段（允许直接设置上线/下线状态，绕过 online/offline 接口）</li>
 *   <li>所有字段均为可选，未传的字段不会覆盖原有数据（MyBatis Plus updateById 忽略 null）</li>
 * </ul>
 *
 * @author Lwh
 */
@Data
public class InterfaceInfoUpdateRequest implements Serializable {

    private static final long serialVersionUID = -5676683301739660919L;

    /**
     * 要更新的接口主键 ID（必须 > 0）
     */
    private Integer id;

    /** 接口名称 */
    private String name;

    /** 接口描述 */
    private String description;

    /** 接口请求路径 */
    private String url;

    /** 请求参数说明（JSON 格式字符串） */
    private String requestParams;

    /** 请求头说明（JSON 格式字符串） */
    private String requestHeader;

    /** 响应头说明（JSON 格式字符串） */
    private String responseHeader;

    /**
     * 接口状态（0-下线，1-上线）
     * <p>可通过此字段直接修改状态，与 {@code /online}、{@code /offline} 接口功能重叠
     */
    private Integer status;

    /** HTTP 请求方法（如 GET、POST） */
    private String method;

}
