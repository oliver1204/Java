package com.ecosa.lab.order.domain;

/**
 * @author Oliver
 */
public enum OrderCategory {
  SALE,
  REFUND,
  EXCLUDED;

  public boolean countsAsSale() {
    return switch (this) {
      case SALE, REFUND -> true;
      case EXCLUDED -> false;
    };
  }

  public boolean countsAsRefund() {
    return switch (this) {
      case REFUND -> true;
      case SALE, EXCLUDED -> false;
    };
  }

}
