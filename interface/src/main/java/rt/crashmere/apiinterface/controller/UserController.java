package rt.crashmere.apiinterface.controller;

import org.springframework.web.bind.annotation.*;
import rt.crashmere.sdk.model.SDKUser;

/**
 * 模拟用户接口 Controller（interface 模块）
 *
 * <p>该 Controller 提供三个测试用的 HTTP 接口，对应平台数据库中注册的接口记录，
 * 用于验证 API 调用链路的完整性。实际项目中此处可以替换为真实业务逻辑。
 *
 * <p>所有接口均注册在路径 {@code /user/*} 下（由于 application.yaml 中配置了
 * {@code context-path: /api}，因此完整路径为 {@code /api/user/*}）。
 *
 * <p>请求到达本 Controller 的完整路径：
 * <pre>
 *   客户端 → 网关(:80)/api/user/xxx → （鉴权通过）→ 本服务(:8090)/api/user/xxx
 * </pre>
 *
 * @author Lwh
 * @time 2023/01/22 22:33
 */
@RestController
@RequestMapping("/user")
public class UserController {

    /**
     * 通过 GET 请求获取用户名（URL 参数方式）
     *
     * <p>接口路径：{@code GET /api/user/get?name=xxx}
     * <p>请求参数 {@code name} 通过 URL Query String 传入，Spring MVC 自动绑定。
     *
     * @param name 用户名字符串
     * @return 包含 "GET your name: " 前缀的字符串，用于区分请求方式
     */
    @GetMapping("/get")
    public String getNameByGet(String name) {
        return "GET your name: " + name;
    }

    /**
     * 通过 POST 请求获取用户名（表单参数方式）
     *
     * <p>接口路径：{@code POST /api/user/post?name=xxx}
     * <p>请求参数 {@code name} 通过 {@code @RequestParam} 从表单或 Query String 中获取。
     *
     * @param name 用户名字符串
     * @return 包含 "POST your name: " 前缀的字符串
     */
    @PostMapping("/post")
    public String getNameByPost(@RequestParam String name) {
        return "POST your name: " + name;
    }

    /**
     * 通过 POST 请求以 JSON Body 方式获取用户名
     *
     * <p>接口路径：{@code POST /api/user/username}
     * <p>请求体为 JSON 格式，对应 {@link SDKUser} 模型（{@code {"username": "xxx"}}）。
     * SDK 模块中的 {@code ApiClient#getUsernameByJson} 方法使用的正是此接口。
     *
     * @param user 从请求体反序列化的用户对象，包含 {@code username} 字段
     * @return 包含 "Json your name: " 前缀的字符串
     */
    @PostMapping("/username")
    public String getUsername(@RequestBody SDKUser user) {
        return "Json your name: " + user.getUsername();
    }

}
