package com.campus.secondhand.config;

import com.campus.secondhand.service.DataGenService;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 启动时检查数据：数据库为空则自动生成模拟数据，保证首次运行就有图表可看。
 *
 * 使用 @PostConstruct 而不是 ApplicationRunner：
 * ApplicationRunner 执行时 Tomcat 已经开始监听端口，用户若在数据生成事务提交前打开页面，
 * 会读到「挂牌总量 0」这种中间状态；@PostConstruct 在 Web 容器启动之前执行，可彻底避免该问题。
 */
@Component
public class DataInitializer {

    private final DataGenService dataGenService;

    @Value("${app.data.auto-generate:true}")
    private boolean autoGenerate;

    public DataInitializer(DataGenService dataGenService) {
        this.dataGenService = dataGenService;
    }

    @PostConstruct
    public void init() {
        if (autoGenerate) {
            dataGenService.generateIfEmpty();
        }
    }
}
