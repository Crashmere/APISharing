package rt.crashmere.server.model.request.interfaceInfoRequest;

import lombok.Data;

import java.io.Serializable;

/**
 * 创建接口信息请求 DTO
 *
 * <p>用于 {@code POST /interface/add} 接口，封装创建新 API 接口所需的参数。
 * 与 {@link rt.crashmere.server.model.domain.InterfaceInfo} 相比，
 * 去除了由服务端自动生成/管理的字段：
 * <ul>
 *   <li>{@code id}（自增主键）</li>
 *   <li>{@code userId}（由 Session 中的登录用户确定）</li>
 *   <li>{@code status}（新建接口默认为下线状态 0，需管理员手动发布）</li>
 *   <li>{@code createTime}、{@code updateTime}（数据库自动填充）</li>
 *   <li>{@code isDelete}（默认 0，软删除字段）</li>
 * </ul>
 *
 * <p>必填字段：{@code name}（接口名称，由 validInterfaceInfo 校验）
 *
 * @author Lwh
 */
@Data
public class InterfaceInfoAddRequest implements Serializable {

    private static final long serialVersionUID = -3486557671232946259L;

    /**
     * 接口名称（必填，长度不超过 50 字符）
     */
    private String name;

    /**
     * 接口描述（可选，支持分页查询时的模糊搜索）
     */
    private String description;

    /**
     * 接口请求路径（例如 {@code /api/user/username}）
     */
    private String url;

    /**
     * 请求参数说明（JSON 格式字符串，供前端展示参数文档）
     * <p>例如：{@code [{"name":"username","type":"string","required":true}]}
     */
    private String requestParams;

    /**
     * 请求头说明（JSON 格式字符串）
     */
    private String requestHeader;

    /**
     * 响应头说明（JSON 格式字符串）
     */
    private String responseHeader;

    /**
     * HTTP 请求方法（例如 {@code GET}、{@code POST}）
     */
    private String method;

}
