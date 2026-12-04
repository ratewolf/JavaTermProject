-- docs/pyc_schema_oracle.sql을 이미 적용한 Oracle 계정에서 실행한다.
WHENEVER SQLERROR EXIT SQL.SQLCODE ROLLBACK
SET DEFINE OFF

DECLARE
  object_count NUMBER;
BEGIN
  SELECT COUNT(*) INTO object_count FROM user_tab_columns
  WHERE table_name = 'WORLDCUP' AND column_name = 'FIRST_STARTED_AT';
  IF object_count = 0 THEN
    EXECUTE IMMEDIATE 'ALTER TABLE worldcup ADD (first_started_at TIMESTAMP)';
  END IF;

  EXECUTE IMMEDIATE q'[
    UPDATE worldcup w SET first_started_at = (
      SELECT MIN(p.started_at) FROM participation p WHERE p.worldcup_id = w.worldcup_id
    )
    WHERE first_started_at IS NULL
      AND EXISTS (SELECT 1 FROM participation p WHERE p.worldcup_id = w.worldcup_id)
  ]';

  SELECT COUNT(*) INTO object_count FROM user_tab_columns
  WHERE table_name = 'PARTICIPATION' AND column_name = 'RESULT_SHARE_TOKEN';
  IF object_count = 0 THEN
    EXECUTE IMMEDIATE 'ALTER TABLE participation ADD (result_share_token VARCHAR2(36 CHAR))';
  END IF;

  SELECT COUNT(*) INTO object_count FROM user_constraints WHERE constraint_name = 'UQ_PARTICIPATION_SHARE_TOKEN';
  IF object_count = 0 THEN
    EXECUTE IMMEDIATE 'ALTER TABLE participation ADD CONSTRAINT uq_participation_share_token UNIQUE (result_share_token)';
  END IF;

  SELECT COUNT(*) INTO object_count FROM user_tables WHERE table_name = 'CATALOG_VALUE';
  IF object_count = 0 THEN
    EXECUTE IMMEDIATE q'[
      CREATE TABLE catalog_value (
        field NOT NULL, value NOT NULL,
        CONSTRAINT pk_catalog_value PRIMARY KEY (field, value),
        CONSTRAINT ck_catalog_value_field CHECK (field IN (
          'ROLE', 'POSITION', 'ATTACK_TYPE', 'DEFENSE_TYPE', 'WEAPON_TYPE', 'HAIR_COLOR', 'EYE_COLOR'))
      ) AS
      SELECT CAST(field AS VARCHAR2(20 CHAR)) AS field, CAST(value AS VARCHAR2(20 CHAR)) AS value
      FROM (
        SELECT 'ROLE' AS field, '스트라이커' AS value FROM dual UNION
        SELECT 'ROLE', '스페셜' FROM dual UNION
        SELECT 'POSITION', '프론트' FROM dual UNION
        SELECT 'POSITION', '미들' FROM dual UNION
        SELECT 'POSITION', '백' FROM dual UNION
        SELECT 'ATTACK_TYPE', '폭발' FROM dual UNION
        SELECT 'ATTACK_TYPE', '관통' FROM dual UNION
        SELECT 'ATTACK_TYPE', '신비' FROM dual UNION
        SELECT 'ATTACK_TYPE', '진동' FROM dual UNION
        SELECT 'DEFENSE_TYPE', '경장갑' FROM dual UNION
        SELECT 'DEFENSE_TYPE', '중장갑' FROM dual UNION
        SELECT 'DEFENSE_TYPE', '특수장갑' FROM dual UNION
        SELECT 'DEFENSE_TYPE', '탄력장갑' FROM dual UNION
        SELECT 'DEFENSE_TYPE', '복합장갑' FROM dual UNION
        SELECT 'WEAPON_TYPE', 'HG' FROM dual UNION
        SELECT 'WEAPON_TYPE', 'SMG' FROM dual UNION
        SELECT 'WEAPON_TYPE', 'AR' FROM dual UNION
        SELECT 'WEAPON_TYPE', 'SG' FROM dual UNION
        SELECT 'WEAPON_TYPE', 'SR' FROM dual UNION
        SELECT 'WEAPON_TYPE', 'MG' FROM dual UNION
        SELECT 'WEAPON_TYPE', 'GL' FROM dual UNION
        SELECT 'WEAPON_TYPE', 'RL' FROM dual UNION
        SELECT 'WEAPON_TYPE', 'MT' FROM dual UNION
        SELECT 'WEAPON_TYPE', 'RG' FROM dual UNION
        SELECT 'HAIR_COLOR', '검정' FROM dual UNION
        SELECT 'HAIR_COLOR', '갈색' FROM dual UNION
        SELECT 'HAIR_COLOR', '금발' FROM dual UNION
        SELECT 'HAIR_COLOR', '은발' FROM dual UNION
        SELECT 'HAIR_COLOR', '분홍' FROM dual UNION
        SELECT 'EYE_COLOR', '검정' FROM dual UNION
        SELECT 'EYE_COLOR', '갈색' FROM dual UNION
        SELECT 'EYE_COLOR', '파랑' FROM dual UNION
        SELECT 'EYE_COLOR', '빨강' FROM dual UNION
        SELECT 'EYE_COLOR', '초록' FROM dual UNION
        SELECT 'ROLE', combat_role FROM student_version UNION
        SELECT 'POSITION', combat_position FROM student_version UNION
        SELECT 'ATTACK_TYPE', attack_type FROM student_version UNION
        SELECT 'DEFENSE_TYPE', defense_type FROM student_version UNION
        SELECT 'WEAPON_TYPE', weapon_type FROM student_version UNION
        SELECT 'HAIR_COLOR', hair_color FROM student WHERE hair_color IS NOT NULL UNION
        SELECT 'EYE_COLOR', eye_color FROM student WHERE eye_color IS NOT NULL
      )
    ]';
  END IF;

  FOR fixed IN (
    SELECT constraint_name FROM user_constraints
    WHERE table_name = 'STUDENT_VERSION' AND constraint_name IN ('CK_VERSION_ROLE', 'CK_VERSION_POSITION')
  ) LOOP
    EXECUTE IMMEDIATE 'ALTER TABLE student_version DROP CONSTRAINT ' || fixed.constraint_name;
  END LOOP;
END;
/

COMMIT;
