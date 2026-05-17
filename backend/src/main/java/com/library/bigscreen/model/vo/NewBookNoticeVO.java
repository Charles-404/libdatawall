package com.library.bigscreen.model.vo;

import java.util.List;

public record NewBookNoticeVO(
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
        List<NewBookNoticeLocalVO> localList
) {
}
