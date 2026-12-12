-- Local Docker only. The school password is not stored here.
CREATE USER IF NOT EXISTS 'backend_user'@'%' IDENTIFIED BY 'local-demo';
GRANT SELECT ON school_project.* TO 'backend_user'@'%';
FLUSH PRIVILEGES;
