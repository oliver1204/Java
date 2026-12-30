package com.ecosa.lab.order.web;

import com.ecosa.lab.common.domain.PageResult;
import com.ecosa.lab.common.exception.NotFoundException;
import com.ecosa.lab.order.domain.OrderDetail;
import com.ecosa.lab.order.domain.OrderState;
import com.ecosa.lab.order.domain.PosOrder;
import com.ecosa.lab.order.service.OrderService;
import com.ecosa.lab.outlet.domain.Outlet;
import com.ecosa.lab.outlet.service.OutletService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * @author Oliver
 */
@RestController                 //  ① 这个类处理 HTTP 请求，返回值自动转成 JSON（Jackson 负责序列化）
@RequestMapping("/api/outlets")
public class OrderController {
  private final OrderService orderService;
  private final OutletService outletService;
  private static final int MAX_PAGE = 100_000;
  private static final int MAX_SIZE = 100;

  public OrderController(OrderService orderService, OutletService outletService) {
    this.orderService = orderService;
    this.outletService = outletService;
  }

  @GetMapping("/{outletId}/orders")
  public ResponseEntity<PageResult<PosOrder>> getPosOrders(
    @PathVariable int outletId,
    @RequestParam(required = false) LocalDate from,
    @RequestParam(required = false) LocalDate to,
    @RequestParam(defaultValue = "1") int page,
    @RequestParam(defaultValue = "20") int size,
    @RequestParam(required = false) OrderState state,
    @RequestParam(required = false) String reference
  ) {
    return outletService.findOutlet(outletId)
      .map(outlet -> {
        // ① 用户语义：包含当天的日期（LocalDate）
        LocalDate toDay = to != null ? to : LocalDate.now(outlet.zoneId());
        LocalDate fromDay = from != null ? from : toDay.minusDays(29); // 12-19 往前 29 天 = 11-20，一共 30 天

        LocalDateTime start = fromDay.atStartOfDay();              // 11-20 00:00（包含）
        LocalDateTime end = toDay.plusDays(1).atStartOfDay();    // 12-20 00:00（不包含）

        int searchPage = Math.min(Math.max(page, 1), MAX_PAGE);
        int searchSize = Math.min(Math.max(size, 1), MAX_SIZE);

        List<PosOrder> orders = orderService.listOrders(outletId, start, end, searchPage, searchSize, state, reference, outlet.zoneId());
        int countOrders = orderService.countOrders(outletId, start, end, state, reference, outlet.zoneId());

        return ResponseEntity.ok(new PageResult<>(orders, countOrders, searchPage, searchSize));
      })
      .orElseThrow(() -> new NotFoundException("OUTLET_NOT_FOUND", "门店 " + outletId + " 不存在"));
  }

  @GetMapping("/{outletId}/orders/{orderId}")
  public OrderDetail getOrderDetail(
    @PathVariable int outletId,
    @PathVariable int orderId
  ) {
    // 第 1 步：门店存在吗？不存在 → OUTLET_NOT_FOUND
    Outlet outlet = outletService.findOutlet(outletId)
      .orElseThrow(() -> new NotFoundException("OUTLET_NOT_FOUND", "门店 " + outletId + " 不存在"));

    // 第 2 步：门店存在，再查订单。查不到 → ORDER_NOT_FOUND
    return orderService.findOrderDetail(outletId, orderId, outlet.zoneId())
      .orElseThrow(() -> new NotFoundException("ORDER_NOT_FOUND", "门店 " + outletId + " 下没有订单 " + orderId));
  }
}


