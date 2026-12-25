package com.ecosa.lab.report;

import java.math.BigDecimal;

/**
 * @author Oliver
 */
public record Payment(
  BigDecimal adyenPOS,
  BigDecimal cash
) {
}
