-- 월드컵 시연용 아비도스 학생과 버전을 한 번에 등록한다.
-- 같은 이름의 학교, 동아리, 학생, 버전이 이미 있으면 기존 정보를 유지한다.
WHENEVER SQLERROR EXIT SQL.SQLCODE ROLLBACK
SET DEFINE OFF

DECLARE
  abydos NUMBER;
  committee NUMBER;
  shiroko NUMBER;
  hoshino NUMBER;
  nonomi NUMBER;
  serika NUMBER;

  FUNCTION add_student(
    korean_name VARCHAR2, original_name VARCHAR2, english_name VARCHAR2, school_grade NUMBER
  ) RETURN NUMBER IS
    student_key NUMBER;
  BEGIN
    BEGIN
      SELECT student_id INTO student_key FROM student
      WHERE school_id = abydos AND name_ko = korean_name;
    EXCEPTION
      WHEN NO_DATA_FOUND THEN
        INSERT INTO student (name_ko, name_original, grade, school_id, club_id)
        VALUES (korean_name, original_name, school_grade, abydos, committee)
        RETURNING student_id INTO student_key;
    END;

    INSERT INTO alt_name (name, name_type, student_id)
    SELECT english_name, '영문명', student_key FROM dual
    WHERE NOT EXISTS (
      SELECT 1 FROM alt_name a WHERE a.student_id = student_key AND a.name = english_name
    );
    RETURN student_key;
  END;

  PROCEDURE add_version(
    student_key NUMBER, version_label VARCHAR2, display_label VARCHAR2, base_version CHAR,
    position_label VARCHAR2, attack_label VARCHAR2, defense_label VARCHAR2, weapon_label VARCHAR2
  ) IS
  BEGIN
    INSERT INTO student_version (
      student_id, version_name, display_name, is_default,
      combat_role, combat_position, attack_type, defense_type, weapon_type
    )
    SELECT student_key, version_label, display_label, base_version,
           '스트라이커', position_label, attack_label, defense_label, weapon_label
    FROM dual
    WHERE NOT EXISTS (
      SELECT 1 FROM student_version v
      WHERE v.student_id = student_key
        AND (v.version_name = version_label OR (base_version = 'Y' AND v.is_default = 'Y'))
    );
  END;
BEGIN
  MERGE INTO school s USING (SELECT '아비도스 고등학교' AS school_name FROM dual) requested
  ON (s.school_name = requested.school_name)
  WHEN NOT MATCHED THEN INSERT (school_name) VALUES (requested.school_name);
  SELECT school_id INTO abydos FROM school WHERE school_name = '아비도스 고등학교';

  INSERT INTO club (school_id, club_name)
  SELECT abydos, '대책위원회' FROM dual
  WHERE NOT EXISTS (
    SELECT 1 FROM club c WHERE c.school_id = abydos AND c.club_name = '대책위원회'
  );
  SELECT club_id INTO committee FROM club WHERE school_id = abydos AND club_name = '대책위원회';

  shiroko := add_student('시로코', '砂狼シロコ', 'Shiroko', 2);
  hoshino := add_student('호시노', '小鳥遊ホシノ', 'Hoshino', 3);
  nonomi := add_student('노노미', '十六夜ノノミ', 'Nonomi', 2);
  serika := add_student('세리카', '黒見セリカ', 'Serika', 1);

  add_version(shiroko, '기본', '시로코', 'Y', '미들', '폭발', '경장갑', 'AR');
  add_version(hoshino, '기본', '호시노', 'Y', '프론트', '관통', '중장갑', 'SG');
  add_version(nonomi, '기본', '노노미', 'Y', '백', '관통', '경장갑', 'MG');
  add_version(serika, '기본', '세리카', 'Y', '미들', '폭발', '경장갑', 'AR');
  add_version(shiroko, '라이딩', '시로코(라이딩)', 'N', '미들', '신비', '중장갑', 'AR');
END;
/

COMMIT;
