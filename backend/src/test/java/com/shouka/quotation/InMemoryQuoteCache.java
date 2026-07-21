package com.shouka.quotation;

import com.shouka.quotation.service.QuoteCache;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryQuoteCache implements QuoteCache {

    private final Map<Long, CachedQuote> quotes = new ConcurrentHashMap<>();

    @Override
    public Optional<CachedQuote> get(Long quoteId) {
        return Optional.ofNullable(quotes.get(quoteId));
    }

    @Override
    public void put(CachedQuote quote, Duration ttl) {
        if (!ttl.isZero() && !ttl.isNegative()) {
            quotes.put(quote.quoteId(), quote);
        }
    }

    @Override
    public void evict(Long quoteId) {
        quotes.remove(quoteId);
    }
}
