package rt.crashmere.server.constant;

/**
 * 通用业务常量接口
 *
 * <p>使用接口定义常量（而非枚举或类）是一种常见的 Java 编程实践：
 * 接口中的字段默认为 {@code public static final}，使用时无需实例化。
 *
 * <p>本接口目前定义了列表排序方向相关的常量，用于分页查询接口的排序参数。
 * 对应 {@link rt.crashmere.server.model.request.PageRequest} 中的 {@code sortOrder} 字段。
 *
 * @see rt.crashmere.server.model.request.PageRequest
 */
public interface CommonConstant {

    /**
     * 升序排序标识
     * <p>前端传入此值时，对应 SQL 中的 {@code ORDER BY xxx ASC}
     * <p>值为 {@code "ascend"}，与 Ant Design / Arco Design 等前端组件库的排序标识保持一致
     */
    String SORT_ORDER_ASC = "ascend";

    /**
     * 降序排序标识
     * <p>前端传入此值时，对应 SQL 中的 {@code ORDER BY xxx DESC}
     * <p>值为 {@code " descend"}，注意开头有一个空格（与前端框架对齐，使用时注意 trim）
     */
    String SORT_ORDER_DESC = " descend";
}
