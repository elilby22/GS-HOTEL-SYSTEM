-- Run this ONCE on an EXISTING GrandStay database to add the notification (bell) tables.
-- It keeps all your data. New installs do not need it: database/grandstay.sql already has them,
-- and the app also creates them by itself the next time it connects.
USE GrandStay;

CREATE TABLE IF NOT EXISTS messages (
  message_id INT AUTO_INCREMENT PRIMARY KEY, sender_email VARCHAR(120) NOT NULL,
  subject VARCHAR(140) NOT NULL, body TEXT NOT NULL,
  target_type VARCHAR(10) NOT NULL DEFAULT 'ALL', target_value VARCHAR(120) NOT NULL DEFAULT '',
  task_id INT NULL, sent_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, INDEX idx_msg_sent (sent_at));

CREATE TABLE IF NOT EXISTS message_reads (
  message_id INT NOT NULL, employee_email VARCHAR(120) NOT NULL,
  read_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, PRIMARY KEY (message_id, employee_email),
  CONSTRAINT fk_reads_msg FOREIGN KEY (message_id) REFERENCES messages (message_id) ON DELETE CASCADE);

-- Already ran this file before? Then only the task link is missing:
ALTER TABLE messages ADD COLUMN task_id INT NULL;

-- ---------------------------------------------------------------------------
-- Older installs may also be missing these employee columns. The app adds them
-- by itself the next time it connects; this block is only for running by hand.
-- If MySQL says "Duplicate column name", that column is already there - skip it.
ALTER TABLE employees ADD COLUMN full_name_ar VARCHAR(120) NULL;
ALTER TABLE employees ADD COLUMN job_title VARCHAR(60) NULL;
ALTER TABLE employees ADD COLUMN phone VARCHAR(30) NULL;
ALTER TABLE employees ADD COLUMN hire_date DATE NULL;
