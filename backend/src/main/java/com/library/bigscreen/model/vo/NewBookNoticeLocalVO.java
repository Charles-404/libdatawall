package com.library.bigscreen.model.vo;

public record NewBookNoticeLocalVO(
        String collectionTime,
        String price,
        String barCode,
        String borrowState,
        String accessNo,
        String localName
) {
}
