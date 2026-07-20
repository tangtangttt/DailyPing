package com.dailyping;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * DailyPing 应用入口。
 * 启动后访问 http://localhost:8080
 */
@SpringBootApplication
public class DailyPingApplication {

    public static void main(String[] args) {
        SpringApplication.run(DailyPingApplication.class, args);
    }
}
