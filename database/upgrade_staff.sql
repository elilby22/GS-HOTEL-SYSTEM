-- Run this ONCE on an EXISTING GrandStay database (keeps your data). New installs do not need it.
USE GrandStay;
ALTER TABLE employees MODIFY email VARCHAR(120) NULL;
ALTER TABLE employees MODIFY password_hash CHAR(64) NULL;
ALTER TABLE employees MODIFY full_name_ar VARCHAR(120) NULL;
ALTER TABLE employees ADD COLUMN job_title VARCHAR(60) NULL AFTER role;
