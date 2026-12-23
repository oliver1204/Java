package com.ecosa.lab.order.service;

import com.ecosa.lab.order.domain.OrderState;
import com.ecosa.lab.order.domain.PosOrder;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * @author Oliver
 */
@Service
public class OrderService {
  private static final String FROM_WHERE = """
       FROM ps_wkpos_order w
       JOIN ps_orders o ON o.id_order = w.id_order
       LEFT JOIN ps_order_state_lang osl
            ON osl.id_order_state = o.current_state AND osl.id_lang = 1
       WHERE w.id_wkpos_outlet = ?
         AND w.order_date >= ?
         AND w.order_date <  ?
      """;
  private static final String SELECT_ORDER = """
        SELECT w.id_wkpos_order, w.reference, w.order_date,
                o.total_paid_tax_incl, o.current_state, osl.name AS state_name, o.payment
      """;
  private static final String SELECT_COUNT_ORDER = """
        SELECT COUNT(*)
      """;
  private final JdbcTemplate psJdbc;

  public OrderService(@Qualifier("psSlaveJdbc") JdbcTemplate psJdbc) {
    this.psJdbc = psJdbc;
  }

  private static PosOrder mapPosOrder(ResultSet rs) throws SQLException {
        int stateId = rs.getInt("current_state");
    return new PosOrder(
        rs.getInt("id_wkpos_order"),
        rs.getString("reference"),
        rs.getObject("order_date", LocalDateTime.class),
        rs.getBigDecimal("total_paid_tax_incl"),
        stateId,
        OrderState.fromId(stateId),
        rs.getString("state_name"),
        rs.getString("payment")
    );
  }

  public List<PosOrder> listOrders(int outletId, LocalDateTime start, LocalDateTime end, int page, int size, OrderState state) {
    Where w = buildWhere(outletId, start, end, state);
    List<Object> args = new ArrayList<>(w.args());
    args.add(size);
    args.add((page - 1) * size);
    return psJdbc.query(
        SELECT_ORDER + w.sql() + "ORDER BY w.order_date DESC, w.id_wkpos_order DESC LIMIT ? OFFSET ?",
        (res, rowNum) -> mapPosOrder(res),
        args.toArray()
    );
  }

  public int countOrders(int outletId, LocalDateTime start, LocalDateTime end, OrderState state) {
    Where w = buildWhere(outletId, start, end, state);
    return psJdbc.queryForObject(
        SELECT_COUNT_ORDER + w.sql(),
        Integer.class,
        w.args().toArray()
    );
  }

  private record Where(
      String sql,
      List<Object> args) {
  }

  private Where buildWhere(int outletId, LocalDateTime start, LocalDateTime end, OrderState state) {
    List<Object> args = new ArrayList<>(List.of(outletId, start, end));
    StringBuilder where = new StringBuilder(FROM_WHERE);

    if (state == OrderState.UNKNOWN) {
      List<Integer> ids = OrderState.knownIds();

      where.append(" AND o.current_state NOT IN (")
          .append(String.join(", ", Collections.nCopies(ids.size(), "?")))
          .append(") ");
      args.addAll(ids);
    } else if (state != null) {
      where.append(" AND o.current_state = ? ");
      args.add(state.getId());
    }

    return new Where(where.toString(), args);
  }
}
