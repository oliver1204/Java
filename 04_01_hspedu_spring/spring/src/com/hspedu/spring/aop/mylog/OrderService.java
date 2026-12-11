package com.hspedu.spring.aop.mylog;

import org.springframework.stereotype.Service;

/**
 * 被切入的业务类
 * 说明: 该类没有实现接口, 所以 Spring 使用 CGLIB 代理, 可以直接按类类型 getBean
 */
@Service
public class OrderService {

    @MyLog("下单")
    public String createOrder(int userId, int goodsId) {
        System.out.println("  执行业务: 用户" + userId + " 购买商品" + goodsId);
        return "order-" + userId + "-" + goodsId;
    }

    @MyLog("取消订单")
    public void cancelOrder(String orderId) {
        System.out.println("  执行业务: 取消订单 " + orderId);
        throw new RuntimeException("订单 " + orderId + " 已发货, 不能取消");
    }

    // 没有 @MyLog, 不会打印日志
    public String queryOrder(String orderId) {
        System.out.println("  执行业务: 查询订单 " + orderId);
        return orderId;
    }

    /**
     * 演示失效场景: 同类内部用 this 调用 createOrder()
     * this 是目标对象本身, 不是代理对象, 所以 createOrder 的日志不会打印,
     * 只会打印 batchOrder 自己的日志
     */
    @MyLog("批量下单")
    public void batchOrder(int userId) {
        this.createOrder(userId, 1);
        this.createOrder(userId, 2);
    }
}
