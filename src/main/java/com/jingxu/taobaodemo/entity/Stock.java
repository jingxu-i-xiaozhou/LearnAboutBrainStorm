package com.jingxu.taobaodemo.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@NoArgsConstructor
@AllArgsConstructor
@Data
@TableName("stock")
public class Stock {
    @TableId(value = "stock_id", type = IdType.AUTO)
    private Long stockId;
    private Long productId;
    private String productName;
    private Integer quantity;
    @TableField("updated_at")
    private LocalDateTime updateTime;
    @TableField("created_at")
    private LocalDateTime createTime;
    @TableField(exist = false)
    private String flag;

    public Stock(LocalDateTime updateTime, String flag, Long productId, Integer quantity) {
        this.updateTime = updateTime;
        this.flag = flag;
        this.productId = productId;
        this.quantity = quantity;
    }

    public Stock(Long stockId, Long productId, String productName, Integer quantity, LocalDateTime updateTime, LocalDateTime createTime) {
        this.stockId = stockId;
        this.productId = productId;
        this.productName = productName;
        this.quantity = quantity;
        this.updateTime = updateTime;
        this.createTime = createTime;
    }
}
