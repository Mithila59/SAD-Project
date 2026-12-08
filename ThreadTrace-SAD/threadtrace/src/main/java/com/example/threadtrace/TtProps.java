package com.example.threadtrace;

import org.springframework.boot.context.properties.ConfigurationProperties;
import java.util.Map;

@ConfigurationProperties(prefix = "tt")
public record TtProps(Map<String, Double> loss) {}