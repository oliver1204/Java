package com.ecosa.lab.order.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * @author Oliver
 */
public record OrderDetail(
  int posOrderId,
  int orderId,
  String reference,
  String storeName,
  String customerFirstname,
  String customerLastname,
  String address,
  int stateId,
  OrderState state,
  String stateName,
  String payment,
  LocalDateTime orderDate,
  String currency,
  List<OrderLine> orderLines,
  BigDecimal shippingPrice,
  BigDecimal discountPrice
) {
  public OrderDetail withLines(List<OrderLine> orderLines) {
    return new OrderDetail(
      posOrderId, orderId, reference, storeName,
      customerFirstname, customerLastname, address,
      stateId, state, stateName, payment, orderDate, currency,
      orderLines,                           // ← 唯一变化的地方：用参数传进来的新 lines
      shippingPrice, discountPrice
    );
  }
}


