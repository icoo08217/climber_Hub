SELECT COUNT(*) AS notification_count
FROM notifications;

SELECT COUNT(*) AS email_column_count
FROM information_schema.columns
WHERE table_schema = DATABASE()
  AND table_name = 'notifications'
  AND column_name IN (
      'email_recipient', 'email_status', 'email_attempts', 'email_sent_at', 'email_last_error'
  );
