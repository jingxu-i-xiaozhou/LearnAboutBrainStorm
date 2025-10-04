package com.jingxu.taobaodemo.mq.writeInDataBase;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.jingxu.taobaodemo.entity.Stock;
import com.jingxu.taobaodemo.mapper.StockMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
@RocketMQMessageListener(
    topic = "toMySql",
    consumerGroup = "hahaha"
)
public class Consumer implements RocketMQListener<List<Stock>> {

    private final StockMapper stockMapper;

    @Override
    public void onMessage(List<Stock> stocks) {
        log.info("收到库存更新消息，商品数量: {}", stocks.size());
        
        try {
            // 批量更新库存到数据库
            batchUpdateStocks(stocks);
            
            log.info("库存更新完成，共处理 {} 个商品", stocks.size());
            
        } catch (Exception e) {
            log.error("库存更新失败: {}", e.getMessage(), e);
            // 这里可以添加重试逻辑或者发送到死信队列
            throw new RuntimeException("库存更新失败", e);
        }
    }

    /**
     * 批量更新库存到数据库
     */
    private void batchUpdateStocks(List<Stock> stocks) {
        try {
            // 使用MyBatis-Plus的批量更新
            for (Stock stock : stocks) {
                LambdaUpdateWrapper<Stock> updateWrapper = new LambdaUpdateWrapper<>();
                updateWrapper.eq(Stock::getProductId, stock.getProductId())
                            .set(Stock::getQuantity, stock.getQuantity())
                            .set(Stock::getUpdateTime, stock.getUpdateTime());
                int updated = stockMapper.update(null, updateWrapper);
                if (updated > 0) {
                    log.debug("商品 {} 库存更新成功", stock.getProductId());
                } else {
                    log.warn("商品 {} 库存更新失败，可能商品不存在", stock.getProductId());
                }
            }
        } catch (Exception e) {
            log.error("批量更新库存失败: {}", e.getMessage());
            throw e;
        }
    }
}
