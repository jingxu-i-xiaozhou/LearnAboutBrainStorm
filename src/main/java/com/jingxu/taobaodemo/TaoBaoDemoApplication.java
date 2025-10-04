package com.jingxu.taobaodemo;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.jingxu.taobaodemo.mapper")
public class TaoBaoDemoApplication {

    public static void main(String[] args) {
        SpringApplication.run(TaoBaoDemoApplication.class, args);
    }

}
