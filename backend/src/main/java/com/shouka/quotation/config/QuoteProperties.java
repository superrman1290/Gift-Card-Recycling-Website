package com.shouka.quotation.config;

import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app.quote")
public record QuoteProperties(@Min(1) long expireMinutes) {
}
