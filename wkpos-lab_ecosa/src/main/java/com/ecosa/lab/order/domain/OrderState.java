package com.ecosa.lab.order.domain;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author Oliver
 */
public enum OrderState {
  COMPLETED(5),
  REFUNDED(7),
  PROCESSING(3),
  PARTIALLY_SHIPPED(19),
  REFUNDED_NOT_RETURN_TO_STOCK(20),
  ON_BACKORDER(9),
  PENDING_EXCHANGE(34),
  PENDING_REFUND(33),
  SHIPPED(4),
  ON_HOLD(25),
  CANCELED(6),
  WAITING_FOR_PAYMENT(35),
  PENDING_EXCHANGE_PAYMENT(22),
  UNKNOWN(0);

  private final int id;

  OrderState(int id) {
    this.id = id;
  }

  public int getId() {
    return id;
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
