# Library Bigscreen Backend MVP

这是图书馆大数据墙的后端 MVP 骨架，按下面这条最小链路组织：

`Oracle SQL / API -> Collector -> Processor -> Redis -> /api/screen/home`

## 当前已完成

- Spring Boot 基础工程
- `/api/screen/home` 首页聚合接口
- 首页缓存刷新调度任务
- Oracle + API 采集器接口与占位实现
- Mock 数据模式，便于前后端先联调
- Redis 缓存降级处理

## 启动前准备

1. 安装 `JDK 17`
2. 安装 `Maven 3.9+`
3. 按需修改 `backend/src/main/resources/application-dev.yml`

## 配置说明

- `app.collector.use-mock-data=true`
  使用内置演示数据，适合前端联调和骨架验证。

- `app.collector.use-mock-data=false`
  启用真实 Oracle/API 采集逻辑，需要补齐：
  - `OracleApiLibraryMetricsCollector` 中的真实 SQL
  - 外部 API 请求地址、鉴权、返回解析

## 当前接口

- `GET /api/screen/home`
  返回首页全部大屏数据

- `GET /api/screen/overview`
  返回总览卡片数据

- `GET /api/screen/collection/distribution`
  返回馆藏分类分布

- `GET /api/screen/collection/category-stats`
  返回馆藏分类统计（`/collection/distribution` 的语义化别名）

- `GET /api/screen/borrow/trend`
  返回借阅趋势数据

- `GET /api/screen/borrow/top-books`
  返回热门图书排行

- `GET /api/screen/borrow/ranking`
  返回借阅排行（`/borrow/top-books` 的语义化别名）

- `GET /api/screen/refresh?force=true`
  强制刷新首页缓存

- `GET /api/admin/status`
  返回当前采集模式、缓存键、数据库地址等状态信息

- `GET /api/admin/db-check`
  返回数据库连接检测结果

- `GET /api/admin/tasks`
  返回 MVP 阶段内置任务配置

## 下一步建议

1. 将 `OracleApiLibraryMetricsCollector` 中的 SQL 改为真实馆藏、借阅、读者统计语句
2. 将 `fetchTodayVisitorCountFromApi()` 改为真实门禁或人流接口调用
3. 接入 MySQL 配置表和任务日志表
4. 增加趋势、排行、画像的真实查询逻辑

## 已接入的馆藏 SQL 口径

当前 `OracleApiLibraryMetricsCollector` 已按下面口径预留真实查询实现：

```sql
select count(*)
from 馆藏典藏库
where 状态 = 'G'
  and 库键码 = ?
```

分类编码映射：

- `1` 中文图书
- `2` 外文图书
- `3` 中文期刊
- `4` 外文期刊

`馆藏总量` 当前按以上 4 个分类求和得到。

## MVP 建表 SQL

MVP 阶段建议先建下面 3 张表，对应 SQL 在：

- `backend/docs/sql/mvp-schema.sql`

包含：

- `collect_task_config`
- `collect_task_log`
- `metric_snapshot`
