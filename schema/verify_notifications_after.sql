SELECT COUNT(*) AS notification_count FROM notifications;

SELECT COUNT(*) AS notification_column_count
FROM information_schema.columns
WHERE table_schema = DATABASE()
  AND table_name = 'notifications';

SELECT index_name, non_unique, GROUP_CONCAT(column_name ORDER BY seq_in_index) AS columns_in_index
FROM information_schema.statistics
WHERE table_schema = DATABASE()
  AND table_name = 'notifications'
GROUP BY index_name, non_unique
ORDER BY index_name;

SELECT constraint_name, constraint_type
FROM information_schema.table_constraints
WHERE table_schema = DATABASE()
  AND table_name = 'notifications'
ORDER BY constraint_name;

SELECT COUNT(*) AS commented_table_count
FROM information_schema.tables
WHERE table_schema = DATABASE()
  AND table_type = 'BASE TABLE'
  AND table_comment <> '';

SELECT COUNT(*) AS commented_column_count
FROM information_schema.columns
WHERE table_schema = DATABASE()
  AND column_comment <> '';
