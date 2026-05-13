package com.library.bigscreen.service.processor;

import com.library.bigscreen.model.dto.CollectedLibraryMetrics;
import com.library.bigscreen.model.dto.DistributionItem;
import com.library.bigscreen.model.dto.RankItem;
import com.library.bigscreen.model.dto.TrendPoint;
import com.library.bigscreen.model.vo.ChartPointVO;
import com.library.bigscreen.model.vo.HomeScreenVO;
import com.library.bigscreen.model.vo.OverviewCardVO;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;

@Service
public class HomeScreenProcessor {

    public HomeScreenVO process(CollectedLibraryMetrics metrics) {
        return new HomeScreenVO(
                List.of(
                        new OverviewCardVO("collectionCount", "馆藏总量", format(metrics.collectionCount()), "册"),
                        new OverviewCardVO("readerCount", "读者总数", format(metrics.readerCount()), "人"),
                        new OverviewCardVO("todayBorrowCount", "今日借阅", format(metrics.todayBorrowCount()), "次"),
                        new OverviewCardVO("monthlyBorrowCount", "本月借阅", format(metrics.monthlyBorrowCount()), "次"),
                        new OverviewCardVO("todayVisitorCount", "今日到馆", format(metrics.todayVisitorCount()), "人")
                ),
                metrics.borrowTrend().stream().map(this::toChartPoint).toList(),
                metrics.topBooks().stream().map(this::toChartPoint).toList(),
                metrics.collectionDistribution().stream().map(this::toChartPoint).toList(),
                metrics.collectedAt()
        );
    }

    private ChartPointVO toChartPoint(TrendPoint point) {
        return new ChartPointVO(point.label(), point.value());
    }

    private ChartPointVO toChartPoint(RankItem item) {
        return new ChartPointVO(item.name(), item.value());
    }

    private ChartPointVO toChartPoint(DistributionItem item) {
        return new ChartPointVO(item.name(), item.value());
    }

    private String format(long value) {
        return NumberFormat.getNumberInstance(Locale.US).format(value);
    }
}
