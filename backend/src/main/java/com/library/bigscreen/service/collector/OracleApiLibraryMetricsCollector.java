package com.library.bigscreen.service.collector;

import com.library.bigscreen.config.AppProperties;
import com.library.bigscreen.model.dto.CollectedLibraryMetrics;
import com.library.bigscreen.model.dto.DistributionItem;
import com.library.bigscreen.model.dto.RankItem;
import com.library.bigscreen.model.dto.TrendPoint;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "app.collector", name = "use-mock-data", havingValue = "false")
public class OracleApiLibraryMetricsCollector implements LibraryMetricsCollector {

    private static final Logger log = LoggerFactory.getLogger(OracleApiLibraryMetricsCollector.class);
    private static final String READER_COUNT_SQL = """
            SELECT COUNT(借书证号)
            FROM 读者库
            WHERE "挂失注销" IS NULL
            """;
    private static final String TODAY_BORROW_COUNT_SQL = """
            SELECT COUNT(*)
            FROM 流通日志
            WHERE 外借时间 >= TRUNC(SYSDATE)
            """;
    private static final String MONTHLY_BORROW_COUNT_SQL = """
            SELECT COUNT(*)
            FROM 流通日志
            WHERE 外借时间 >= TRUNC(SYSDATE, 'MM')
              AND 外借时间 < ADD_MONTHS(TRUNC(SYSDATE, 'MM'), 1)
            """;
    private static final String BORROW_TREND_SQL = """
            SELECT TO_CHAR(TRUNC(外借时间), 'MM-DD') AS stat_day,
                   COUNT(*) AS borrow_count
            FROM 流通日志
            WHERE 外借时间 >= TRUNC(SYSDATE) - 6
              AND 外借时间 < TRUNC(SYSDATE) + 1
            GROUP BY TRUNC(外借时间)
            ORDER BY TRUNC(外借时间)
            """;
    private static final String TOP_BOOKS_SQL = """
            SELECT *
            FROM (
                SELECT NVL(s.题名, '未知题名') AS title,
                       COUNT(*) AS borrow_count
                FROM 流通日志 l
                LEFT JOIN 馆藏典藏库 d
                  ON l.登录号 = d.登录号
                LEFT JOIN 馆藏书目库 s
                  ON d.主键码 = s.主键码
                WHERE l.外借时间 >= TRUNC(SYSDATE, 'MM')
                  AND l.外借时间 < ADD_MONTHS(TRUNC(SYSDATE, 'MM'), 1)
                GROUP BY NVL(s.题名, '未知题名')
                ORDER BY COUNT(*) DESC
            )
            WHERE ROWNUM <= 10
            """;
    private static final String COLLECTION_COUNT_SQL = """
            SELECT COUNT(*)
            FROM 馆藏典藏库
            WHERE 状态 = 'G'
              AND 库键码 = ?
            """;
    private static final List<CollectionCategory> COLLECTION_CATEGORIES = List.of(
            new CollectionCategory("1", "中文图书"),
            new CollectionCategory("2", "外文图书"),
            new CollectionCategory("3", "中文期刊"),
            new CollectionCategory("4", "外文期刊")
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
        long monthlyBorrowCount = queryForLong(MONTHLY_BORROW_COUNT_SQL);
        List<TrendPoint> borrowTrend = queryBorrowTrend();
        List<RankItem> topBooks = queryTopBooks();

        long todayVisitorCount = fetchTodayVisitorCountFromApi();

        return new CollectedLibraryMetrics(
                collectionCount,
                readerCount,
                todayBorrowCount,
                monthlyBorrowCount,
                todayVisitorCount,
                borrowTrend,
                topBooks,
                collectionDistribution,
                now
        );
    }

    private long queryForLong(String sql) {
        Long result = jdbcTemplate.queryForObject(sql, Long.class);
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

    private long queryForLong(String sql, Object... args) {
        Long result = jdbcTemplate.queryForObject(sql, Long.class, args);
        return result == null ? 0L : result;
    }

    private List<TrendPoint> queryBorrowTrend() {
        Map<String, Long> countByDay = new HashMap<>();
        jdbcTemplate.query(BORROW_TREND_SQL, resultSet -> {
            countByDay.put(resultSet.getString("stat_day"), resultSet.getLong("borrow_count"));
        });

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
                        resultSet.getLong("borrow_count")
                )
        );
    }

    private record CollectionCategory(String code, String name) {
    }
}
