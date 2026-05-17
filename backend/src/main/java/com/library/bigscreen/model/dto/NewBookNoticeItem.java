package com.library.bigscreen.model.dto;

import java.util.List;

public record NewBookNoticeItem(
        String title,
        String author,
        String isbn,
        String callNo,
        String publishDay,
        String publisher,
        String publishLocal,
        String language,
        String mainKey,
        String dbKey,
        String bookAddress,
        String bookUrl,
        List<NewBookNoticeLocalItem> localList
) {
}
