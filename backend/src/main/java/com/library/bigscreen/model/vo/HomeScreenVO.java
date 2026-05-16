package com.library.bigscreen.model.vo;

import java.time.LocalDateTime;
import java.util.List;

public record HomeScreenVO(
        List<OverviewCardVO> overviewCards,
        List<ChartPointVO> borrowTrend,
        List<ChartPointVO> returnTrend,
        List<ChartPointVO> topBooks,
        List<ReaderBorrowRankVO> weeklyReaderBorrowRanking,
        List<ReaderBorrowRankVO> monthlyReaderBorrowRanking,
        List<ChartPointVO> collectionDistribution,
        LocalDateTime lastUpdatedAt
) {
}
