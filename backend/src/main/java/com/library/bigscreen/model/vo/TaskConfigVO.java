package com.library.bigscreen.model.vo;

public record TaskConfigVO(
        String taskCode,
        String taskName,
        String sourceType,
        String cron,
        boolean enabled,
        String description
) {
}
