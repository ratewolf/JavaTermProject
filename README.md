# Pick Your Character · Blue Archive

Java Swing과 Oracle JDBC로 구현한 학생 도감과 이상형 월드컵입니다. IntelliJ에서 `final_project.Main`을 실행합니다.

## Oracle 준비

1. JDK 21을 사용하고 프로젝트 라이브러리에 `ojdbc11.jar`를 등록합니다. 기존 IntelliJ 프로젝트에는 `ojdbc11` 라이브러리가 설정되어 있습니다.
2. 프로젝트 테이블을 사용할 Oracle 계정으로 접속합니다. 처음 구성하는 계정은 `docs/pyc_schema_oracle.sql`을 실행한 뒤 `database/upgrade_oracle.sql`을 실행합니다. 기본 스키마를 이미 만든 계정은 `database/upgrade_oracle.sql`을 실행합니다.
3. 시연용 학생이 필요하면 `database/sample_students_oracle.sql`을 실행합니다. 아비도스 학생 4명과 학생 버전 5건을 등록합니다. 이미지 링크는 관리자 화면에서 입력할 수 있습니다. [공식 학생 소개](https://bluearchive.jp/character) · [넥슨 학생 공격 타입 분류](https://forum.nexon.com/bluearchive-en/board_view?thread=2213151)

SQL Developer에서는 파일을 **스크립트 실행(F5)**으로 실행합니다. SQL*Plus에서는 PowerShell에서 `src/final_project`로 이동한 후 `$env:NLS_LANG = '.AL32UTF8'`을 설정하고 Oracle에 접속합니다. 새 스키마에서의 실행 순서는 다음과 같습니다.

```sql
@docs/pyc_schema_oracle.sql
@database/upgrade_oracle.sql
@database/sample_students_oracle.sql
```

프로그램을 실행하면 Oracle 접속 정보를 입력할 수 있습니다. 기본 주소는 `jdbc:oracle:thin:@localhost:1521/xe`이고 기본 계정은 `C##dbsoft`입니다. 연결을 실행 환경에 설정하려면 `PYC_DB_URL`, `PYC_DB_USER`, `PYC_DB_PASSWORD`를 사용합니다. 같은 설정으로 실행 인수 `--check-db`를 주면 JDBC 연결과 스키마를 확인합니다.

## 관리자 지정

앱에서 회원 가입을 한 후 운영자가 프로젝트 Oracle 계정으로 해당 회원의 등급을 바꿉니다. 이 회원으로 다시 로그인하면 **학생 도감 → 학생 데이터 관리**에서 학교, 동아리, 학생, 학생 버전, 대체 명칭과 허용값을 관리할 수 있습니다.

```sql
UPDATE member
SET member_grade = 'ADMIN'
WHERE member_id = '가입한_회원_아이디' AND account_status = 'ACTIVE';
COMMIT;
```

## 시연 순서

1. **학생 도감**에서 `Shiroko`로 검색합니다. 시로코 기본 버전과 라이딩 버전이 표시됩니다.
2. 회원으로 로그인하고 **이상형 월드컵 → 내가 만든 월드컵**에서 4강을 만듭니다. **기본 버전만** 조건으로 후보를 자동 추출하고 후보 수를 확인해 구성을 확정한 뒤 공개합니다.
3. 공개 월드컵에서 **참여하기**를 선택합니다. 한 번 선택한 뒤 나갔다 돌아오면 저장된 대결을 이어서 진행할 수 있습니다.
4. 결승을 끝내고 참여 기록에서 결과를 공유합니다. 같은 Oracle 데이터베이스에 연결한 앱의 **참여 및 결과 → 공유 링크 열기**에 `pyc://result/…` 링크를 붙여넣습니다. 같은 링크를 `final_project.Main`의 실행 인수로 전달할 수도 있습니다.
5. 공개 월드컵 상세에서 **통계**를 확인합니다. 앱에서 비회원으로 진행한 결과는 세션에만 표시됩니다.

회원 정보와 기록을 삭제하지 않도록 회원 탈퇴와 월드컵 삭제는 상태값으로 처리합니다. 통계는 공개 월드컵에 대해 활성 회원의 완료 기록을 조회할 때 집계합니다.
