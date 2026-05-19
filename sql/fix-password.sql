USE crm_db;
UPDATE sys_user SET password='$2a$10$SIUmt9tDzZfXug.y5fFEh.oTccMxU3H7xvGTL6Mt5GDnLH5tS9dua' WHERE username IN ('admin','manager','specialist');
SELECT username, password FROM sys_user;
