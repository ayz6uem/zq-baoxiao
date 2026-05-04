package com.zq.baoxiao.web;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication(scanBasePackages = "com.zq.baoxiao")
@EntityScan(basePackages = "com.zq.baoxiao.common.entity")
@EnableJpaRepositories(basePackages = "com.zq.baoxiao.service.repository")
@EnableScheduling
public class BaoxiaoApplication {
    
    public static void main(String[] args) {
        SpringApplication.run(BaoxiaoApplication.class, args);
    }
}
