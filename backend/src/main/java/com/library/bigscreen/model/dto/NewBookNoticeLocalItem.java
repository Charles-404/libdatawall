package com.library.bigscreen.model.dto;

public record NewBookNoticeLocalItem(
        String collectionTime,
        String price,
        String barCode,
        String borrowState,
        String accessNo,
        String localName
) {
}
