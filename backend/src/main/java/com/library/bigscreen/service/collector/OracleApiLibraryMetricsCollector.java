package com.library.bigscreen.service.collector;

import com.fasterxml.jackson.databind.JsonNode;
import com.library.bigscreen.common.BusinessException;
import com.library.bigscreen.config.AppProperties;
import com.library.bigscreen.model.dto.CollectedLibraryMetrics;
import com.library.bigscreen.model.dto.CollectionLocationStatItem;
import com.library.bigscreen.model.dto.DistributionItem;
import com.library.bigscreen.model.dto.NewBookNoticeItem;
import com.library.bigscreen.model.dto.NewBookNoticeLocalItem;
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
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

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

    private static final String COLLECTION_DISTRIBUTION_SQL = """
            SELECT category_name, SUM(collection_count) AS collection_count
            FROM (
                SELECT CASE
                           WHEN \u5e93\u952e\u7801 = '1' THEN '\u4e2d\u6587\u56fe\u4e66'
                           WHEN \u5e93\u952e\u7801 = '2' THEN '\u5916\u6587\u56fe\u4e66'
                           WHEN \u5e93\u952e\u7801 = '3' THEN '\u4e2d\u6587\u671f\u520a'
                           WHEN \u5e93\u952e\u7801 = '4' THEN '\u5916\u6587\u671f\u520a'
                           ELSE '\u5176\u4ed6'
                       END AS category_name,
                       COUNT(*) AS collection_count
                FROM \u9986\u85cf\u5178\u85cf\u5e93
                WHERE \u72b6\u6001 = 'G'
                GROUP BY CASE
                             WHEN \u5e93\u952e\u7801 = '1' THEN '\u4e2d\u6587\u56fe\u4e66'
                             WHEN \u5e93\u952e\u7801 = '2' THEN '\u5916\u6587\u56fe\u4e66'
                             WHEN \u5e93\u952e\u7801 = '3' THEN '\u4e2d\u6587\u671f\u520a'
                             WHEN \u5e93\u952e\u7801 = '4' THEN '\u5916\u6587\u671f\u520a'
                             ELSE '\u5176\u4ed6'
                         END
            )
            GROUP BY category_name
            ORDER BY collection_count DESC
            """;

    private static final String COLLECTION_LOCATION_STATS_SQL = """
            SELECT NVL(d.\u90e8\u95e8\u540d\u79f0, '\u672a\u77e5\u90e8\u95e8') AS department_name,
                   NVL(c.\u9986\u85cf\u5730\u5740, '\u672a\u77e5\u9986\u85cf\u5730\u5740') AS location_name,
                   COUNT(*) AS collection_count
            FROM \u9986\u85cf\u5178\u85cf\u5e93 c
            LEFT JOIN \u9986\u85cf\u5730\u5740\u5b9a\u4e49 d
              ON c.\u9986\u85cf\u5730\u5740 = d.\u9986\u85cf\u5730\u5740
            WHERE c.\u72b6\u6001 = 'G'
            GROUP BY NVL(d.\u90e8\u95e8\u540d\u79f0, '\u672a\u77e5\u90e8\u95e8'),
                     NVL(c.\u9986\u85cf\u5730\u5740, '\u672a\u77e5\u9986\u85cf\u5730\u5740')
            ORDER BY COUNT(*) DESC, NVL(c.\u9986\u85cf\u5730\u5740, '\u672a\u77e5\u9986\u85cf\u5730\u5740')
            """;

    private final JdbcTemplate jdbcTemplate;
    private final AppProperties appProperties;
    private final RestTemplate restTemplate;

    public OracleApiLibraryMetricsCollector(
            JdbcTemplate jdbcTemplate,
            AppProperties appProperties,
            RestTemplate restTemplate
    ) {
        this.jdbcTemplate = jdbcTemplate;
        this.appProperties = appProperties;
        this.restTemplate = restTemplate;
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

    @Override
    public List<CollectionLocationStatItem> queryCollectionLocationStats() {
        return jdbcTemplate.query(
                COLLECTION_LOCATION_STATS_SQL,
                (resultSet, rowNum) -> new CollectionLocationStatItem(
                        resultSet.getString("department_name"),
                        resultSet.getString("location_name"),
                        resultSet.getLong("collection_count")
                )
        );
    }

    @Override
    public List<NewBookNoticeItem> queryNewBookNotices(int days) {
        try {
            String requestUrl = buildNewBooksUrl(days);
            JsonNode root = requestUrl.contains("{days}")
                    ? restTemplate.getForObject(requestUrl, JsonNode.class, days)
                    : restTemplate.getForObject(requestUrl, JsonNode.class);
            JsonNode resultNode = root == null ? null : root.path("result");
            JsonNode itemsNode = resultNode != null && resultNode.isArray() && !resultNode.isEmpty()
                    ? resultNode.get(0).path("fields").path("Data").path("fields").path("FItems")
                    : null;

            if (itemsNode == null || !itemsNode.isArray()) {
                return List.of();
            }

            List<NewBookNoticeItem> items = new ArrayList<>();
            for (JsonNode itemNode : itemsNode) {
                JsonNode fields = itemNode.path("fields");
                JsonNode localItemsNode = fields.path("LocalList").path("fields").path("FItems");

                List<NewBookNoticeLocalItem> localItems = new ArrayList<>();
                if (localItemsNode.isArray()) {
                    for (JsonNode localItemNode : localItemsNode) {
                        JsonNode localFields = localItemNode.path("fields");
                        localItems.add(new NewBookNoticeLocalItem(
                                textValue(localFields, "CollectionTime"),
                                textValue(localFields, "Price"),
                                textValue(localFields, "BarCode"),
                                textValue(localFields, "BorryState"),
                                textValue(localFields, "AcessNo"),
                                textValue(localFields, "LocalName")
                        ));
                    }
                }

                items.add(new NewBookNoticeItem(
                        textValue(fields, "BTitle"),
                        textValue(fields, "BAuther"),
                        textValue(fields, "BISBN"),
                        textValue(fields, "BCallNo"),
                        textValue(fields, "BPublishDay"),
                        textValue(fields, "BPublish"),
                        textValue(fields, "BPublishLocal"),
                        textValue(fields, "BLangusge"),
                        textValue(fields, "MainKay"),
                        textValue(fields, "DBKay"),
                        textValue(fields, "BookAddress"),
                        textValue(fields, "bookurl"),
                        localItems
                ));
            }
            return items;
        } catch (RestClientException exception) {
            log.error("Failed to fetch new book notices from external API", exception);
            throw new BusinessException(1002, "new book notice api request failed");
        }
    }

    private long queryForLong(String sql) {
        Long result = jdbcTemplate.queryForObject(sql, Long.class);
        return result == null ? 0L : result;
    }

    private long queryForLong(String sql, Object... args) {
        Long result = jdbcTemplate.queryForObject(sql, Long.class, args);
        return result == null ? 0L : result;
    }

    private String buildNewBooksUrl(int days) {
        String template = appProperties.getCollector().getNewBooksUrlTemplate();
        return template != null && template.contains("{days}")
                ? template
                : String.format("%s/%d", template == null ? "" : template.replaceAll("/+$", ""), days);
    }

    private String textValue(JsonNode node, String fieldName) {
        JsonNode fieldNode = node.path(fieldName);
        return fieldNode.isMissingNode() || fieldNode.isNull() ? "" : fieldNode.asText("");
    }

    private long fetchTodayVisitorCountFromApi() {
        log.info("Calling visitor count API placeholder");
        return 0L;
    }

    private List<DistributionItem> queryCollectionDistribution() {
        return jdbcTemplate.query(
                COLLECTION_DISTRIBUTION_SQL,
                (resultSet, rowNum) -> new DistributionItem(
                        resultSet.getString("category_name"),
                        resultSet.getLong("collection_count")
                )
        );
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
}
