package com.ecosa.lab.report.service;

import com.ecosa.lab.order.domain.DayOrder;
import com.ecosa.lab.order.domain.OrderState;
import com.ecosa.lab.order.service.OrderService;
import com.ecosa.lab.report.domain.DailyReport;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;

/**
 * @author Oliver
 */
@Service
public class DailyReportService {
  public final OrderService orderService;
  private static final Set<OrderState> EXCLUDED = EnumSet.of(
    OrderState.CANCELED, OrderState.WAITING_FOR_PAYMENT, OrderState.UNKNOWN);

  private static final Set<OrderState> REFUND_STATES = EnumSet.of(
    OrderState.REFUNDED, OrderState.REFUNDED_NOT_RETURN_TO_STOCK);

  public DailyReportService(OrderService orderService) {
    this.orderService = orderService;
  }

  public DailyReport buildDailyReport(int outletId, LocalDate date) {
    List<DayOrder> orders = orderService.findDayOrders(outletId, date);

    int orderCount = 0;
    BigDecimal salesTotal = BigDecimal.ZERO;
    BigDecimal refundTotal = BigDecimal.ZERO;
    Map<String, BigDecimal> byPayment = new TreeMap<>();
    Map<Integer, BigDecimal> byHour = new TreeMap<>();

    for(DayOrder order: orders) {
      if(EXCLUDED.contains(order.state())) {
        continue;
      }

      BigDecimal amount = order.totalPaid() != null ? order.totalPaid() : BigDecimal.ZERO;

      orderCount++;
      salesTotal = salesTotal.add(amount);              // BigDecimal 不可变，结果必须赋值回去
      if (REFUND_STATES.contains(order.state())) {
        refundTotal = refundTotal.add(amount);
      }

      byPayment.merge(order.payment(), amount, BigDecimal::add);
      byHour.merge(order.orderDate().getHour(), amount, BigDecimal::add);
    }

    BigDecimal netSales = salesTotal.subtract(refundTotal);
    BigDecimal avgOrderValue = orderCount == 0
      ? BigDecimal.ZERO
      : netSales.divide(BigDecimal.valueOf(orderCount), 2, RoundingMode.HALF_UP);

    return new DailyReport(date, outletId, orderCount, avgOrderValue,
      salesTotal, refundTotal, netSales, byPayment, byHour);
  }
}
