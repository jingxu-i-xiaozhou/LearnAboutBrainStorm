package com.jingxu.taobaodemo.mq.writeInDataBase;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.jingxu.taobaodemo.entity.Stock;
import com.jingxu.taobaodemo.mapper.StockMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
@RequiredArgsConstructor
@RocketMQMessageListener(
        topic = "toMySql",
        consumerGroup = "hahaha"
)
public class Consumer implements RocketMQListener<List<Stock>> {

    private final StockMapper stockMapper;
    private final RedisTemplate<String, Object> redisTemplate;

    @Override
    public void onMessage(List<Stock> stocks) {
        try {
            // 批量更新库存到数据库
            boolean success = batchUpdateStocks(stocks);
            if (!success) {
                throw new RuntimeException("批量更新失败");
            }
            log.debug("库存更新成功: 商品数量={}", stocks.size());
        } catch (Exception e) {
            log.error("库存更新失败: {}", e.getMessage(), e);
            throw e;
        }
    }

    /**
     * 批量更新库存到数据库
     */
    public boolean batchUpdateStocks(List<Stock> stocks) {
        int successCount = 0;
        for (Stock stock : stocks) {
            // Redis幂等性检查 - 添加异常处理
            boolean redisSuccess = false;
            try {
                Boolean have = redisTemplate.opsForValue().setIfAbsent("Flag:" + stock.getFlag(),
                        stock.getFlag(), 30, TimeUnit.MINUTES);
                if (Boolean.FALSE.equals(have)) {
                    log.warn("检测到重复消费，跳过处理: flag={}, productId={}", 
                        stock.getFlag(), stock.getProductId());
                    continue;
                }
                redisSuccess = true;
            } catch (Exception e) {
                log.error("Redis操作失败，跳过幂等性检查: {}", e.getMessage());
                // Redis失败时跳过幂等性检查，继续处理
            }
            
            try {
                LambdaUpdateWrapper<Stock> updateWrapper = new LambdaUpdateWrapper<>();
                updateWrapper.eq(Stock::getProductId, stock.getProductId())
                        .set(Stock::getQuantity, stock.getQuantity())
                        .set(Stock::getUpdateTime, stock.getUpdateTime());
                
                int updated = stockMapper.update(null, updateWrapper);
                if (updated > 0) {
                    successCount++;
                    log.debug("库存更新成功: productId={}, quantity={}", 
                        stock.getProductId(), stock.getQuantity());
                } else {
                    log.warn("库存更新失败: productId={}", stock.getProductId());
                    return false;
                }
            } catch (Exception e) {
                log.error("更新库存时发生异常: productId={}, error={}", 
                    stock.getProductId(), e.getMessage());
                // 尝试删除flag（如果Redis可用）
                if (redisSuccess) {
                    try {
                        redisTemplate.delete("Flag:" + stock.getFlag());
                    } catch (Exception deleteException) {
                        log.warn("删除flag失败: {}", deleteException.getMessage());
                    }
                }
                return false;
            }
        }
        
        log.debug("批量更新完成: 成功={}, 总数={}", successCount, stocks.size());
        return successCount > 0;
    }
}
