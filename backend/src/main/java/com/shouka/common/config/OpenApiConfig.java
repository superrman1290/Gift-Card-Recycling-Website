package com.shouka.common.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI shoukaOpenApi() {
        return new OpenAPI().info(new Info()
                .title("收卡网 API")
                .description("礼品卡回收转让平台接口")
                .version("v1"));
    }
}

