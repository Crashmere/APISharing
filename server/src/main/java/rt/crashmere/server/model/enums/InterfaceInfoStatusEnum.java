package rt.crashmere.server.model.enums;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 接口状态枚举
 *
 * <p>定义 {@code interface_info} 表中 {@code status} 字段的合法取值，
 * 将数字状态码与业务含义绑定，避免在代码中直接使用魔法数字（0/1）。
 *
 * <p>使用场景：
 * <ul>
 *   <li>{@code InterfaceInfoController#onlineInterfaceInfo}：将接口状态更新为
 *       {@link #ONLINE}（调用 {@code getValue()} 获取数字值 1）</li>
 *   <li>{@code InterfaceInfoController#offlineInterfaceInfo}：将接口状态更新为
 *       {@link #OFFLINE}（数字值 0）</li>
 *   <li>{@code InterfaceInfoController#invokeInterfaceInfo}：校验接口是否已下线
 *       （比较 status 与 {@code OFFLINE.getValue()}）</li>
 *   <li>{@code getValues()} 可用于参数校验（检查传入的 status 是否为合法值）</li>
 * </ul>
 *
 * @author Lwh
 */
public enum InterfaceInfoStatusEnum {

    /** 接口已关闭（下线），不可被用户调用 */
    OFFLINE("关闭", 0),

    /** 接口已上线，可被有权限的用户正常调用 */
    ONLINE("上线", 1);

    /** 状态的中文显示文本 */
    private final String text;

    /** 状态的数字编码（与数据库 status 字段值对应） */
    private final int value;

    /**
     * 枚举构造方法
     *
     * @param text  状态显示文本
     * @param value 状态数字编码
     */
    InterfaceInfoStatusEnum(String text, int value) {
        this.text = text;
        this.value = value;
    }

    /**
     * 获取所有合法状态值的列表
     *
     * <p>可用于参数校验：检查请求中传入的 status 字段值是否在合法范围内。
     * 例如：{@code InterfaceInfoStatusEnum.getValues().contains(status)}
     *
     * @return 所有枚举的数字值列表，当前为 [0, 1]
     */
    public static List<Integer> getValues() {
        return Arrays.stream(values()).map(item -> item.value).collect(Collectors.toList());
    }

    /**
     * 获取状态的数字编码
     *
     * @return 数字编码，对应数据库 status 字段的值（0 或 1）
     */
    public int getValue() {
        return value;
    }

    /**
     * 获取状态的中文显示文本
     *
     * @return 中文文本，例如 "关闭" 或 "上线"
     */
    public String getText() {
        return text;
    }
}
