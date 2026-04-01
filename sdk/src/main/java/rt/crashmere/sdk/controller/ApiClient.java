package rt.crashmere.sdk.controller;

import cn.hutool.core.util.RandomUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONUtil;
import rt.crashmere.sdk.model.SDKUser;
import rt.crashmere.sdk.utils.SignUtils;

import java.util.HashMap;
import java.util.Map;

/**
 * API 调用客户端（SDK 核心类）
 *
 * <p>{@code ApiClient} 封装了向 API 网关发起 HTTP 请求所需的全部认证与签名逻辑，
 * 使用方无需手动处理 AK/SK 签名、随机数生成、时间戳注入等细节，
 * 只需调用相应方法即可完成对平台 API 的访问。
 *
 * <p>核心认证机制：每次发起请求时，客户端在 HTTP 请求头中携带以下字段：
 * <ul>
 *   <li>{@code accessKey}：公钥，标识调用者身份</li>
 *   <li>{@code sign}：签名，由 {@link SignUtils#genSign(String, String...)} 使用
 *       secretKey 和 accessKey 计算得出，算法为 SHA256(accessKey. + secretKey)</li>
 *   <li>{@code nonce}：10 位随机数字，用于防止重放攻击（网关侧验证唯一性）</li>
 *   <li>{@code timestamp}：当前 Unix 时间戳（秒），网关验证请求不超过 5 分钟有效期</li>
 * </ul>
 *
 * <p>该类通常由 {@link rt.crashmere.sdk.ApiClientConfig} 在 Spring 容器启动时自动创建，
 * 并通过依赖注入供使用方直接调用。
 *
 * <p>底层 HTTP 通信使用 Hutool 的 {@link HttpRequest}，轻量高效。
 *
 * @author Lwh
 * @time 2023/01/22 21:43
 */
public class ApiClient {

    /**
     * API 网关完整基础地址（含协议前缀）
     * <p>例如 {@code http://localhost} 或 {@code http://192.168.1.100}
     * <p>所有接口请求都以此为基础拼接具体路径
     */
    private final String GATEWAY_HOST;

    /**
     * 调用方的 Access Key（公钥）
     * <p>由平台在用户注册时自动生成，明文写入请求头
     */
    private final String accessKey;

    /**
     * 调用方的 Secret Key（私钥）
     * <p>由平台在用户注册时自动生成，仅用于本地计算签名，绝不明文传输
     */
    private final String secretKey;

    /**
     * 构造方法，初始化认证信息与网关地址
     *
     * @param accessKey 平台分配的公钥
     * @param secretKey 平台分配的私钥
     * @param host      API 网关的主机地址（不含协议，例如 {@code localhost}）
     */
    public ApiClient(String accessKey, String secretKey, String host) {
        this.accessKey = accessKey;
        this.secretKey = secretKey;
        // 自动补全 http:// 协议前缀
        this.GATEWAY_HOST = "http://" + host;
    }

    /**
     * 通过 JSON Body 的 POST 请求获取用户名（调用 /api/user/username 接口）
     *
     * <p>调用流程：
     * <ol>
     *   <li>将 username 封装为 {@link SDKUser} 对象并序列化为 JSON 字符串</li>
     *   <li>生成包含认证信息的请求头 Map（见 {@link #getHeaderMap()}）</li>
     *   <li>发起 POST 请求到网关的 {@code /api/user/username} 路径</li>
     *   <li>若响应状态码为 200，返回响应体字符串；否则返回 null</li>
     * </ol>
     *
     * @param username 要查询的用户名
     * @return 接口响应的用户名字符串（如 "Json your name: xxx"）；调用失败时返回 {@code null}
     */
    public String getUsernameByJson(String username) {
        SDKUser user = new SDKUser(username);
        // 将 SDKUser 对象序列化为标准 JSON 字符串，作为 POST 请求体
        String json = JSONUtil.toJsonStr(user);
        HttpResponse response = HttpRequest.post(GATEWAY_HOST + "/api/user/username")
                .addHeaders(getHeaderMap())  // 添加鉴权请求头
                .body(json)                  // 设置 JSON 请求体
                .execute();
        int status = response.getStatus();
        if (status == 200) {
            return response.body();
        }
        // 非 200 状态码（如 403 鉴权失败）时返回 null，调用方可据此判断调用结果
        return null;
    }

    /**
     * 构建包含认证信息的请求头 Map
     *
     * <p>每次调用都动态生成，确保 nonce 和 timestamp 的唯一性与时效性：
     * <ul>
     *   <li>{@code accessKey}：固定值，标识调用者</li>
     *   <li>{@code sign}：每次调用都重新计算（签名内容固定，但需与 accessKey 绑定）</li>
     *   <li>{@code nonce}：10 位随机数字，每次调用随机生成，防重放</li>
     *   <li>{@code timestamp}：当前时间秒级时间戳，控制请求有效期</li>
     * </ul>
     *
     * @return 包含上述四个认证字段的请求头 Map
     */
    private Map<String, String> getHeaderMap() {
        Map<String, String> map = new HashMap<>();
        // 公钥，明文传输，网关据此查找 secretKey
        map.put("accessKey", accessKey);
        // 签名：SHA256(accessKey. + secretKey)，网关侧重新计算后对比验证
        map.put("sign", SignUtils.genSign(secretKey, accessKey));
        // 随机数：10位数字，用于防重放（TODO: 网关侧需实现 Redis 去重）
        map.put("nonce", RandomUtil.randomNumbers(10));
        // 时间戳：Unix 秒级时间戳，网关验证请求在 5 分钟内有效
        map.put("timestamp", String.valueOf(System.currentTimeMillis() / 1000));
        return map;
    }

}
