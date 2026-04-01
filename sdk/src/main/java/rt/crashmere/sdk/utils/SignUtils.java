package rt.crashmere.sdk.utils;

import cn.hutool.crypto.digest.DigestUtil;

/**
 * API 签名生成工具类（SDK 核心安全组件）
 *
 * <p>本工具类实现了平台统一的 AK/SK 签名算法，供 SDK 客户端在发起请求时生成签名，
 * 供网关在收到请求时验证签名，双方使用相同算法确保一致性。
 *
 * <p><b>签名算法说明：</b>
 * <pre>
 *   签名原文 = param1 + "." + param2 + "." + ... + paramN + "." + secretKey
 *   sign     = SHA256(签名原文)
 * </pre>
 *
 * <p>以当前 SDK 的调用场景为例（{@code SignUtils.genSign(secretKey, accessKey)}）：
 * <pre>
 *   签名原文 = accessKey + "." + secretKey
 *   sign     = SHA256(accessKey + "." + secretKey)
 * </pre>
 *
 * <p><b>安全性说明：</b>
 * <ul>
 *   <li>secretKey 仅参与签名计算，不会出现在网络传输中，保证私钥安全</li>
 *   <li>SHA256 是不可逆的单向散列函数，无法从签名反推 secretKey</li>
 *   <li>配合 nonce + timestamp，可有效防止请求被截获后重放</li>
 * </ul>
 *
 * <p>底层使用 Hutool 的 {@link DigestUtil#sha256Hex} 方法，
 * 输出 64 位十六进制字符串形式的 SHA256 摘要。
 *
 * @author Lwh
 * @time 2023/01/22 21:54
 */
public class SignUtils {

    /**
     * 根据 secretKey 和若干业务参数生成签名字符串
     *
     * <p>算法步骤：
     * <ol>
     *   <li>将所有 params 按顺序拼接，每个参数后追加 "." 分隔符</li>
     *   <li>在末尾追加 secretKey</li>
     *   <li>对整体字符串执行 SHA256 哈希，返回十六进制字符串</li>
     * </ol>
     *
     * <p>示例：{@code genSign("mySecret", "myAccessKey")}
     * 计算内容为 {@code SHA256("myAccessKey.mySecret")}
     *
     * @param secretKey 用户的私钥，参与签名但不传输
     * @param params    参与签名的业务参数（可变参数），当前场景下为 accessKey
     * @return 64 位十六进制 SHA256 摘要字符串，作为请求头中的 {@code sign} 字段值
     */
    public static String genSign(String secretKey, String... params) {
        StringBuilder body = new StringBuilder();
        // 将所有参数依次追加，以 "." 分隔，形成签名原文前半部分
        for (String param : params) {
            body.append(param).append(".");
        }
        // 在末尾追加 secretKey，确保只有持有私钥的一方才能生成相同签名
        // 最终格式示例："accessKey.secretKey"
        return DigestUtil.sha256Hex(body + secretKey);
    }

}
