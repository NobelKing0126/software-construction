-- Execute in a dedicated MySQL 8 schema before selecting storageType=db.
-- No foreign keys: Service currently compensates reserve/resource saves separately.
CREATE TABLE IF NOT EXISTS campus_users (
    sort_order INT NOT NULL UNIQUE,
    username VARCHAR(255) NOT NULL PRIMARY KEY,
    password_text TEXT NOT NULL,
    role VARCHAR(16) NOT NULL,
    register_time DATETIME(6) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS campus_resources (
    sort_order INT NOT NULL UNIQUE,
    resource_id VARCHAR(64) NOT NULL PRIMARY KEY,
    name TEXT NOT NULL,
    resource_type TEXT,
    status VARCHAR(16) NOT NULL,
    location TEXT,
    description TEXT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS reserve_records (
    sort_order INT NOT NULL UNIQUE,
    record_id VARCHAR(64) NOT NULL PRIMARY KEY,
    resource_id VARCHAR(64) NOT NULL,
    applicant_username VARCHAR(255) NOT NULL,
    apply_time DATETIME(6) NOT NULL,
    reserve_start_time DATETIME(6) NOT NULL,
    reserve_end_time DATETIME(6) NOT NULL,
    status VARCHAR(16) NOT NULL,
    remark TEXT,
    reject_reason TEXT,
    audit_time DATETIME(6)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS operation_logs (
    log_order BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    log_id VARCHAR(64) NOT NULL UNIQUE,
    username VARCHAR(255) NOT NULL,
    operate_time DATETIME(6) NOT NULL,
    method_full_name TEXT NOT NULL,
    operation_desc TEXT NOT NULL,
    params LONGTEXT,
    result_info LONGTEXT,
    exception_msg LONGTEXT NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
