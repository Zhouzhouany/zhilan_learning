package com.zhilan;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@MapperScan("com.zhilan.mapper")
@EnableAsync
public class ZhilanApplication {
    public static void main(String[] args) {
        SpringApplication.run(ZhilanApplication.class, args);
    }
}