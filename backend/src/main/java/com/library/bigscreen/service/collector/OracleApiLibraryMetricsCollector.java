package com.library.bigscreen.service.collector;

import com.library.bigscreen.config.AppProperties;
import com.library.bigscreen.model.dto.CollectedLibraryMetrics;
import com.library.bigscreen.model.dto.DistributionItem;
import com.library.bigscreen.model.dto.RankItem;
import com.library.bigscreen.model.dto.ReaderBorrowRankItem;
import com.library.bigscreen.model.dto.TrendPoint;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "app.collector", name = "use-mock-data", havingValue = "false")
public class OracleApiLibraryMetricsCollector implements LibraryMetricsCollector {

    private static final Logger log = LoggerFactory.getLogger(OracleApiLibraryMetricsCollector.class);

    private static final String READER_COUNT_SQL = """
            SELECT COUNT(\u501f\u4e66\u8bc1\u53f7)
            FROM \u8bfb\u8005\u5e93
            WHERE "\u6302\u5931\u6ce8\u9500" IS NULL
            """;

    private static final String TODAY_BORROW_COUNT_SQL = """
            SELECT COUNT(*)
            FROM \u6d41\u901a\u65e5\u5fd7
            WHERE \u5916\u501f\u65f6\u95f4 >= TRUNC(SYSDATE)
              AND \u64cd\u4f5c\u7c7b\u578b IN ('J', 'X')
            """;

    private static final String MONTHLY_BORROW_COUNT_SQL = """
            SELECT COUNT(*)
            FROM \u6d41\u901a\u65e5\u5fd7
            WHERE \u5916\u501f\u65f6\u95f4 >= TRUNC(SYSDATE, 'MM')
              AND \u5916\u501f\u65f6\u95f4 < ADD_MONTHS(TRUNC(SYSDATE, 'MM'), 1)
              AND \u64cd\u4f5c\u7c7b\u578b IN ('J', 'X')
            """;

    private static final String TODAY_RETURN_COUNT_SQL = """
            SELECT COUNT(*)
            FROM \u6d41\u901a\u65e5\u5fd7
            WHERE \u5904\u7406\u65f6\u95f4 >= TRUNC(SYSDATE)
              AND \u64cd\u4f5c\u7c7b\u578b = 'H'
            """;

    private static final String BORROW_TREND_SQL = """
            SELECT TO_CHAR(TRUNC(\u5916\u501f\u65f6\u95f4), 'MM-DD') AS stat_day,
                   COUNT(*) AS borrow_count
            FROM \u6d41\u901a\u65e5\u5fd7
            WHERE \u5916\u501f\u65f6\u95f4 >= TRUNC(SYSDATE) - 6
              AND \u5916\u501f\u65f6\u95f4 < TRUNC(SYSDATE) + 1
              AND \u64cd\u4f5c\u7c7b\u578b IN ('J', 'X')
            GROUP BY TRUNC(\u5916\u501f\u65f6\u95f4)
            ORDER BY TRUNC(\u5916\u501f\u65f6\u95f4)
            """;

    private static final String RETURN_TREND_SQL = """
            SELECT TO_CHAR(TRUNC(\u5904\u7406\u65f6\u95f4), 'MM-DD') AS stat_day,
                   COUNT(*) AS return_count
            FROM \u6d41\u901a\u65e5\u5fd7
            WHERE \u5904\u7406\u65f6\u95f4 >= TRUNC(SYSDATE) - 6
              AND \u5904\u7406\u65f6\u95f4 < TRUNC(SYSDATE) + 1
              AND \u64cd\u4f5c\u7c7b\u578b = 'H'
            GROUP BY TRUNC(\u5904\u7406\u65f6\u95f4)
            ORDER BY TRUNC(\u5904\u7406\u65f6\u95f4)
            """;

    private static final String TOP_BOOKS_SQL = """
            SELECT *
            FROM (
                SELECT NVL(s.\u9898\u540d, '\u672a\u77e5\u9898\u540d') AS title,
                       NVL(s.\u8d23\u4efb\u8005, '\u672a\u77e5\u4f5c\u8005') AS author,
                       NVL(s.\u51fa\u7248\u8005, '\u672a\u77e5\u51fa\u7248\u793e') AS publisher,
                       COUNT(*) AS borrow_count
                FROM \u6d41\u901a\u65e5\u5fd7 l
                LEFT JOIN \u9986\u85cf\u5178\u85cf\u5e93 d
                  ON l.\u767b\u5f55\u53f7 = d.\u767b\u5f55\u53f7
                LEFT JOIN \u9986\u85cf\u4e66\u76ee\u5e93 s
                  ON d.\u4e3b\u952e\u7801 = s.\u4e3b\u952e\u7801
                WHERE l.\u5916\u501f\u65f6\u95f4 >= TRUNC(SYSDATE, 'MM')
                  AND l.\u5916\u501f\u65f6\u95f4 < ADD_MONTHS(TRUNC(SYSDATE, 'MM'), 1)
                  AND l.\u64cd\u4f5c\u7c7b\u578b IN ('J', 'X')
                GROUP BY
                    NVL(s.\u9898\u540d, '\u672a\u77e5\u9898\u540d'),
                    NVL(s.\u8d23\u4efb\u8005, '\u672a\u77e5\u4f5c\u8005'),
                    NVL(s.\u51fa\u7248\u8005, '\u672a\u77e5\u51fa\u7248\u793e')
                ORDER BY COUNT(*) DESC
            )
            WHERE ROWNUM <= 10
            """;

    private static final String WEEKLY_READER_BORROW_RANKING_SQL = """
            SELECT *
            FROM (
                SELECT NVL(r.\u59d3\u540d, '\u672a\u77e5\u8bfb\u8005') AS reader_name,
                       NVL(r.\u5355\u4f4d, '\u672a\u77e5\u5355\u4f4d') AS unit_name,
                       COUNT(*) AS borrow_count
                FROM \u6d41\u901a\u65e5\u5fd7 l
                LEFT JOIN \u8bfb\u8005\u5e93 r
                  ON l.\u8bfb\u8005\u6761\u7801 = r.\u8bfb\u8005\u6761\u7801
                WHERE l.\u5916\u501f\u65f6\u95f4 >= TRUNC(SYSDATE) - 6
                  AND l.\u5916\u501f\u65f6\u95f4 < TRUNC(SYSDATE) + 1
                  AND l.\u64cd\u4f5c\u7c7b\u578b IN ('J', 'X')
                GROUP BY NVL(r.\u59d3\u540d, '\u672a\u77e5\u8bfb\u8005'), NVL(r.\u5355\u4f4d, '\u672a\u77e5\u5355\u4f4d')
                ORDER BY COUNT(*) DESC, NVL(r.\u59d3\u540d, '\u672a\u77e5\u8bfb\u8005')
            )
            WHERE ROWNUM <= 10
            """;

    private static final String MONTHLY_READER_BORROW_RANKING_SQL = """
            SELECT *
            FROM (
                SELECT NVL(r.\u59d3\u540d, '\u672a\u77e5\u8bfb\u8005') AS reader_name,
                       NVL(r.\u5355\u4f4d, '\u672a\u77e5\u5355\u4f4d') AS unit_name,
                       COUNT(*) AS borrow_count
                FROM \u6d41\u901a\u65e5\u5fd7 l
                LEFT JOIN \u8bfb\u8005\u5e93 r
                  ON l.\u8bfb\u8005\u6761\u7801 = r.\u8bfb\u8005\u6761\u7801
                WHERE l.\u5916\u501f\u65f6\u95f4 >= TRUNC(SYSDATE, 'MM')
                  AND l.\u5916\u501f\u65f6\u95f4 < ADD_MONTHS(TRUNC(SYSDATE, 'MM'), 1)
                  AND l.\u64cd\u4f5c\u7c7b\u578b IN ('J', 'X')
                GROUP BY NVL(r.\u59d3\u540d, '\u672a\u77e5\u8bfb\u8005'), NVL(r.\u5355\u4f4d, '\u672a\u77e5\u5355\u4f4d')
                ORDER BY COUNT(*) DESC, NVL(r.\u59d3\u540d, '\u672a\u77e5\u8bfb\u8005')
            )
            WHERE ROWNUM <= 10
            """;

    private static final String COLLECTION_COUNT_SQL = """
            SELECT COUNT(*)
            FROM \u9986\u85cf\u5178\u85cf\u5e93
            WHERE \u72b6\u6001 = 'G'
              AND \u5e93\u952e\u7801 = ?
            """;

    private static final List<CollectionCategory> COLLECTION_CATEGORIES = List.of(
            new CollectionCategory("1", "\u4e2d\u6587\u56fe\u4e66"),
            new CollectionCategory("2", "\u5916\u6587\u56fe\u4e66"),
            new CollectionCategory("3", "\u4e2d\u6587\u671f\u520a"),
            new CollectionCategory("4", "\u5916\u6587\u671f\u520a")
    );

    private final JdbcTemplate jdbcTemplate;
    private final AppProperties appProperties;

    public OracleApiLibraryMetricsCollector(JdbcTemplate jdbcTemplate, AppProperties appProperties) {
        this.jdbcTemplate = jdbcTemplate;
        this.appProperties = appProperties;
    }

    @Override
    public CollectedLibraryMetrics collect() {
        log.info("Collecting library metrics from Oracle and API sources");

        LocalDateTime now = LocalDateTime.now(ZoneId.of(appProperties.getCollector().getTimezone()));
        List<DistributionItem> collectionDistribution = queryCollectionDistribution();
        long collectionCount = collectionDistribution.stream().mapToLong(DistributionItem::value).sum();
        long readerCount = queryForLong(READER_COUNT_SQL);
        long todayBorrowCount = queryForLong(TODAY_BORROW_COUNT_SQL);
        long todayReturnCount = queryForLong(TODAY_RETURN_COUNT_SQL);
        long monthlyBorrowCount = queryForLong(MONTHLY_BORROW_COUNT_SQL);
        List<TrendPoint> borrowTrend = queryBorrowTrend();
        List<TrendPoint> returnTrend = queryReturnTrend();
        List<RankItem> topBooks = queryTopBooks();
        List<ReaderBorrowRankItem> weeklyReaderBorrowRanking = queryReaderBorrowRankingSafely(
                "weeklyReaderBorrowRanking",
                WEEKLY_READER_BORROW_RANKING_SQL
        );
        List<ReaderBorrowRankItem> monthlyReaderBorrowRanking = queryReaderBorrowRankingSafely(
                "monthlyReaderBorrowRanking",
                MONTHLY_READER_BORROW_RANKING_SQL
        );
        long todayVisitorCount = fetchTodayVisitorCountFromApi();

        return new CollectedLibraryMetrics(
                collectionCount,
                readerCount,
                todayBorrowCount,
                todayReturnCount,
                monthlyBorrowCount,
                todayVisitorCount,
                borrowTrend,
                returnTrend,
                topBooks,
                weeklyReaderBorrowRanking,
                monthlyReaderBorrowRanking,
                collectionDistribution,
                now
        );
    }

    private long queryForLong(String sql) {
        Long result = jdbcTemplate.queryForObject(sql, Long.class);
        return result == null ? 0L : result;
    }

    private long queryForLong(String sql, Object... args) {
        Long result = jdbcTemplate.queryForObject(sql, Long.class, args);
        return result == null ? 0L : result;
    }

    private long fetchTodayVisitorCountFromApi() {
        log.info("Calling visitor count API placeholder");
        return 0L;
    }

    private List<DistributionItem> queryCollectionDistribution() {
        List<DistributionItem> distribution = new ArrayList<>();
        for (CollectionCategory category : COLLECTION_CATEGORIES) {
            long count = queryForLong(COLLECTION_COUNT_SQL, category.code());
            distribution.add(new DistributionItem(category.name(), count));
        }
        return distribution;
    }

    private List<TrendPoint> queryBorrowTrend() {
        Map<String, Long> countByDay = new HashMap<>();
        jdbcTemplate.query(BORROW_TREND_SQL, (RowCallbackHandler) resultSet ->
                countByDay.put(resultSet.getString("stat_day"), resultSet.getLong("borrow_count")));

        List<TrendPoint> trendPoints = new ArrayList<>();
        LocalDate today = LocalDate.now(ZoneId.of(appProperties.getCollector().getTimezone()));
        for (int offset = 6; offset >= 0; offset--) {
            LocalDate day = today.minusDays(offset);
            String label = String.format("%02d-%02d", day.getMonthValue(), day.getDayOfMonth());
            trendPoints.add(new TrendPoint(label, countByDay.getOrDefault(label, 0L)));
        }
        return trendPoints;
    }

    private List<TrendPoint> queryReturnTrend() {
        Map<String, Long> countByDay = new HashMap<>();
        jdbcTemplate.query(RETURN_TREND_SQL, (RowCallbackHandler) resultSet ->
                countByDay.put(resultSet.getString("stat_day"), resultSet.getLong("return_count")));

        List<TrendPoint> trendPoints = new ArrayList<>();
        LocalDate today = LocalDate.now(ZoneId.of(appProperties.getCollector().getTimezone()));
        for (int offset = 6; offset >= 0; offset--) {
            LocalDate day = today.minusDays(offset);
            String label = String.format("%02d-%02d", day.getMonthValue(), day.getDayOfMonth());
            trendPoints.add(new TrendPoint(label, countByDay.getOrDefault(label, 0L)));
        }
        return trendPoints;
    }

    private List<RankItem> queryTopBooks() {
        return jdbcTemplate.query(
                TOP_BOOKS_SQL,
                (resultSet, rowNum) -> new RankItem(
                        resultSet.getString("title"),
                        resultSet.getLong("borrow_count"),
                        resultSet.getString("author"),
                        resultSet.getString("publisher")
                )
        );
    }

    private List<ReaderBorrowRankItem> queryReaderBorrowRanking(String sql) {
        return jdbcTemplate.query(
                sql,
                (resultSet, rowNum) -> new ReaderBorrowRankItem(
                        resultSet.getString("reader_name"),
                        resultSet.getString("unit_name"),
                        resultSet.getLong("borrow_count")
                )
        );
    }

    private List<ReaderBorrowRankItem> queryReaderBorrowRankingSafely(String rankingType, String sql) {
        try {
            return queryReaderBorrowRanking(sql);
        } catch (DataAccessException exception) {
            log.warn("Failed to query {} from Oracle, fallback to empty list: {}", rankingType, exception.getMessage());
            return List.of();
        }
    }

    private record CollectionCategory(String code, String name) {
    }
}
