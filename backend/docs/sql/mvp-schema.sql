CREATE TABLE collect_task_config (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    task_code VARCHAR(64) NOT NULL UNIQUE,
    task_name VARCHAR(128) NOT NULL,
    source_type VARCHAR(32) NOT NULL,
    cron_expr VARCHAR(64) NOT NULL,
    enabled TINYINT(1) NOT NULL DEFAULT 1,
    description VARCHAR(255),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

CREATE TABLE collect_task_log (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    task_code VARCHAR(64) NOT NULL,
    task_name VARCHAR(128) NOT NULL,
    start_time DATETIME NOT NULL,
    end_time DATETIME,
    status VARCHAR(32) NOT NULL,
    duration_ms BIGINT,
    record_count BIGINT DEFAULT 0,
    error_message VARCHAR(1000),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE metric_snapshot (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    metric_code VARCHAR(64) NOT NULL,
    metric_name VARCHAR(128) NOT NULL,
    stat_date DATE NOT NULL,
    stat_time DATETIME NOT NULL,
    dimension_key VARCHAR(64),
    dimension_name VARCHAR(128),
    metric_value DECIMAL(18,2) NOT NULL DEFAULT 0,
    extra_json JSON,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_collect_task_log_task_code ON collect_task_log (task_code);
CREATE INDEX idx_collect_task_log_start_time ON collect_task_log (start_time);
CREATE INDEX idx_metric_snapshot_metric_code_date ON metric_snapshot (metric_code, stat_date);
