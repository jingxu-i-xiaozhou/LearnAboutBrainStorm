package com.jingxu.taobaodemo.controller;

import com.jingxu.taobaodemo.dto.StockDto;
import com.jingxu.taobaodemo.result.Result;
import com.jingxu.taobaodemo.service.StockService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping("stocks")
public class StockController {
    private final StockService stockService;
    
    /**
     * 库存扣减接口
     */
    @PostMapping("/decrease")
    public Result decreaseStock(@RequestBody StockDto stockDto) {
        return stockService.decreaseStock(stockDto);
    }
}
