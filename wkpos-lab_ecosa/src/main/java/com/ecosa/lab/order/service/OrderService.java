package com.ecosa.lab.order.service;

import com.ecosa.lab.order.domain.*;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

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
  private static final String SELECT_COUNT = """
      SELECT COUNT(*)
    """;
  private final JdbcTemplate psJdbc;
  private static final ZoneId DB_ZONE = ZoneId.of("Australia/Sydney");

  public OrderService(@Qualifier("psSlaveJdbc") JdbcTemplate psJdbc) {
    this.psJdbc = psJdbc;
  }

  public List<PosOrder> listOrders(int outletId, LocalDateTime start, LocalDateTime end, int page, int size, OrderState state, String reference, ZoneId zone) {
    Where w = buildWhere(outletId, start, end, state, reference, zone);
    List<Object> args = new ArrayList<>(w.args());
    args.add(size);
    args.add((page - 1) * size);
    return psJdbc
      .query(SELECT_ORDER + w.sql() + "ORDER BY w.order_date DESC, w.id_wkpos_order DESC LIMIT ? OFFSET ?",
        (res, rowNum) -> mapPosOrder(res, zone),
        args.toArray());
  }

  private static final String SELECT_ORDER_DETAIL = """
    SELECT w.id_wkpos_order,
           o.id_order,
           o.reference,
           o.current_state,
           o.payment, o.date_add AS order_date, cur.iso_code AS currency,
           wo.name AS store_name, cus.firstname,
           cus.lastname,
           addr.address1,
           osl.name AS state_name,
           o.total_discounts,
           o.total_shipping_tax_incl
    """;

  private static final String SELECT_ORDER_PRODUCT_DETAIL = """
    SELECT detail.product_id,
           detail.product_name,
           detail.product_quantity,
           detail.original_product_price,
           detail.unit_price_tax_incl
    """;

  private static final String WHERE_ORDER_DETAIL = """
    FROM ps_orders AS o
    JOIN ps_wkpos_order w ON w.id_order = o.id_order
    JOIN ps_wkpos_outlets wo ON wo.id_wkpos_outlet = w.id_wkpos_outlet
    LEFT JOIN ps_customer cus ON o.id_customer = cus.id_customer
    LEFT JOIN ps_address addr ON o.id_address_delivery = addr.id_address
    LEFT JOIN ps_currency cur ON o.id_currency = cur.id_currency
    
    LEFT JOIN ps_order_state_lang osl
          ON osl.id_order_state = o.current_state AND osl.id_lang = 1
    WHERE w.id_wkpos_outlet = ? AND w.id_wkpos_order = ?
    """;

  private static final String WHERE_ORDER_PRODUCT_DETAIL = """
    FROM ps_orders AS o
    JOIN ps_wkpos_order w ON w.id_order = o.id_order
    JOIN ps_order_detail detail ON o.id_order = detail.id_order
    
    WHERE w.id_wkpos_outlet = ? AND w.id_wkpos_order = ?
    """;

  // 方式一：
  // wither， 先占位，再 withLines(...)
  // 适合场景： record，且对象先建好、后补数据
  public Optional<OrderDetail> findOrderDetail(int outletId, int orderId, ZoneId zone) {
    return psJdbc.query(
        SELECT_ORDER_DETAIL + WHERE_ORDER_DETAIL,
        (rs, rowNum) -> mapOrderDetail(rs, zone),
        outletId,
        orderId
      ).stream().findFirst() // Optional<OrderDetail>，lines 是空的
      .map(orderDetail -> orderDetail.withLines(
          findOrderLineDetail(outletId, orderId)
        )
      ); // 查到订单头才会执行：查商品行并换上
  }

  // 方式二：
  // 把 lines 作为参数传给 mapper   record，字段较多时更简洁
  public Optional<OrderDetail> findOrderDetail2(int outletId, int orderId) {
    List<OrderLine> lines = findOrderLineDetail(outletId, orderId); // 先查商品行

    return psJdbc.query(
      SELECT_ORDER_DETAIL + WHERE_ORDER_DETAIL,
      (rs, rowNum) -> mapOrderDetail2(rs, lines),   // mapper 里用 lines 替换 List.of(), 传 mapper
      outletId, orderId
    ).stream().findFirst(); // 不再需要 .map(withLines)
  }

  public List<OrderLine> findOrderLineDetail(int outletId, int orderId) {
    return psJdbc.query(
      SELECT_ORDER_PRODUCT_DETAIL + WHERE_ORDER_PRODUCT_DETAIL,
      (rs, rowNum) -> mapOrderLineDetail(rs),
      outletId,
      orderId
    );
  }

  private static final String SQL_DAY_ORDER = """
    SELECT w.id_wkpos_order,
      o.reference,
      osl.name AS state_name,
      o.current_state,
      o.payment,
      o.total_paid_tax_incl,
      w.order_date
    FROM ps_wkpos_order w
    JOIN ps_orders o ON o.id_order = w.id_order
    LEFT JOIN ps_order_state_lang osl
         ON osl.id_order_state = o.current_state  AND osl.id_lang = 1
    WHERE w.id_wkpos_outlet = ?
      AND w.order_date >= ?
      AND w.order_date <  ?
    ORDER BY w.order_date, w.id_wkpos_order
    """;

  private static DayOrder mapDayOrder(ResultSet rs, ZoneId zone) throws SQLException {
    int stateId = rs.getInt("current_state");

    return new DayOrder(
      rs.getInt("id_wkpos_order"),
      rs.getString("reference"),
      rs.getString("state_name"),
      OrderState.fromId(stateId),
      rs.getString("payment"),
      rs.getBigDecimal("total_paid_tax_incl"),
      toOutletTime(rs.getObject("order_date", LocalDateTime.class), zone)
    );
  }

  private static PosOrder mapPosOrder(ResultSet rs, ZoneId zone) throws SQLException {
    int stateId = rs.getInt("current_state");
    return new PosOrder(
      rs.getInt("id_wkpos_order"),
      rs.getString("reference"),
      toOutletTime(rs.getObject("order_date", LocalDateTime.class), zone),
      rs.getBigDecimal("total_paid_tax_incl"),
      stateId,
      OrderState.fromId(stateId),
      rs.getString("state_name"),
      rs.getString("payment"));
  }

  private static OrderLine mapOrderLineDetail(ResultSet rs) throws SQLException {
    return new OrderLine(
      rs.getInt("product_id"),
      rs.getString("product_name"),
      rs.getInt("product_quantity"),
      rs.getBigDecimal("original_product_price"),
      rs.getBigDecimal("unit_price_tax_incl"));
  }

  private static OrderDetail mapOrderDetail(ResultSet rs, ZoneId zone) throws SQLException {
    int stateId = rs.getInt("current_state");

    return new OrderDetail(
      rs.getInt("id_wkpos_order"),
      rs.getInt("id_order"),
      rs.getString("reference"),
      rs.getString("store_name"),
      rs.getString("firstname"),
      rs.getString("lastname"),
      rs.getString("address1"),
      stateId,
      OrderState.fromId(stateId),
      rs.getString("state_name"),
      rs.getString("payment"),
      toOutletTime(rs.getObject("order_date", LocalDateTime.class), zone),
      rs.getString("currency"),
      List.of(), // ← 占位：商品行稍后再装进来
      rs.getBigDecimal("total_shipping_tax_incl"),
      rs.getBigDecimal("total_discounts"));
  }

  // 方式二：
  private static OrderDetail mapOrderDetail2(ResultSet rs, List<OrderLine> lines) throws SQLException {
    int stateId = rs.getInt("current_state");

    return new OrderDetail(
      rs.getInt("id_wkpos_order"),
      rs.getInt("id_order"),
      rs.getString("reference"),
      rs.getString("store_name"),
      rs.getString("firstname"),
      rs.getString("lastname"),
      rs.getString("address1"),
      stateId,
      OrderState.fromId(stateId),
      rs.getString("state_name"),
      rs.getString("payment"),
      rs.getObject("order_date", LocalDateTime.class),
      rs.getString("currency"),
      lines, // ← 原来是 List.of()
      rs.getBigDecimal("total_shipping_tax_incl"),
      rs.getBigDecimal("total_discounts"));
  }

  // order_date 存的是悉尼时间
  public List<DayOrder> findDayOrders(int outletId, LocalDate date, ZoneId zone) {
    LocalDateTime start = toDbTime(date, zone);
    LocalDateTime end = toDbTime(date.plusDays(1), zone);                    // 次日 0 点，也要转换

    return psJdbc.query(SQL_DAY_ORDER,
      (rs, rowNum) -> mapDayOrder(rs, zone),
      outletId, start, end);
  }

  // 门店某天的 0 点 → 悉尼时间
  private static LocalDateTime toDbTime(LocalDate date, ZoneId zone) {
    return date.atStartOfDay(zone).withZoneSameInstant(DB_ZONE).toLocalDateTime();
  }

  // 悉尼时间 → 门店时间
  private static LocalDateTime toOutletTime(LocalDateTime dbTime, ZoneId zone) {
    return dbTime.atZone(DB_ZONE).withZoneSameInstant(zone).toLocalDateTime();
  }

  public int countOrders(int outletId, LocalDateTime start, LocalDateTime end, OrderState state, String reference, ZoneId zone) {
    Where w = buildWhere(outletId, start, end, state, reference, zone);
    return psJdbc.queryForObject(SELECT_COUNT + w.sql(), Integer.class, w.args().toArray());
  }

  private record Where(String sql, List<Object> args) {
  }

  // 门店某天的 0 点 → 悉尼时间
  private static LocalDateTime toDbDateTime(LocalDateTime date, ZoneId zone) {
    return date.atZone(zone).withZoneSameInstant(DB_ZONE).toLocalDateTime();
  }

  private Where buildWhere(int outletId, LocalDateTime start, LocalDateTime end, OrderState state, String reference, ZoneId zone) {
    List<Object> args = new ArrayList<>(List.of(outletId, toDbDateTime(start, zone), toDbDateTime(end, zone)));
    StringBuilder where = new StringBuilder(FROM_WHERE);

    if (state == OrderState.UNKNOWN) {
      List<Integer> ids = OrderState.knownIds();

      where.append(" AND o.current_state NOT IN (").append(String.join(", ", Collections.nCopies(ids.size(), "?"))).append(") ");
      args.addAll(ids);
    } else if (state != null) {
      where.append(" AND o.current_state = ? ");
      args.add(state.getId());
    }

    if (reference != null && !reference.isBlank()) {
      args.add(reference);
      where.append(" AND o.reference = ? ");
    }

    return new Where(where.toString(), args);
  }
}
