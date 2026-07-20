package com.shouka.common.response;

import java.util.List;

public record PageResponse<T>(List<T> records, long page, long pageSize, long total) {

    public PageResponse {
        records = List.copyOf(records);
    }
}

