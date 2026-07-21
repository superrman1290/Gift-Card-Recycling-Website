package com.shouka.quotation;

import com.shouka.quotation.service.QuoteCache;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

@TestConfiguration
public class QuotationTestConfiguration {

    @Bean
    @Primary
    QuoteCache testQuoteCache() {
        return new InMemoryQuoteCache();
    }
}
