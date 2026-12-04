-- GrandStay database (MySQL 8+). Run once:  source database/grandstay.sql
-- Creates every table and sample data. Dates are relative to today, so "today's arrivals" always has data.
DROP DATABASE IF EXISTS GrandStay;
CREATE DATABASE GrandStay CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE GrandStay;

-- Two kinds of people live in this table:
--   * system users  (role = SUPER_ADMIN, RECEPTIONIST ...): have email + password and can sign in;
--   * staff records (role = STAFF, e.g. cleaners): only a name / job title / phone, NO login (email + password stay NULL).
CREATE TABLE employees (
  employee_id INT AUTO_INCREMENT PRIMARY KEY, email VARCHAR(120) NULL UNIQUE,
  password_hash CHAR(64) NULL, full_name_en VARCHAR(120) NOT NULL, full_name_ar VARCHAR(120) NULL,
  role VARCHAR(30) NOT NULL, job_title VARCHAR(60) NULL, phone VARCHAR(30), hire_date DATE);

CREATE TABLE guests (
  guest_id INT AUTO_INCREMENT PRIMARY KEY, full_name VARCHAR(120) NOT NULL, email VARCHAR(120) NOT NULL,
  phone VARCHAR(40) NOT NULL, nationality CHAR(2) NOT NULL,            -- ISO country code (EG, GB, US ...)
  id_type VARCHAR(20) NOT NULL DEFAULT 'Passport', id_number VARCHAR(40) NOT NULL,
  created_at DATETIME DEFAULT CURRENT_TIMESTAMP);

CREATE TABLE rooms (
  room_id INT AUTO_INCREMENT PRIMARY KEY, room_number VARCHAR(10) NOT NULL UNIQUE, type VARCHAR(30) NOT NULL,
  floor INT NOT NULL, capacity INT NOT NULL, price_per_night DECIMAL(10,2) NOT NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'Available');

-- reservation code shown in the app = 'GS-' + (1000 + reservation_id)  ->  AUTO_INCREMENT starts at 43 so the first one is GS-1043
CREATE TABLE reservations (
  reservation_id INT AUTO_INCREMENT PRIMARY KEY, guest_id INT NOT NULL, room_id INT NOT NULL,
  check_in_date DATE NOT NULL, check_out_date DATE NOT NULL, adults INT NOT NULL DEFAULT 1, children INT NOT NULL DEFAULT 0,
  reservation_date DATE NOT NULL, status VARCHAR(20) NOT NULL DEFAULT 'Pending',   -- Pending, Confirmed, Checked-in, Checked-out, Cancelled
  price DECIMAL(10,2) NOT NULL DEFAULT 0, notes TEXT, deposit DECIMAL(10,2) NOT NULL DEFAULT 0, eta VARCHAR(5) NOT NULL DEFAULT '14:00',
  FOREIGN KEY (guest_id) REFERENCES guests(guest_id), FOREIGN KEY (room_id) REFERENCES rooms(room_id)) AUTO_INCREMENT = 43;

CREATE TABLE check_in_out (
  check_id INT AUTO_INCREMENT PRIMARY KEY, reservation_id INT NOT NULL,
  check_in_time DATETIME NULL, check_out_time DATETIME NULL, INDEX idx_res (reservation_id));

CREATE TABLE invoices (
  invoice_id VARCHAR(20) PRIMARY KEY, client VARCHAR(120) NOT NULL, kind VARCHAR(10) NOT NULL,   -- Guest / Company
  sub VARCHAR(80) NOT NULL, res_ref VARCHAR(20) NOT NULL, amount DECIMAL(10,2) NOT NULL,         -- amount includes 14% VAT
  method VARCHAR(30) NOT NULL, status VARCHAR(12) NOT NULL,                                       -- Paid / Unpaid / Refunded
  issue_date DATE NOT NULL);
CREATE TABLE invoice_lines (
  line_id INT AUTO_INCREMENT PRIMARY KEY, invoice_id VARCHAR(20) NOT NULL, description VARCHAR(120) NOT NULL,
  sub VARCHAR(120), qty INT NOT NULL DEFAULT 1, rate DECIMAL(10,2) NOT NULL,
  FOREIGN KEY (invoice_id) REFERENCES invoices(invoice_id) ON DELETE CASCADE);

CREATE TABLE restaurant_orders (
  order_id INT AUTO_INCREMENT PRIMARY KEY, room_id INT NULL, table_no VARCHAR(10), items TEXT NOT NULL,
  price DECIMAL(10,2) NOT NULL, status VARCHAR(20) NOT NULL, created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (room_id) REFERENCES rooms(room_id) ON DELETE SET NULL);
CREATE TABLE housekeeping_tasks (
  task_id INT AUTO_INCREMENT PRIMARY KEY, room_id INT NOT NULL, assigned_to INT NULL, status VARCHAR(20) NOT NULL,
  due_date DATE NOT NULL, notes TEXT, FOREIGN KEY (room_id) REFERENCES rooms(room_id),
  FOREIGN KEY (assigned_to) REFERENCES employees(employee_id) ON DELETE SET NULL);
CREATE TABLE maintenance_requests (
  request_id INT AUTO_INCREMENT PRIMARY KEY, room_id INT NOT NULL, issue TEXT NOT NULL, priority VARCHAR(10) NOT NULL,
  status VARCHAR(20) NOT NULL, reported_at DATETIME DEFAULT CURRENT_TIMESTAMP, FOREIGN KEY (room_id) REFERENCES rooms(room_id));
CREATE TABLE inventory_items (
  item_id INT AUTO_INCREMENT PRIMARY KEY, name VARCHAR(80) NOT NULL, category VARCHAR(40) NOT NULL,
  quantity INT NOT NULL, min_quantity INT NOT NULL, unit VARCHAR(20) NOT NULL);
CREATE TABLE tourism_bookings (
  booking_id INT AUTO_INCREMENT PRIMARY KEY, service_type VARCHAR(20) NOT NULL, guest_id INT NOT NULL,
  service_date DATE NOT NULL, persons INT NOT NULL, price DECIMAL(10,2) NOT NULL, status VARCHAR(20) NOT NULL,
  FOREIGN KEY (guest_id) REFERENCES guests(guest_id));
-- ---------------------------------------------------------------- notifications
-- Messages the system admin sends from the bell menu on the dashboard.
-- target_type = ALL (everyone) | ROLE (everyone with that role) | EMPLOYEE (one email).
CREATE TABLE messages (
  message_id INT AUTO_INCREMENT PRIMARY KEY, sender_email VARCHAR(120) NOT NULL,
  subject VARCHAR(140) NOT NULL, body TEXT NOT NULL,
  target_type VARCHAR(10) NOT NULL DEFAULT 'ALL', target_value VARCHAR(120) NOT NULL DEFAULT '',
  task_id INT NULL, sent_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, INDEX idx_msg_sent (sent_at));
-- One row per employee who opened a message (that is how the red dot knows it is unread).
CREATE TABLE message_reads (
  message_id INT NOT NULL, employee_email VARCHAR(120) NOT NULL,
  read_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP, PRIMARY KEY (message_id, employee_email),
  CONSTRAINT fk_reads_msg FOREIGN KEY (message_id) REFERENCES messages (message_id) ON DELETE CASCADE);


-- ---------- sample data (password of every employee = university ID, stored as SHA-256) ----------

INSERT INTO employees (email,password_hash,full_name_en,full_name_ar,role,hire_date) VALUES
('ahmed.mostafa@grandstay.com','f08d860d9f8473da350d6abbe2566277d581690c39bcdf67f7c62db43f169a71','Ahmed Mostafa El-Sayed','أحمد مصطفى السيد','SUPER_ADMIN',CURDATE()),
('ahmed.abdelmoneam@grandstay.com','399eed448580b90ad1c8f69477c2cd2ab13ee5e002b0fa632a1a861bcd373747','Ahmed Mohamed Abdelmoneam','أحمد محمد عبدالمنعم','RECEPTIONIST',CURDATE()),
('shahd.ahmed@grandstay.com','456900eb1b33b945503a68fbf1c9f24b6f896455b88da36a08f2fb51df182ff0','Shahd Ahmed Ali','شهد أحمد علي','ACCOUNTANT',CURDATE()),
('nourhan.abdelrahman@grandstay.com','09839c9b97c5a561e25d272b6767daa4cf10300d65992ae2ed5fd98d7ad4c696','Nourhan Abdelrahman','نورهان عبدالرحمن','HOUSEKEEPING_STAFF',CURDATE()),
('mayada.saber@grandstay.com','3e157526b509236e7371565157a9f3e90c735e252e544b1c6a2a06925b386c3f','Mayada Saber Abdellatif','ميادة صابر عبداللطيف','MAINTENANCE_STAFF',CURDATE()),
('menna.talaat@grandstay.com','2a61a9f7feed2d04a5ebd3c32d9d7462ac2f7b2a877a1ac936b01e5c2eb8ac28','Menna Talaat Zohair','منة طلعت زهير','RESTAURANT_STAFF',CURDATE()),
('mennaallah.mahmoud@grandstay.com','78eaf554a2cba164c1922d46714b0815671445442f40d1da34dc58a4d618ef2a','Menna Allah Mahmoud','منة الله محمود','TOURISM_STAFF',CURDATE()),
('shahd.mahmoud@grandstay.com','b0896ea5413bc96831bd0a6b8a5293283dc97d2c4dedcce3295db166b4e5a88d','Shahd Mahmoud Mohamed','شهد محمود محمد','INVENTORY_MANAGER',CURDATE()),
('shorouk.samir@grandstay.com','4ab1d000d02b47527f11eca3ea96cc8a814d3f2b46040c0ea4ac67a5ca4a77d6','Shorouk Samir Salem','شروق سمير سالم','HR_MANAGER',CURDATE()),
('shaimaa.awad@grandstay.com','35ccbea3399cd25f000b77ef54c619c36179944c67cab24c6afc4536dda57bd2','Shaimaa Awad Abdelhamid','شيماء عوض عبد الحميد','RESERVATIONS_AGENT',CURDATE());

-- cleaning staff / other staff: NO login, they only appear in the staff list and in the housekeeping "Assigned to" list
INSERT INTO employees (email,password_hash,full_name_en,full_name_ar,role,job_title,phone,hire_date) VALUES
(NULL,NULL,'Fatma Ibrahim','فاطمة إبراهيم','STAFF','Room cleaner','+20 100 000 0001',CURDATE()),
(NULL,NULL,'Samir Adel','سمير عادل','STAFF','Room cleaner','+20 100 000 0002',CURDATE()),
(NULL,NULL,'Hoda Mostafa','هدى مصطفى','STAFF','Public area cleaner','+20 100 000 0003',CURDATE());

INSERT INTO guests (full_name,email,phone,nationality,id_type,id_number) VALUES
('Sarah Mitchell','sarah.mitchell@example.com','+44 7700 900 248','GB','Passport','541892736'),
('Omar Hassan','omar.hassan@gmail.com','+20 100 555 0147','EG','National ID','29905050202'),
('Emma Wilson','emma.wilson@outlook.com','+1 202 555 0183','US','Passport','P5588221'),
('Ahmed Khaled','ahmed.khaled@gmail.com','+20 111 555 0120','EG','National ID','29712120303'),
('Lina Mansour','lina.mansour@yahoo.com','+961 3 555 012','LB','Passport','LB778899'),
('James Parker','james.parker@example.com','+44 7700 900 311','GB','Passport','551199338'),
('Emma Thompson','emma.thompson@mail.com','+44 7700 900 218','GB','Passport','541892736'),
('Oliver Chen','oliver.chen@example.com','+86 138 0000 0121','CN','Passport','E1122334'),
('Sofia Martinez','sofia.martinez@gmail.com','+34 600 000 124','ES','Passport','X7788991'),
('Noah Williams','noah.williams@example.com','+1 202 555 0127','US','Passport','P9988776'),
('Isabella Rossi','isabella.rossi@gmail.com','+39 333 000 0129','IT','Passport','YA123456'),
('Liam Anderson','liam.anderson@example.com','+1 202 555 0131','US','Passport','P3344556');

INSERT INTO rooms (room_number,type,floor,capacity,price_per_night,status) VALUES
('101','Superior Twin',1,2,150,'Available'),
('107','Superior Queen',1,2,140,'Cleaning'),
('208','Superior Queen',2,2,140,'Available'),
('209','Superior Queen',2,2,140,'Cleaning'),
('212','Superior Twin',2,2,150,'Reserved'),
('305','Deluxe King',3,2,180,'Available'),
('316','Deluxe King',3,2,180,'Available'),
('408','Executive Twin',4,3,200,'Occupied'),
('412','Executive Twin',4,3,200,'Cleaning'),
('502','Junior Suite',5,4,320,'Available'),
('504','Deluxe King',5,2,180,'Occupied'),
('510','Junior Suite',5,4,320,'Available');

INSERT INTO reservations (guest_id,room_id,check_in_date,check_out_date,adults,children,reservation_date,status,price,notes,deposit,eta) VALUES
(6,10,DATE_ADD(CURDATE(), INTERVAL 9 DAY),DATE_ADD(CURDATE(), INTERVAL 12 DAY),2,0,DATE_ADD(CURDATE(), INTERVAL -6 DAY),'Confirmed',960,'',300,'14:00'),
(5,7,DATE_ADD(CURDATE(), INTERVAL 4 DAY),DATE_ADD(CURDATE(), INTERVAL 7 DAY),4,0,DATE_ADD(CURDATE(), INTERVAL -6 DAY),'Cancelled',540,'',0,'14:00'),
(4,2,DATE_ADD(CURDATE(), INTERVAL -4 DAY),DATE_ADD(CURDATE(), INTERVAL 0 DAY),1,0,DATE_ADD(CURDATE(), INTERVAL -6 DAY),'Checked-out',420,'',100,'14:00'),
(3,11,DATE_ADD(CURDATE(), INTERVAL -1 DAY),DATE_ADD(CURDATE(), INTERVAL 2 DAY),2,0,DATE_ADD(CURDATE(), INTERVAL -5 DAY),'Checked-in',540,'',200,'14:00'),
(2,5,DATE_ADD(CURDATE(), INTERVAL 3 DAY),DATE_ADD(CURDATE(), INTERVAL 5 DAY),2,0,DATE_ADD(CURDATE(), INTERVAL -3 DAY),'Pending',300,'',0,'15:00'),
(1,11,DATE_ADD(CURDATE(), INTERVAL 7 DAY),DATE_ADD(CURDATE(), INTERVAL 10 DAY),2,1,DATE_ADD(CURDATE(), INTERVAL -3 DAY),'Confirmed',540,'Quiet room on a high floor. Extra bed for one child, please.',150,'14:00'),
(7,6,DATE_ADD(CURDATE(), INTERVAL 0 DAY),DATE_ADD(CURDATE(), INTERVAL 3 DAY),2,0,DATE_ADD(CURDATE(), INTERVAL -8 DAY),'Confirmed',540,'',200,'14:00'),
(8,9,DATE_ADD(CURDATE(), INTERVAL 0 DAY),DATE_ADD(CURDATE(), INTERVAL 2 DAY),2,0,DATE_ADD(CURDATE(), INTERVAL -7 DAY),'Confirmed',400,'',150,'14:30'),
(9,3,DATE_ADD(CURDATE(), INTERVAL 0 DAY),DATE_ADD(CURDATE(), INTERVAL 4 DAY),1,0,DATE_ADD(CURDATE(), INTERVAL -7 DAY),'Confirmed',560,'',100,'15:00'),
(10,12,DATE_ADD(CURDATE(), INTERVAL 0 DAY),DATE_ADD(CURDATE(), INTERVAL 2 DAY),2,0,DATE_ADD(CURDATE(), INTERVAL -5 DAY),'Pending',640,'',0,'16:00'),
(11,7,DATE_ADD(CURDATE(), INTERVAL 0 DAY),DATE_ADD(CURDATE(), INTERVAL 1 DAY),1,0,DATE_ADD(CURDATE(), INTERVAL -4 DAY),'Confirmed',180,'',100,'17:30'),
(12,4,DATE_ADD(CURDATE(), INTERVAL 0 DAY),DATE_ADD(CURDATE(), INTERVAL 3 DAY),1,0,DATE_ADD(CURDATE(), INTERVAL -4 DAY),'Confirmed',420,'',150,'18:00'),
(2,8,DATE_ADD(CURDATE(), INTERVAL -3 DAY),DATE_ADD(CURDATE(), INTERVAL 0 DAY),2,0,DATE_ADD(CURDATE(), INTERVAL -9 DAY),'Checked-in',600,'',200,'14:00');

INSERT INTO check_in_out (reservation_id,check_in_time,check_out_time) VALUES (46,DATE_SUB(NOW(),INTERVAL 1 DAY),NULL),(55,DATE_SUB(NOW(),INTERVAL 3 DAY),NULL),(45,DATE_SUB(NOW(),INTERVAL 4 DAY),DATE_SUB(NOW(),INTERVAL 2 HOUR));

INSERT INTO invoices (invoice_id,client,kind,sub,res_ref,amount,method,status,issue_date) VALUES
('INV-2026-1048','Olivia Bennett','Guest','Deluxe King','RES-08421',12540,'Credit Card','Paid',DATE_ADD(CURDATE(), INTERVAL 0 DAY)),
('INV-2026-1047','Ahmed Hassan','Guest','Superior Twin','RES-08420',5700,'Credit Card','Unpaid',DATE_ADD(CURDATE(), INTERVAL 0 DAY)),
('INV-2026-1046','Nile Hospitality Supplies','Company','Supply account','RES-08419',8550,'Credit Card','Paid',DATE_ADD(CURDATE(), INTERVAL 0 DAY)),
('INV-2026-1045','Sarah Williams','Guest','Deluxe King','RES-08418',3420,'Cash','Paid',DATE_ADD(CURDATE(), INTERVAL -1 DAY)),
('INV-2026-1044','Horizon Technical Services','Company','Service account','RES-08417',11400,'Cash','Unpaid',DATE_ADD(CURDATE(), INTERVAL -1 DAY)),
('INV-2026-1043','Youssef Adel','Guest','Superior Twin','RES-08416',2280,'Vodafone Cash/Wallet','Paid',DATE_ADD(CURDATE(), INTERVAL -2 DAY)),
('INV-2026-1042','Emma Laurent','Guest','Airport transfer','RES-08415',2280,'Credit Card','Refunded',DATE_ADD(CURDATE(), INTERVAL -2 DAY)),
('INV-2026-1041','Cairo Linen & Laundry','Company','Service account','RES-08414',1710,'Vodafone Cash/Wallet','Paid',DATE_ADD(CURDATE(), INTERVAL -3 DAY));

INSERT INTO invoice_lines (invoice_id,description,sub,qty,rate) VALUES ('INV-2026-1048','Deluxe King accommodation','Room 504 · 3 nights',3,3000),('INV-2026-1048','Dining & room service','Consolidated guest dining charges',1,1400),('INV-2026-1048','Airport transfer','Private arrival transfer',1,600);

INSERT INTO restaurant_orders (room_id,table_no,items,price,status) VALUES (6,NULL,'2x Grilled fish, 1x Salad',460,'Preparing'),(NULL,'6','Mixed grill, 2x Juice',860,'Served'),(11,NULL,'Breakfast set x2',300,'Paid');

INSERT INTO housekeeping_tasks (room_id,assigned_to,status,due_date,notes) VALUES (2,4,'In Progress',CURDATE(),'Deep clean after checkout'),(4,11,'Pending',CURDATE(),NULL),(9,12,'Pending',CURDATE(),'Ready before 14:30'),(1,4,'Done',DATE_ADD(CURDATE(), INTERVAL -1 DAY),'Replace towels');

INSERT INTO maintenance_requests (room_id,issue,priority,status) VALUES (12,'Air conditioner not cooling','High','Open'),(5,'Leaking tap in bathroom','Medium','In Progress'),(6,'Light bulb replacement','Low','Resolved');

INSERT INTO inventory_items (name,category,quantity,min_quantity,unit) VALUES ('Bath towels','Linen',120,50,'pcs'),('Bottled water','Minibar',40,60,'bottles'),('Shampoo','Toiletries',200,80,'pcs'),('Light bulbs','Maintenance',15,10,'pcs');

INSERT INTO tourism_bookings (service_type,guest_id,service_date,persons,price,status) VALUES ('Car Rental',2,DATE_ADD(CURDATE(), INTERVAL 1 DAY),1,700,'Booked'),('Marine Trip',1,DATE_ADD(CURDATE(), INTERVAL 2 DAY),4,1600,'Booked'),('Safari Trip',5,DATE_ADD(CURDATE(), INTERVAL 3 DAY),2,1200,'Booked'),('Safari Trip',6,DATE_ADD(CURDATE(), INTERVAL -2 DAY),2,1200,'Completed');
