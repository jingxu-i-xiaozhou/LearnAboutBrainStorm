package com.jingxu.taobaodemo.controller;

import com.jingxu.taobaodemo.dto.StockDto;
import com.jingxu.taobaodemo.result.Result;
import com.jingxu.taobaodemo.service.StockService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Random;

@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping("stocks")
public class StockController {
    private final StockService stockService;
    private final Random random = new Random();

    /**
     * 库存扣减接口
     */
    @PostMapping("/decrease")
    public Result decreaseStock(@RequestBody StockDto stockDto) {
        return stockService.decreaseStock(stockDto);
    }
    
    /**
     * 压测接口 - 随机扣减库存 (支持1145个商品)
     */
    @PostMapping("/gen")
    public Result testDecrease() {
        // 生成随机商品ID (100001-101145, 共1145个商品)
        long productId = 100001L + Math.abs(random.nextInt(6145));
        // 生成随机扣减数量 (1-5)
        int quantity = 1 + random.nextInt(5);
        
        HashMap<Long, Integer> map = new HashMap<>();
        map.put(productId, quantity);
        
        return decreaseStock(new StockDto(map));
    }
}
