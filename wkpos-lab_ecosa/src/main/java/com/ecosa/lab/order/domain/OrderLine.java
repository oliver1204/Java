package com.ecosa.lab.order.domain;

import java.math.BigDecimal;

/**
 * @author Oliver
 */
public record OrderLine(
  int productId,
  String productName,
  int productQuantity,
  BigDecimal originalPrice,
  BigDecimal unitPrice
) {
}
