-- 报销单表
CREATE TABLE expense_reports (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(255) NOT NULL,
    applicant_id BIGINT NOT NULL,
    department_id BIGINT,
    trip_purpose VARCHAR(500),
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    total_amount DECIMAL(12, 2) DEFAULT 0.00,
    currency VARCHAR(10) DEFAULT 'CNY',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    submitted_at TIMESTAMP
);

-- 行程段表
CREATE TABLE trip_segments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    report_id BIGINT NOT NULL,
    departure_city VARCHAR(100),
    arrival_city VARCHAR(100),
    departure_date DATE,
    return_date DATE,
    transport_type VARCHAR(20),
    transport_amount DECIMAL(12, 2) DEFAULT 0.00,
    accommodation_amount DECIMAL(12, 2) DEFAULT 0.00,
    meal_amount DECIMAL(12, 2) DEFAULT 0.00,
    other_amount DECIMAL(12, 2) DEFAULT 0.00,
    remark VARCHAR(500),
    FOREIGN KEY (report_id) REFERENCES expense_reports(id)
);

-- 附件表
CREATE TABLE expense_attachments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    report_id BIGINT NOT NULL,
    segment_id BIGINT,
    file_type VARCHAR(20),
    file_name VARCHAR(255),
    file_path VARCHAR(500),
    file_hash VARCHAR(64),
    ocr_amount DECIMAL(12, 2),
    verified_amount DECIMAL(12, 2),
    status VARCHAR(20) DEFAULT 'PENDING',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    verified_at TIMESTAMP,
    FOREIGN KEY (report_id) REFERENCES expense_reports(id)
);

-- 差旅政策表
CREATE TABLE reimbursement_policies (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    transport_type VARCHAR(20),
    employee_level VARCHAR(20),
    max_daily_accommodation DECIMAL(12, 2) DEFAULT 0.00,
    max_daily_meal DECIMAL(12, 2) DEFAULT 0.00,
    max_transport_amount DECIMAL(12, 2) DEFAULT 0.00,
    per_km_allowance DECIMAL(12, 2) DEFAULT 0.00,
    effective_date DATE
);

-- 审批记录表
CREATE TABLE approval_records (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    report_id BIGINT NOT NULL,
    approver_id BIGINT NOT NULL,
    action VARCHAR(20),
    comment VARCHAR(500),
    acted_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (report_id) REFERENCES expense_reports(id)
);

-- 打款记录表
CREATE TABLE payment_records (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    report_id BIGINT NOT NULL,
    amount DECIMAL(12, 2),
    payment_method VARCHAR(20),
    account_info TEXT,
    status VARCHAR(20) DEFAULT 'PENDING',
    paid_at TIMESTAMP,
    FOREIGN KEY (report_id) REFERENCES expense_reports(id)
);

-- 创建索引
CREATE INDEX idx_expense_reports_applicant ON expense_reports(applicant_id);
CREATE INDEX idx_expense_reports_status ON expense_reports(status);
CREATE INDEX idx_trip_segments_report ON trip_segments(report_id);
CREATE INDEX idx_attachments_report ON expense_attachments(report_id);
CREATE INDEX idx_attachments_hash ON expense_attachments(file_hash);
CREATE INDEX idx_approval_records_report ON approval_records(report_id);
CREATE INDEX idx_payment_records_report ON payment_records(report_id);
CREATE INDEX idx_policies_level ON reimbursement_policies(employee_level);
