import { http } from './http'

/**
 * 和后端 com.ecosa.lab.outlet.domain.Outlet 这个 record 一一对应。
 *
 * Java                     TypeScript
 * int id                → number
 * String name           → string
 * Integer idWarehouse   → number | null   （包装类型可为 null）
 * boolean active        → boolean
 *
 * 后端加字段时（比如第 1 课练习 1 的 phone、timezone），这里也要同步加上。
 * SCM 用 openapi-typescript 从后端自动生成这些类型（npm run gen:api），我们先手写。
 */
export interface Outlet {
  id: number
  name: string
  city: string
  postcode: string | null
  idWarehouse: number | null
  active: boolean
  phone: string | null
  timezone: string | null
}

/** GET /api/outlets → OutletController.list() */
export async function listOutlets(active?: boolean): Promise<Outlet[]> {

  const { data } = await http.get<Outlet[]>('/outlets', { params: { active } })
  return data
}

/** GET /api/outlets/{id} → OutletController.get(id)；查不到时后端返回 404，axios 会抛错 */
export async function getOutlet(id: number): Promise<Outlet> {
  const { data } = await http.get<Outlet>(`/outlets/${id}`)
  return data
}
