package rt.crashmere.server.model.request.interfaceInfoRequest;

import lombok.Data;

import java.io.Serializable;

/**
 * 在线测试调用接口请求 DTO
 *
 * <p>用于 {@code POST /interface/invoke} 接口，封装用户在线测试调用某个接口时需要传入的参数。
 *
 * <p>调用流程：
 * <ol>
 *   <li>前端传入要测试的接口 ID 和用户自定义的请求参数</li>
 *   <li>Controller 根据 ID 查询接口信息，验证接口存在且已上线</li>
 *   <li>获取当前登录用户的 AK/SK，创建临时 {@link rt.crashmere.sdk.controller.ApiClient}</li>
 *   <li>使用该 ApiClient 发起真实调用，将 userRequestParams 作为请求内容</li>
 *   <li>返回接口的实际响应结果</li>
 * </ol>
 *
 * @author Lwh
 */
@Data
public class InterfaceInfoInvokeRequest implements Serializable {

    private static final long serialVersionUID = 6332947183563275555L;

    /**
     * 要测试调用的接口 ID（必须 > 0）
     */
    private Integer id;

    /**
     * 用户自定义的请求参数
     * <p>当前实现中此参数作为 username 传入 {@code /api/user/username} 接口，
     * 实际应根据接口配置的参数格式进行解析和传递
     */
    private String userRequestParams;

}
