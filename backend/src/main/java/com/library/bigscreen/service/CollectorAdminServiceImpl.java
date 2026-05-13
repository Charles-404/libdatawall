package com.library.bigscreen.service;

import com.library.bigscreen.config.AppProperties;
import com.library.bigscreen.model.vo.CollectorStatusVO;
import com.library.bigscreen.model.vo.DbCheckVO;
import com.library.bigscreen.model.vo.TaskConfigVO;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.List;
import javax.sql.DataSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class CollectorAdminServiceImpl implements CollectorAdminService {

    private final AppProperties appProperties;
    private final DataSource dataSource;
    private final String oracleUrl;
    private final String redisHost;

    public CollectorAdminServiceImpl(
            AppProperties appProperties,
            DataSource dataSource,
            @Value("${spring.datasource.url}") String oracleUrl,
            @Value("${spring.data.redis.host:127.0.0.1}") String redisHost
    ) {
        this.appProperties = appProperties;
        this.dataSource = dataSource;
        this.oracleUrl = oracleUrl;
        this.redisHost = redisHost;
    }

    @Override
    public CollectorStatusVO getCollectorStatus() {
        return new CollectorStatusVO(
                appProperties.getCollector().isUseMockData(),
                oracleUrl,
                redisHost,
                appProperties.getScreen().getCacheKey(),
                LocalDateTime.now()
        );
    }

    @Override
    public DbCheckVO checkDatabaseConnection() {
        try (Connection connection = dataSource.getConnection()) {
            DatabaseMetaData metaData = connection.getMetaData();
            return new DbCheckVO(
                    true,
                    "database connection success",
                    metaData.getDatabaseProductName(),
                    metaData.getDatabaseProductVersion(),
                    LocalDateTime.now()
            );
        } catch (SQLException exception) {
            return new DbCheckVO(
                    false,
                    exception.getMessage(),
                    null,
                    null,
                    LocalDateTime.now()
            );
        }
    }

    @Override
    public List<TaskConfigVO> listTaskConfigs() {
        return List.of(
                new TaskConfigVO("home-refresh-5m", "首页缓存刷新", "ORACLE+API", "0 */5 * * * *", true, "刷新首页聚合缓存"),
                new TaskConfigVO("borrow-ranking-30m", "排行与分布刷新", "ORACLE", "0 */30 * * * *", true, "刷新热门排行和馆藏分类分布"),
                new TaskConfigVO("daily-snapshot", "每日快照", "ORACLE", "0 0 1 * * *", true, "保存每日关键指标快照")
        );
    }
}
