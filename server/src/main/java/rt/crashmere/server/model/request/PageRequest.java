package rt.crashmere.server.model.request;

import lombok.Data;
import rt.crashmere.server.constant.CommonConstant;

/**
 * 分页查询基础请求类
 *
 * <p>所有分页查询请求类的父类，提供统一的分页和排序参数。
 * 子类通过继承此类自动获得分页能力，同时可以在子类中添加业务特有的查询条件字段。
 *
 * <p>继承关系：
 * <ul>
 *   <li>{@link rt.crashmere.server.model.request.interfaceInfoRequest.InterfaceInfoQueryRequest}</li>
 *   <li>{@link rt.crashmere.server.model.request.userInterfaceInfoRequest.UserInterfaceInfoQueryRequest}</li>
 *   <li>{@link rt.crashmere.server.model.request.userRequest.UserQueryRequest}</li>
 * </ul>
 *
 * <p>使用方式（Controller 层示例）：
 * <pre>{@code
 * long current = queryRequest.getCurrent();      // 当前页码
 * long size = queryRequest.getPageSize();        // 每页大小
 * String sortField = queryRequest.getSortField(); // 排序字段
 * String sortOrder = queryRequest.getSortOrder(); // 排序方向
 * }</pre>
 */
@Data
public class PageRequest {

    /**
     * 当前页码（从 1 开始）
     * <p>默认第 1 页
     */
    private long current = 1;

    /**
     * 每页记录数
     * <p>默认每页 10 条；部分接口有防爬虫限制（最大 50 条）
     */
    private long pageSize = 10;

    /**
     * 排序字段名（数据库列名，非 Java 属性名）
     * <p>为空时不进行排序，按数据库默认顺序返回
     * <p>例如：{@code "create_time"}、{@code "id"}
     */
    private String sortField;

    /**
     * 排序方向
     * <p>默认升序（{@link CommonConstant#SORT_ORDER_ASC}）
     * <p>有效值：{@code "ascend"}（升序）、{@code " descend"}（降序）
     */
    private String sortOrder = CommonConstant.SORT_ORDER_ASC;
}
