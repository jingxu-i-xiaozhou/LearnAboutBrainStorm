package com.jingxu.taobaodemo.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.jingxu.taobaodemo.dto.StockDto;
import com.jingxu.taobaodemo.entity.Stock;
import com.jingxu.taobaodemo.mapper.StockMapper;
import com.jingxu.taobaodemo.result.Result;
import com.jingxu.taobaodemo.service.StockService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.redisson.api.RAtomicLong;
import org.redisson.api.RLock;
import org.redisson.api.RMapCache;
import org.redisson.api.RedissonClient;
import org.springframework.messaging.MessagingException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

@Slf4j
@RequiredArgsConstructor
@Service
public class StockServiceImpl extends ServiceImpl<StockMapper, Stock> implements StockService {

    private final RedissonClient redissonClient;
    private final RocketMQTemplate rocketMQTemplate;

    @Override
    public Result decreaseStock(StockDto stockDto) {
        try {
            // 压测时关闭此日志
            // log.debug("处理库存扣减请求: {}", stockDto);
            RMapCache<Long, Integer> redisStock = redissonClient.getMapCache("Stock");
            writeCache(redisStock);
            //拿到商品信息
            Map<Long, Integer> items = stockDto.getItems();
            // 预热缓存中不存在的商品
            for (Map.Entry<Long, Integer> item : items.entrySet()) {
                Integer stock = redisStock.get(item.getKey());
                if (stock == null) {
                    Stock stock1 = getStock(item.getKey());
                    if (stock1 == null) {
                        //防止缓存穿透
                        redisStock.put(item.getKey(), -1, 15, TimeUnit.SECONDS);
                        return Result.error("不存在id为" + item.getKey() + "的商品");
                    } else {
                        int i = new Random().nextInt(10) + 15;
                        redisStock.put(item.getKey(), stock1.getQuantity(), i, TimeUnit.MINUTES);
                    }
                } else if (stock < 0) {
                    // 缓存中标记为不存在的商品
                    return Result.error("不存在id为" + item.getKey() + "的商品");
                }
            }
            List<Long> productIds = new ArrayList<>(items.keySet());
            RLock multiLock = redissonClient.getMultiLock(
                    productIds.stream()
                            .map(id -> redissonClient.getLock("Stock:lock:" + id))
                            .toArray(RLock[]::new)
            );
            try {
                // 优化锁参数：waitTime=50ms, leaseTime=2000ms
                // 更快的失败策略，减少等待时间
                boolean locked = multiLock.tryLock(200, 2000, TimeUnit.MILLISECONDS);
                if (locked) {
                    try {
                        boolean decreased = decreaseStockInRedis(items, redisStock);
                        if (decreased) {
                            List<Stock> stocks = new ArrayList<>();
                            items.forEach((k, v) -> {
                                String flag = UUID.randomUUID().toString().replaceAll("-", "");
                                Stock stock = getStock(k);
                                if (stock != null) {
                                    // 更新库存数量为扣减后的数量
                                    Integer currentStock = redisStock.get(k);
                                    stock.setQuantity(currentStock);
                                    stock.setFlag(flag);
                                    stock.setUpdateTime(LocalDateTime.now());
                                    stocks.add(stock);
                                }
                            });
                            // 异步发送消息，不阻塞主流程
                            try {
                                rocketMQTemplate.convertAndSend("toMySql", stocks);
                            } catch (MessagingException e) {
                                log.warn("发送消息失败,现重试");
                                try {
                                    rocketMQTemplate.convertAndSend("toMySql", stocks);
                                } catch (MessagingException ex) {
                                    log.warn("重试失败，写入重试队列");
                                    try {
                                        rocketMQTemplate.convertAndSend("reTry", stocks);
                                    } catch (MessagingException exc) {
                                        log.error("写入重试队列也失败 商品信息:{}",
                                                stocks.stream().map(s -> "productId=" + s.getProductId()
                                                        + ",quantity=" + s.getQuantity()).collect(Collectors.toList()));
                                    }
                                }
                            }
                        } else {
                            log.error("扣减库存失败！");
                            return Result.error("库存扣减失败");
                        }
                    } catch (Exception e) {
                        log.error("库存扣减过程中发生异常: {}", e.getMessage());
                        return Result.error("库存扣减异常");
                    }
                } else {
                    // 获取锁失败，快速返回
                    log.warn("获取锁失败，系统繁忙");
                    return Result.error("系统繁忙，请稍后重试");
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return Result.error("操作被打断");
            } finally {
                if (multiLock.isHeldByCurrentThread()) {
                    multiLock.unlock();
                }
            }
            return Result.success("下单成功");
        } catch (Exception e) {
            log.error("库存扣减过程中发生异常: {}", e.getMessage(), e);
            return Result.error("系统异常: " + e.getMessage());
        }
    }

    public Stock getStock(Long productId) {
        LambdaQueryWrapper<Stock> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Stock::getProductId, productId);
        return baseMapper.selectOne(wrapper);
    }

    public boolean decreaseStockInRedis(Map<Long, Integer> items, RMapCache<Long, Integer> redisStock) {
        // 使用RAtomicLong进行原子操作
        try {
            // 先检查所有库存是否充足
            for (Map.Entry<Long, Integer> entry : items.entrySet()) {
                Long productId = entry.getKey();
                Integer deductQuantity = entry.getValue();
                Integer currentStock = redisStock.get(productId);
                if (currentStock == null || currentStock < deductQuantity) {
                    return false;
                }
            }
            
            // 使用RAtomicLong进行原子扣减
            for (Map.Entry<Long, Integer> entry : items.entrySet()) {
                Long productId = entry.getKey();
                Integer deductQuantity = entry.getValue();
                // 获取或创建RAtomicLong
                String atomicKey = "Stock:atomic:" + productId;
                RAtomicLong atomicStock = redissonClient.getAtomicLong(atomicKey);
                
                // 如果原子计数器不存在，初始化为当前库存
                if (atomicStock.get() == 0) {
                    Integer currentStock = redisStock.get(productId);
                    if (currentStock != null) {
                        atomicStock.set(currentStock);
                    }
                }
                
                // 原子扣减
                long newStock = atomicStock.addAndGet(-deductQuantity);
                if (newStock < 0) {
                    // 如果扣减后为负数，回滚
                    atomicStock.addAndGet(deductQuantity);
                    return false;
                }
                
                // 更新MapCache中的值
                redisStock.put(productId, (int) newStock, 15, TimeUnit.MINUTES);
            }
            
            return true;
        } catch (Exception e) {
            log.error("扣减库存失败: {}", e.getMessage());
            return false;
        }
    }

    public void writeCache(RMapCache<Long, Integer> redisStock) {
        // 检查缓存是否已存在，避免重复预热
        if (!redisStock.isEmpty()) {
            // 压测时关闭此日志
            // log.debug("缓存已存在，跳过预热");
            return;
        }
        Map<Long, Integer> collect = baseMapper.selectList(new LambdaQueryWrapper<>()).stream()
                .collect(Collectors.toMap(Stock::getProductId, Stock::getQuantity));
        AtomicInteger cnt = new AtomicInteger();
        collect.forEach((k, v) -> {
            int i = new Random().nextInt(10) + 15;
            cnt.getAndIncrement();
            redisStock.put(k, v, i, TimeUnit.MINUTES);
        });
        log.info("预热商品数量: {} ", cnt.get());
    }
}
