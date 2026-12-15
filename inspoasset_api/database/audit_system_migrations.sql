-- =====================================================
-- Audit System Database Migration Script
-- =====================================================
-- This script creates all necessary tables for the audit system
-- Run this script on your database to set up audit logging
-- =====================================================

-- =====================================================
-- 1. Audit Logs Table
-- =====================================================
CREATE TABLE IF NOT EXISTS audit_logs (
  id VARCHAR(255) PRIMARY KEY,
  user_id VARCHAR(255) NOT NULL,
  user_name VARCHAR(255),
  user_email VARCHAR(255),
  action VARCHAR(50) NOT NULL,
  entity_type VARCHAR(100) NOT NULL,
  entity_id VARCHAR(255),
  entity_name VARCHAR(255),
  timestamp TIMESTAMP NOT NULL,
  ip_address VARCHAR(45),
  user_agent TEXT,
  session_id VARCHAR(255),
  before_value JSON,
  after_value JSON,
  result VARCHAR(20) NOT NULL,
  error_message TEXT,
  metadata JSON,
  organization_id VARCHAR(255),
  department_id VARCHAR(255),
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_user_id (user_id),
  INDEX idx_entity (entity_type, entity_id),
  INDEX idx_timestamp (timestamp),
  INDEX idx_action (action),
  INDEX idx_organization (organization_id),
  INDEX idx_department (department_id),
  INDEX idx_session (session_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================
-- 2. Immutable Audit Logs Table
-- =====================================================
CREATE TABLE IF NOT EXISTS immutable_audit_logs (
  id VARCHAR(255) PRIMARY KEY,
  audit_log_id VARCHAR(255) NOT NULL,
  hash VARCHAR(64) NOT NULL COMMENT 'SHA-256 hash',
  previous_hash VARCHAR(64) COMMENT 'Hash of previous log in chain',
  timestamp TIMESTAMP NOT NULL,
  verified BOOLEAN DEFAULT FALSE,
  verification_date TIMESTAMP,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (audit_log_id) REFERENCES audit_logs(id) ON DELETE CASCADE,
  INDEX idx_audit_log_id (audit_log_id),
  INDEX idx_hash (hash),
  INDEX idx_previous_hash (previous_hash),
  INDEX idx_timestamp (timestamp),
  UNIQUE KEY unique_hash (hash)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================
-- 3. Conflict of Interest Table
-- =====================================================
CREATE TABLE IF NOT EXISTS conflict_of_interest (
  id VARCHAR(255) PRIMARY KEY,
  user_id VARCHAR(255) NOT NULL,
  user_name VARCHAR(255),
  user_email VARCHAR(255),
  declaration_type VARCHAR(50) NOT NULL,
  entity_type VARCHAR(100) NOT NULL,
  entity_id VARCHAR(255) NOT NULL,
  entity_name VARCHAR(255),
  relationship VARCHAR(50) NOT NULL,
  description TEXT NOT NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
  declared_date TIMESTAMP NOT NULL,
  reviewed_by VARCHAR(255),
  reviewed_date TIMESTAMP,
  review_comments TEXT,
  notes TEXT,
  organization_id VARCHAR(255),
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  INDEX idx_user_id (user_id),
  INDEX idx_entity (entity_type, entity_id),
  INDEX idx_status (status),
  INDEX idx_declared_date (declared_date),
  INDEX idx_organization (organization_id),
  INDEX idx_reviewed_by (reviewed_by),
  UNIQUE KEY unique_user_entity (user_id, entity_type, entity_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================
-- 4. Audit Log Archive Table (Optional - for old logs)
-- =====================================================
CREATE TABLE IF NOT EXISTS audit_logs_archive (
  id VARCHAR(255) PRIMARY KEY,
  user_id VARCHAR(255) NOT NULL,
  user_name VARCHAR(255),
  user_email VARCHAR(255),
  action VARCHAR(50) NOT NULL,
  entity_type VARCHAR(100) NOT NULL,
  entity_id VARCHAR(255),
  entity_name VARCHAR(255),
  timestamp TIMESTAMP NOT NULL,
  ip_address VARCHAR(45),
  user_agent TEXT,
  session_id VARCHAR(255),
  before_value JSON,
  after_value JSON,
  result VARCHAR(20) NOT NULL,
  error_message TEXT,
  metadata JSON,
  organization_id VARCHAR(255),
  department_id VARCHAR(255),
  created_at TIMESTAMP,
  archived_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  INDEX idx_timestamp (timestamp),
  INDEX idx_entity (entity_type, entity_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- =====================================================
-- 5. Views for Common Queries
-- =====================================================

-- View: Recent Audit Activity
CREATE OR REPLACE VIEW vw_recent_audit_activity AS
SELECT 
  al.id,
  al.user_name,
  al.action,
  al.entity_type,
  al.entity_name,
  al.timestamp,
  al.result,
  al.organization_id
FROM audit_logs al
WHERE al.timestamp >= DATE_SUB(NOW(), INTERVAL 30 DAY)
ORDER BY al.timestamp DESC;

-- View: User Activity Summary
CREATE OR REPLACE VIEW vw_user_activity_summary AS
SELECT 
  user_id,
  user_name,
  user_email,
  COUNT(*) as total_actions,
  SUM(CASE WHEN result = 'SUCCESS' THEN 1 ELSE 0 END) as successful_actions,
  SUM(CASE WHEN result = 'FAILURE' THEN 1 ELSE 0 END) as failed_actions,
  MIN(timestamp) as first_action,
  MAX(timestamp) as last_action
FROM audit_logs
GROUP BY user_id, user_name, user_email;

-- View: Entity Change History
CREATE OR REPLACE VIEW vw_entity_change_history AS
SELECT 
  entity_type,
  entity_id,
  entity_name,
  COUNT(*) as change_count,
  MAX(timestamp) as last_changed,
  GROUP_CONCAT(DISTINCT action) as actions_performed
FROM audit_logs
WHERE entity_id IS NOT NULL
GROUP BY entity_type, entity_id, entity_name;

-- View: Pending COI Reviews
CREATE OR REPLACE VIEW vw_pending_coi_reviews AS
SELECT 
  coi.id,
  coi.user_id,
  coi.user_name,
  coi.entity_type,
  coi.entity_name,
  coi.declaration_type,
  coi.relationship,
  coi.declared_date,
  DATEDIFF(NOW(), coi.declared_date) as days_pending
FROM conflict_of_interest coi
WHERE coi.status = 'PENDING'
ORDER BY coi.declared_date ASC;

-- =====================================================
-- 6. Stored Procedures (Optional - for complex queries)
-- =====================================================

DELIMITER //

-- Procedure: Get Audit Chain for Entity
CREATE PROCEDURE IF NOT EXISTS sp_get_audit_chain(
  IN p_entity_type VARCHAR(100),
  IN p_entity_id VARCHAR(255)
)
BEGIN
  SELECT 
    ial.id,
    ial.audit_log_id,
    ial.hash,
    ial.previous_hash,
    ial.timestamp,
    ial.verified,
    al.action,
    al.user_name,
    al.result
  FROM immutable_audit_logs ial
  INNER JOIN audit_logs al ON ial.audit_log_id = al.id
  WHERE al.entity_type = p_entity_type
    AND al.entity_id = p_entity_id
  ORDER BY ial.timestamp ASC;
END //

-- Procedure: Archive Old Audit Logs
CREATE PROCEDURE IF NOT EXISTS sp_archive_old_logs(
  IN p_days_to_keep INT
)
BEGIN
  INSERT INTO audit_logs_archive
  SELECT *, NOW() as archived_at
  FROM audit_logs
  WHERE timestamp < DATE_SUB(NOW(), INTERVAL p_days_to_keep DAY);
  
  DELETE FROM audit_logs
  WHERE timestamp < DATE_SUB(NOW(), INTERVAL p_days_to_keep DAY);
END //

DELIMITER ;

-- =====================================================
-- 7. Triggers (Optional - for automatic operations)
-- =====================================================

DELIMITER //

-- Trigger: Create Immutable Log on Critical Actions
CREATE TRIGGER IF NOT EXISTS trg_create_immutable_log
AFTER INSERT ON audit_logs
FOR EACH ROW
BEGIN
  -- Only create immutable log for critical actions
  IF NEW.action IN ('DELETE', 'PERMISSION_CHANGE', 'CONFIGURATION_CHANGE') THEN
    INSERT INTO immutable_audit_logs (
      id,
      audit_log_id,
      hash,
      previous_hash,
      timestamp
    ) VALUES (
      CONCAT('imm_', NEW.id),
      NEW.id,
      SHA2(CONCAT(NEW.id, NEW.timestamp, NEW.action, NEW.entity_type, NEW.entity_id), 256),
      (SELECT hash FROM immutable_audit_logs ORDER BY timestamp DESC LIMIT 1),
      NOW()
    );
  END IF;
END //

DELIMITER ;

-- =====================================================
-- 8. Sample Data (Optional - for testing)
-- =====================================================

-- Insert sample audit log (for testing)
-- INSERT INTO audit_logs (
--   id, user_id, user_name, user_email, action, entity_type, 
--   entity_id, entity_name, timestamp, result
-- ) VALUES (
--   'test-log-001',
--   'user-001',
--   'Test User',
--   'test@example.com',
--   'CREATE',
--   'ASSET',
--   'asset-001',
--   'Test Asset',
--   NOW(),
--   'SUCCESS'
-- );

-- =====================================================
-- 9. Permissions (Adjust based on your user setup)
-- =====================================================

-- Grant permissions (example - adjust as needed)
-- GRANT SELECT, INSERT ON audit_logs TO 'app_user'@'%';
-- GRANT SELECT, INSERT ON immutable_audit_logs TO 'app_user'@'%';
-- GRANT SELECT, INSERT, UPDATE ON conflict_of_interest TO 'app_user'@'%';

-- =====================================================
-- Migration Complete
-- =====================================================
-- Next steps:
-- 1. Verify tables were created: SHOW TABLES;
-- 2. Check indexes: SHOW INDEX FROM audit_logs;
-- 3. Test insert: INSERT INTO audit_logs (...) VALUES (...);
-- 4. Verify views: SELECT * FROM vw_recent_audit_activity LIMIT 10;
-- =====================================================
