//package com.ecosa.lab.report.service;
//
//import com.ecosa.lab.order.domain.DayOrder;
//import com.ecosa.lab.order.domain.OrderCategory;
//import com.ecosa.lab.order.service.OrderService;
//import com.ecosa.lab.report.domain.DailyReport;
//import org.springframework.stereotype.Service;
//
//import java.math.BigDecimal;
//import java.math.RoundingMode;
//import java.time.LocalDate;
//import java.time.ZoneId;
//import java.util.List;
//import java.util.Map;
//import java.util.TreeMap;
//
///**
// * @author Oliver
// *
// * FOR  循环的写法
// */
//public class DailyReportService01 {
//  private final OrderService orderService;
//
//  public DailyReportService01(OrderService orderService) {
//    this.orderService = orderService;
//  }
//
//  public DailyReport buildDailyReport(int outletId, LocalDate date, ZoneId zone) {
//    List<DayOrder> orders = orderService.findDayOrders(outletId, date, zone);
//
//    int orderCount = 0;
//    // 用 ZERO 还有一个好处：当天没有订单时，循环一次也不执行，销售额自然是 0，而不是 null。
//    // BigDecimal 是不可变对象，不能用 + 或 +=，只能调用 add()，再把返回的新对象赋值回去。
//    BigDecimal salesTotal = BigDecimal.ZERO; // 局部变量没有默认值，如果不初始化，salesTotal.add(amount) 读取它时会编译报错。
//    BigDecimal refundTotal = BigDecimal.ZERO; // 写成 0：编译报错，int 不能自动转成 BigDecimal。
//    Map<String, BigDecimal> byPayment = new TreeMap<>();
//    Map<Integer, BigDecimal> byHour = new TreeMap<>();
//
//    for (DayOrder order : orders) {
//      OrderCategory orderCategory = order.state().getOrderCategory();
//      if (!orderCategory.countsAsSale()) {
//        continue;
//      }
//
//      orderCount++;
//      salesTotal = salesTotal.add(amountOf(order));              // BigDecimal 不可变，结果必须赋值回去
//      if (orderCategory.countsAsRefund()) {
//        refundTotal = refundTotal.add(amountOf(order));
//      }
//      /*
//        这行的作用是按「支付方式」分组累加金额，
//        相当于 SQL 的 GROUP BY payment + SUM(amount)。
//        map.merge(
//          key, // 分组依据
//          value, // 本单金额
//          remappingFunction // key 已存在时，新旧值怎么合并
//        )
//        BigDecimal old = byPayment.get(order.payment());
//        if (old == null) {
//          byPayment.put(order.payment(), amount);           // 第一次出现：直接放入，不调用 add
//        } else {
//          byPayment.put(order.payment(), old.add(amount));  // 已存在：累加后放回
//        }
//
//        BigDecimal::add 是方法引用，等价于
//         (oldValue, newValue) -> oldValue.add(newValue)。
//       */
//      byPayment.merge(paymentOf(order), amountOf(order), BigDecimal::add);
//      byHour.merge(order.orderDate().getHour(), amountOf(order), BigDecimal::add);
//    }
//
//    BigDecimal netSales = salesTotal.subtract(refundTotal);
//    BigDecimal avgOrderValue = orderCount == 0
//      ? BigDecimal.ZERO
//      : salesTotal.divide(BigDecimal.valueOf(orderCount), 2, RoundingMode.HALF_UP);
//
//    return new DailyReport(date, outletId, orderCount, avgOrderValue,
//      salesTotal, refundTotal, netSales, byPayment, byHour);
//  }
//
//  private static BigDecimal amountOf(DayOrder o) {
//    return o.totalPaid() != null ? o.totalPaid() : BigDecimal.ZERO;
//  }
//
//  private static String paymentOf(DayOrder o) {
//    return o.payment() == null ? "UNKNOWN" : o.payment();
//  }
//}
