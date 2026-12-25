import { http } from './http'
import type { OrderState } from './order'

/** 日报里按订单状态分的一组：这个状态有几单、实付合计多少 */
export interface DailyStateGroup {
  state: OrderState
  stateName: string | null
  orderCount: number
  amount: number
}

/** 当天卖得最好的商品，按数量从高到低，后端截取前 N 个 */
export interface DailyTopProduct {
  productId: number
  productName: string
  quantity: number
  amount: number
}

/**
 * 门店日报（约定的结构，后端按这个返回）。
 * 哪些状态算销售、哪些算退款由后端决定，前端只展示结果。
 */
export interface DailyReport {
  outletId: number
  /** 报表日期 YYYY-MM-DD，按门店时区；请求没传 date 时是后端算出的"今天" */
  date: string
  /** 当天下单、算作销售的订单数 */
  orderCount: number
  /** 算作销售的订单实付合计 */
  salesAmount: number
  refundCount: number
  refundAmount: number
  /** 销售额 − 退款额 */
  netAmount: number
  /** 当天订单的优惠总额（ps_orders.total_discounts 合计），已体现在实付里，只做参考 */
  discountAmount: number
  /** 客单价 = 销售额 / 订单数；没有订单时为 null */
  averageOrderValue: number | null
  byState: DailyStateGroup[]
  topProducts: DailyTopProduct[]
}

/** GET /api/outlets/{outletId}/daily-report?date=YYYY-MM-DD；不传 date 时后端取门店时区的今天 */
export async function getDailyReport(outletId: number, date?: string): Promise<DailyReport> {
  const { data } = await http.get<DailyReport>(`/outlets/${outletId}/daily-report`, { params: { date } })
  return data
}
