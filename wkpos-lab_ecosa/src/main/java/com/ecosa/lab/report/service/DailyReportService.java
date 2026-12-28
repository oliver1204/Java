package com.ecosa.lab.report.service;

import com.ecosa.lab.order.domain.DayOrder;
import com.ecosa.lab.order.domain.OrderCategory;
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
  private final OrderService orderService;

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
      OrderCategory orderCategory = order.state().getOrderCategory();

      if(!orderCategory.countsAsSale()) {
        continue;
      }

      BigDecimal amount = order.totalPaid() != null ? order.totalPaid() : BigDecimal.ZERO;

      orderCount++;
      salesTotal = salesTotal.add(amount);              // BigDecimal 不可变，结果必须赋值回去
      if (orderCategory.countsAsRefund()) {
        refundTotal = refundTotal.add(amount);
      }
      /*
        这行的作用是按「支付方式」分组累加金额，
        相当于 SQL 的 GROUP BY payment + SUM(amount)。
        map.merge(
          key, // 分组依据
          value, // 本单金额
          remappingFunction // key 已存在时，新旧值怎么合并
        )
        BigDecimal old = byPayment.get(order.payment());
        if (old == null) {
          byPayment.put(order.payment(), amount);           // 第一次出现：直接放入，不调用 add
        } else {
          byPayment.put(order.payment(), old.add(amount));  // 已存在：累加后放回
        }

        BigDecimal::add 是方法引用，等价于
         (oldValue, newValue) -> oldValue.add(newValue)。
       */
      if(order.payment() != null) {
        byPayment.merge(order.payment(), amount, BigDecimal::add);
      }
      byHour.merge(order.orderDate().getHour(), amount, BigDecimal::add);
    }

    BigDecimal netSales = salesTotal.subtract(refundTotal);
    BigDecimal avgOrderValue = orderCount == 0
      ? BigDecimal.ZERO
      : salesTotal.divide(BigDecimal.valueOf(orderCount), 2, RoundingMode.HALF_UP);

    return new DailyReport(date, outletId, orderCount, avgOrderValue,
      salesTotal, refundTotal, netSales, byPayment, byHour);
  }
}
