package com.ecosa.lab.order.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * @author Oliver
 */
public record DayOrder(
  OrderState state,
  String payment,
  BigDecimal totalPaid,
  LocalDateTime orderDate
) {
}
