package rt.crashmere.sdk.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * SDK 模块用户请求模型
 *
 * <p>用于在调用 {@code POST /api/user/username} 接口时封装请求体数据。
 * {@link rt.crashmere.sdk.controller.ApiClient#getUsernameByJson(String)} 方法
 * 会将此对象序列化为 JSON 字符串作为 HTTP 请求体发送。
 *
 * <p>对应的 JSON 格式：{@code {"username": "xxx"}}
 *
 * <p>该类独立于 server 模块的 User 实体，仅包含接口调用所需的最小字段集合，
 * 避免 SDK 对 server 模块产生不必要的依赖。
 *
 * <p>注解说明（均由 Lombok 提供）：
 * <ul>
 *   <li>{@code @Data}：自动生成 getter、setter、toString、equals、hashCode</li>
 *   <li>{@code @NoArgsConstructor}：生成无参构造方法，反序列化时需要</li>
 *   <li>{@code @AllArgsConstructor}：生成全参构造方法，方便创建对象</li>
 * </ul>
 *
 * @author Lwh
 * @time 2023/01/22 23:26
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SDKUser {

    /**
     * 用户名
     * <p>发送给 interface 模块接口的用户名字符串，接口会原样返回带前缀的响应
     */
    private String username;
}
