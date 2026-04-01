package rt.crashmere.server.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import rt.crashmere.response.common.BaseResponse;
import rt.crashmere.response.common.ErrorCode;
import rt.crashmere.response.exception.BusinessException;
import rt.crashmere.response.utils.ResultUtils;

/**
 * 全局异常处理器
 *
 * <p>使用 {@code @RestControllerAdvice} 拦截 server 模块中所有 Controller 层抛出的未捕获异常，
 * 将其统一转换为标准的 {@link BaseResponse} 格式返回给前端，避免直接将 Java 异常栈信息暴露给调用方。
 *
 * <p>处理的异常类型：
 * <ul>
 *   <li>{@link BusinessException}：业务异常，携带自定义错误码（{@link ErrorCode}）和描述信息，
 *       由各层主动抛出，如参数校验失败、权限不足、资源不存在等场景</li>
 *   <li>{@link RuntimeException}：运行时异常（兜底处理），未被 BusinessException 覆盖的意外异常，
 *       统一返回系统错误码（{@link ErrorCode#SYSTEM_ERROR}）</li>
 * </ul>
 *
 * <p>技术说明：
 * <ul>
 *   <li>{@code @RestControllerAdvice}：{@code @ControllerAdvice} + {@code @ResponseBody} 的组合，
 *       使处理方法的返回值自动序列化为 JSON</li>
 *   <li>{@code @ExceptionHandler(XxxException.class)}：声明方法处理的目标异常类型，
 *       Spring 会将匹配的异常路由到对应的处理方法</li>
 * </ul>
 *
 * @author Lwh
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * 处理业务异常（{@link BusinessException}）
     *
     * <p>业务异常由开发者在业务逻辑中主动抛出，携带明确的错误码和描述。
     * 此处从异常对象中提取错误码和描述，构建标准错误响应并记录错误日志。
     *
     * @param e 业务异常实例，包含 {@link ErrorCode} 和可选的描述字符串
     * @return 标准错误响应，包含错误码、错误信息和描述
     */
    @ExceptionHandler(BusinessException.class)
    public BaseResponse<Object> businessException(BusinessException e) {
        // 记录业务异常日志（包含错误码描述和完整堆栈，便于排查）
        log.error("BusinessException: " + e.getErrorCode().getMsg(), e);
        return ResultUtils.fail(e.getErrorCode(), e.getDescription());
    }

    /**
     * 处理运行时异常（{@link RuntimeException}）兜底处理
     *
     * <p>捕获所有未被 {@code businessException} 方法处理的 {@link RuntimeException} 子类，
     * 统一返回系统错误响应，避免将 Java 异常信息（如 NullPointerException 的堆栈）
     * 直接暴露给前端（泄露系统内部实现细节）。
     *
     * @param e 运行时异常实例
     * @return 系统错误响应，错误码为 {@link ErrorCode#SYSTEM_ERROR}
     */
    @ExceptionHandler(RuntimeException.class)
    public BaseResponse<Object> runtimeException(RuntimeException e) {
        // 记录运行时异常日志（完整堆栈，便于定位代码 Bug）
        log.error("RuntimeException", e);
        return ResultUtils.error(ErrorCode.SYSTEM_ERROR, "运行时异常");
    }
}
