SELECT COUNT(*) AS notification_count,
       SUM(email_status = 'PENDING') AS pending_count,
       SUM(email_status = 'SENT') AS sent_count,
       SUM(email_status = 'FAILED') AS failed_count,
       SUM(email_status = 'NO_EMAIL') AS no_email_count,
       SUM(email_status = 'DISABLED') AS disabled_count
FROM notifications;

SELECT column_name, column_type, is_nullable, column_default, column_comment
FROM information_schema.columns
WHERE table_schema = DATABASE()
  AND table_name = 'notifications'
  AND column_name IN (
      'email_recipient', 'email_status', 'email_attempts', 'email_sent_at', 'email_last_error'
  )
ORDER BY ordinal_position;

SELECT constraint_name, check_clause
FROM information_schema.check_constraints
WHERE constraint_schema = DATABASE()
  AND constraint_name = 'chk_notifications_email_status';

SELECT COUNT(*) AS table_count,
       SUM(table_comment <> '') AS commented_table_count
FROM information_schema.tables
WHERE table_schema = DATABASE()
  AND table_type = 'BASE TABLE';

SELECT COUNT(*) AS column_count,
       SUM(column_comment <> '') AS commented_column_count
FROM information_schema.columns
WHERE table_schema = DATABASE();
