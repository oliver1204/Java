package com.ecosa.lab.outlet.domain;

import java.time.DateTimeException;
import java.time.ZoneId;

/**
 * 一家线下门店，对应 PS 表 ps_wkpos_outlets 的一行（只取了需要的列）。
 *
 * <p>【语法点：record，Java 16+】
 * record 是"只装数据、不可修改"的类，相当于 TypeScript 里的：</p>
 * <pre>
 *   type Outlet = Readonly&lt;{ id: number; name: string; city: string; ... }&gt;
 * </pre>
 * <p>写这一行，编译器会自动生成：
 * 构造器 new Outlet(...)、读取方法 outlet.name()（注意是方法，带括号，不是 outlet.name）、
 * equals / hashCode / toString。
 * 你在书里学的普通类，需要手写 private 字段 + getter + 构造器，record 把这些全省了。</p>
 *
 * <p>SCM 里大量使用 record 表示"查询结果"和"接口返回值"，58 个文件里都有 public record。</p>
 *
 * <p>【语法点：int 和 Integer】
 * idWarehouse 用的是 Integer 而不是 int，因为数据库里这一列允许 NULL。
 * int 是基本类型，不能为 null；Integer 是它的包装类，可以为 null。
 * 规则：数据库列可空 → 用包装类型。</p>
 */
public record Outlet(
    int id,
    String name,
    String city,
    String postcode,
    Integer idWarehouse,
    boolean active,
    String phone,
    String timezone
) {
  private static final ZoneId DEFAULT_ZONE = ZoneId.of("Australia/Sydney");

  public ZoneId zoneId() {
    if (this.timezone == null || this.timezone.isBlank()) {
      return DEFAULT_ZONE;
    }
    try {
      return ZoneId.of(this.timezone);
    } catch (DateTimeException e) {
      return DEFAULT_ZONE;
    }
  }
}


