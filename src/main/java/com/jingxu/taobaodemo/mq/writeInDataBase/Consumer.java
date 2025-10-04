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
        try {
            // 批量更新库存到数据库
            batchUpdateStocks(stocks);
        } catch (Exception e) {
            log.error("库存更新失败: {}", e.getMessage(), e);
            // 简单的异常处理，不进行重试
        }
    }

    /**
     * 批量更新库存到数据库
     */
    private void batchUpdateStocks(List<Stock> stocks) {
        // 简单的批量更新，只更新数据库存在的字段
        for (Stock stock : stocks) {
            LambdaUpdateWrapper<Stock> updateWrapper = new LambdaUpdateWrapper<>();
            updateWrapper.eq(Stock::getProductId, stock.getProductId())
                        .set(Stock::getQuantity, stock.getQuantity())
                        .set(Stock::getUpdateTime, stock.getUpdateTime());

            stockMapper.update(null, updateWrapper);
        }
    }
}
