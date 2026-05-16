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
                1324L,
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
                        new TrendPoint("05-06", 980),
                        new TrendPoint("05-07", 1108),
                        new TrendPoint("05-08", 1245),
                        new TrendPoint("05-09", 1196),
                        new TrendPoint("05-10", 1332),
                        new TrendPoint("05-11", 1288),
                        new TrendPoint("05-12", 1365)
                ),
                List.of(
                        new RankItem("\u6570\u636e\u7ed3\u6784", 325, "\u4e25\u851a\u654f", "\u6e05\u534e\u5927\u5b66\u51fa\u7248\u793e"),
                        new RankItem("\u7b97\u6cd5\u5bfc\u8bba", 289, "\u6258\u9a6c\u65af\u00b7H.\u79d1\u5c14\u66fc", "\u673a\u68b0\u5de5\u4e1a\u51fa\u7248\u793e"),
                        new RankItem("\u767e\u5e74\u5b64\u72ec", 264, "\u52a0\u897f\u4e9a\u00b7\u9a6c\u5c14\u514b\u65af", "\u5357\u6d77\u51fa\u7248\u516c\u53f8"),
                        new RankItem("\u4e09\u4f53", 251, "\u5218\u6148\u6b23", "\u91cd\u5e86\u51fa\u7248\u793e"),
                        new RankItem("\u4eba\u7c7b\u7b80\u53f2", 233, "\u5c24\u74e6\u5c14\u00b7\u8d6b\u62c9\u5229", "\u4e2d\u4fe1\u51fa\u7248\u793e")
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
