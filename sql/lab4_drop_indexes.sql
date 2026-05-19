-- Lab 4: drop indexes for benchmark without indexes
DROP INDEX IF EXISTS idx_employees_email;
DROP INDEX IF EXISTS idx_employees_department_id;
DROP INDEX IF EXISTS idx_employees_salary;
DROP INDEX IF EXISTS idx_employees_dept_salary;
