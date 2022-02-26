package com.anyview.gateway.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * @Author CZM
 * @create 2020/11/3
 */
@Data
@Component
@ConfigurationProperties(prefix = "release-path")
public class ReleasePathConfig {
    List<String> endWith;
    List<String> startWith;
}
