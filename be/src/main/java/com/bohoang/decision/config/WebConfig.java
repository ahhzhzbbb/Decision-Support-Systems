package com.bohoang.decision.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/api/**")
                .allowedOriginPatterns("http://localhost:*", "http://127.0.0.1:*")
                .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
                .allowedHeaders("*")
                .allowCredentials(true);
    }

    @Bean
    public OpenAPI dormDssOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Dormitory Allocation Decision Support System API")
                        .version("1.0.0-MVP")
                        .description("Hệ trợ giúp quyết định xét duyệt và phân bổ chỗ ở KTX sinh viên đầu năm học (2-Stage ILP + OR-Tools HiGHS)."));
    }
}
