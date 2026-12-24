package com.ecosa.lab.common.web;

import com.ecosa.lab.common.domain.ApiError;
import com.ecosa.lab.common.exception.NotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * 全局异常处理：所有 Controller 抛出的异常都会先到这里，统一转成 ApiError 结构。
 *
 * <p>JS 对照：相当于 Express 的错误中间件 app.use((err, req, res, next) => ...)。
 * Controller 里只管 throw，怎么变成 HTTP 响应由这里决定。</p>
 *
 * <p>Spring 按异常类型匹配“最具体”的那个 @ExceptionHandler：
 * NotFoundException 走 handleNotFound，其余没被匹配的走 handleUnexpected。</p>
 *
 * @author Oliver
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

  private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

  /**
   * 资源不存在 → 404。code 和 message 由抛异常的地方决定。
   */
  @ExceptionHandler(NotFoundException.class)
  public ResponseEntity<ApiError> handleNotFound(NotFoundException e, HttpServletRequest request) {
    ApiError body = new ApiError(e.getCode(), e.getMessage(), request.getRequestURI());
    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(body);
  }

  /**
   * 路径或查询参数类型转换失败 → 400。
   * 例如 /api/outlets/abc/orders（abc 转不成 int）、?state=abc（不是 OrderState 里的名字）、?from=abc（不是日期）。
   */
  @ExceptionHandler(MethodArgumentTypeMismatchException.class)
  public ResponseEntity<ApiError> handleTypeMismatch(MethodArgumentTypeMismatchException e, HttpServletRequest request) {
    String message = "参数 " + e.getName() + " 的值不合法：" + e.getValue();
    ApiError body = new ApiError("BAD_PARAM", message, request.getRequestURI());
    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
  }

  /**
   * 兜底：其他没预料到的异常 → 500。
   * 完整堆栈只打到日志里给开发看；返回给前端的 message 不带异常细节，避免把 SQL、表名等内部信息暴露出去。
   */
  @ExceptionHandler(Exception.class)
  public ResponseEntity<ApiError> handleUnexpected(Exception e, HttpServletRequest request) {
    // Spring 自己的异常（路径不存在 404、方法不对 405、缺参数 400 等）都实现了 ErrorResponse，
    // 自带正确的状态码。不单独处理的话，会被这里一律变成 500。
    if (e instanceof ErrorResponse springError) {
      HttpStatusCode status = springError.getStatusCode();
      ApiError body = new ApiError("HTTP_" + status.value(), e.getMessage(), request.getRequestURI());
      return ResponseEntity.status(status).body(body);
    }
    log.error("未处理的异常：{} {}", request.getMethod(), request.getRequestURI(), e);
    ApiError body = new ApiError("INTERNAL_ERROR", "服务器内部错误", request.getRequestURI());
    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(body);
  }
}
