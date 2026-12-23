package com.ecosa.lab.order.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * @author Oliver
 */
public record PosOrder(
    int id,
    String reference, // 订单号
    LocalDateTime orderDate,
    BigDecimal totalPaid,
    int stateId,
    OrderState state,
    String stateName,
    String payment
) {
}
