package com.library.bigscreen.model.vo;

import java.time.LocalDateTime;

public record DbCheckVO(
        boolean success,
        String message,
        String databaseProductName,
        String databaseProductVersion,
        LocalDateTime checkedAt
) {
}
