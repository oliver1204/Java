package com.ecosa.lab.report.domain;

import com.ecosa.lab.order.domain.DayOrder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**å
 * 门店日报
 *
 * @param salesTotal  销售总额，含退款单
 * @param refundTotal 退款单金额
 * @param netSales    净销售额 = salesTotal − refundTotal
 * @param byPayment   按支付方式汇总的金额，key 是支付方式名
 * @param byHour      按小时统计的销售金额，key 是 0–23 点
 * @author Oliver
 */
public record DailyReport(
  LocalDate date,
  int outletId,
  int orderCount,
  BigDecimal avgOrderValue,
  BigDecimal salesTotal, // 销售 + 退款单
  BigDecimal refundTotal,// 退款单
  BigDecimal netSales, // sales − refund
  Map<String, BigDecimal> byPayment,
  Map<Integer, BigDecimal> byHour,
  List<DayOrder> orders
) {
}
