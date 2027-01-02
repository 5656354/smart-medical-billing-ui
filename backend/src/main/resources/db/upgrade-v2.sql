-- 在选定的既有 MySQL 8 库执行一次。先备份，切勿在旧库重新导入 schema.sql 或 init.sql。
ALTER TABLE medicine ADD dosage_form VARCHAR(40), ADD manufacturer VARCHAR(120);
ALTER TABLE medical_record ADD present_history VARCHAR(2000), ADD encounter_type VARCHAR(8) NOT NULL DEFAULT '门诊',
 ADD ward VARCHAR(60);
ALTER TABLE notice ADD target_role VARCHAR(32), ADD target_dept BIGINT, ADD INDEX idx_audience(target_role,target_dept);
ALTER TABLE medical_item DROP CHECK chk_item_cat, ADD CONSTRAINT chk_item_cat_v2 CHECK(category IN (1,2,3,4));
ALTER TABLE payment_order DROP CHECK chk_pay_method,
 ADD CONSTRAINT chk_pay_method_v2 CHECK ((self_pay_amount=0 AND pay_method=0) OR (self_pay_amount>0 AND pay_method BETWEEN 1 AND 6));

CREATE TABLE record_revision (
 revision_id BIGINT AUTO_INCREMENT PRIMARY KEY, record_id BIGINT NOT NULL, doctor_id BIGINT NOT NULL,
 chief_complaint VARCHAR(500), present_history VARCHAR(2000), diagnosis VARCHAR(500), treatment_plan VARCHAR(1000),
 encounter_type VARCHAR(8), ward VARCHAR(60), saved_at DATETIME(3) DEFAULT CURRENT_TIMESTAMP(3),
 INDEX idx_record(record_id,revision_id)
);
CREATE TABLE activity_log (
 log_id BIGINT AUTO_INCREMENT PRIMARY KEY, user_id BIGINT, role_code VARCHAR(32), action VARCHAR(160) NOT NULL,
 result_code INT NOT NULL, logged_at DATETIME DEFAULT CURRENT_TIMESTAMP, INDEX idx_activity(user_id,logged_at)
);
CREATE TABLE tender (
 id BIGINT AUTO_INCREMENT PRIMARY KEY, biz_type INT NOT NULL, biz_id BIGINT NOT NULL,
 patient_id BIGINT NOT NULL, operator_id BIGINT, method INT NOT NULL, amount DECIMAL(10,2) NOT NULL,
 status VARCHAR(10) NOT NULL DEFAULT 'OPEN', pay_id BIGINT, card_id BIGINT,
 request_id VARCHAR(64) NOT NULL, created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
 updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 UNIQUE KEY uk_tender(request_id,method), INDEX idx_target(biz_type,biz_id,status), INDEX idx_pay(pay_id),
 CHECK(amount>0 AND method BETWEEN 1 AND 5), CHECK(status IN ('OPEN','PAID','VOID','REFUNDED'))
);
CREATE TABLE bill_guard (
 biz_type INT NOT NULL, biz_id BIGINT NOT NULL, PRIMARY KEY(biz_type,biz_id)
);
CREATE TABLE closing (
 closing_id BIGINT AUTO_INCREMENT PRIMARY KEY, period VARCHAR(10) NOT NULL, kind VARCHAR(12) NOT NULL,
 emp_id BIGINT NOT NULL, total DECIMAL(15,2) NOT NULL, actual DECIMAL(15,2) NOT NULL,
 note VARCHAR(240), created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
 UNIQUE KEY uk_closing(period,kind,emp_id)
);
CREATE TABLE reconciliation (
 entry_id BIGINT AUTO_INCREMENT PRIMARY KEY, source VARCHAR(20) NOT NULL, ref_no VARCHAR(64) NOT NULL,
 expected DECIMAL(14,2), reported DECIMAL(14,2), status VARCHAR(16) NOT NULL, reason VARCHAR(250),
 operator_id BIGINT, created_at DATETIME DEFAULT CURRENT_TIMESTAMP, updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 UNIQUE KEY uk_recon(source,ref_no)
);
CREATE TABLE exchange_event (
 event_id BIGINT AUTO_INCREMENT PRIMARY KEY, network VARCHAR(20) NOT NULL, external_id VARCHAR(64) NOT NULL,
 ref_no VARCHAR(64) NOT NULL, state VARCHAR(15) NOT NULL, message VARCHAR(255), attempts INT DEFAULT 0,
 operator_id BIGINT, created_at DATETIME DEFAULT CURRENT_TIMESTAMP, updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
 UNIQUE KEY uk_external(network,external_id)
);
CREATE TABLE role_restriction (
 role_code VARCHAR(32) NOT NULL, resource VARCHAR(32) NOT NULL, PRIMARY KEY(role_code,resource)
);
INSERT INTO sys_role(role_code, role_name, description) SELECT 'FINANCE','财务人员','交班、对账与结账' WHERE NOT EXISTS(SELECT 1 FROM sys_role WHERE role_code='FINANCE');
