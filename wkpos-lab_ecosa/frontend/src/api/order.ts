import type { TagProps } from 'element-plus'
import { http } from './http'

/** 对应后端 com.ecosa.lab.order.domain.OrderState 枚举；UNKNOWN 也能当筛选条件，后端按"不在已知状态里"查 */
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
  /** 订单号，精确匹配 */
  reference?: string
}

/** GET /api/outlets/{outletId}/orders → OrderController.getPosOrders()；不传日期时后端默认最近 30 天 */
export async function listOrders(
  outletId: number, 
  query: OrderQuery = {}
): Promise<PageResult<PosOrder>> {
  const { data } = await http.get<PageResult<PosOrder>>(`/outlets/${outletId}/orders`, { params: query })
  return data
}

/** 对应后端 OrderLine record：订单里的一个商品行 */
export interface OrderLine {
  productId: number
  productName: string
  productQuantity: number
  originalPrice: number | null
  unitPrice: number | null
}

/** 对应后端 OrderDetail record（GET /api/outlets/{outletId}/orders/{orderId}）：订单头 + 商品行列表 */
export interface OrderDetail {
  posOrderId: number
  orderId: number
  reference: string
  storeName: string | null
  customerFirstname: string | null
  customerLastname: string | null
  address: string | null
  stateId: number
  state: OrderState
  stateName: string | null
  payment: string | null
  orderDate: string
  currency: string | null
  orderLines: OrderLine[]
  shippingPrice: number | null
  /** 整单优惠总额（ps_orders.total_discounts）。大部分已体现在商品行的单价里（原价 − 单价），不要再从小计里减一次 */
  discountPrice: number | null
}

/** orderId 是列表里的 id（id_wkpos_order）；订单不属于该门店时后端回 404 */
export async function getOrder(outletId: number, orderId: number): Promise<OrderDetail> {
  const { data } = await http.get<OrderDetail>(`/outlets/${outletId}/orders/${orderId}`)
  return data
}
