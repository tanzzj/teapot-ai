-- 容器首次启动时补齐两个库（业务库 teapot_ai 由 MYSQL_DATABASE 建，这里只补 agentscope 与授权）。
-- agentscope 库承载会话状态（MysqlAgentStateStore），表由框架自行创建，这里只保证库和权限存在。
CREATE DATABASE IF NOT EXISTS `agentscope` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
GRANT ALL PRIVILEGES ON `agentscope`.* TO 'teapot_ai'@'%';
FLUSH PRIVILEGES;
