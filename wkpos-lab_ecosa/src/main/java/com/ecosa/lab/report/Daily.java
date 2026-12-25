package com.ecosa.lab.report;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Date;

/**
 * @author Oliver
 */
public record Daily(
  LocalDateTime date,
  int outletId,
  BigDecimal orderCount,
  BigDecimal salesAmount,
  BigDecimal refundTotal,
  BigDecimal netSales,
  BigDecimal avgOrderValue,
  Payment byPayment
) {
}
