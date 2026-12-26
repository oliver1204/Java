# 数据表字段含义
按命名规律推断字段含义

| 写法                              |一般含义|
|---------------------------------|---|
| `id_表名`，在自己的表里                  |主键|
| `id_xxx`，在别的表里                  |指向 ps_xxx 的主键|
| `_lang`，结尾的表                 |多语言文本，要配合 id_lang 查|
| `_tax_incl`/ `_tax_excl` 结尾的表   |含税 / 不含税|
| `_date_add`/ `_date_upd`        |创建 / 更新时间|


## ps_wkpos_order

POS 订单表，记录订单由哪个门店、哪个员工下单。表里没有金额和状态，需要 JOIN `ps_orders` 获取。

| 字段 | 类型 | 可空 | 含义 |
|---|---|---|---|
| `id_wkpos_order` | int unsigned | 否 | 本表主键，自增。用于查询、排序、接口路径 |
| `id_order` | int | 否 | 对应 `ps_orders.id_order` |
| `reference` | varchar(20) | 否 | 订单号，给人看的。数据库不保证唯一 |
| `offline_reference` | varchar(10) | 否 | POS 断网时本地生成的临时单号 |
| `active` | tinyint | 否 | 是否有效，默认 1 |
| `id_wkpos_outlet_employee` | int | 否 | 下单的门店员工 |
| `id_wkpos_cart_creator_employee` | int unsigned | 是 | 最初创建购物车的员工，可能和下单人不同 |
| `id_wkpos_outlet` | int | 否 | 所属门店 |
| `order_date` | datetime | 否 | 下单时间，时区待验证 |
| `date_upd` | datetime | 否 | 最后更新时间 |

- id_wkpos_order 是给程序用的，POS 订单表自己的 id，自增主键，唯一且查询快。
- reference 是给人看的。在 ps_orders 里，一次结账拆成多个订单时，它们会共用同一个 reference。
- id_order 指向 ps_orders 的 id，你的 JOIN ps_orders o ON o.id_order = w.id_order 用的就是它。
- reference 和 ps_orders.reference 是同一个值（2026-12-23 验证，30240 条全部一致）。但数据库没有约束，也不保证唯一，两表关联要用 id_order，不要用 reference。

## ps_orders

PrestaShop 的订单主表，所有渠道的订单都在这里，金额和状态以它为准。POS 订单通过 `ps_wkpos_order.id_order` 关联过来。

### 标识和关联

| 字段 | 类型 | 可空 | 含义                                                                |
|---|---|---|-------------------------------------------------------------------|
| `id_order` | int unsigned | 否 | 本表主键，自增                                                           |
| `mg_id_order` | int | 是 | 对应 Magento 的 `mg_sales_flat_order.entity_id`，应为旧系统迁移来的订单          |
| `reference` | varchar(20) | 是 | 订单号，给人看的。数据库不保证唯一，和 ps_wkpos_order 的 reference 是同一个值                                                |
| `id_shop_group` | int unsigned | 否 | 店铺组                                                               |
| `id_shop` | int unsigned | 否 | PrestaShop 店铺，不是 POS 门店                                           |
| `id_location` | int | 否 | 零售门店的仓库编号，对应 `ps_wkpos_outlets.id_warehouse`，不是 `id_wkpos_outlet` |
| `id_carrier` | int unsigned | 否 | 承运商                                                               |
| `id_lang` | int unsigned | 否 | 下单时使用的语言                                                          |
| `id_sales` | varchar(16) | 是 | 销售人员标识                                                            |
| `id_customer` | int unsigned | 否 | 客户                                                                |
| `id_cart` | int unsigned | 否 | 生成该订单的购物车                                                         |
| `id_currency` | int unsigned | 否 | 下单币种，关联 `ps_currency.id_currency`。<br/>AU 库：1=EUR（停用），2=USD，3=CAD，4=HKD（停用），5=AUD，6=NZD，7=JPY。<br/>订单实际只用到 5 个：AUD、NZD、USD、JPY、CAD。各站点的 id 不通用 |
| `id_address_delivery` | int unsigned | 否 | 收货地址                                                              |
| `id_address_invoice` | int unsigned | 否 | 账单地址                                                              |
| `pending_id_cart` | int unsigned | 是 | 待处理的购物车，可能和换货、改单有关                                                |
| `secure_key` | varchar(32) | 否 | 客户安全密钥，用于校验订单归属。不要返回给前端                                           |

- ps_wkpos_outlets.id_warehouse 仓库编号，这个门店对应哪个仓库
- ps_orders.id_location 门店的仓库编号，存的就是门店的 id_warehouse，线上订单没有门店，是 0。

### 状态和标记

| 字段 | 类型 | 可空 | 含义 |
|---|---|---|---|
| `current_state` | int unsigned | 否 | 当前状态，对应 `ps_order_state.id_order_state`，Java 里是 `OrderState` |
| `valid` | int unsigned | 否 | 是否计为有效订单（一般是已付款），由订单状态决定 |
| `flag_printed` | enum('1','0') | 是 | 是否已打印 |
| `flag_booked` | enum('1','0') | 是 | 是否已预约物流 |
| `flag_excel` | enum('0','1') | 否 | 是否已导出 Excel |
| `exclude_cogs` | tinyint(1) | 否 | 是否不计入 COGS（销售成本） |
| `refund_session_data` | text | 是 | 退款过程的临时数据 |

#### current_state
| id | OrderState | 含义                         |
|---|---|----------------------------|
| 3 | `PROCESSING` | 处理中, 订单已付款，正在备货或准备发货，但还没发出 |
| 4 | `SHIPPED` | 已发货                        |
| 5 | `COMPLETED` | 已完成                        |
| 6 | `CANCELED` | 已取消                        |
| 7 | `REFUNDED` | 已退款                        |
| 9 | `ON_BACKORDER` | 缺货待补,顾客已经付了钱，只是货还没发        |
| 19 | `PARTIALLY_SHIPPED` | 部分发货                       |
| 20 | `REFUNDED_NOT_RETURN_TO_STOCK` | 已退款，商品不退回库存                |
| 22 | `PENDING_EXCHANGE_PAYMENT` | 换货待付款                      |
| 25 | `ON_HOLD` | 暂停处理。挂起的订单还在，没取消也没退款，只是暂时不往下走（不备货、不发货），要等某件事解决了再恢复。                      |
| 33 | `PENDING_REFUND` | 待退款                        |
| 34 | `PENDING_EXCHANGE` | 待换货                        |
| 35 | `WAITING_FOR_PAYMENT` | 等待付款                       |

### 支付

| 字段 | 类型 | 可空 | 含义 |
|---|---|---|---|
| `payment` | varchar(255) | 否 | 支付方式的显示名称 |
| `payment_gateway` | varchar(255) | 是 | 支付网关 |
| `module` | varchar(255) | 是 | 创建该订单的支付模块名 |
| `conversion_rate` | decimal(13,6) | 否 | 下单时，订单币种相对默认币种的汇率 |

### 金额

| 字段 | 类型 | 可空 | 含义 |
|---|---|---|---|
| `total_paid` | decimal(20,6) | 否 | 订单应付总额，一般等于 `total_paid_tax_incl` |
| `total_paid_tax_incl` | decimal(20,6) | 否 | 订单应付总额，含税。`OrderService` 用的是它 |
| `total_paid_tax_excl` | decimal(20,6) | 否 | 订单应付总额，不含税 |
| `total_paid_real` | decimal(20,6) | 否 | 实际已收金额 |
| `total_products` | decimal(20,6) | 否 | 商品小计，**不含税** |
| `total_products_wt` | decimal(20,6) | 否 | 商品小计，**含税**（wt = with tax） |
| `total_discounts` | decimal(20,6) | 否 | 折扣总额，一般等于 `total_discounts_tax_incl` |
| `total_discounts_tax_incl` / `_tax_excl` | decimal(20,6) | 否 | 折扣总额，含税 / 不含税 |
| `total_shipping` | decimal(20,6) | 否 | 运费，一般等于 `total_shipping_tax_incl` |
| `total_shipping_tax_incl` / `_tax_excl` | decimal(20,6) | 否 | 运费，含税 / 不含税 |
| `carrier_tax_rate` | decimal(10,3) | 否 | 运费税率，单位是百分比 |
| `total_wrapping` | decimal(20,6) | 否 | 礼品包装费，一般等于 `total_wrapping_tax_incl` |
| `total_wrapping_tax_incl` / `_tax_excl` | decimal(20,6) | 否 | 礼品包装费，含税 / 不含税 |
| `round_mode` | tinyint(1) | 否 | 舍入方式，默认 2 为四舍五入 |
| `round_type` | tinyint(1) | 否 | 舍入时机：1 = 每件商品，2 = 每行，3 = 总额 |

### 配送和自提

| 字段 | 类型 | 可空 | 含义 |
|---|---|---|---|
| `require_signature` | tinyint unsigned | 是 | 0 = 放门口，1 = 需要签收 |
| `dispatch_date` | date | 是 | 发货日期 |
| `arrival_date` | date | 否 | 送达日期，应为预计或客户选择的日期 |
| `service_code` | tinyint | 否 | 配送时段，取值见下表 |
| `catchment_arrival_date` | date | 否 | 按配送区域（catchment）计算的送达日期 |
| `catchment_service_code` | int unsigned | 否 | 按配送区域计算的配送时段 |
| `collection_date` | date | 是 | 揽收或取件日期 |
| `no_auto_ship` | date | 是 | 和暂停自动发货有关。类型是日期，不是布尔值 |
| `shipping_number` | varchar(64) | 是 | 物流单号 |
| `store_pick_up_date` | date | 是 | 到店自提日期 |
| `store_pick_up_timeslot` | int unsigned | 是 | 到店自提时段，编码含义未知 |

`service_code` 取值（来自字段注释，没有 9、10、11）：

| 值 | 时段 | 值 | 时段 |
|---|---|---|---|
| 1 | 8am-11pm（注释原文，疑似笔误） | 14 | JP 14-16 |
| 2 | 2pm-6pm | 15 | JP 16-18 |
| 3 | 5pm-8pm | 16 | JP 18-21 |
| 4 | 8am-1pm | 17 | AU 8-12 |
| 5 | 1pm-6pm | 18 | AU 13-17 |
| 6 | NZ 上午 | 19 | AU 17-21 |
| 7 | NZ 下午 | 20 | AU 当日达 14-18 |
| 8 | NZ 晚上 | 21 | AU 次日达 10-14 |
| 12 | JP 9-12 | 22 | AU 次日达 14-18 |
| 13 | JP 12-14 | | |

### 单据和时间

| 字段 | 类型 | 可空 | 含义 |
|---|---|---|---|
| `invoice_number` | int unsigned | 否 | 发票号，0 表示还没生成 |
| `invoice_date` | datetime | 否 | 发票生成时间 |
| `delivery_number` | int unsigned | 否 | 送货单号，0 表示还没生成。不是物流单号 |
| `delivery_date` | datetime | 否 | 送货单生成时间，不是送达时间 |
| `date_add` | datetime | 否 | 订单创建时间，时区待验证 |
| `date_upd` | datetime | 否 | 最后更新时间 |

### 其他

| 字段 | 类型 | 可空 | 含义 |
|---|---|---|---|
| `recyclable` | tinyint unsigned | 否 | PrestaShop 自带字段（可回收包装），和 Ecosa 的回收产品无关 |
| `gift` | tinyint unsigned | 否 | 是否需要礼品包装 |
| `gift_message` | text | 是 | 礼品留言 |
| `mobile_theme` | tinyint(1) | 否 | 是否通过移动端主题下单 |

- id_location 和门店的 id_warehouse 基本一致（2026-12-23 验证，30240 条 POS 订单中 9 条不一致，其中 id_location 为 0 的有 5 条，原因未查）。按门店筛选用 ps_wkpos_order.id_wkpos_outlet，不要用 id_location。
- total_products 不含税，total_products_wt 含税，字段名看不出来，容易用错。
- total_paid_tax_incl 是应付，total_paid_real 是实收，算营业额前先确认要用哪个。
- 金额是 decimal，Java 里用 BigDecimal，不要用 double。
- flag_* 是字符串 enum，SQL 里要写 `flag_printed = '1'`。写成 `= 1` 比的是 enum 的序号，不是值。
- invoice_date、delivery_date 不允许为空，还没生成时可能存的是 `0000-00-00 00:00:00`，Java 读取时可能报错。


## ps_order_detail

订单行表，一行是订单里的一种商品。通过 `id_order` 关联 `ps_orders`，一张订单对应多行。

> 以下按 PrestaShop 标准结构整理，还没有和实际表结构核对，可能缺少公司自己加的字段，也可能有个别字段不存在。核对后再补类型和可空。

### 标识和关联

| 字段 | 含义 |
|---|---|
| `id_order_detail` | 本表主键，自增 |
| `id_order` | 所属订单，对应 `ps_orders.id_order`，不是 `id_wkpos_order` |
| `id_order_invoice` | 所属发票，对应 `ps_order_invoice` |
| `id_warehouse` | 该行商品的仓库 |
| `id_shop` | PrestaShop 店铺，不是 POS 门店 |

### 商品

| 字段 | 含义 |
|---|---|
| `product_id` | 商品 id，对应 `ps_product.id_product` |
| `product_attribute_id` | 商品规格 id，对应 `ps_product_attribute.id_product_attribute`，0 表示没有规格 |
| `id_customization` | 商品定制信息，1.7 版本才有 |
| `product_name` | 下单时的商品名称，一般包含规格 |
| `product_reference` | SKU，不是订单号，可能为空 |
| `product_supplier_reference` | 供应商的商品编号 |
| `product_ean13` / `product_upc` / `product_isbn` | 商品条码，`product_isbn` 在 1.7 版本才有 |
| `product_weight` | 单件重量 |

### 数量

| 字段 | 含义 |
|---|---|
| `product_quantity` | 购买数量 |
| `product_quantity_in_stock` | 下单时有库存的数量 |
| `product_quantity_refunded` | 已退款数量 |
| `product_quantity_return` | 已退货数量 |
| `product_quantity_reinjected` | 退回后重新入库的数量 |

### 价格

| 字段 | 含义 |
|---|---|
| `unit_price_tax_incl` / `unit_price_tax_excl` | 成交单价，含税 / 不含税 |
| `total_price_tax_incl` / `total_price_tax_excl` | 该行总价（单价 × 数量），含税 / 不含税 |
| `product_price` | 商品折扣前单价，不含税 |
| `original_product_price` | 商品原价，不含税 |
| `original_wholesale_price` | 下单时的批发价（成本） |
| `purchase_supplier_price` | 供应商采购价 |
| `total_shipping_price_tax_incl` / `total_shipping_price_tax_excl` | 该行分摊的运费，含税 / 不含税 |

### 折扣

| 字段 | 含义 |
|---|---|
| `reduction_percent` | 商品折扣百分比 |
| `reduction_amount` | 商品折扣金额 |
| `reduction_amount_tax_incl` / `reduction_amount_tax_excl` | 商品折扣金额，含税 / 不含税 |
| `group_reduction` | 客户组折扣百分比 |
| `product_quantity_discount` | 批量购买的折扣 |
| `discount_quantity_applied` | 是否使用了批量折扣 |

### 税

| 字段 | 含义 |
|---|---|
| `id_tax_rules_group` | 税率规则组 |
| `tax_computation_method` | 多个税种的计算方式 |
| `tax_name` / `tax_rate` | 税名 / 税率。可能没有写入，算税额用含税价减不含税价 |
| `ecotax` / `ecotax_tax_rate` | 环保税 / 环保税的税率 |

### 虚拟商品下载

| 字段 | 含义 |
|---|---|
| `download_hash` | 下载链接的标识 |
| `download_nb` | 已下载次数 |
| `download_deadline` | 下载截止时间 |

- 商品 id 在这里叫 product_id，不是 id_product；规格 id 叫 product_attribute_id，不是 id_product_attribute。
- 商品名称和价格是下单时的快照，商品后来改名、改价不影响历史订单，所以查订单行不需要 JOIN ps_product。
- 购物车优惠券的折扣记在 ps_orders.total_discounts，不在订单行里，所以各行总价相加不一定等于订单总额。
- 一张订单有多行，和 ps_orders JOIN 后订单会重复，不要直接对订单金额做 SUM。


## ps_order_state_lang

订单状态的多语言名称表，一行是一个状态在一种语言下的名称。状态本身的设置（颜色、是否算已付款等）在 `ps_order_state`。

> `id_order_state`、`id_lang`、`name` 在 `OrderService` 里已经用到；`template` 和主键按 PrestaShop 标准结构整理，还没有和实际表结构核对。

| 字段 | 含义                                                                           |
|---|------------------------------------------------------------------------------|
| `id_order_state` | 订单状态 id，对应 `ps_order_state.id_order_state`，也就是 `ps_orders.current_state` 的值 stateId |
| `id_lang` | 语言 id，对应 `ps_lang.id_lang`                                                   |
| `name` | 状态名称，给人看的                                                                    |
| `template` | 切换到该状态时，发给客户的邮件模板名，不发邮件时为空                                                   |

- 主键是 (id_order_state, id_lang) 两个字段一起，同一个状态每种语言各一行。
- JOIN 时必须带上 id_lang，否则有几种语言，订单就会重复几行。
- id_lang 条件要写在 ON 里，不要写在 WHERE 里。写在 WHERE 里，LEFT JOIN 会变成 JOIN 的效果，没有对应名称的订单会被过滤掉。
- 程序里判断状态用 id（OrderState），不要用 name，名称可以在后台修改。

```sql
LEFT JOIN ps_order_state_lang osl
     ON osl.id_order_state = o.current_state AND osl.id_lang = 1
```


## ps_wkpos_outlets

POS 门店表，一行是一家线下门店。

> 只包含 `OutletService` 里用到的 8 个字段，实际表里可能还有别的字段。还没有和建表语句核对。

| 字段 | 含义 |
|---|---|
| `id_wkpos_outlet` | 门店 id，`ps_wkpos_order.id_wkpos_outlet` 指向它 |
| `name` | 门店名称 |
| `city` | 所在城市，部分门店没有填 |
| `postcode` | 邮编 |
| `id_warehouse` | 门店对应的仓库编号，可能为 NULL，对应关系见下面的对照表 |
| `active` | 是否启用，1 = 启用 |
| `phone` | 门店电话 |
| `timezone` | 门店所在时区，格式如 `Australia/Sydney`，可能为空 |

- 表名是复数 outlets，字段名 id_wkpos_outlet 是单数，写 SQL 时容易写错。
- id_warehouse 可能为 NULL，Java 里用 `rs.getObject("id_warehouse", Integer.class)`，用 getInt 会变成 0。
- timezone 为空或格式不对时，`Outlet.zoneId()` 会当作 Australia/Sydney 处理。门店分布在澳洲东部、西澳和新西兰，按“今天”查订单时，每个门店的起止时间可能不同。


## 门店和仓库对照

来自 `ps_wkpos_outlets`，2026-12-23 查询，当时 10 个门店全部启用（active = 1）。新开门店后要重新查。

| id_warehouse | id_wkpos_outlet | 门店 |
|---|---|---|
| 18 | 1 | Ecosa Geelong - Mel |
| 23 | 3 | Ecosa Midland - WA |
| 24 | 2 | Ecosa Nunawading - VIC |
| 25 | 4 | Ecosa Penrith - Syd |
| 26 | 5 | Ecosa Bennetts Green - Syd |
| 27 | 6 | Ecosa Alexandria - Syd |
| 28 | 7 | Ecosa Hoppers Crossing - Mel |
| 29 | 8 | Ecosa Westgate - Akl |
| 30 | 9 | Ecosa Moorabbin - Mel |
| 31 | 10 | Ecosa O'Connor - Per |

- 目前一个门店对应一个仓库，没有共用。
- 两个编号的顺序不完全一致（23 对应门店 3，24 对应门店 2），不能靠加减推算，要查表。
- ps_warehouse 里查不到这些仓库的名称，要显示名称就用 ps_wkpos_outlets.name。

```sql
SELECT id_warehouse, id_wkpos_outlet, name, city, active
FROM ps_wkpos_outlets
ORDER BY id_warehouse;
```
