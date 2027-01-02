-- 仅供 create-db.mjs 在新建的本地演示库内执行。以下全为虚构数据。
USE smbp_local_demo;
SET @fixture_hash = '$2a$10$aE9LAaqUOjsBFDARXV/63OUXRQ57kMXox3ToeGYwrTabFaWk1z5Dy';
INSERT INTO sys_user (username,password_hash,role_id)
SELECT CONCAT('qa',role_code),@fixture_hash,role_id FROM sys_role
WHERE role_code IN ('DOCTOR','CASHIER','PHARMACIST','FINANCE','PATIENT');

INSERT INTO employee (user_id,emp_no,dept_id,full_name,gender,phone)
SELECT u.user_id,u.username,d.dept_id,CONCAT('演示',r.role_name),1,CONCAT('1390000',LPAD(u.user_id,4,'0'))
FROM sys_user u JOIN sys_role r USING(role_id)
JOIN department d ON d.dept_code=CASE r.role_code WHEN 'DOCTOR' THEN 'D001' WHEN 'PHARMACIST' THEN 'D004' ELSE 'D005' END
WHERE r.role_code IN ('DOCTOR','CASHIER','PHARMACIST','FINANCE');

INSERT INTO patient (user_id,full_name,gender,id_card,phone,insurance_type)
SELECT user_id,'演示患者',1,'130100199901010010','13900001008',1 FROM sys_user WHERE username='qaPATIENT';
SET @patient=LAST_INSERT_ID();
SET @cashier=(SELECT emp_id FROM employee WHERE emp_no='qaCASHIER');
INSERT INTO medical_card (card_no,patient_id,balance,issued_by) VALUES ('MC000000000001',@patient,200,@cashier);
INSERT INTO medical_card_txn (txn_no,card_id,txn_type,amount,balance_after,operator_id)
VALUES ('DEMO-TXN-001',LAST_INSERT_ID(),1,200,200,@cashier);

INSERT INTO doctor_schedule (doctor_id,dept_id,work_date,time_slot,reg_fee,total_slots,remaining_slots)
SELECT emp_id,dept_id,DATE_ADD(CURDATE(),INTERVAL t.days_ahead DAY),t.slot,18.50,30,30 FROM employee
CROSS JOIN (SELECT 0 days_ahead,3 slot UNION ALL SELECT 1,1 UNION ALL SELECT 2,2) t
WHERE emp_no='qaDOCTOR';
INSERT INTO medical_item (item_code,item_name,category,dept_id,unit_price,is_reimbursable,reimburse_ratio)
SELECT 'QAMAT','医用敷料',4,dept_id,12,0,0 FROM department WHERE dept_code='D001';

INSERT INTO medicine (drug_code,drug_name,category,spec,dosage_form,manufacturer,unit,supplier_name,purchase_price,
 retail_price,stock_qty,min_stock,max_stock,expiry_date,is_reimbursable,reimburse_ratio)
VALUES ('QA100','演示药品','测试','10片','片剂','演示厂商','盒','演示供应商',5,16,30,5,200,DATE_ADD(CURDATE(),INTERVAL 200 DAY),1,0.5);
INSERT INTO medicine_stock_log (drug_id,change_type,change_qty,stock_after,operator_id,remark)
VALUES (LAST_INSERT_ID(),1,30,30,(SELECT emp_id FROM employee WHERE emp_no='qaPHARMACIST'),'初始演示库存');
