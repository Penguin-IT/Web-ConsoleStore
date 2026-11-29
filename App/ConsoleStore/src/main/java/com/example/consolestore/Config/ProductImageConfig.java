package com.example.consolestore.Config;

import com.example.consolestore.Service.ProductImageStorage;
import org.springframework.boot.security.autoconfigure.web.servlet.SecurityFilterProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.multipart.support.MultipartFilter;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class ProductImageConfig implements WebMvcConfigurer {

    private final ProductImageStorage images;

    public ProductImageConfig(ProductImageStorage images) {
        this.images = images;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String location = images.directory().toUri().toString();

        registry.addResourceHandler(ProductImageStorage.URL_PREFIX + "**")
                .addResourceLocations(location.endsWith("/") ? location : location + "/");
    }

    @Bean
    FilterRegistrationBean<MultipartFilter> productMultipartFilter() {
        var filter = new MultipartFilter();
        filter.setMultipartResolverBeanName("multipartResolver");

        var registration = new FilterRegistrationBean<>(filter);
        registration.addUrlPatterns("/manage-products", "/manage-products/*");
        registration.setOrder(SecurityFilterProperties.DEFAULT_FILTER_ORDER - 1);
        return registration;
    }
}