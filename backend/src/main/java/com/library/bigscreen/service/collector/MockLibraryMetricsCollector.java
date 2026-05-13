package com.library.bigscreen.service.collector;

import com.library.bigscreen.config.AppProperties;
import com.library.bigscreen.model.dto.CollectedLibraryMetrics;
import com.library.bigscreen.model.dto.DistributionItem;
import com.library.bigscreen.model.dto.RankItem;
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
                        new RankItem("数据结构", 325),
                        new RankItem("算法导论", 289),
                        new RankItem("百年孤独", 264),
                        new RankItem("三体", 251),
                        new RankItem("人类简史", 233)
                ),
                List.of(
                        new DistributionItem("中文图书", 865000),
                        new DistributionItem("外文图书", 142300),
                        new DistributionItem("中文期刊", 204500),
                        new DistributionItem("外文期刊", 7545)
                ),
                now
        );
    }
}
