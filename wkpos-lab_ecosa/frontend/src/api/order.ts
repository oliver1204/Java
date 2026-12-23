import type { TagProps } from 'element-plus'
import { http } from './http'

/** 对应后端 com.ecosa.lab.order.domain.OrderState 枚举（UNKNOWN 只出现在返回值里） */
export const ORDER_STATES = [
  'COMPLETED',
  'REFUNDED',
  'PROCESSING',
  'PARTIALLY_SHIPPED',
  'REFUNDED_NOT_RETURN_TO_STOCK',
  'ON_BACKORDER',
  'PENDING_EXCHANGE',
  'PENDING_REFUND',
  'SHIPPED',
  'ON_HOLD',
  'CANCELED',
  'WAITING_FOR_PAYMENT',
  'PENDING_EXCHANGE_PAYMENT',
  'UNKNOWN',
] as const

export type OrderState = (typeof ORDER_STATES)[number]

/**
 * 状态标签颜色：绿 = 已成交，蓝 = 进行中，橙 = 卡住待处理，红 = 钱退回去了 / 状态没认出来，灰 = 欠货（已付款）和已取消。
 * 用 Record<OrderState, …>，ORDER_STATES 加了新状态而这里漏配时 TS 会报错。
 */
export const ORDER_STATE_TAG: Record<OrderState, TagProps['type']> = {
  COMPLETED: 'success',
  SHIPPED: 'success',
  PROCESSING: 'primary',
  PARTIALLY_SHIPPED: 'primary',
  WAITING_FOR_PAYMENT: 'primary',
  PENDING_EXCHANGE_PAYMENT: 'primary',
  ON_HOLD: 'warning',
  PENDING_REFUND: 'warning',
  PENDING_EXCHANGE: 'warning',
  REFUNDED: 'danger',
  REFUNDED_NOT_RETURN_TO_STOCK: 'danger',
  UNKNOWN: 'danger',
  ON_BACKORDER: 'info',
  CANCELED: 'info',
}

/**
 * 对应后端 PosOrder record。
 * LocalDateTime → ISO 字符串（如 2026-12-19T10:30:00）；BigDecimal → number
 */
export interface PosOrder {
  id: number
  reference: string
  orderDate: string
  totalPaid: number
  stateId: number
  state: OrderState
  stateName: string
  payment: string
}

/** 对应后端 PageResult<T> */
export interface PageResult<T> {
  items: T[]
  total: number
  page: number
  size: number
}

export interface OrderQuery {
  from?: string
  to?: string
  page?: number
  size?: number
  state?: OrderState
}

/** GET /api/outlets/{outletId}/orders → OrderController.getPosOrders()；不传日期时后端默认最近 30 天 */
export async function listOrders(
  outletId: number, 
  query: OrderQuery = {}
): Promise<PageResult<PosOrder>> {
  const { data } = await http.get<PageResult<PosOrder>>(`/outlets/${outletId}/orders`, { params: query })
  return data
}

/**
 * 订单行：一个商品买了几件、单价多少（对应 ps_order_detail 的一行）。
 * 金额按含税价，和门店小票一致；reference 是 SKU，PS 里可能为空。
 */
export interface OrderLine {
  id: number
  productId: number
  productAttributeId: number
  reference: string | null
  name: string
  quantity: number
  quantityRefunded: number
  unitPrice: number
  totalPrice: number
}

/** 订单详情 = 订单头（和列表行同结构）+ 订单行 */
export interface PosOrderDetail {
  order: PosOrder
  lines: OrderLine[]
}

/** GET /api/outlets/{outletId}/orders/{orderId}；orderId 是列表里的 id（id_wkpos_order），订单不属于该门店时后端应回 404 */
export async function getOrder(outletId: number, orderId: number): Promise<PosOrderDetail> {
  const { data } = await http.get<PosOrderDetail>(`/outlets/${outletId}/orders/${orderId}`)
  return data
}
