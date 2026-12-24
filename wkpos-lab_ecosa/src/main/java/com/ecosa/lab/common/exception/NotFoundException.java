package com.ecosa.lab.common.exception;

/**
 * @author Oliver
 */
public class NotFoundException extends RuntimeException {
  private final String code;

  public NotFoundException(String code, String message) {
    super(message);          // 把 message 交给父类保存，相当于 JS 的 super(message)
    this.code = code;
  }

  public String getCode() { return code; }
}
