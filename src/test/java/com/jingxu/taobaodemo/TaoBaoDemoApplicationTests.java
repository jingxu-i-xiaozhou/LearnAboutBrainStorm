package com.jingxu.taobaodemo;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.jingxu.taobaodemo.entity.Stock;
import com.jingxu.taobaodemo.mapper.StockMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@SpringBootTest
class TaoBaoDemoApplicationTests {
    @Autowired
    private StockMapper stockMapper;
    
    @Test
    public void contextLoads() {
    }

    @Test
    void getId() {
        Stock stock = stockMapper.selectOne(new LambdaQueryWrapper<Stock>().eq(Stock::getStockId, 1L));
        System.out.println(stock);
    }
    
    /**
     * 批量插入大量测试数据
     * 生成1000条商品数据，productId从100146到101145
     */
    @Test
    void insertLargeData() {
        System.out.println("=== 开始批量插入数据 ===");
        long startTime = System.currentTimeMillis();
        
        List<Stock> batchList = new ArrayList<>();
        int batchSize = 100; // 每批插入100条
        int totalInserted = 0;
        
        for (int i = 1; i <= 6000; i++) {
            Stock stock = new Stock(
                null,                              // stockId - 自增
                100145L + i,                       // productId: 100146-101145
                "商品" + (145 + i),                // productName: 商品146-商品1145
                1000,                              // quantity: 初始库存1000
                LocalDateTime.now(),               // updateTime
                LocalDateTime.now(),               // createTime
                null                               // flag
            );
            batchList.add(stock);
            
            // 每100条批量插入一次
            if (batchList.size() >= batchSize) {
                for (Stock s : batchList) {
                    stockMapper.insert(s);
                }
                totalInserted += batchList.size();
                System.out.println("已插入 " + totalInserted + " 条数据");
                batchList.clear();
            }
        }
        
        // 插入剩余数据
        if (!batchList.isEmpty()) {
            for (Stock s : batchList) {
                stockMapper.insert(s);
            }
            totalInserted += batchList.size();
        }
        
        long endTime = System.currentTimeMillis();
        System.out.println("=== 批量插入完成 ===");
        System.out.println("总共插入: " + totalInserted + " 条数据");
        System.out.println("耗时: " + (endTime - startTime) + " ms");
        
        // 验证插入结果
        Long count = stockMapper.selectCount(null);
        System.out.println("数据库总记录数: " + count);
    }
    
    /**
     * 清理测试数据
     */
    @Test
    void cleanTestData() {
        System.out.println("=== 清理测试数据 ===");
        LambdaQueryWrapper<Stock> wrapper = new LambdaQueryWrapper<>();
        wrapper.gt(Stock::getProductId, 100145L); // 删除productId > 100145的数据
        
        int deleted = stockMapper.delete(wrapper);
        System.out.println("已删除 " + deleted + " 条测试数据");
    }
}
