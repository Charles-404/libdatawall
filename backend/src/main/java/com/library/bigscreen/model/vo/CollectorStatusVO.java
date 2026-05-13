package com.library.bigscreen.model.vo;

import java.time.LocalDateTime;

public record CollectorStatusVO(
        boolean mockMode,
        String oracleUrl,
        String redisHost,
        String cacheKey,
        LocalDateTime checkedAt
) {
}
