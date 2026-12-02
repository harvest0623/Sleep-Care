package com.sleep.system;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 助眠服务管理系统服务端启动类
 */
@SpringBootApplication
@MapperScan("com.sleep.system.mapper")
public class SleepSystemApplication {

    public static void main(String[] args) {
        SpringApplication.run(SleepSystemApplication.class, args);
    }
}