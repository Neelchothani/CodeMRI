package com.codemri.api;

import com.codemri.api.config.AnalysisEngineProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(AnalysisEngineProperties.class)
public class CodeMriApplication {

    public static void main(String[] args) {
        SpringApplication.run(CodeMriApplication.class, args);
    }
}
