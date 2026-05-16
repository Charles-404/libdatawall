package com.library.bigscreen.model.dto;

import java.time.LocalDateTime;
import java.util.List;

public record CollectedLibraryMetrics(
        long collectionCount,
        long readerCount,
        long todayBorrowCount,
        long todayReturnCount,
        long monthlyBorrowCount,
        long todayVisitorCount,
        List<TrendPoint> borrowTrend,
        List<TrendPoint> returnTrend,
        List<RankItem> topBooks,
        List<ReaderBorrowRankItem> weeklyReaderBorrowRanking,
        List<ReaderBorrowRankItem> monthlyReaderBorrowRanking,
        List<DistributionItem> collectionDistribution,
        LocalDateTime collectedAt
) {
}
