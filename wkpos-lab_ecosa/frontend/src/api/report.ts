import { http } from './http'
import type { OrderState } from './order'

/** 对应后端 DayOrder record */
export interface DayOrder {
  /** POS 订单 id，可直接用来打开订单详情 */
  id: number
  reference: string
  state: OrderState
  stateName: string | null
  payment: string | null
  totalPaid: number | null
  /** 下单时间，已是门店时间 */
  orderDate: string
}

/**
 * 门店日报。
 * 哪些订单算销售、哪些算退款由后端决定，前端只展示结果。
 * byPayment / byHour 的 key 在 JSON 里都是字符串（小时是 "0"–"23"）。
 */
export interface DailyReport {
  outletId: number
  /** 报表日期 YYYY-MM-DD，按门店时区；请求没传 date 时是后端算出的"今天" */
  date: string
  /** 算作销售的订单数 */
  orderCount: number
  /** 客单价 = 销售额 / 订单数；没有订单时为 0 */
  avgOrderValue: number
  /** 销售总额，含退款单 */
  salesTotal: number
  /** 退款单金额 */
  refundTotal: number
  /** 净销售额 = salesTotal − refundTotal */
  netSales: number
  /** 按支付方式汇总的金额，key 是支付方式名 */
  byPayment: Record<string, number>
  /** 按小时汇总的销售金额，key 是 0–23 */
  byHour: Record<string, number>
  /** 算作销售的订单（含退款单），按下单时间排序；后端还没返回这个字段时页面不显示订单 */
  orders?: DayOrder[]
}

/** GET /api/outlets/{outletId}/daily-report?date=YYYY-MM-DD；不传 date 时后端取门店时区的今天 */
export async function getDailyReport(outletId: number, date?: string): Promise<DailyReport> {
  const { data } = await http.get<DailyReport>(`/outlets/${outletId}/daily-report`, { params: { date } })
  return data
}
