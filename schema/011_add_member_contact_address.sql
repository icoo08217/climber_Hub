-- Apply once after taking a backup. Adds optional member contact and address fields.
ALTER TABLE members
  ADD COLUMN phone VARCHAR(20) DEFAULT NULL COMMENT '회원 연락처 전화번호' AFTER profile_image_public_id,
  ADD COLUMN postal_code VARCHAR(5) DEFAULT NULL COMMENT '회원 주소 우편번호' AFTER phone,
  ADD COLUMN road_address VARCHAR(255) DEFAULT NULL COMMENT '회원 기본 도로명 또는 지번 주소' AFTER postal_code,
  ADD COLUMN detail_address VARCHAR(255) DEFAULT NULL COMMENT '회원 상세 주소' AFTER road_address;
