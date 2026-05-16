package com.library.bigscreen.service.processor;

import com.library.bigscreen.model.dto.CollectedLibraryMetrics;
import com.library.bigscreen.model.dto.DistributionItem;
import com.library.bigscreen.model.dto.RankItem;
import com.library.bigscreen.model.dto.ReaderBorrowRankItem;
import com.library.bigscreen.model.dto.TrendPoint;
import com.library.bigscreen.model.vo.ChartPointVO;
import com.library.bigscreen.model.vo.HomeScreenVO;
import com.library.bigscreen.model.vo.OverviewCardVO;
import com.library.bigscreen.model.vo.ReaderBorrowRankVO;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;

@Service
public class HomeScreenProcessor {

    public HomeScreenVO process(CollectedLibraryMetrics metrics) {
        return new HomeScreenVO(
                List.of(
                        new OverviewCardVO("collectionCount", "\u9986\u85cf\u603b\u91cf", format(metrics.collectionCount()), "\u518c"),
                        new OverviewCardVO("readerCount", "\u8bfb\u8005\u603b\u6570", format(metrics.readerCount()), "\u4eba"),
                        new OverviewCardVO("todayBorrowCount", "\u4eca\u65e5\u501f\u9605", format(metrics.todayBorrowCount()), "\u6b21"),
                        new OverviewCardVO("todayReturnCount", "\u4eca\u65e5\u5f52\u8fd8", format(metrics.todayReturnCount()), "\u6b21"),
                        new OverviewCardVO("monthlyBorrowCount", "\u672c\u6708\u501f\u9605", format(metrics.monthlyBorrowCount()), "\u6b21"),
                        new OverviewCardVO("todayVisitorCount", "\u4eca\u65e5\u5230\u9986", format(metrics.todayVisitorCount()), "\u4eba")
                ),
                metrics.borrowTrend().stream().map(this::toChartPoint).toList(),
                metrics.returnTrend().stream().map(this::toChartPoint).toList(),
                metrics.topBooks().stream().map(this::toChartPoint).toList(),
                metrics.weeklyReaderBorrowRanking().stream().map(this::toReaderBorrowRank).toList(),
                metrics.monthlyReaderBorrowRanking().stream().map(this::toReaderBorrowRank).toList(),
                metrics.collectionDistribution().stream().map(this::toChartPoint).toList(),
                metrics.collectedAt()
        );
    }

    private ChartPointVO toChartPoint(TrendPoint point) {
        return new ChartPointVO(point.label(), point.value());
    }

    private ChartPointVO toChartPoint(RankItem item) {
        return new ChartPointVO(item.name(), item.value(), item.author(), item.publisher());
    }

    private ChartPointVO toChartPoint(DistributionItem item) {
        return new ChartPointVO(item.name(), item.value());
    }

    private ReaderBorrowRankVO toReaderBorrowRank(ReaderBorrowRankItem item) {
        String readerName = item.readerName() == null || item.readerName().isBlank() ? "\u672a\u77e5\u8bfb\u8005" : item.readerName();
        String unitName = item.unitName() == null || item.unitName().isBlank() ? "\u672a\u77e5\u5355\u4f4d" : item.unitName();
        return new ReaderBorrowRankVO(readerName, unitName, readerName + "\uff08" + unitName + "\uff09", item.borrowCount());
    }

    private String format(long value) {
        return NumberFormat.getNumberInstance(Locale.US).format(value);
    }
}
