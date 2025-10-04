package com.jingxu.taobaodemo.service;


import com.jingxu.taobaodemo.dto.StockDto;
import com.jingxu.taobaodemo.entity.Stock;
import com.jingxu.taobaodemo.result.Result;

import java.util.List;

public interface StockService  {

    Result decreaseStock(StockDto stockDto);
}
