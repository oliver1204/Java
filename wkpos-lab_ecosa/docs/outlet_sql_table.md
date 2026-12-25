# 门店（POS）相关数据表

字段命名规律见 `sql_table.md` 开头。

## ps_wkpos_payment

POS 支付方式字典表，一行是一种收款方式（现金、Adyen 刷卡等）。表里只有名称和启用状态，没有金额。每笔订单用了哪种方式、付了多少，记在 `ps_wkpos_order_payment`，通过 `id_wkpos_payment` 关联过来。

| 字段 | 类型 | 可空 | 含义 |
|---|---|---|---|
| `id_wkpos_payment` | int unsigned | 否 | 本表主键，自增。程序里有写死的 id（1 = Cash，5 = Adyen POS） |
| `name` | varchar(50) | 否 | 支付方式名称。POS 前端提交的 `paymentMethod` 就是这个名称，后端按名称反查 id |
| `active` | tinyint | 否 | 状态：1 = 启用，0 = 停用，2 = 特殊（见下文） |
| `date_add` | datetime | 否 | 创建时间 |
| `date_upd` | datetime | 否 | 最后更新时间 |

- 没有唯一索引，也没有 `_lang` 多语言表。`name` 是英文原文，直接显示。
- `AUTO_INCREMENT=1001`，但实际只有 0～5，说明自增值被手动调过，下一条新记录会从 1001 开始。

### 当前数据

2026-12-25 查询本地 AU 库，共 5 行：

| id_wkpos_payment | name | active | 说明 |
|---|---|---|---|
| 0 | Offline | 2 | 不是正常收款方式，前端列表不会显示 |
| 1 | Cash | 1 | 现金。收银机对账（开班 / 结班金额）只统计它 |
| 2 | Card Payment | 0 | 已停用，被 Adyen POS 取代 |
| 3 | Cheque | 0 | 支票，已停用 |
| 5 | Adyen POS | 1 | Adyen 刷卡终端，目前主要的收款方式 |

- 没有 id = 4，应该是删掉了。
- 只有 Cash 和 Adyen POS 两种是启用的，和下面 `ps_orders.payment` 的分布一致。
- 线上库的数据可能不同，以线上查询为准。

### 和其他表的关系

| 表 | 字段 | 说明 |
|---|---|---|
| `ps_wkpos_order_payment` | `id_wkpos_payment` | 每笔 POS 订单的收款 / 退款明细，一单可以有多行（分开付） |
| `ps_wkpos_cash_movement` | `id_wkpos_payment` | 收银机的开班、结班、存入、取出金额 |
| `ps_orders` | `payment`（文本） | 不存 id，存的是名称拼起来的字符串 |

`ps_wkpos_order_payment` 的结构：

| 字段 | 类型 | 含义 |
|---|---|---|
| `id_wkpos_order_payment` | int unsigned | 本表主键 |
| `id_wkpos_order` | int unsigned | 对应 `ps_wkpos_order.id_wkpos_order`，不是 `ps_orders.id_order` |
| `id_wkpos_payment` | int unsigned | 对应本表 |
| `amount` | decimal(20,6) | 金额，正数 |
| `type` | int unsigned | 1 = `MONEY_IN` 收款，2 = `MONEY_OUT` 退款。方向看 type，不看 amount 的正负 |
| `id_wkpos_register_n` | int unsigned | 收银机班次，0 表示没有 |
| `adyen_terminal_payment_id` | int | Adyen 终端交易记录，非 Adyen 支付为 NULL |
| `date_add` | datetime | 记录时间 |

- 本地库里 `ps_wkpos_order_payment` 和 `ps_wkpos_cash_movement` 都是 0 行（AUTO_INCREMENT 已到 9814，应该是导出时没带数据）。要按支付方式统计金额只能连线上库，或者先用 `ps_orders.payment`。

| payment | 订单数 |
|---|---|
| Adyen POS | 28662 |
| Cash | 1040 |
| Adyen POS-Cash | 385 |
| Free order | 85 |
| Adyen (Pay by Link) | 58 |
| 其他（Adyen (Credit Card)、Cash-Cash、Zip payment 等） | 10 |

- `Adyen (Pay by Link)`、`Adyen (Credit Card)` 这些不是本表里的名称，是走线上支付模块付的款，挂在 POS 订单上。
- 按支付方式统计时，不要用 `ps_orders.payment = 'Cash'`，会漏掉混合支付的订单。准确的做法是用 `ps_wkpos_order_payment` 按 `id_wkpos_payment` 分组。

```sql
-- 每种支付方式的收款金额（需要 ps_wkpos_order_payment 有数据）
SELECT p.id_wkpos_payment, p.name,
       SUM(CASE WHEN op.type = 1 THEN op.amount ELSE 0 END) AS money_in,
       SUM(CASE WHEN op.type = 2 THEN op.amount ELSE 0 END) AS money_out
FROM ps_wkpos_order_payment op
LEFT JOIN ps_wkpos_payment p ON p.id_wkpos_payment = op.id_wkpos_payment
GROUP BY p.id_wkpos_payment, p.name;
```

- 用 LEFT JOIN：`id_wkpos_payment = 0` 的退款记录如果 Offline 这一行被删了，JOIN 会把它们过滤掉。
- Java 里如果要判断支付方式，用 id，不要用 name。name 可以在后台改，但程序里已经按 1 和 5 写死了 id。
