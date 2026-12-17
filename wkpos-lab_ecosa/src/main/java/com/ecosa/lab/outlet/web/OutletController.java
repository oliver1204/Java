package com.ecosa.lab.outlet.web;

import com.ecosa.lab.outlet.domain.Outlet;
import com.ecosa.lab.outlet.domain.OutletSummary;
import com.ecosa.lab.outlet.service.OutletService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * HTTP 接口层：只负责"接收请求、调用 Service、返回响应"，不写业务逻辑。
 *
 * <p>对照 PHP：wkpos 是一个 controllers/front/order.php 里用一长串
 * if (Tools::getValue('action') == 'xxx') 来分发请求。
 * Spring 用注解声明路由，一个方法对应一个 URL，相当于前端的路由表。</p>
 *
 * <p>SCM 的分层（以 po 包为例）：
 * po/web/*Controller.java → po/service/*Service.java → 数据库。
 * 这里的 outlet/web → outlet/service 是同样的结构。</p>
 */
@RestController                 //  ① 这个类处理 HTTP 请求，返回值自动转成 JSON（Jackson 负责序列化）
@RequestMapping("/api/outlets") //  ② 类下所有接口的 URL 前缀
public class OutletController {

  private final OutletService outletService;

  public OutletController(OutletService outletService) {
    this.outletService = outletService;
  }

  /**
   * GET /api/outlets → 门店列表
   */
  // ③ GET /api/outlets（前缀 + 空）
  @GetMapping
  public List<Outlet> list() {
    System.out.println(">>> list() 用的 service: " + outletService);
    return outletService.listOutlets();
  }

  /**
   * GET /api/outlets/{id} → 一家门店；查不到返回 404。
   *
   * <p>@PathVariable 把 URL 里的 {id} 取出来，自动转成 int。
   * 相当于 vue-router 里的 route.params.id，但类型转换是框架做的，
   * 传 /api/outlets/abc 会直接返回 400。</p>
   */
  @GetMapping("/{id}")  // ④ GET /api/outlets/{id}，{id} 是占位符
  public ResponseEntity<Outlet> get(@PathVariable int id) {   // ⑤ 取出 URL 里的 {id}，转成 int
    /*
     * Optional 的链式写法：????
     *   有值 → .map(...) 包装成 200 响应
     *   没值 → .orElseGet(...) 返回 404
     * 类似 JS：outlet ? ok(outlet) : notFound()
     *
     * ResponseEntity::ok 是"方法引用"，等价于 outlet -> ResponseEntity.ok(outlet)
     */
    return outletService.findOutlet(id)           // ⑥ 返回 Optional<Outlet>，  OutletService.findOutlet 确定的，主流写法
        .map(ResponseEntity::ok)   // ⑦ 有值 → 200 + 数据 等价于 outlet -> ResponseEntity.ok(outlet)  JS 里把 x => fn(x)
        .orElseGet(() -> ResponseEntity.notFound().build());   // ⑧ 没值 → 404
        /*
        第 ⑥～⑧ 行的 Optional 链，翻译成你熟悉的 JS：
        const outlet = findOutlet(id)
        return outlet !== undefined ? ok(outlet) : notFound()
         */
  }

  @GetMapping("/count")
  public Map<String, Integer> count() {
    return Map.of("count", outletService.countOutlets());
  }

  public record UpdateNameRequest(String name) {
  }

  @GetMapping("/{id}/summary")
  public ResponseEntity<OutletSummary> getSummary(@PathVariable int id) {
    return outletService.findOutlet(id)
        .map((outlet) -> new OutletSummary(outlet.id(), outlet.name(), outlet.active()))
        .map(ResponseEntity::ok)
        .orElseGet(() -> ResponseEntity.notFound().build());

  }
  @GetMapping("/{id}/strict")
  public Outlet getOutletStrict(@PathVariable int id) {
    return outletService.findOutletStrict(id);
  }

  @PatchMapping("/update/{id}")
  public ResponseEntity<Outlet> updateName(@PathVariable int id, @RequestBody UpdateNameRequest body) {
    return outletService.updateOutletName(id, body.name())           // ⑥ 返回 Optional<Outlet>，  OutletService.findOutlet 确定的，主流写法
        .map(ResponseEntity::ok)   // ⑦ 有值 → 200 + 数据 等价于 outlet -> ResponseEntity.ok(outlet)  JS 里把 x => fn(x)
        .orElseGet(() -> ResponseEntity.notFound().build());
  }
}
