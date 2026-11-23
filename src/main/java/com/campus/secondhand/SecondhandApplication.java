package com.campus.secondhand;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 校园二手交易数据分析与可视化系统 启动类
 *
 * 访问地址：http://localhost:8080
 * H2 控制台：http://localhost:8080/h2-console
 */
@SpringBootApplication
public class SecondhandApplication {

    public static void main(String[] args) {
        SpringApplication.run(SecondhandApplication.class, args);
        System.out.println("""

                ============================================================
                  校园二手交易数据分析与可视化系统 启动成功
                  可视化大屏：http://localhost:8080
                  H2 控制台 ：http://localhost:8080/h2-console
                ============================================================
                """);
    }
}
