package com.jingxu.taobaodemo;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.jingxu.taobaodemo.entity.Stock;
import com.jingxu.taobaodemo.mapper.StockMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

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


}
