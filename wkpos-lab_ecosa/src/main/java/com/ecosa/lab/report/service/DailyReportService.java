package com.ecosa.lab.report.service;

import com.ecosa.lab.order.domain.DayOrder;
import com.ecosa.lab.order.service.OrderService;
import com.ecosa.lab.report.domain.DailyReport;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * @author Oliver
 */
@Service
public class DailyReportService {
  private final OrderService orderService;

  public DailyReportService(OrderService orderService) {
    this.orderService = orderService;
  }

  public DailyReport buildDailyReport(int outletId, LocalDate date, ZoneId zone) {
    List<DayOrder> orders = orderService.findDayOrders(outletId, date, zone);

    List<DayOrder> counted = orders.stream()
      .filter(o -> o.state().getOrderCategory().countsAsSale())          // 和循环里的 if 相反：这里写"要留下谁"
      .toList();

    BigDecimal salesTotal = counted.stream()
      .map(DailyReportService::amountOf)
      .reduce(BigDecimal.ZERO, BigDecimal::add);
    //.map(o -> amountOf(o))
    //.reduce(BigDecimal.ZERO, (a, b) -> a.add(b))

    int orderCount = counted.size();

    BigDecimal refundTotal = counted.stream()
      .filter(o -> o.state().getOrderCategory().countsAsRefund())
      .map(DailyReportService::amountOf)
      .reduce(BigDecimal.ZERO, BigDecimal::add);

    Map<String, BigDecimal> byPayment = counted.stream()
      .collect(Collectors.groupingBy(
        DailyReportService::paymentOf,          // ① 按什么分组（key）
        TreeMap::new,               // ② 用哪种 Map 装
        Collectors.reducing(        // ③ 每一组怎么算成一个值
          BigDecimal.ZERO,
          DailyReportService::amountOf,
          BigDecimal::add)));

    Map<Integer, BigDecimal> byHour = counted.stream()
      .collect(Collectors.groupingBy(
        o -> o.orderDate().getHour(),
        TreeMap::new,
        Collectors.reducing(
          BigDecimal.ZERO,
          DailyReportService::amountOf,
          BigDecimal::add
        )
      ));

    BigDecimal netSales = salesTotal.subtract(refundTotal);
    BigDecimal avgOrderValue = orderCount == 0
      ? BigDecimal.ZERO
      : salesTotal.divide(BigDecimal.valueOf(orderCount), 2, RoundingMode.HALF_UP);


    return new DailyReport(date, outletId, orderCount, avgOrderValue,
      salesTotal, refundTotal, netSales, byPayment, byHour, counted);
  }

  private static BigDecimal amountOf(DayOrder o) {
    return o.totalPaid() != null ? o.totalPaid() : BigDecimal.ZERO;
  }

  private static String paymentOf(DayOrder o) {
    return o.payment() == null ? "UNKNOWN" : o.payment();
  }
}
