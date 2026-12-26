package com.ecosa.lab.order.domain;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author Oliver
 */
public enum OrderState {
  COMPLETED(5, OrderCategory.SALE),
  PROCESSING(3, OrderCategory.SALE),
  SHIPPED(4, OrderCategory.SALE),
  PARTIALLY_SHIPPED(19, OrderCategory.SALE),
  ON_BACKORDER(9, OrderCategory.SALE),
  PENDING_EXCHANGE(34, OrderCategory.SALE),
  PENDING_EXCHANGE_PAYMENT(22, OrderCategory.SALE),

  REFUNDED(7, OrderCategory.REFUND),
  REFUNDED_NOT_RETURN_TO_STOCK(20, OrderCategory.REFUND),
  PENDING_REFUND(33, OrderCategory.REFUND),

  ON_HOLD(25, OrderCategory.EXCLUDED),
  CANCELED(6, OrderCategory.EXCLUDED),
  WAITING_FOR_PAYMENT(35, OrderCategory.EXCLUDED),
  UNKNOWN(0, OrderCategory.EXCLUDED);

  private final int id;
  private final OrderCategory orderCategory;


  OrderState(int id, OrderCategory orderCategory) {
    this.id = id;
    this.orderCategory = orderCategory;
  }

  public int getId() {
    return id;
  }

  public OrderCategory getOrderCategory() {
    return orderCategory;
  }

  public static List<Integer> knownIds() {
    List<Integer> ids = new ArrayList<>();
    for (OrderState state : values()) {
      if (state != UNKNOWN) {
        ids.add(state.id);
      }
    }
    return List.copyOf(ids);
  }

  private static final Map<Integer, OrderState> BY_ID = new HashMap<>();

  static {
    for (OrderState state : values()) {
      OrderState item = BY_ID.put(state.id, state);
      if (item != null) {
        throw new IllegalStateException(
            "重复的 id " + state.id + " : " +
                state.name() + " 和 " + item.name()
        );
      }
    }
  }

  public static OrderState fromId(int id) {
    return BY_ID.getOrDefault(id, UNKNOWN);
  }
}
