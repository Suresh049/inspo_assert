package com.stanbic.botswana.assetmonitor;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class StanbicAssetMonitorApplication {

    public static void main(String[] args) {
        SpringApplication.run(StanbicAssetMonitorApplication.class, args);
    }
}
