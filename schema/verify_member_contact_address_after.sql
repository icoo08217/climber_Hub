SELECT COUNT(*) AS member_count,
       COALESCE(SUM(CRC32(CONCAT_WS('|', member_id, COALESCE(login_id, ''), name,
         COALESCE(email, ''), COALESCE(password, ''), role,
         COALESCE(profile_image_url, ''), COALESCE(profile_image_public_id, '')))), 0) AS member_checksum,
       SUM(phone IS NOT NULL) AS phone_count,
       SUM(road_address IS NOT NULL) AS address_count
FROM members;

SELECT COLUMN_NAME, COLUMN_TYPE, IS_NULLABLE, COLUMN_COMMENT
FROM information_schema.COLUMNS
WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'members'
  AND COLUMN_NAME IN ('phone', 'postal_code', 'road_address', 'detail_address')
ORDER BY ORDINAL_POSITION;
