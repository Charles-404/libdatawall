package com.library.bigscreen.service.collector;

import com.library.bigscreen.config.AppProperties;
import com.library.bigscreen.model.dto.CollectedLibraryMetrics;
import com.library.bigscreen.model.dto.DistributionItem;
import com.library.bigscreen.model.dto.RankItem;
import com.library.bigscreen.model.dto.ReaderBorrowRankItem;
import com.library.bigscreen.model.dto.TrendPoint;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

@Primary
@Component
@ConditionalOnProperty(prefix = "app.collector", name = "use-mock-data", havingValue = "true", matchIfMissing = true)
public class MockLibraryMetricsCollector implements LibraryMetricsCollector {

    private final AppProperties appProperties;

    public MockLibraryMetricsCollector(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    @Override
    public CollectedLibraryMetrics collect() {
        LocalDateTime now = LocalDateTime.now(ZoneId.of(appProperties.getCollector().getTimezone()));
        return new CollectedLibraryMetrics(
                1287345L,
                42318L,
                1568L,
                34879L,
                2216L,
                List.of(
                        new TrendPoint("05-06", 1190),
                        new TrendPoint("05-07", 1315),
                        new TrendPoint("05-08", 1450),
                        new TrendPoint("05-09", 1382),
                        new TrendPoint("05-10", 1544),
                        new TrendPoint("05-11", 1498),
                        new TrendPoint("05-12", 1568)
                ),
                List.of(
                        new RankItem("\u6570\u636e\u7ed3\u6784", 325),
                        new RankItem("\u7b97\u6cd5\u5bfc\u8bba", 289),
                        new RankItem("\u767e\u5e74\u5b64\u72ec", 264),
                        new RankItem("\u4e09\u4f53", 251),
                        new RankItem("\u4eba\u7c7b\u7b80\u53f2", 233)
                ),
                List.of(
                        new ReaderBorrowRankItem("\u5f20\u654f", "\u8ba1\u7b97\u673a\u5b66\u9662", 18),
                        new ReaderBorrowRankItem("\u674e\u6668", "\u7ecf\u6d4e\u7ba1\u7406\u5b66\u9662", 16),
                        new ReaderBorrowRankItem("\u738b\u857e", "\u56fe\u4e66\u9986", 15),
                        new ReaderBorrowRankItem("\u5218\u6d0b", "\u5916\u56fd\u8bed\u5b66\u9662", 14),
                        new ReaderBorrowRankItem("\u9648\u66e6", "\u4fe1\u606f\u5de5\u7a0b\u5b66\u9662", 13)
                ),
                List.of(
                        new ReaderBorrowRankItem("\u5f20\u654f", "\u8ba1\u7b97\u673a\u5b66\u9662", 52),
                        new ReaderBorrowRankItem("\u674e\u6668", "\u7ecf\u6d4e\u7ba1\u7406\u5b66\u9662", 48),
                        new ReaderBorrowRankItem("\u5218\u6d0b", "\u5916\u56fd\u8bed\u5b66\u9662", 45),
                        new ReaderBorrowRankItem("\u738b\u857e", "\u56fe\u4e66\u9986", 44),
                        new ReaderBorrowRankItem("\u9648\u66e6", "\u4fe1\u606f\u5de5\u7a0b\u5b66\u9662", 41)
                ),
                List.of(
                        new DistributionItem("\u4e2d\u6587\u56fe\u4e66", 865000),
                        new DistributionItem("\u5916\u6587\u56fe\u4e66", 142300),
                        new DistributionItem("\u4e2d\u6587\u671f\u520a", 204500),
                        new DistributionItem("\u5916\u6587\u671f\u520a", 7545)
                ),
                now
        );
    }
}
