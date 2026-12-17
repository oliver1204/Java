package com.ecosa.lab.outlet.service;

import com.ecosa.lab.outlet.domain.Outlet;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * 门店相关的业务逻辑 + 数据读取。
 *
 * <p>对照 PHP：wkpos 里是 classes/wkposoutlets.php（WkPosOutlets 类）
 * 用 Db::getInstance()->executeS($sql) 查库。
 * 这里换成 JdbcTemplate.query(sql, 行映射, 参数)。</p>
 *
 * <p>SCM 的风格：大部分 Service 直接注入 JdbcTemplate 写 SQL，不用 JPA/ORM。
 * 好处是 SQL 一目了然，和 PS 的表结构直接对应。</p>
 */
@Service // 告诉 Spring：请创建一个 OutletService 实例，其他类需要时注入给它
public class OutletService {
  /*
   * 【语法点：static final 常量 + 文本块 """ """（Java 15+）】
   * 文本块相当于 JS 的模板字符串 `...`，可以跨行，但不支持 ${} 插值。
   * SQL 参数一律用 ? 占位，由 JdbcTemplate 负责转义，防止 SQL 注入。
   * （对比 PHP 里的 'WHERE id = '.(int)$id 和 pSQL($x)：手动转义，漏一次就是漏洞）
   */
  private static final String SELECT_OUTLET = """
      SELECT id_wkpos_outlet, name, city, postcode, id_warehouse, active
      FROM ps_wkpos_outlets
      """;

  /*
   * 【语法点：final 字段 + 构造器注入】
   * final 表示赋值一次后不能再改（类似 JS 的 const）。
   * 依赖通过构造器参数传进来，Spring 创建 OutletService 时会自动把 psSlaveJdbc 传给它。
   * SCM 所有 Service / Controller 都是这个写法（见 ReplenishmentJobController 的构造器）。
   */
  private final JdbcTemplate psJdbc;
//  private String currentUser;

  public OutletService(@Qualifier("psSlaveJdbc") JdbcTemplate psJdbc) {
    this.psJdbc = psJdbc;
  }

  /*
   * 【语法点：checked exception（受检异常）】
   * rs.getInt(...) 声明了 throws SQLException，Java 要求调用方要么 try/catch，
   * 要么在方法签名上继续 throws。JS 里没有这个概念，是 Java 的特色（也是常被吐槽的地方）。
   */
  private static Outlet mapOutlet(ResultSet rs) throws SQLException {
    return new Outlet(
        rs.getInt("id_wkpos_outlet"),
        rs.getString("name"),
        rs.getString("city"),
        rs.getString("postcode"),
        // getObject(列, Integer.class)：列为 NULL 时返回 null。
        // 如果用 getInt，NULL 会被悄悄变成 0，这是一个很常见的坑。
        rs.getObject("id_warehouse", Integer.class),
        rs.getBoolean("active")
    );
  }


  /**
   * 所有门店，按 id 排序。
   */
  public List<Outlet> listOutlets() {
    /*
     * 【语法点：lambda 表达式】
     * (rs, rowNum) -> new Outlet(...) 就是 JS 的 (rs, rowNum) => new Outlet(...)。
     * JdbcTemplate 每读到一行，就调用一次这个函数，把一行数据（ResultSet rs）转成一个 Outlet 对象，
     * 最后收集成 List<Outlet>。效果类似 rows.map(row => ({...}))。
     *
     * 【语法点：泛型 List<Outlet>】
     * 相当于 TS 的 Outlet[] / Array<Outlet>，尖括号里写元素类型。
     */
    return psJdbc.query(
        SELECT_OUTLET + " ORDER BY id_wkpos_outlet",
        (rs, rowNum) -> mapOutlet(rs)
    );
  }

  /**
   * 按 id 查一家门店。
   *
   * <p>【语法点：Optional】
   * 返回 Optional&lt;Outlet&gt; 而不是可能为 null 的 Outlet，
   * 等于在类型上告诉调用方："可能查不到，你必须处理这种情况"。
   * 类似 TS 里返回 Outlet | undefined，但编译器会逼你处理。</p>
   */
  public Optional<Outlet> findOutlet(int id) {
    List<Outlet> rows = psJdbc.query(
        SELECT_OUTLET + " WHERE id_wkpos_outlet = ?",  // ① SQL，参数用 ? 占位
        (rs, rowNum) -> mapOutlet(rs),   // ② 行映射：每行怎么变成对象
        id // 依次填进 SQL 里的 ?    // ③ 依次填进 ? 的参数
    );
    // stream().findFirst()：取第一个元素，没有就是 Optional.empty()
    // 真正生成 Optional 请求
    return rows.stream().findFirst();
  }

  public Outlet findOutletStrict(int id) {
    return psJdbc.queryForObject(
        SELECT_OUTLET + " WHERE id_wkpos_outlet = ?",  // ① SQL，参数用 ? 占位
        (rs, rowNum) -> mapOutlet(rs),   // ② 行映射：每行怎么变成对象
        id);
  }

  public int countOutlets() {
    return psJdbc.queryForObject("SELECT COUNT(*) FROM ps_wkpos_outlets", Integer.class);
  }

  public Optional<Outlet> updateOutletName(int id, String name) {
    psJdbc.update("UPDATE ps_wkpos_outlets SET name = ? WHERE id_wkpos_outlet = ?", name, id);

    return psJdbc.query(
        SELECT_OUTLET + " WHERE id_wkpos_outlet = ?",
        (rs, rowNum) -> mapOutlet(rs),
        id
    ).stream().findFirst();
  }

}
