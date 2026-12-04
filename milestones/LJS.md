# LJS 마일스톤

기준: 공통레이아웃_기능명세서_v0.4_20261001, AI매니저_기능명세서_v0.7_20261009, 마이페이지_기능명세서_v0.4_20261019, 건강기록_기능명세서_v1.0_20261018 (DMS, 2026-10-20 확인), 관리자_기능명세서_v0.1_20261030 (DMS, 2026-10-30 확인)

## SCR-COM-002 기본 레이아웃 — 끝
- 기능: FN-COM-002-02 로그인 필수 접근 제어, FN-COM-002-15 프로필 아이콘(회원 요약), FN-COM-002-24 세션 만료 처리, FN-COM-003-01 미인증 접근 감지(화면은 SCR-COM-003), FN-COM-003-07 세션 만료 동일 처리(화면은 SCR-COM-003), FN-COM-005-02 회원 정보 표시(화면은 SCR-COM-005)
- 함께 만드는 것: `global/response`(ApiResponse·PageResponse·PageQuery), `global/error`(ErrorCode·BusinessException·GlobalExceptionHandler), `global/security`(LoginMember·JWT 발급·검증 필터·httpOnly 쿠키·SecurityConfig·401/403 응답·X-Requested-With 검사·개발용 토큰 발급), `global/security/crypto`(FieldCryptoService·TokenHashUtil), `global/log`(요청 로그·MDC·민감정보 마스킹), CORS 설정, CI 워크플로, 응답 모양을 nct-backend 형식으로 바꾼 규칙 문서, 테스트용 `@WithMockLoginMember`
- 기다리는 것: 없음. 로그인·로그아웃·재발급 API(YAY)는 이 토큰 기반 위에 만든다. 그 전까지 개발용 토큰 발급 API로 쿠키를 받는다
- 완료 조건: 쿠키 없이 `/api/v1/**`를 부르면 401 `UNAUTHORIZED`, 만료 토큰이면 401 `TOKEN_EXPIRED`가 nct 응답 모양으로 나온다. `GET /api/v1/auth/me`가 회원 번호·권한·닉네임·첨부파일 번호·마스킹 이메일을 돌려준다
- 연결 남음: 개발용 토큰 발급 (로그인·로그아웃·재발급 API가 생기면 DevTokenController 삭제, YAY)
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-COM-002-15 (프로필 이미지 URL, 파일 조회 API SCR-MYP-010, LJS)

## SCR-ACC-002 로그인 준비 (토큰 세션 기반, 로그인 API는 YAY) — 끝
- 기능: 없음(화면 기능은 YAY). SCR-ACC-002 로그인·재발급·로그아웃이 쓸 `global/security` 기반만 만든다
- 함께 만드는 것: JWT 라이브러리 Nimbus 교체, 토큰 `sid`(RFRSH_TKN_SN)·`typ`, `LoginSessionManager`(세션 발급·회전·폐기), 필터의 세션 확인, `PasswordEncoder`, DevTokenController를 새 발급 방식으로
- 기다리는 것: 없음
- 완료 조건: 발급한 세션을 폐기하면 그 Access로 `/api/auth/me`가 401. 같은 Refresh로 두 번 회전하면 두 번째는 `UNAUTHORIZED`
- 추가 요청: 추가-1 SecurityConfigTest sid 시그니처, 추가-2 스타터 방식 화이트리스트(`app.security.permit-all-paths`)

## SCR-COM-004 알림 드롭다운 — 끝
- 기능: FN-COM-002-09 알림 아이콘·미확인 배지(화면은 SCR-COM-002), FN-COM-004-02 미읽음 개수 표시, FN-COM-004-03 유형 탭 노출, FN-COM-004-04 유형 탭 필터, FN-COM-004-05 알림 목록 조회, FN-COM-004-06 알림 클릭·읽음 처리, FN-COM-004-07 유형별 이동 대상 분기, FN-COM-004-08 공동양육 초대 즉시 처리, FN-COM-004-09 펫돌봄 거래 상태 알림 처리, FN-COM-004-10 캐릭터 완료 알림 처리, FN-COM-004-11 자동 읽음 미처리, FN-COM-004-12 7일 경과 자동 숨김, FN-COM-004-13 수신 OFF 유형 미생성, FN-COM-008-16 수신 OFF = 미생성(화면은 SCR-COM-008), FN-AIM-006-06 유형 수신 설정 확인(화면은 SCR-AIM-006), FN-AIM-006-12 헤더 뱃지 갱신(화면은 SCR-AIM-006)
- API가 남의 것: FN-COM-004-08 초대 수락·거절 (SJM)
- 함께 만드는 것: `global/notification`(NotificationEvent·MailEvent·EventPublisher), `notification` 도메인의 알림 저장 리스너
- 기다리는 것: 없음 (초대 수락·거절 SJM은 가짜 응답으로 먼저)
- 완료 조건: `EventPublisher.publish(NotificationEvent)`가 트랜잭션 안에서는 INAPP_NOTI에 저장되고 밖에서는 예외를 던진다. 미읽음 개수와 최근 5건 목록 API가 7일 지난 알림을 빼고 돌려준다
- 연결 남음: FN-COM-004-08 (공동양육 초대 수락·거절 API와 초대 알림 mvmnPath 형식, SJM)

## SCR-MYP-010 픽셀 캐릭터 관리 — 끝
- 기능: FN-MYP-001-01 내 반려동물 카드의 캐릭터 얼굴(화면은 SCR-MYP-001), FN-MYP-002-02 반려동물 슬라이드의 캐릭터 얼굴(화면은 SCR-MYP-002), FN-MYP-010-01 탭 구성, FN-MYP-010-02 내 캐릭터 목록, FN-MYP-010-03 캐릭터 만들기, FN-MYP-010-04 생성 상한, FN-MYP-010-07 공동양육 탭, FN-MYP-010-08 1단계 사진 첨부, FN-MYP-010-09 2단계 생성 중, FN-MYP-010-10 3단계 결과 확인, FN-MYP-010-12 생성 실패 시 대체, FN-MYP-010-13 미리보기·부위 슬롯, FN-MYP-010-14 보관함·카테고리 탭, FN-MYP-010-16 되돌리기·장착, FN-MYP-010-17 캐릭터 규격 고정, FN-MYP-010-18 규격 일관성 검증, FN-MYP-010-19 규격 미확보 시 대체, FN-MYP-010-23 생성 오류 처리, FN-MYP-010-24 오류 문의
- API가 남의 것: FN-MYP-010-24 1:1 문의 작성 (KSJ), FN-MYP-010-23 관리자 확인 화면 (관리자 화면 미정)
- 함께 만드는 것: `global/file`(FileStore·파일 조회 API), `global/auth`(PetAuthorizer·OwnerAuthorizer), `global/setting`(SYS_STNG 조회, FileStore의 파일 최대 크기 FILE_MAX_SZ), `global/code`(공통코드 조회, 부위 탭 MYPG01 FN-MYP-010-14), `global/external`(캐릭터 생성 API 호출)
- 기다리는 것: pet 목록·프로필 조회 (SJM), 캐릭터 생성 외부 API 결정
- 완료 조건: 캐릭터가 없는 반려동물은 종별 기본 캐릭터 얼굴 이미지를 돌려준다. 생성 요청은 반려동물당 1회만 받고 완료 시 캐릭터 알림을 발행한다
- 연결 남음: FN-MYP-010-24 (1:1 문의 작성 화면에서 receiveErrorInquiry 호출, KSJ)
- 연결 남음: FN-MYP-010-23 (관리자 확인 화면에서 finishErrorCheck 호출, 담당 미정)
- 다음으로 넘김: FN-MYP-010-19 (캐릭터 생성 외부 API 결정 뒤, LJS)

## SCR-COM-008 설정 (알림) — 끝
- 기능: FN-COM-008-02 알림 채널 설정, FN-COM-008-03 이메일 주소 고정 표시, FN-COM-008-04 양 채널 OFF 처리, FN-COM-008-05 케어 일정 수신 설정, FN-COM-008-06 사전 알림 시점 설정, FN-COM-008-07 펫돌봄 거래 상태 수신 설정, FN-COM-008-08 커뮤니티 수신 설정, FN-COM-008-09 가계부 알림 수신 설정, FN-COM-008-10 한도 미설정 시 안내, FN-COM-008-11 항상 받는 알림 표시, FN-COM-008-12 캐릭터 완료 알림 배치, FN-COM-008-13 기본값 적용, FN-COM-008-14 저장 처리, FN-COM-008-20 계정 단위 적용
- API가 남의 것: FN-COM-008-10 월 지출 한도 조회 (SJM) → MBR.MM_EXPND_LIM_AMT를 직접 읽어 연결 불필요
- 기다리는 것: 없음
- 완료 조건: 설정 조회가 MBR의 수신 여부 컬럼을 true/false로 돌려준다. 저장(PUT)이 항상 받는 알림은 바꾸지 않는다

## SCR-MYP-011 아이템 상점 모달 — 끝
- 기능: FN-MYP-011-02 카테고리 탭, FN-MYP-011-03 아이템 목록·보유중 표시, FN-MYP-011-05 구매, FN-MYP-011-06 권한
- 기다리는 것: pet 포인트 차감 (SJM)
- 완료 조건: 이미 보유한 아이템은 보유중으로 표시된다. 포인트가 부족하면 `POINT_NOT_ENOUGH`로 구매를 막는다
- 연결 남음: FN-MYP-011-05 (pet 포인트 조회·차감 FN-MYP-020, SJM)

## SCR-AIM-006 케어 일정 사전 알림 — 끝
- 기능: FN-AIM-006-01 발송 대상 추출, FN-AIM-006-02 알림 대상 범위, FN-AIM-006-03 발송 시점 산출, FN-AIM-006-04 배치 스캔 실행, FN-AIM-006-05 채널 판정, FN-AIM-006-07 발송 주소 결정, FN-AIM-006-09 템플릿 치환, FN-AIM-006-10 이메일 발송, FN-AIM-006-11 인앱 알림 생성, FN-AIM-006-13 알림 클릭 이동, FN-AIM-006-14 수신 해제 안내, FN-AIM-006-15 발송 이력 기록, FN-AIM-006-16 실패 재시도, FN-AIM-006-17 중복 발송 방지, FN-AIM-006-18 스캔 시점 판정, FN-AIM-006-19 스캔 이후 등록분 처리, FN-AIM-006-20 수신자 결정, FN-COM-008-19 수신 해제 링크 도착(화면은 SCR-COM-008)
- 함께 만드는 것: `global/mail` 메일 발송, `global/batch`(스케줄러 공통 설정, 배치 스캔 FN-AIM-006-04)
- 기다리는 것: health 일정 조회 (JAJ), pet 공동양육자 조회 (SJM). 배치 위치(`notification`·`scheduler`)는 docs/OPEN_ISSUES.md에서 정한다
- 완료 조건: 09:00 스캔이 D-N이 맞는 병원 일정만 골라 수신자별로 한 번만 보낸다. 발송 이력이 NOTI_SNDNG_LOG에 남는다
- 연결 남음: FN-AIM-006-01·02 (health 병원 일정 조회, JAJ), FN-AIM-006-20 (pet 연동 양육자 조회, SJM), FN-AIM-006-11·13 화면 확인 (위 두 연결 뒤, LJS), FN-AIM-006-10 실제 SMTP 발송 (팀 SMTP 계정, 팀)

## SCR-AIM-008 영수증 촬영·업로드 (1차: 업로드·OCR·영수증 상태) — 끝
- 기능: FN-AIM-008-02 역할 분리, FN-AIM-008-03 대상 반려동물 선택, FN-AIM-008-04 촬영·파일 업로드, FN-AIM-008-05 업로드 제약 검증, FN-AIM-008-06 OCR API 호출, FN-AIM-008-07 분석 대기 표시, FN-AIM-008-09 원본 이미지 보관, FN-AIM-009-04 OCR 값 → 필드 변환, FN-AIM-009-16 반려동물 탭 구성, FN-AIM-009-17 반려동물 자동 연결·선택(결과 응답 쪽), FN-AIM-009-20 하단 할인 비율 배분, FN-AIM-009-21 검진 내용 자동 채움, FN-AIM-010-01 인식 실패·일시 오류 판정, FN-AIM-010-05 부분 인식 처리, FN-AIM-010-06 원본 이미지 유지, FN-AIM-010-07 실패 사유 구분 안내
- API가 남의 것: 연동 반려동물 목록 (SJM, 가짜 `CaregiverPetFake`)
- 함께 만드는 것: `global/external`(OCR 호출 FN-AIM-008-06, 가짜 `FakeOcrClient`), `global/file/FileStore` 실제 파일 형식 검사
- 기다리는 것: OCR 외부 API 규격
- 위치: `expense` 도메인(`docs/OPEN_ISSUES.md`, 2026-10-21)
- 완료 조건: 업로드가 jpg·jpeg·png·webp 10MB 이하만 받고(실제 형식 검사) RECPT에 원본을 남긴다. 분석 결과가 인식성공·부분인식·인식실패·일시오류(사유 2종)·취소로 RECPT 상태와 RECPT_STTS_HSTRY에 남는다
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-AIM-009-17 (연동 반려동물 목록, SJM — 지금은 `CaregiverPetFake` 빈 목록)
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-AIM-008-06 (OCR 외부 API 규격, 담당 미정 — 지금은 `FakeOcrClient`)

## SCR-AIM-008 영수증 저장 (2차: 확인 후 저장) — 끝
- 기능: FN-AIM-009-01 원본 이미지 대조 표시, FN-AIM-009-02 공통 항목 표시·수정, FN-AIM-009-03 처방 약품 다건 행 표시, FN-AIM-009-07 필수값 검증, FN-AIM-009-08 확인 후 저장, FN-AIM-009-09 검진기록 생성·연동, FN-AIM-009-10 가계부 기록, FN-AIM-009-11 투약 항목 자동 추가 미적용, FN-AIM-009-12 저장 후 이동, FN-AIM-009-13 금액 불일치 안내, FN-AIM-009-18 반려동물 추가, FN-AIM-009-19 배정 필요 목록, FN-AIM-009-22 가계부에도 기록 선택, FN-AIM-009-23 가계부 중복 확인, FN-AIM-009-24 일괄 저장, FN-AIM-009-26 입력 길이 제한, FN-AIM-009-27 영수증 상태 갱신, FN-AIM-010-08 인식 실패율 수집(명세서 "이번 차수 제외"), FN-HLT-002-34 원본 이미지(화면은 SCR-HLT-002), FN-HLT-002-35 검진일·병원명(화면은 SCR-HLT-002), FN-HLT-002-36 반려동물별 기록 탭(화면은 SCR-HLT-002), FN-HLT-002-37 검진 종류(화면은 SCR-HLT-002), FN-HLT-002-38 검진 내용·검진 메모(화면은 SCR-HLT-002), FN-HLT-002-39 금액(화면은 SCR-HLT-002), FN-HLT-002-40 처방 약품(화면은 SCR-HLT-002), FN-HLT-002-41 가계부에도 기록(화면은 SCR-HLT-002), FN-HLT-002-42 영수증 금액·할인 배분(화면은 SCR-HLT-002), FN-HLT-002-43 배정 필요 목록(화면은 SCR-HLT-002), FN-HLT-002-44 가계부 중복 확인(화면은 SCR-HLT-002), FN-HLT-002-45 다시 촬영하기·저장하기(화면은 SCR-HLT-002), FN-HLT-002-46 가까운 예정 일정 확인(화면은 SCR-HLT-002)
- API가 남의 것: FN-AIM-009-09·FN-HLT-002-46 검진기록·일정 등록 (JAJ), FN-AIM-009-10·009-23·FN-HLT-002-41·002-44 지출 생성·중복 확인 (SJM)
- 함께 만드는 것: `global/external`(OCR 호출 FN-AIM-008-06), `global/idempotency`(멱등 요청, nct-backend에서 가져옴)
- 기다리는 것: health 일정·검진기록 등록 (JAJ), expense 지출 생성·중복 확인 (SJM), OCR 외부 API. 영수증 저장 위치는 docs/OPEN_ISSUES.md에서 정한다
- 완료 조건: 업로드가 jpg·jpeg·png·webp 10MB 이하만 받고 RECPT에 원본을 남긴다. 저장이 반려동물별 검진기록·가계부를 한 트랜잭션으로 만들고 같은 멱등 요청 ID는 한 번만 처리한다
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-AIM-009-09·FN-HLT-002-46 검진기록·일정 등록과 앞뒤 7일 일정 조회 (JAJ — 지금은 `CheckupRecordFake`)
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-AIM-009-10·009-23·FN-HLT-002-41·002-44 지출 생성·중복 확인 (SJM — 지금은 `ExpenseFake`)
- 달라진 것: `global/idempotency`는 가져오지 않고 `RECPT.IDMPT_DMND_ID` 유일 키로 멱등 처리했다. 저장 전 확인·저장 API는 `ReceiptSaveController`

## SCR-AIM-008 영수증 저장 (3차: 가계부 사용처) — 끝
- 기능: FN-AIM-009-10 가계부 기록, FN-AIM-009-23 가계부 중복 확인, FN-HLT-002-41 가계부에도 기록(화면은 SCR-HLT-002), FN-HLT-002-44 가계부 중복 확인(화면은 SCR-HLT-002)
- API가 남의 것: 지출 생성·중복 확인 (SJM — 지금은 `ExpenseFake`)
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-AIM-009-10·009-23·FN-HLT-002-41·002-44 (지출 생성·중복 조회에 사용처 `expndPlcusNm` 전달, SJM — 지금은 `ExpenseFake`)

## SCR-AIM-011 AI 대화창 (대화 저장·조회 내부 API) — 끝
- 기능: FN-AIM-011-07 새 대화 생성(첫 메시지와 함께 저장), FN-AIM-011-08 반려동물 선택·펫 태그(목록 필터·소유 검사), FN-AIM-011-09 대화 목록 조회, FN-AIM-011-10 대화 선택·이어 쓰기(상세 조회·메시지 추가), FN-AIM-011-11 대화 제목 암호화 저장·200자 검증, FN-AIM-011-13 대화 삭제(물리 삭제), FN-AIM-011-14 대화 이력 서버 저장, FN-AIM-011-19 이력 보관·파기(탈퇴 회원 보관일수 경과 후)
- 함께 만드는 것: `ai` 도메인 패키지 신설(층 표 3층, `ArchitectureTest`), `/internal/ai/**` 경로
- 기다리는 것: pet 소유 검사(`global/auth` PetAuthorizer로 가능), member 탈퇴 일시(YAY)
- 완료 조건: 대화 저장·목록·상세·삭제가 본인 것만 동작하고 남의 대화는 404 `NOT_FOUND`다. 제목·내용은 암호문으로 저장된다. 보관일수가 지난 탈퇴 회원의 대화가 파기된다
- 연결 남음: Python AI 서버가 이 API로 DB 직접 접근을 바꾼다(ai 저장소, 2026-10-26 결정)

## SCR-MYP-010 픽셀 캐릭터 관리 · 파일 저장 외부 디렉토리·OS별 기본 경로·서빙 — 끝
- 기능: 없음(연결 작업, 명세 기능 ID 추가 없음). 파일 저장 루트를 `/home/ggorilab/attachment`로 옮기고, 개발 OS(Windows·Mac)별 기본 경로와 공개 이미지 서빙을 만든다. 프론트 LJS 세션 요청(2026-10-27)
- 구현 방식(처음 요청과 다름): `WebConfig` 리소스 핸들러가 아니라 번호로 여는 `FileController`(`GET /api/files/public/{atchFileSn}`)가 `public/` 경로 접두어로 공개 여부를 판정한다. 비공개 범용 `GET /api/files/{fileSn}`은 만들지 않는다(`global`은 소유 검사를 못 함). 비공개는 도메인 API(`/receipts/{recptSn}/image`, `/pets/{petSn}/character-image`, `/items/{itemSn}/image`)가 소유 검사 후 준다. 보안은 `permit-all-paths`에 `/api/files/public/**`만 추가. 개발 Linux는 기본 경로 없음(키 없으면 시작 실패), 경로 철자 `attachment`, Windows는 프로젝트 드라이브 루트 아래, Mac은 `/Users/Shared/ggorilab/attachment`, prod는 키 필수·쓰기 실패 시 시작 중단
- 기다리는 것: 공개·비공개 분류 확인(반려동물·캐릭터 공동양육자 한정 여부 SJM), 운영 서버 폴더 준비와 nginx `client_max_body_size`(10MB 이상)
- 완료 조건: 시작 로그에 해석된 절대 경로가 한 줄 나온다. 공개 이미지가 `/api/files/public/{atchFileSn}`로 열리고, 공개가 아니거나 없는 번호는 404 `FILE_NOT_FOUND`다(비공개는 도메인 API로). prod에서 폴더에 쓸 수 없으면 앱이 시작되지 않는다. Windows에서 프로젝트를 C:와 D:에 두고 띄우면 각 드라이브 아래에 폴더가 생긴다
- 연결 남음: 게시글·캐릭터 이미지를 `<img src="/api/files/public/{atchFileSn}">`로 전환(프론트 연결 공통 파일 이미지 컴포넌트, 프론트 저장소 LJS 마일스톤. 게시글·캐릭터는 담당 KSJ·SJM에게 안내. 캐릭터는 응답에 번호가 없어 `character-image` API 사용). 공개·비공개 분류 확인(SJM), 운영 서버 폴더·nginx `client_max_body_size`(사람)
- 추가-1(2026-10-28): 개발 로그 폴더도 같은 OS별 규칙(`app.log.dir`, `LogDirEnvironmentPostProcessor`). PR #43 병합

## SCR-AIM-002 검색 질문·응답 (AI 서버 연결: 답변 저장 길이·AI 설정값 조회) — 끝
- 기능: FN-AIM-002-02 응답 최대 토큰(설정값 제공), FN-AIM-002-03 의료 고지 포함 저장(AI 답변 길이), FN-AIM-002-07 미완료 답변 저장(`cmptnYn`, 이미 구현·검사만 보강), FN-AIM-002-11 최근 N턴 컨텍스트(설정값 제공). 화면 기능은 Python AI 서버, 이 저장소는 내부 API만. 기준 AI매니저_기능명세서_v0.9_20261026(DMS, 2026-10-28 확인)
- 함께 만드는 것: 없음(`global/setting` SystemSettingService 재사용)
- 기다리는 것: 없음
- 완료 조건: AI 역할 메시지가 1,000자를 넘어도 10,000자까지 저장되고 사용자 역할은 1,000자 그대로다. `GET /internal/ai/settings`가 토큰 상한·대화 턴 수를 준다
- 연결 남음: FN-AIM-002-02·11 (Python AI 서버의 `GET /internal/ai/settings` 연결, ai 세션)

## SCR-AIM-012 AI 일정 생성 확인 (등록 카드 컨텍스트 내부 API) — 끝
- 기능: FN-AIM-012-04 반려동물 결정(회원의 반려동물 목록 제공), FN-AIM-012-08 같은 이름 케어 항목 안내(반려동물별 케어 항목 이름 제공). 판단·카드는 Python AI 서버, 이 저장소는 내부 API만. 기준 AI매니저_기능명세서_v0.10_20261029(DMS, 2026-10-29 확인). ai 세션 요청(2026-10-29)
- 함께 만드는 것: 없음(`pet` PetService.searchMyPets 재사용)
- 기다리는 것: 케어 항목 목록 service(JAJ, SCR-HLT-003 토탈 케어리스트 대기). 그 전까지 가짜
- 완료 조건: `GET /internal/ai/register-context`가 쿠키 회원의 반려동물 전부를 `[{petSn, petNm, careArtclNms}]`로 준다. 반려동물이 없으면 빈 배열, 인증 없으면 401
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-AIM-012-04·08 (Python의 FakeRegisterContextRepository를 이 API로, ai 세션)

## SCR-AIM-013 대화창 · 영수증 분석 (출처 코드 AI 대화창·결과 조회) — 끝
- 기능: FN-AIM-013-04 분석 요청·대기(요청 출처 'AI 대화창' 기록), FN-AIM-013-06 확인 후 저장(본창 모달이 이 영수증의 분석 결과를 다시 연다), FN-AIM-013-08 원본 이미지 보관(기존 영수증 업로드 재사용). 기준 AI매니저_기능명세서_v0.10_20261029(DMS, 2026-10-29 확인)
- 함께 만드는 것: 공통코드 `AIMC0031` AI 대화창(AIMG07, 2026-10-29 사람 결정, ai 세션 합의)
- 기다리는 것: 없음(ai 저장소 PR과 같은 때 병합)
- 완료 조건: `POST /api/receipts`에 출처 `AIMC0031`을 주면 `RECPT.OCR_DMND_SRC_CD`가 `AIMC0031`, 주지 않으면 `AIMC0026`이다. `GET /api/receipts/{recptSn}`이 본인 영수증의 분석 결과를 주고, 남의·없는 영수증은 404 `RECEIPT_NOT_FOUND`다
- 연결 남음: FN-AIM-013-04 (프론트 연결 AI 대화창 [＋] 업로드가 `POST /api/receipts`에 `ocrDmndSrcCd=AIMC0031`, 프론트 저장소에서 /start), FN-AIM-013-06 (프론트 연결 본창 건강 일지 "인식 결과 확인" 모달을 `GET /api/receipts/{recptSn}?petSn=`로 열기, 프론트 저장소에서 /start. 모달 열기 파라미터는 JAJ와 협의)
- 추가: 추가-1 일시 오류 `failRsn`을 마지막 상태 이력에서 읽는 Mapper 쿼리, 추가-2 공통코드는 migration 없이 기준 데이터 SQL에만(각 DB에 한 줄 직접 넣기)

## SCR-AIM-013 대화창 · 영수증 분석 (Python 중심: 원본 저장·결과 보고 내부 API, 결과 조회) — 끝
- 기능: FN-AIM-008-09·013-08 원본 이미지 보관(Python → Java 원본 저장), FN-AIM-010-06 실패해도 원본 유지, FN-AIM-010-01·013-04 판정·출처 기록(Python → Java 결과 보고), FN-AIM-013-06 확인 후 저장(React → Java 결과 조회를 `{recptSn, petSn, ocr}` 모양으로). 기준 AI매니저_기능명세서_v0.11_20261029(DMS, 2026-10-29 확인). 2026-10-29 사람 결정 (나): React → Python `POST /ai/receipts`가 분석 중심. 명세 기능 ID 추가 없음(대조 수 그대로)
- 함께 만드는 것: 없음(`ReceiptService` 상태 처리 재사용)
- 기다리는 것: 없음(ai 저장소 `FakeReceiptRepository` 연결은 ai 세션)
- 완료 조건: Python이 쿠키로 원본을 올리면 RECPT(분석중)가 생기고 `recptSn`을 돌려받는다. 결과 보고가 RECPT 상태·OCR 응답·이력에 남는다. React가 본인 영수증 결과를 `{recptSn, petSn, ocrPrcsSttsCd, failRsn, ocr}`로 받는다
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-AIM-008-09·013-08·010-01·013-04 (Python `FakeReceiptRepository`를 원본 저장·결과 보고 내부 API로, ai 세션), FN-AIM-013-06 (프론트 연결 본창 "인식 결과 확인" 모달 `getChatReceiptResult`를 `GET /api/receipts/{recptSn}?petSn=`로, 프론트 저장소에서 /start)
- 추가: 없음. `ocrRslt` 허용값 밖은 공통 요청 형식 오류 400 `BAD_REQUEST`(기획은 `INVALID_INPUT_VALUE`, 없을 때만 `INVALID_INPUT_VALUE`)

## SCR-AIM-013 대화창 · 영수증 분석 (영수증 정리: Java 동기 OCR 삭제) — 끝
- 기능: FN-AIM-008-07 다시 분석·취소·제한 시간(이제 Python 몫, Java 경로 삭제). 기준 AI매니저_기능명세서_v0.11_20261029(DMS, 2026-10-29 확인). 근거: 2026-10-29 결정 (나), frontend-62 회신(프론트에 Java `POST /api/receipts` 호출 없음)
- 함께 만드는 것: 없음
- 기다리는 것: 없음
- 완료 조건: `POST /api/receipts`·`/{recptSn}/analyze`·`/{recptSn}/cancel`이 없고(404), `OcrClient`·`FakeOcrClient`·`OcrProperties`·동기 분석 코드가 없다. 결과 조회·원본 이미지·저장·내부 API는 그대로 동작한다
- 연결 남음: 없음. 분석중으로 남은 RECPT 정리 배치는 뺐다(2026-10-30 사람 결정, Python이 실패 때 `finally`로 보고)
- 추가: 추가-1 `docs/api/health.md` 검사결과지 분석 설명의 `app.ocr.timeout` 빗댐 문구를 "(설정값)"으로

## SCR-AIM-012 AI 일정 생성 확인 · 케어 항목 이름 연결 — 끝
- 기능: FN-AIM-012-08 같은 이름 케어 항목 안내(연결만, 명세 기능 ID 추가 없음). `CareArticleNameFake`를 JAJ `CareItemService.searchNamesByPets`로 바꾼다
- 함께 만드는 것: 없음(`health` CareItemService 재사용, ai 3층 → health 2층)
- 기다리는 것: 없음
- 완료 조건: `GET /internal/ai/register-context`의 `careArtclNms`가 CARE_ARTCL의 삭제 안 된 항목명을 등록순으로 준다. `CareArticleNameFake`가 없다
- 연결 남음: 없음(FN-AIM-012-04·08 Python 연결은 위 "등록 카드 컨텍스트 내부 API" 절에 그대로)

## SCR-AIM-011 AI 대화창 (첫 답변 요약 제목: 제목 수정 내부 API) — 끝
- 기능: FN-AIM-011-11 대화 제목 자동 생성(첫 답변 요약 제목을 방 생성 뒤 한 번 저장, 명세 기능 ID 추가 없음). 기준 AI매니저_기능명세서_v0.11_20261029(DMS, 2026-10-30 확인). ai 세션 요청(2026-10-30, ai-2e)
- 함께 만드는 것: 없음(`AiConversationService`·`FieldCryptoService` 재사용)
- 기다리는 것: 없음(ai 저장소 Python 구현은 끝, 가짜 Java로 테스트 통과)
- 완료 조건: `PATCH /internal/ai/conversations/{aiCnvrsRoomSn}`이 쿠키 회원 본인 대화의 제목을 암호문으로 바꾸고 200 `ConversationSummary`를 준다. 남의·없는 대화는 404 `NOT_FOUND`, 빈 값·공백만·201자는 400
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-AIM-011-11 (Python이 이 API를 실제로 부르는 확인과 ai `docs/api/internal.md` 초안 행 확정, ai 세션)

## SCR-ADM-110 운영 설정 — 끝
- 기능: FN-ADM-110-01 설정 조회, FN-ADM-110-02 설정 수정, FN-ADM-110-03 최저시급 설정, FN-ADM-110-04 AI 대화 설정
- 함께 만드는 것: `MNGR_TASK_LOG` 테이블(기준 파일 v0.11과 그 변경 절)과 `global/log` 감사 로그 기록 수단(관리자 API 전부가 쓴다)
- 기다리는 것: 없음
- 완료 조건: `PATCH /api/admin/settings`가 범위 밖 값을 400으로 막는다. 저장하면 바뀐 항목의 전후 값이 `MNGR_TASK_LOG`에 남고 다음 `GET`에 바로 보인다
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-110-01~04 (프론트 연결 관리자 운영 설정 화면 SCR-ADM-110, 프론트 저장소에서 /start)

## SCR-ADM-114 감사 로그 — 끝
- 기능: FN-ADM-114-01 감사 로그 조회, FN-ADM-114-02 감사 로그 상세, FN-ADM-114-03 기록 대상, FN-ADM-114-04 수정·삭제 불가
- 기다리는 것: 감사 로그 기록 수단 (SCR-ADM-110, LJS). 관리자 로그인 기록은 `auth` 로그인 (YAY와 협의)
- 완료 조건: 관리자·작업 유형·기간으로 거른 목록이 최신순으로 나온다. 수정·삭제 API가 없다
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-114-01·02 (프론트 연결 관리자 감사 로그 화면 SCR-ADM-114와 상세 모달, 프론트 저장소에서 /start)

## SCR-ADM-111 배치 현황 — 끝
- 기능: FN-ADM-111-01 배치 목록 조회, FN-ADM-111-02 실행 이력 조회, FN-ADM-111-03 수동 실행
- 함께 만드는 것: `BTCH_EXCN_HSTRY` 테이블과 기존 배치(`CareMissionJob` 등)의 실행 이력 기록
- 기다리는 것: 배치 담당과 이력 기록 위치 협의 (SJM·JAJ)
- 완료 조건: 배치가 돌 때마다 시작·종료·결과가 이력에 남는다. 실패 건을 수동 실행할 수 있다
- 결정: 실패 건수는 컬럼을 추가하지 않고 응답에서 뺐다. 목록은 코드에 있는 4종(2026-11-01)
- 완료 조건 결과: 검증 `확인 못 함 있음`(내 것 없음, 2026-11-01, 1·2회차 기획 밖 문서로 실패 뒤 추가-1로 재검증), 사람 확인 2026-11-01
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-111-01·02·03 (프론트 연결 관리자 배치 현황 화면 SCR-ADM-111, 프론트 저장소에서 /start)

## SCR-ADM-112 외부 API 사용량 — 끝
- 기능: FN-ADM-112-01 사용량 조회, FN-ADM-112-02 AI 토큰 사용량, FN-ADM-112-03 실패 목록 조회, FN-ADM-112-04 로그 보관
- 함께 만드는 것: `EXTL_API_CALL_LOG` 테이블과 `global/external` 호출부 기록
- 기다리는 것: 로그 보관 기간 결정(사람), AI 토큰 수 전달 방식 (Python AI 서버)
- 완료 조건: 종류별 일별 호출 수·실패율이 나온다
- 결정: 종류는 명세 7종에 맞춰 공통코드 `SYSC0024`·`SYSC0025`를 추가하고 `SYSC0019`는 enum에서만 뺐다. Java 호출부 기록은 실제 구현을 붙일 때 한다. 로그 보관은 영구(FN-ADM-112-04), 토큰은 Python 통지 `POST /internal/ai/external-api-calls`로 받는다(2026-11-01)
- 완료 조건 결과: 검증 `확인 못 함 있음`(내 것 없음, 2026-11-01, 1·2회차 SQL 실행 근거 없음과 기획 밖 문서로 실패 뒤 Mapper SQL 테스트·추가-1로 재검증), 임시 로컬 DB에서 Mapper SQL 5개 실행 확인, 사람 확인 2026-11-02
- 연결 끝(2026-11-24 프론트 develop에서 확인): FN-ADM-112-01·02·03 (프론트 연결 관리자 외부 API 사용량 화면 SCR-ADM-112, 프론트 #491)
- 연결 남음: FN-ADM-112-02 (Python 호출 통지, ai 세션)

## SCR-ADM-010 회원 목록 — 끝
- 기능: FN-ADM-010-01 회원 목록 조회, FN-ADM-010-02 회원 검색, FN-ADM-010-03 회원 필터, FN-ADM-010-04 회원 상세 이동
- 기다리는 것: `member` 관리자 조회 협의 (YAY)
- 완료 조건: 상태·가입 경로·가입일로 거른 목록이 페이징되고 개인정보는 마스킹된다
- 결정: `member`의 `AdminMemberController`에 둔다. 조회만이라 감사 로그는 남기지 않는다. 정지 종료일 표시는 SCR-ADM-012에서 정한다. 가입 경로는 `MBR.JOIN_PATH_CD`로 충분해 `SNS_ACNT_LINK`는 쓰지 않는다(2026-11-02)
- 완료 조건 결과: 검증 `확인 못 함 있음`(내 것 없음, 2026-11-02, 8082 실제 호출로 SQL 확인), 사람 확인 2026-11-02
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-010-01 (프론트 연결 관리자 회원 목록 화면 `features/adminMember/api.js` `getAdminMembers`, 프론트 저장소에서 /start), FN-ADM-010-04 (프론트 연결 행 클릭 이동, 프론트 저장소에서 /start)

## SCR-ADM-012 회원 제재 — 끝
- 기능: FN-ADM-012-01 회원 정지, FN-ADM-012-02 정지 효과, FN-ADM-012-03 정지 해제, FN-ADM-012-04 기간 만료 자동 해제, FN-ADM-012-05 정지 대상 제한, FN-ADM-012-06 강제 탈퇴 제외
- 기다리는 것: `MBR` 정지종료일시 migration, 정지 회원 요청마다 차단 여부(구현 계획 6절, 사람), `member` 협의 (YAY)
- 완료 조건: 정지한 회원은 로그인과 API 호출이 막히고 기간이 지나면 풀린다. 관리자는 정지할 수 없다
- 결정: `member`의 `MemberSuspensionService`·`MemberSuspensionExpiryJob`에 둔다. 종료 일시는 오늘+N일 00:00, 만료 판정은 Java 시각. 정지할 때 세션을 폐기한다. 정지 일시·사유·처리자는 `MBR_STTS_HSTRY`에서 읽는다. 정지 안내 알림은 기능명세서에 없어 넣지 않았다(2026-11-02)
- 완료 조건 결과: 검증 `확인 못 함 있음`(내 것 없음, 2026-11-02, 컬럼 없는 DB라 실제 호출 일부만), 사람 확인 2026-11-02(v0.11 (4) 실행 뒤)
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-012-01·03·05 (프론트 연결 관리자 회원 제재 화면 `features/adminMember/api.js` `suspendMember`·`releaseMember`와 회원 정지 모달, 프론트 저장소에서 /start), 정지 회원 목록 (프론트 연결 `getAdminSuspensions`, 프론트 저장소에서 /start)

## SCR-ADM-013 탈퇴 회원 — 끝
- 기능: FN-ADM-013-01 탈퇴 회원 목록 조회, FN-ADM-013-02 파기 현황 연결
- 기다리는 것: `member` 협의 (YAY)
- 완료 조건: 보관 기간 안의 탈퇴 회원이 마스킹되어 파기 예정일과 함께 나온다
- 완료 조건 결과: 검증 `확인 못 함 있음`(2026-11-02, 확인 못 함(내 것) 없음), 사람 확인 2026-11-02
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-013-01 (프론트 연결 관리자 탈퇴 회원 화면 `features/adminMember/api.js` `getAdminWithdrawnMembers`, 프론트 저장소에서 /start), FN-ADM-013-02 (프론트 연결 안내 문구와 [배치 현황] 이동 → SCR-ADM-111, 프론트 저장소에서 /start)

## SCR-ADM-113 관리자 계정 — 끝
- 기능: FN-ADM-113-01 관리자 목록 조회, FN-ADM-113-02 관리자 지정, FN-ADM-113-03 관리자 해제
- 기다리는 것: `member` `AdminMemberController` 협의 (YAY)
- 완료 조건: 지정·해제가 `MBR_AUTHRT_CD`를 바꾸고 감사 로그에 남는다. 마지막 관리자는 해제할 수 없다
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-113-02 (프론트 연결 관리자 계정 화면 SCR-ADM-113 목록과 지정 모달, 프론트 저장소에서 /start)
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-113-03 (프론트 연결 해제 버튼과 확인 모달, 본인·마지막 비활성, 프론트 저장소에서 /start)

## SCR-ADM-011 회원 상세 — 끝
- 기능: FN-ADM-011-01 기본 정보 조회, FN-ADM-011-02 반려동물 탭, FN-ADM-011-03 약관 동의 탭, FN-ADM-011-04 포인트 탭, FN-ADM-011-05 상태 이력 탭, FN-ADM-011-06 민감 데이터 비노출
- 기다리는 것: member·pet 조회 service (YAY·SJM)
- 완료 조건: 기본 정보와 탭별 API(`member`·`pet`)로 상세가 나오고 건강기록·가계부·대화 내용은 없다
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-011-01 (프론트 연결 회원 상세 화면 SCR-ADM-011과 [정지]·[정지 해제] 모달, 프론트 저장소에서 /start)
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-011-02 (프론트 연결 반려동물 탭, 프론트 저장소에서 /start)
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-011-03 (프론트 연결 약관 동의 탭, 프론트 저장소에서 /start)
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-011-04 (프론트 연결 포인트 탭과 [포인트 조정] 이동 SCR-ADM-072, 프론트 저장소에서 /start)
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-011-05 (프론트 연결 상태 이력 탭, 프론트 저장소에서 /start)

## SCR-ADM-020 게시글·댓글 — 끝
- 기능: FN-ADM-020-01 게시글 목록 조회, FN-ADM-020-02 게시글 검색·필터, FN-ADM-020-03 게시글 상세 조회, FN-ADM-020-04 게시글 블라인드, FN-ADM-020-05 블라인드 복구, FN-ADM-020-06 댓글 조회·삭제
- 기다리는 것: `community` 블라인드 service 협의 (KSJ)
- 완료 조건: 블라인드한 글은 사용자 목록에서 빠지고 복구하면 돌아온다. 상태 이력이 남는다
- 완료 조건 결과: 검증 `확인 못 함 있음`(2026-11-02, 1회차, 확인 못 함(내 것) 없음), 사람 확인 2026-11-02
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-020-01 (프론트 연결 관리자 게시글 목록 화면 SCR-ADM-020, 프론트 저장소에서 /start)
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-020-02 (프론트 연결 검색·필터 영역, 프론트 저장소에서 /start)
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-020-03 (프론트 연결 상세 화면 `/admin/posts/:pstSn`, 프론트 저장소에서 /start)
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-020-04 (프론트 연결 [블라인드] 사유 모달, 프론트 저장소에서 /start)
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-020-05 (프론트 연결 [복구] 사유 모달, 프론트 저장소에서 /start)
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-020-06 (프론트 연결 댓글 탭 `?tab=comments`, 프론트 저장소에서 /start)

## SCR-ADM-030 신고 처리 — 끝
- 기능: FN-ADM-030-01 신고 목록 조회, FN-ADM-030-02 신고 필터, FN-ADM-030-03 신고 상세 조회, FN-ADM-030-04 신고 처리 완료, FN-ADM-030-05 신고 반려, FN-ADM-030-06 처리 결과 통보, FN-ADM-030-07 자동 블라인드 건 확인, FN-ADM-030-08 신고 대상 범위
- 기다리는 것: `DCLR` 조치 코드 migration, `community` 신고 service 협의 (KSJ), 회원 정지 (SCR-ADM-012)
- 완료 조건: 처리·반려하면 신고자에게 인앱 알림이 가고, 조치 코드가 작성자 정지면 회원이 정지된다
- 완료 조건 결과: 검증 `확인 못 함 있음`(2026-11-02, 루프 재시작 뒤 1회, 확인 못 함(내 것) 없음), 사람 확인 2026-11-02
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-030-01 (프론트 연결 신고 처리 목록 SCR-ADM-030, 프론트 저장소에서 /start)
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-030-02 (프론트 연결 상태 탭·필터 영역, 프론트 저장소에서 /start)
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-030-03 (프론트 연결 상세 `/admin/reports/:dclrSn`, 프론트 저장소에서 /start)
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-030-04 (프론트 연결 조치 선택과 처리 완료, 프론트 저장소에서 /start)
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-030-05 (프론트 연결 반려 사유 입력, 프론트 저장소에서 /start)
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-030-07 (프론트 연결 자동 블라인드 탭과 복구, 프론트 저장소에서 /start)

## SCR-ADM-040 공지사항 — 끝
- 기능: FN-ADM-040-01 공지 목록 조회, FN-ADM-040-02 공지 등록, FN-ADM-040-03 공지 알림 발송, FN-ADM-040-04 공지 수정·비노출, FN-ADM-040-05 상단 고정
- 기다리는 것: `NTC_MTTR` 발송 컬럼 migration, `support` 협의 (KSJ)
- 완료 조건: 알림 발송을 체크해 등록하면 전체 회원 인앱 알림이 한 번만 발행된다
- 완료 조건 결과: 검증 통과(2026-11-02, 추가-1 일괄 저장 포함), 사람 확인
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-040-01 (프론트 연결 관리자 공지 목록 `/admin/notices`, 프론트 저장소에서 /start)
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-040-02 (프론트 연결 공지 등록 `/admin/notices/new`와 본문 이미지 넣기, 프론트 저장소에서 /start)
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-040-03 (프론트 연결 알림 발송 체크와 "회원 N명에게 알림을 보내요" 모달, 프론트 저장소에서 /start)
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-040-04 (프론트 연결 공지 수정 `/admin/notices/:ntcMttrSn/edit`, 발송 칸 숨김, 프론트 저장소에서 /start)

## SCR-ADM-041 FAQ — 끝
- 기능: FN-ADM-041-01 FAQ 목록 조회, FN-ADM-041-02 FAQ 등록·수정, FN-ADM-041-03 FAQ 비노출, FN-ADM-041-04 FAQ 카테고리
- 기다리는 것: `support` 협의 (KSJ)
- 완료 조건: 비노출한 FAQ는 사용자 고객센터에서 빠진다
- 완료 조건 결과: 검증 통과(2026-11-03, 1회차), 사람 확인
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-041-01 (프론트 연결 관리자 FAQ 목록 `/admin/faqs`, 프론트 저장소에서 /start)
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-041-02 (프론트 연결 등록·수정 모달, 프론트 저장소에서 /start)
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-041-03 (프론트 연결 목록·모달의 사용 토글, 프론트 저장소에서 /start)
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-041-04 (프론트 연결 카테고리 탭·모달 선택지, 프론트 저장소에서 /start)

## SCR-ADM-042 1:1 문의 — 끝
- 기능: FN-ADM-042-01 문의 목록 조회, FN-ADM-042-02 문의 필터, FN-ADM-042-03 문의 상세 조회, FN-ADM-042-04 답변 등록, FN-ADM-042-05 답변 수정, FN-ADM-042-06 삭제된 문의 처리, FN-ADM-042-07 캐릭터 오류 처리, FN-ADM-042-08 펫돌봄 분쟁 연결
- 기다리는 것: `support` 협의 (KSJ). 캐릭터 오류 처리는 `pet` 캐릭터 service (LJS, SCR-MYP-010 `finishErrorCheck` 연결)
- 완료 조건: 답변하면 작성자에게 알림이 가고 상태가 답변 완료가 된다. 답변 삭제 API는 없다
- 완료 조건 결과: 검증 `확인 못 함 있음`(2026-11-03, 1회차, 연결 남음만), 사람 확인 2026-11-03. `/api/admin/inquiries` 6개, DB 변경 없음. 추가-1 `MapperXmlRuleTest` 예외 1줄
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-042-07 무료 재생성 (FN-MYP-010-23 계약 대기. 생성 흐름이 원본 사진을 Java에 남기지 않아 `finishErrorCheck(regenerate=true)`가 404 FILE_NOT_FOUND로 롤백된다. 복원만 실제 동작, LJS·ai)
- 연결 끝(2026-11-24): FN-ADM-042-08 백엔드 작성자 매칭 목록 `GET /api/admin/care-matches?mbrSn=` (아래 `SCR-ADM-042 1:1 문의 · 펫돌봄 분쟁 작성자 매칭 목록` 절, 프론트 연결은 그 절에 남음)

## SCR-ADM-070 아이템 — 끝
- 기능: FN-ADM-070-01 아이템 목록 조회, FN-ADM-070-02 아이템 등록, FN-ADM-070-03 아이템 수정·판매 중지, FN-ADM-070-04 아이템 정렬
- 기다리는 것: 없음
- 완료 조건: 판매 중지한 아이템은 상점 목록에서 빠지고 이미 산 회원의 보유는 그대로다
- 완료 조건 결과: 검증 통과(2026-11-03, 3회차. 1회차 새 아이템 이미지 경로, 2회차 DB 미실행), 사람 확인 2026-11-03. `/api/admin/items` 5개 + 굽기 계약(`bake-items` 응답 `{itemSn, regnCd, bakeHint}`, `/internal/ai/items/{itemSn}/bake-targets`). DB 변경 v0.12 (3)(`ITEM.BAKE_HINT`, 새 아이템 12개, `ENGINE_ITEM_KEY` 삭제)
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-070-01 (프론트 연결 `features/adminItem/api.js` `getAdminItems`, 프론트 저장소에서 /start)
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-070-02 (프론트 연결 등록 모달 `createAdminItem`, bakeHint 초안은 AI `/ai/items/bake-hints`, 프론트 저장소에서 /start)
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-070-03 (프론트 연결 수정 모달·판매 토글 `updateAdminItem`, 프론트 저장소에서 /start)
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-070-04 (프론트 연결 순서 편집 저장 `saveAdminItemOrder`, 프론트 저장소에서 /start)

## SCR-ADM-090 알림 템플릿 — 끝
- 기능: FN-ADM-090-01 템플릿 목록 조회, FN-ADM-090-02 템플릿 등록·수정, FN-ADM-090-03 기본 문구 사용
- 기다리는 것: 없음
- 완료 조건: 수정한 템플릿이 다음 발송부터 쓰이고, 템플릿이 없으면 기본 문구로 보낸다
- 결정: 템플릿 등록은 발송 코드가 템플릿을 읽는 케어 일정(AIMC0008)만, 다른 유형은 400 `NOTIFICATION_TEMPLATE_NOT_SUPPORTED`(기본 문구). 치환 변수는 `NotificationTemplateType`에 한 곳, 모르는 `{{…}}`는 400. `useYn`은 true/false(dto.md)
- 완료 조건 결과: 검증 `확인 못 함 있음`(2026-11-03, 1회차 실패(FN-ADM-090-03 실제 확인 불가) 뒤 루프 버리고 기다리는 것 기록, 재검증 1회차, 연결 남음만), 사람 확인 2026-11-03
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-090-03 (pet 연동 양육자 조회로 `CaregiverFake` 교체 뒤 실제 발송에서 템플릿·기본 문구 확인, SJM)
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-090-01·02 (프론트 연결 `features/adminNotificationTemplate/api.js` 목록·등록·수정, 프론트 저장소에서 /start)

## SCR-ADM-091 발송 이력 — 끝
- 기능: FN-ADM-091-01 발송 이력 조회, FN-ADM-091-02 재발송 없음
- 기다리는 것: 없음
- 완료 조건: 기간·채널·결과로 거른 이력과 실패 사유가 나온다
- 결정: 기간 파라미터는 `bgngYmd`·`endYmd`(관리자 검색 조건과 통일, 종료일 그날 끝까지), 닉네임 `mbrNcnm`(`MBR` LEFT JOIN). 모르는 채널·유형·결과 코드와 기간 역전은 400 `INVALID_INPUT_VALUE`. 재발송 API 없음. "최근 24시간"은 날짜 단위 기간으로 프론트가 건다
- 완료 조건 결과: 검증 `통과`(2026-11-03, 2회차. 1회차는 `NOTI_SNDNG_LOG` 0건이라 실제 행 확인 못 함 → 사람이 확인용 행 4건을 넣고 재검증), 사람 확인 2026-11-03
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-091-01 (프론트 연결 `features/adminNotificationLog/api.js` 목록, 프론트 저장소에서 /start)

## SCR-ADM-021 실종제보 — 끝
- 기능: FN-ADM-021-01 실종제보 목록 조회, FN-ADM-021-02 실종제보 상세 조회, FN-ADM-021-03 기간 변경 없음
- 기다리는 것: `community` 협의 (KSJ)
- 완료 조건: '찾았어요' 이후 건은 제목·상태·처리 시각만 나온다

## SCR-ADM-022 펫돌봄 거래 — 끝
- 기능: FN-ADM-022-01 모집글 목록 조회, FN-ADM-022-02 매칭 상세 조회, FN-ADM-022-03 채팅 내용 비노출
- 기다리는 것: `community` 협의 (KSJ)
- 완료 조건: 매칭 상세에 상태 이력·조건 버전·완료 사진이 나오고 채팅 내용은 없다

## SCR-ADM-023 노출 콘텐츠 — 끝
- 기능: FN-ADM-023-01 오늘의 건강팁 현황, FN-ADM-023-02 건강팁 지정·해제, FN-ADM-023-03 지정 글 자동 대체, FN-ADM-023-04 오늘의 이야기 문구 관리, FN-ADM-023-05 오늘의 이야기 선택, FN-ADM-023-06 AI 코멘트 관리
- 기다리는 것: 오늘의 이야기 저장 위치(구현 계획 6절, 사람), `community` 협의 (KSJ)
- 완료 조건: 지정한 건강팁이 메인 노출 3건에 들어가고 지정 글이 삭제되면 자동 선정 글로 바뀐다

## SCR-ADM-050 펫뉴스 — 끝
- 기능: FN-ADM-050-01 뉴스 목록 조회, FN-ADM-050-02 관리자 뉴스 등록·수정, FN-ADM-050-03 수집 기사 관리, FN-ADM-050-05 분류 키워드 관리, FN-ADM-050-06 수집 기사 자동 분류, FN-ADM-050-07 뉴스 수집 실행
- 기다리는 것: `KWRD_DICT` migration, `community` 뉴스 협의 (KSJ)
- 완료 조건: 숨긴 수집 기사는 사용자 뉴스에서 빠진다

## SCR-ADM-101 품종·지역 — 끝
- 기능: FN-ADM-101-01 품종 관리, FN-ADM-101-02 지역 조회
- 기다리는 것: 품종 마스터 협의 (KSJ)
- 완료 조건: 추가한 품종이 반려동물 등록의 품종 목록에 나온다

## SCR-ADM-051 약관 — 끝
- 기능: FN-ADM-051-01 약관 목록 조회, FN-ADM-051-02 약관 새 버전 등록, FN-ADM-051-03 약관 버전 이력 조회, FN-ADM-051-04 관리 대상 약관, FN-ADM-051-05 기존 회원 재동의
- 기다리는 것: 약관 2종 코드 migration, `member` 약관 협의 (YAY)
- 완료 조건: 새 버전을 등록하면 이전 버전은 이력으로 남고 가입 화면은 새 버전을 보여 준다

## SCR-ADM-071 케어미션 — 끝
- 기능: FN-ADM-071-01 케어미션 목록 조회, FN-ADM-071-02 케어미션 수정, FN-ADM-071-03 변경 반영 시점
- 기다리는 것: `pet` 케어미션 협의 (SJM)
- 완료 조건: 수정한 배점이 다음 출제부터 반영되고 이미 낸 미션은 그대로다

## SCR-ADM-072 포인트 — 끝
- 기능: FN-ADM-072-01 포인트 원장 조회, FN-ADM-072-02 포인트 수동 조정, FN-ADM-072-03 회원 화면 표시
- 기다리는 것: `pet` 포인트 협의 (SJM)
- 완료 조건: 수동 조정이 잔액과 원장에 함께 반영되고 사유 없이는 막힌다. 잔액이 음수가 되지 않는다

## SCR-ADM-080 라우팅 매핑표 — 끝
- 기능: FN-ADM-080-01 매핑표 조회, FN-ADM-080-02 매핑 등록·수정·삭제, FN-ADM-080-03 우선순위 변경, FN-ADM-080-04 매핑표 제공, FN-ADM-080-05 초기 데이터
- 기다리는 것: `AI_ROUT_MPNG` migration·초기 데이터, Python AI 서버가 매핑표 조회 API를 붙이는 것 (ai 세션)
- 완료 조건: 수정한 매핑표가 내부 조회 API에 바로 나온다

## SCR-ADM-081 키워드 사전 — 끝
- 기능: FN-ADM-081-01 키워드 조회, FN-ADM-081-02 키워드 등록·수정·삭제, FN-ADM-081-03 초기 데이터
- 기다리는 것: `KWRD_DICT` migration·초기 데이터
- 완료 조건: 용도별(일정·가계부) 키워드가 내부 조회 API에 바로 나온다

## SCR-ADM-082 처리 현황 — 끝
- 기능: FN-ADM-082-01 영수증 OCR 현황, FN-ADM-082-02 캐릭터 생성 현황, FN-ADM-082-03 검사결과지 분석 현황
- 기다리는 것: 없음(JAJ 집계 service 불필요. 팀장 결정 2026-11-04: FN-ADM-082-03은 LJS가 `EXTL_API_CALL_LOG`(SYSC0025, Python 통지)로 직접 센다. 실제 작업은 아래 `· 검사결과지 분석 현황 API` 절)
- 완료 조건: 상태별 건수와 실패율이 나온다

## SCR-ADM-001 대시보드 — 끝
- 기능: FN-ADM-001-01 관리자 접근 제어, FN-ADM-001-02 운영 현황 조회, FN-ADM-001-03 처리 대기 건수, FN-ADM-001-04 이용 통계 조회, FN-ADM-001-05 통계 기간 선택
- 기다리는 것: 각 도메인 집계 service (다른 관리자 마일스톤 뒤)
- 완료 조건: 일반 회원은 403이다. 처리 대기(신고·문의·캐릭터 오류·OCR·알림 실패) 건수가 각 목록 건수와 같다

## SCR-ADM-114 감사 로그 · 감사 로그 API develop 병합 — 끝
- 기능: 명세 기능 ID 추가 없음. FN-ADM-114-01·02
- 기다리는 것: 프론트 SCR-ADM-114 감사 로그 화면(끝, 2026-11-01)
- 완료 조건: `GET /api/admin/audit-logs`, `/admins`, `/{mngrTaskLogSn}`가 develop에 있다
- 이미 바뀐 것: 커밋 38f930a (origin/LJS)

## SCR-ADM-112 외부 API 사용량 · 사용량 조회 API·SYSG05 코드 수정·호출 로그 — 끝
- 기능: 명세 기능 ID 추가 없음. FN-ADM-112-01·02·03
- 기다리는 것: 프론트 SCR-ADM-112 외부 API 사용량 화면(끝, 2026-11-01)
- 완료 조건: 프론트 `features/apiUsage/api.js` 가짜를 바꿀 수 있게 `/api/admin/external-api-usage` 사용량·일별·토큰·실패 목록이 나온다. SYSG05가 명세 7종(AI 대화·AI 분류·OCR·캐릭터 생성·PDF 분석·카카오 로컬·메일)과 맞는다. Java 호출과 Python 통지가 `EXTL_API_CALL_LOG`에 남는다
- 남은 것(2026-11-02): 조회 API 4종·SYSG05·Python 통지 API는 SCR-ADM-112에서 끝. Java 호출 기록만 남았다. 지금 구현이 전부 가짜라 하지 않기로 했고(2026-11-01 사람), 실제 구현을 붙일 때 한다. 먼저 고를 작업이 아니다
- 결과(2026-11-09): Java 호출 기록은 카카오 로컬(이미 기록)과 SMTP 메일(`SmtpMailSender`, 새 트랜잭션 저장)까지 끝. 검증 `통과`(1회차), 사람 확인 2026-11-09. 캐릭터 생성은 Java 실제 구현이 없어 붙일 때 기록한다(핸드오프 "다음 백엔드 작업")

## SCR-ADM-010 회원 목록 · 회원 목록 조회 API — 끝
- 기능: 명세 기능 ID 추가 없음. FN-ADM-010-01·02·03·04
- 기다리는 것: 프론트 SCR-ADM-010 회원 목록 화면(끝, 2026-11-01)
- 완료 조건: 프론트 `features/adminMember/api.js` 가짜를 바꿀 수 있게 `GET /api/admin/members`가 최신 가입순 20건씩 나온다. 닉네임 부분 일치·이메일 완전 일치 검색과 상태·가입 경로·권한·가입일 기간 필터가 AND로 걸린다. 이메일은 앞 3자만 보이게 마스킹된다. 프론트가 가정한 필드 이름(`maskedAcntEml`)과 조회 조건 이름(`q`·`status`·`joinPath`·`role`·`bgngYmd`·`endYmd`)을 맞춘다
- 결과: `GET /api/admin/members` 완료, 조회 조건 이름과 `maskedAcntEml`은 프론트 가정과 같다(2026-11-02). 실제 연결은 프론트 저장소 몫

## SCR-ADM-012 회원 제재 · 정지·해제·정지 회원 목록 API — 끝
- 기능: 명세 기능 ID 추가 없음. FN-ADM-012-01·02·03·04·05
- 기다리는 것: 프론트 SCR-ADM-012 회원 제재 화면(끝, 2026-11-02)
- 완료 조건: 프론트 `features/adminMember/api.js` 가짜를 바꿀 수 있게 `POST`·`DELETE /api/admin/members/{mbrSn}/suspension`과 정지 회원 목록 API가 있다. 정지·해제가 회원 상태·상태 이력에 남고, 관리자·본인·탈퇴 회원 정지는 거절되며, 기간 만료 회원은 배치가 해제한다
- 완료 조건 결과: 위 SCR-ADM-012 회원 제재 절과 함께 끝. 목록 경로는 `GET /api/admin/members/suspensions`. 해제는 본문 있는 `DELETE`라 프론트가 사유를 `data`로 보낸다(2026-11-02)

## SCR-ADM-013 탈퇴 회원 · 탈퇴 파기 배치 — 끝
- 기능: 명세 기능 ID 추가 없음. FN-ADM-013-02 파기 현황 연결
- 기다리는 것: 프론트 SCR-ADM-013 탈퇴 회원 화면(끝, 2026-11-02)
- 완료 조건: 탈퇴 회원 파기 배치가 매일 돌고 실행 이력이 배치 현황(SCR-ADM-111)에 나온다. 공통코드 SYSG02에 배치 구분이 있어 프론트 [배치 현황] 링크가 `?batch=`로 그 배치를 열 수 있다
- 완료 조건 결과: 끝. `member/MemberPurgeJob` 매일 03:30, 배치 구분 SYSC0027, 처리 건수는 파기한 회원 수. `MBR` 행은 남기고 식별값만 없앤다(2026-11-02)
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-013-02 (프론트 연결 배치 현황 링크 `?batch=SYSC0027`, 프론트 저장소에서 /start)

## SCR-ADM-011 회원 상세 · 응답에 회원 권한 추가 — 끝
- 기능: 명세 기능 ID 추가 없음. FN-ADM-011-01
- 기다리는 것: 프론트 SCR-ADM-011 회원 상세 연결(끝, 2026-11-02)
- 완료 조건: `GET /api/admin/members/{mbrSn}` 응답 `AdminMemberDetailResponse`에 `mbrAuthrtCd`가 온다. `docs/api/member.md` DTO 표도 같이 고친다. 프론트는 이 값이 관리자면 [정지]를 숨긴다
- 완료 조건 결과: 검증 `통과`(2026-11-05, 1회차), 사람 확인 2026-11-05. Mapper·DB 변경 없음(`selectBySn`이 이미 `MBR_AUTHRT_CD`를 읽음). 값은 USRG02(`USRC0004` 일반회원·`USRC0005` 관리자)
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-011-01 (프론트 연결 회원 상세 [정지] 숨김 `pages/admin/AdminMemberDetailPage.jsx`, 프론트 저장소에서 /start. 프론트 코드는 이미 `mbrAuthrtCd`로 판정하므로 확인만)

## SCR-MYP-011 아이템 상점 모달 · 캐릭터 작업·시트 내부 API (SCR-MYP-010 공통) — 끝
- 기능: 명세 기능 ID 추가 없음. FN-MYP-010-08·09·12·13·17, FN-MYP-011-01·06
- 기다리는 것: 없음. Python 호출 쪽은 AI 저장소 LJS에서 구현을 마치고 이 작업을 기다린다
- 완료 조건: AI 저장소 `docs/api/internal.md` "Python → Java" `/internal/ai/characters` 8개가 계약대로 동작한다. Python과 함께 띄워 생성 → 맨몸 시트 저장 → 미리보기가 된다
- 결과: 끝(2026-11-02). 8개 모두 쿠키 인증(사람 결정), DB v0.12 (1), 시간 초과 배치 SYSC0029, 공개 생성 POST 삭제. 추가-1로 DB 기준 파일을 v0.12로 올렸다
- 다음으로 넘김: FN-MYP-010-23 무료 재생성(계약 미정, SCR-ADM-042 전, LJS)

## SCR-ADM-042 1:1 문의 · 접수 시점 캐릭터 이미지 연결 — 끝
- 기능: 명세 기능 ID 추가 없음. FN-ADM-042-07
- 기다리는 것: 프론트 SCR-ADM-042(끝, 2026-11-03). 프론트는 `charImgAtchFileSn`으로 `GET /api/admin/inquiries/{otoInqrySn}/images/{atchFileSn}`을 부른다
- 완료 조건: 캐릭터 오류 문의 상세의 `charImgAtchFileSn` 이미지가 200으로 열린다. 로컬 검증 때 문의 206·첨부 1483이 404 FILE_NOT_FOUND였다(같은 API로 문의 204 첨부는 200). 시드 픽셀 문의(82 등)는 첨부가 있는데 `charImgAtchFileSn`이 null이다. 둘 다 원인을 본다
- 완료 조건 결과: 검증 통과(2026-11-03, 1회차), 사람 확인(공용 DB). 206·1483은 시드 이미지 파일이 없어서 난 404(코드 문제 아님). 82는 `CHAR_PHOTO_SN` 사진을 쓰도록 고쳐 2499가 나온다. DB 변경 없음

## SCR-ADM-070 아이템 · 프론트 연결 API 계약 — 끝
- 기능: 명세 기능 ID 추가 없음, 걸치는 기능 FN-ADM-070-01·02·03·04
- 기다리는 것: 프론트 SCR-ADM-070(끝, 가짜 응답 `features/adminItem/api.js`)
- 완료 조건: `GET /api/admin/items?itemRegnCd=`(판매 중지 포함, 부위·SORT_SEQ·번호순 `[{ itemSn, itemNm, itemRegnCd, itemRegnCdNm, needPnt, ntslYn, sortSeq, atchFileSn, 보유 회원 수 }]`), `GET /api/admin/items/{itemSn}/image`(판매 중지도 blob), `POST /api/admin/items`(multipart itemRegnCd·itemNm·needPnt·ntslYn·image, 201 `{ itemSn }`), `PATCH /api/admin/items/{itemSn}`(multipart, 보낸 칸만), `PUT /api/admin/items/order`(`{ itemRegnCd, itemSns }` 부위 안 순서)가 프론트 가짜와 같은 모양으로 동작한다. 보유 회원 수 필드 이름을 정해 프론트에 알린다(가짜는 `hldMbrCnt`)
- 완료 조건 결과: `SCR-ADM-070 아이템`과 같이 구현·검증(2026-11-03). 필드 이름은 가짜 그대로 `hldMbrCnt`, `ntslYn`은 boolean. 응답에 `bakeHint`가 더 있고 등록·수정 multipart에 `bakeHint`(선택, 빈 값이면 지움)를 받는다. `PATCH` 응답은 data 없음

## SCR-ADM-070 아이템 · 신발 부위 제외 — 끝
- 기능: 명세 기능 ID 추가 없음, 걸치는 기능 FN-ADM-070-01·02
- 기다리는 것: 프론트 SCR-ADM-070 추가-1(관리자 화면은 부위 이름 "신발"을 걸러 숨김)
- 완료 조건: 공통코드 MYPG01에서 신발이 빠져 상점·보관함·관리자 부위 목록에 나오지 않는다. 이미 등록된 신발 아이템과 회원 보유·착용 처리를 사람과 정한다
- 완료 조건 결과: 2026-11-09 검증 `통과`(2회차, 1회차는 `checkBakeHint` 남음·공용 DB 변경 절 미실행), 사람 확인 2026-11-09. 근거 관리자_기능명세서 v0.6 "신발은 서비스에서 빼 부위가 5개". 기준 데이터 v0.14 (2): MYPC0006 `USE_YN='N'`, 신발 아이템 판매 중지, 보유는 남기고 착용 해제(환불 없음, 공용 DB 2026-11-09 실행). `checkRegion`이 신발 400, 상점·보관함·관리자 목록 SQL이 `COM_CD.USE_YN='Y'` 부위만, `checkBakeHint`는 지움(사람 결정)
- 연결 남음: 없음

## SCR-ADM-090 알림 템플릿 · 프론트 연결 API 계약 — 끝
- 기능: 명세 기능 ID 추가 없음, 걸치는 기능 FN-ADM-090-01·02·03
- 기다리는 것: 프론트 SCR-ADM-090(끝, 가짜 응답 `features/adminNotificationTemplate/api.js`)
- 완료 조건: `GET /api/admin/notification-templates?notiChnlCd=`(등록된 템플릿만 `[{ notiTmpltSn, notiTypeCd, notiChnlCd, notiTtl, notiCn, useYn }]`, 프론트가 AIMG02 × AIMG03 공통코드와 맞춰 행을 만든다), `POST /api/admin/notification-templates`(`{ notiTypeCd, notiChnlCd, notiTtl, notiCn, useYn }`, 201 `{ notiTmpltSn }`, 같은 유형·채널이면 409), `PATCH /api/admin/notification-templates/{notiTmpltSn}`(`{ notiTtl, notiCn, useYn }`)가 프론트 가짜와 같은 모양으로 동작한다. `useYn` 모양(가짜는 'Y'|'N')과 유형별 치환 변수 목록(지금 프론트는 케어 일정 기준 `{{닉네임}}`·`{{반려동물명}}`·`{{검진유형}}`·`{{병원명}}`·`{{일정일}}`·`{{시간}}`·`{{D-N}}`·`{{캘린더링크}}`를 모든 유형에 보임)을 정해 프론트에 알린다

## SCR-ADM-091 발송 이력 · 프론트 연결 API 계약 — 끝
- 기능: 명세 기능 ID 추가 없음, 걸치는 기능 FN-ADM-091-01
- 기다리는 것: 프론트 SCR-ADM-091(끝, 가짜 응답 `features/adminNotificationLog/api.js`)
- 완료 조건: `GET /api/admin/notification-logs?page=&size=20&fromYmd=&toYmd=&notiChnlCd=&notiTypeCd=&sndngRsltCd=`(최신순, `{ content, page, size, totalElements, totalPages, hasNext }`, content 행은 NOTI_SNDNG_LOG 컬럼 그대로 `{ notiSndngLogSn, mbrSn, mbrNcnm, notiTypeCd, notiChnlCd, sndngRsltCd, rtryNmtm, failRsn, sndngDt }`, 알림 본문 없음)가 프론트 가짜와 같은 모양으로 동작한다. 기간 파라미터 이름(가짜 `fromYmd`·`toYmd`, 감사 로그는 `bgngYmd`·`endYmd`)과 수신 회원 닉네임 필드 이름(가짜 `mbrNcnm`)을 정해 프론트에 알린다
- 완료 조건 결과: 위 `SCR-ADM-091 발송 이력` 절과 같이 끝(2026-11-03). 정한 것: 기간 `bgngYmd`·`endYmd`(가짜 `fromYmd`·`toYmd`와 다름), 닉네임 `mbrNcnm`(가짜와 같음)
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-091-01 (프론트 연결 `features/adminNotificationLog/api.js` 목록, 프론트 저장소에서 /start)

## SCR-ADM-021 실종제보 · 프론트 연결 API 계약 — 끝
- 기능: 명세 기능 ID 추가 없음, 걸치는 기능 FN-ADM-021-01·02·03
- 기다리는 것: 프론트 SCR-ADM-021(끝, 가짜 응답 `features/adminCommunity/api.js`). 담당은 LJS(사람 2026-11-03 "관리자 화면이라 둘 다 함". 위 SCR-ADM-021 절의 KSJ 협의 표기와 `docs/admin/implementation-plan.md` 담당 표기는 사람이 맞춘다)
- 완료 조건: `GET /api/admin/lost-reports?page=&size=20&lostTpofSttsCd=`(최신순, `{ content, page, size, totalElements, totalPages, hasNext }`, content 행 `{ lostTpofSn, pstSn, pstTtl, lostTpofSttsCd, mbrSn, mbrNcnm, expryCrtrDt, regDt }`, 상태는 CMUC0006 실종·CMUC0007 찾았어요·CMUC0008 만료), `GET /api/admin/lost-reports/{lostTpofSn}`(실종·만료는 회원용 `LostReportResponse`처럼 `pstCn`·`imgs[{ atchFileSn, sortSeq }]`·`expryCrtrDt`(관리자에게도 노출) 포함, 찾았어요는 `LostReportResponse.closed`처럼 `lostTpofSn·pstSn·pstTtl·lostTpofSttsCd·dscvSwtcDt`만)가 프론트 가짜와 같은 모양으로 동작한다. 강제 만료·기간 조정 API는 만들지 않는다(결정 12). 관리자 목록 필드 이름(가짜 `mbrNcnm`·`expryCrtrDt`)을 정해 프론트에 알린다
- 완료 조건 결과: 검증 `통과`(2026-11-03, 1회차), 사람 확인 2026-11-03
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-021-01·02 (프론트 연결 `features/adminCommunity/api.js` 실종제보 목록·상세 모달, 프론트 저장소에서 /start)

## SCR-MYP-031 영수증 업로드 · 가계부 출처 OCR 내부 API — 끝
- 기능: 명세 기능 ID 추가 없음, 걸치는 기능 FN-MYP-031-03·05(가계부 SJM), FN-AIM-010-01(인식 판정)
- 기다리는 것: AI PR kkori-lab/nyangmeong-ai#33(ai-47, 이 백엔드 PR이 먼저 병합)
- 완료 조건: `POST /internal/ai/receipts`가 `ocrDmndSrcCd=AIMC0027`을 `petSn` 없이 받아 RECPT 출처 `AIMC0027`로 저장하고, 결과 보고의 `expndPlcusNm`·`expndClsfCd`가 `OCR_RSPNS_JSON`에 남으며, 가계부 출처는 사용처·결제일·금액으로 완전 인식을 판정한다. `docs/api/receipt.md` 영수증 저장 오류 목록에 미래 날짜 400(검사 코드는 SJM)이 있다

## SCR-ADM-022 펫돌봄 거래 · 프론트 연결 API 계약 — 끝
- 기능: 명세 기능 ID 추가 없음, 걸치는 기능 FN-ADM-022-01·02·03
- 기다리는 것: 프론트 SCR-ADM-022(끝, 가짜 응답 `features/adminCommunity/api.js`). 담당은 LJS(위 SCR-ADM-022 절의 KSJ 협의 표기는 사람이 맞춘다)
- 완료 조건: `GET /api/admin/care-matches?page=&size=20&rcrtSttsCd=`(최신순, `{ content, page, size, totalElements, totalPages, hasNext }`, content 행 `{ petPrtcRcrtSn, pstSn, pstTtl, rcrtSttsCd, mbrSn, mbrNcnm, cstAmt, cstUnitCd, regDt }`, 상태는 PCAC0001 모집중·PCAC0002 매칭완료·PCAC0003 거래완료, 비용 단위 PCAC0004·PCAC0005), `GET /api/admin/care-matches/{petPrtcRcrtSn}`(목록 행 + `mtchs[]`, 매칭마다 `{ petPrtcMtchSn, ctptMbrSn, ctptNcnm, mtchDlngSttsCd, agreVerNo, agreDt, agreCn, sttsHstry[{ bfrSttsCd, aftrSttsCd, chgRsn, regDt }], cmplReqDt, cmplImgs[{ atchFileSn }], ownerCfmtnRsltCd, ownerCfmtnDt }`, 매칭이 없으면 빈 배열, 채팅 메시지 없음(결정 14·26))가 프론트 가짜와 같은 모양으로 동작한다. 가정 이름(`ctptNcnm`·`agreVerNo`·`agreDt`·`agreCn`·`cmplReqDt`·`cmplImgs`·`ownerCfmtnRsltCd`·`ownerCfmtnDt`)과 매칭 거래 상태 코드(가짜 `REQUESTED`·`MATCHED`·`DONE_REQ`·`COMPLETE`·`CANCELED`)·보호자 확인 결과 코드(가짜 `CONFIRMED`·`REJECTED`)를 정해 프론트에 알린다
- 완료 조건 결과: 검증 `통과`(2026-11-03, 2회차는 추가-1 포함 재검증), 사람 확인 2026-11-03. 정한 것: 조건 버전·완료 요청은 목록 `cndVers`·`cmptnDmnds`(가짜의 한 건짜리 `agreVerNo·agreDt·agreCn`·`cmplReqDt·cmplImgs·ownerCfmtnRsltCd·ownerCfmtnDt`와 다름), 상대방 `ctptMbrSn`·`ctptNcnm`, 매칭 거래 상태 PCAG05(PCAC0012~0018), 보호자 확인 결과 PCAG06(PCAC0019·0020). 상세는 블라인드 글도 연다. 같이 처리: `save-check` 저장완료 409(`milestones/JAJ.md` SCR-HLT-002 절, 상태는 JAJ가 바꾼다). 추가-1: 시드 RGN 전북 시군구 13건·행정동 243건
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-022-01·02 (프론트 연결 `features/adminCommunity/api.js` 펫돌봄 목록·매칭 상세 모달, 프론트 저장소에서 /start)

## SCR-ADM-023 노출 콘텐츠 · 프론트 연결 API 계약 — 끝
- 기능: 명세 기능 ID 추가 없음, 걸치는 기능 FN-ADM-023-01·02·03·04·05·06
- 기다리는 것: 프론트 SCR-ADM-023(끝, 가짜 응답 `features/adminCommunity/api.js` 노출 콘텐츠 절)
- 완료 조건: `GET /api/admin/community/exposure/health-tips`(노출 자리 순서 3건 `[{ pstSn, pstTtl, hlthInfoExpsrSeq }]`, 지정 글은 `hlthInfoExpsrSeq` 값, 자동 선정은 null), `PUT …/health-tips/{pstSn}` `{ hlthInfoExpsrSeq }`(같은 순서의 기존 지정·같은 글의 다른 순서 지정은 풀림), `DELETE …/health-tips/{pstSn}`, 지정 글이 삭제·블라인드되면 지정을 풀고 자동 선정 글로 채움(결정 10). 오늘의 한마디 후보 문구 테이블과 `GET …/phrases`(`{ todayPhrs: { todayPhrsSn, phrsCn } | null, content: [{ todayPhrsSn, phrsCn, useYn }] }`)·`POST …/phrases` `{ phrsCn, useYn }` → `{ todayPhrsSn }`·`PATCH …/phrases/{todayPhrsSn}` `{ phrsCn, useYn }`, 매일 00:00 사용 중 문구 1건 무작위 선택(결정 11). `GET …/commentaries?page=&size=20`(최근 일자순 `{ content: [{ cmntyAiCmtrySn, cmtryCrtrYmd, cmtryCn, useYn }], page, size, totalElements, totalPages, hasNext }`)·`PATCH …/commentaries/{cmntyAiCmtrySn}` `{ useYn }`. `useYn`은 true/false. 후보 문구 필드 이름(프론트 가정 `todayPhrsSn`·`phrsCn`)과 글자 수(가정 200자)를 정해 프론트에 알린다
- 완료 조건 결과: 검증 `통과`(2026-11-03, 2회차. 1회차는 공용 DB에 `TODAY_PHRS` 미반영으로 FN-ADM-023-04·05 확인 못 함 → 사람이 v0.12 (4) SQL 실행 뒤 재검증), 사람 확인 2026-11-03. 위 `## SCR-ADM-023 노출 콘텐츠 — 대기` 절의 FN-ADM-023-01~06도 이 절로 끝냈다(절 정리는 사람). 정한 것: 후보 문구 새 테이블 `TODAY_PHRS`(물리명 초안, DB v0.12 (4)), 배치 SYSC0030 매일 00:00 → `CMNTY_AI_CMTRY` 출처 AIMC0029, 건강 키워드는 `KWRD_DICT` 뉴스 분류 건강(CMUC0018) 행 재사용, 사용자 `GET /api/posts/health-tips`도 지정 + 자동 선정. 필드 이름은 프론트 가정 그대로 `todayPhrsSn`·`phrsCn`(200자). 추가-1: `AdminBatchServiceTest` 기대 목록에 SYSC0030
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-023-01·02 (프론트 연결 `features/adminCommunity/api.js` 노출 콘텐츠 절 건강팁 표·지정 모달·[지정 해제], 프론트 저장소에서 /start)
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-023-04 (프론트 연결 `features/adminCommunity/api.js` 오늘의 한마디 탭, 프론트 저장소에서 /start)
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-023-06 (프론트 연결 `features/adminCommunity/api.js` AI 코멘트 탭, 프론트 저장소에서 /start)

## SCR-ADM-050 펫뉴스 · 프론트 연결 API 계약 — 끝
- 기능: 명세 기능 ID 추가 없음, 걸치는 기능 FN-ADM-050-01·02·03·05
- 기다리는 것: 프론트 SCR-ADM-050(끝, 가짜 응답 `features/adminNews/api.js`). FN-ADM-050-07 뉴스 수집 실행은 기존 `POST /api/admin/batches/SYSC0028/run`으로 이미 연결됨
- 완료 조건: `GET /api/admin/news?newsSrcCd=&newsClsfCd=&page=&size=20`(최신순 `{ content, page, size, totalElements, totalPages, hasNext }`, content 행은 `News` 필드 `{ newsSn, atchFileSn, newsClsfCd, newsSrcCd, newsTtl, newsCn, srcPressNm, orgtxtPath, pblcnDt, useYn, regDt, mdfcnDt, thmbUrlPath }`, 숨긴 기사 포함), `POST /api/admin/news`(관리자 등록 `{ newsTtl, newsCn, newsClsfCd }` + 썸네일 파일 선택, 출처 CMUC0023, → `{ newsSn }`), `PATCH /api/admin/news/{newsSn}`(관리자 등록은 제목·요약·카테고리·썸네일, 수집 기사는 `useYn`·`newsClsfCd`), `GET /api/admin/news/keywords`(`[{ kwrdDictSn, mpngCd, kwrdCn, sortSeq }]`, KWRD_DICT `DICT_USG_CD` AIMC0039)·`POST` `{ mpngCd, kwrdCn }` → `{ kwrdDictSn }`(같은 카테고리 중복은 409)·`DELETE …/keywords/{kwrdDictSn}`. `useYn`은 true/false. 숨긴 수집 기사는 사용자 뉴스에서 빠진다. 글자 수(프론트 가정 제목 200·요약 1000·키워드 50)와 필드 이름을 정해 프론트에 알린다
- 결정: 썸네일은 공지사항과 같이 `POST /api/admin/news/images`(multipart `image`) → `{ atchFileSn }`로 먼저 올리고 등록·수정에 `atchFileSn`을 넣는다(프론트 가정 "등록 요청에 파일"과 다름). 목록 행에 `newsSrcCdNm` 추가, 등록 최신순(`REG_DT`). 제목 200·요약 1000·키워드 50자(앞뒤 공백 지운 뒤). 제목·요약·썸네일은 관리자 등록 기사만, 숨김·카테고리는 모든 기사. 분류 키워드는 한 행에 하나로 바꿨다(DB 변경 v0.12 (5): AIMC0039 세 행 → 40행), 새 키워드의 `SORT_SEQ`는 그 카테고리 기존 값(없으면 최대+10), 쉼표 400·같은 카테고리 중복 409 `DUPLICATE_NEWS_KEYWORD`(대소문자 무시), 삭제 404 `NEWS_KEYWORD_NOT_FOUND`. 뉴스 제외 키워드(AIMC0040) 편집은 명세에 없어 하지 않음
- 완료 조건 결과: 검증 `통과`(2026-11-04, 1회차, 로컬 DB에서 API로 확인), 사람 확인 2026-11-04
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-050-01·02·03·05 (프론트 연결 `features/adminNews/api.js` 목록·등록/수정 모달·수집 기사 행·분류 키워드 탭, 프론트 저장소에서 /start)

## SCR-MYP-031 영수증 업로드 · 가계부 출처 다시 열기 — 끝
- 기능: 명세 기능 ID 추가 없음, 걸치는 기능 FN-AIM-013-06(결과 다시 열기), FN-MYP-031-03(가계부 출처, 화면 SJM)
- 기다리는 것: 없음
- 완료 조건: `GET /api/receipts/{recptSn}`이 가계부 출처(`AIMC0027`) 영수증은 `petSn` 없이 200(응답 `petSn` null)을 돌려주고, 그 밖의 출처는 `petSn`이 없으면 400 `INVALID_INPUT_VALUE`다
- 완료 조건 결과: 검증 `통과`(2026-11-03, 잠금을 버린 뒤 1회차. 처음 1회차는 권한 검사를 영수증 조회보다 먼저 해 없는 영수증 + 남의 반려동물이 403이라 실패), 사람 확인 2026-11-03. 바뀐 것: 없는 영수증 + 남의 반려동물은 404 `RECEIPT_NOT_FOUND`
- 연결 남음: FN-AIM-013-06 (프론트 연결 가계부 화면의 영수증 다시 열기, 화면 SJM, 프론트 저장소에서 /start)

## SCR-ADM-101 품종·지역 · 프론트 연결 품종 관리 API — 끝
- 기능: 명세 기능 ID 추가 없음, 걸치는 기능 FN-ADM-101-01
- 기다리는 것: 프론트 SCR-ADM-101(끝, 가짜 응답 `features/adminBreed/api.js`). FN-ADM-101-02 지역 조회는 프론트 화면에서 뺐다(프론트 2026-11-03 사람 결정, 화면 `품종`·`/admin/breeds`. 명세에서 빼는 것은 문서 담당이 DMS에 올린다)
- 완료 조건: `GET /api/admin/breeds?petSeCd=`(사용 안 함 포함, 정렬순 `[{ vrtySn, vrtyCd, vrtyNm, petSeCd, sortSeq, useYn }]`), `POST /api/admin/breeds` `{ petSeCd, vrtyNm, sortSeq, useYn }` → 품종 행(`vrtyCd`는 서버가 매김), `PATCH /api/admin/breeds/{vrtySn}` `{ vrtyNm, sortSeq, useYn }`(종·코드는 안 바꿈). 같은 종에 같은 이름(공백 무시)이면 409, 없는 품종 404. `useYn`은 true/false. 사용을 끈 품종은 공용 `GET /api/breeds`에서 빠진다. 이름 글자 수(프론트 가정 50)를 정해 프론트에 알린다
- 결정: 관리자 품종은 새 `AdminBreedService`(기존 `BreedService`는 그대로). 이름 50자(앞뒤 공백 지운 뒤), `sortSeq` 생략 시 그 종 최대 + 10, `useYn` 생략 시 사용. 품종 코드는 `DOGV`·`CATV` + 그 접두 최대 번호 + 1. 같은 종 같은 이름(공백 무시, 사용 안 함 포함) 409 `DUPLICATE_VRTY_NM`(프론트 가짜 코드 그대로), 없는 품종 404 `BREED_NOT_FOUND`. 등록·수정 응답은 품종 행. DB 변경 없음
- 완료 조건 결과: 검증 `통과`(2026-11-04, 1회차, 8082에서 API로 확인), 사람 확인 2026-11-04
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-101-01 (프론트 연결 `features/adminBreed/api.js` 품종 목록·[품종 추가]·[수정] 모달, 프론트 저장소에서 /start)

## SCR-ADM-051 약관 · 프론트 연결 관리자 약관 API — 끝
- 기능: 명세 기능 ID 추가 없음, 걸치는 기능 FN-ADM-051-01·02·03·04
- 기다리는 것: 프론트 SCR-ADM-051(끝, 가짜 응답 `features/adminTerms/api.js`, 종류 키는 `features/adminTerms/termsKinds.js` 가정 값 SERVICE·PRIVACY·AGE·MARKETING·CARE_RULE·LOST_PRIVACY)
- 완료 조건: `GET /api/admin/terms`(종류별 사용 중 버전 `[{ trmsSn, trmsFixIdntfKey, trmsVerId, trmsTtl, esntlAgreYn, useYn, regDt }]`), `GET /api/admin/terms/history?trmsFixIdntfKey=`(그 종류 모든 버전 최신순, 내용 제외), `GET /api/admin/terms/{trmsSn}`(내용 `trmsCn` 포함), `POST /api/admin/terms` `{ trmsFixIdntfKey, trmsVerId, trmsTtl, trmsCn, esntlAgreYn }` → 등록 행, 같은 종류 이전 버전 `useYn=N`, 같은 종류 같은 버전이면 409 `DUPLICATE_TRMS_VER`. 등록일 필드 이름(`regDt` 가정)과 종류 키 실제 값을 프론트에 알린다
- 결정: 가입 약관 4종(`SERVICE`·`PRIVACY`·`AGE_14`·`MARKETING`)만 관리한다(사람 2026-11-04). 기능별 동의 2종은 `TRMS`에 넣으면 가입 쪽 쿼리에 섞이고 지금 읽는 곳도 없어 넣지 않았다. 새 `AdminTermsService`(기존 `TermsService`는 그대로), 없는 종류 404 `TERMS_NOT_FOUND`, 같은 종류 같은 버전 409 `DUPLICATE_TRMS_VER`, 새 버전은 이전 버전 정렬순서를 이어받는다. `useYn`·`esntlAgreYn`은 true/false. DB 변경 없음
- 완료 조건 결과: 검증 `통과`(2026-11-04, 1회차, 8082에서 API로 확인), 사람 확인 2026-11-04
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-051-01·02·03 (프론트 연결 `features/adminTerms/api.js` 약관 목록·새 버전 등록·[이력] 모달, `termsKinds.js`, 프론트 저장소에서 /start)
- 남김: FN-ADM-051-04 기능별 동의 2종(`CARE_RULE`·`LOST_PRIVACY`). 커뮤니티가 동의 문구를 `TRMS`에서 읽게 될 때(KSJ)

## SCR-ADM-071 케어미션 · 프론트 연결 관리자 케어미션 API — 끝
- 기능: 명세 기능 ID 추가 없음, 걸치는 기능 FN-ADM-071-01·02
- 기다리는 것: 프론트 SCR-ADM-071(끝, 가짜 응답 `features/adminCareMission/api.js`, 처음 값은 `db/` 기준 데이터 v0.12의 CARE_MSN 21행)
- 완료 조건: `GET /api/admin/care-missions?msnPoolCd=`(없으면 전체, 번호순 `[{ careMsnSn, msnPoolCd, msnNm, cmpnPnt, achvCrtrNmtm, mvmnPath, useYn }]`, `useYn`은 'Y'/'N' 가정), `PATCH /api/admin/care-missions/{careMsnSn}` `{ cmpnPnt, achvCrtrNmtm, useYn }`(미션명·풀·경로는 안 바꿈, 없는 미션 404). 허용 범위를 정해 프론트에 알린다(프론트 가정: 1 이상 정수, 보상 1000P·횟수 10회 이하). 출제 배치 `CareMissionJob`이 `CARE_MSN`의 `useYn`·`cmpnPnt`·`achvCrtrNmtm`을 다음 날 00:00 출제부터 읽고 이미 낸 미션은 그대로인지 확인한다(FN-ADM-071-03)
- 결정: `useYn`은 true/false(프론트 가정 'Y'/'N'과 다름), `cmpnPnt` 1~1000·`achvCrtrNmtm` 1~10(프론트 가정 그대로), 없는 미션 404 `CARE_MISSION_NOT_FOUND`, 추가·삭제 API 없음. 출제 때 달성 기준을 `DAY_MSN.ACHV_CRTR_NMTM`에 복사하고(DB v0.12 (7), 공용 DB 반영됨) 진행·정산·회원 목록은 그 값을 쓴다. 진행 반영은 사용 여부와 상관없이 미션을 찾는다
- 완료 조건 결과: 검증 `통과`(2026-11-04, 3회차. 1회차 공용 DB에 v0.12 (7) 미실행, 2회차 공용 DB 쓰기 막힘·오늘 출제분 없음으로 화면 확인 못 함), 사람 확인 2026-11-04
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-071-01·02 (프론트 연결 `features/adminCareMission/api.js` 케어미션 목록·수정 모달, 프론트 저장소에서 /start)

## SCR-ADM-072 포인트 · 프론트 연결 관리자 포인트 API — 끝
- 기능: 명세 기능 ID 추가 없음, 걸치는 기능 FN-ADM-072-01·02·03
- 기다리는 것: 프론트 SCR-ADM-072(끝, 가짜 응답 `features/adminPoint/api.js`)
- 완료 조건: `GET /api/admin/points?mbrSn=&mbrNcnm=&pntDlngTypeCd=&fromDt=&toDt=&page=&size=`(최신순 `PageResponse`, 한 줄은 `AdminPointLedgerSummary` 필드 + 회원 `mbrSn`·`mbrNcnm`, 닉네임 부분 일치, 기간은 YYYY-MM-DD), `POST /api/admin/points/adjustments` `{ mbrSn, dlngPnt(지급 +, 차감 -), memoCn(사유 필수) }`(거래 유형 MYPC0009, 보유 포인트 갱신, 차감 후 잔액 0 미만이면 거절, 감사 로그). 조정 화면의 현재 잔액을 줄 필드(회원 보유 포인트)를 정한다. 상한을 정해 프론트에 알린다(프론트 가정: 1회 100,000P, 사유 200자). 회원 포인트 내역(FN-MYP-020)에 "관리자 조정"으로 보이는지 확인한다(FN-ADM-072-03)
- 이미 바뀐 것: 회원 한 명 원장 `GET /api/admin/members/{mbrSn}/point-ledgers`(`AdminPointController`, SCR-ADM-011)
- 완료 조건 결과: 검증 `통과`(2026-11-05. 1회차 실패는 기획과 다른 서비스 분리 → 루프를 버리고 추가-1로 받아 재검증), 사람 확인 2026-11-05. 위 `## SCR-ADM-072 포인트 — 대기` 절의 FN-ADM-072-01~03도 이 절로 끝냈다(절 정리는 사람). 정한 것: 현재 잔액은 `GET /api/admin/members/{mbrSn}`의 `hldPnt`, 상한 ±100,000·사유 1~200자(가정 그대로), 잔액 부족 400 `POINT_NOT_ENOUGH`, 탈퇴 회원 404 `MEMBER_NOT_FOUND`, 멱등 ID 서버 `ADJ-<UUID>`. 추가-1: 검증·감사 로그·검색은 새 `AdminPointService`, `PointService.adjustByAdmin`은 원장 기록만(기존 `PointServiceTest` 생성자 보존)
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-072-01·02 (프론트 연결 `features/adminPoint/api.js` 원장 목록·조정 모달·현재 잔액 `hldPnt`, 프론트 저장소에서 /start)

## SCR-ADM-080 라우팅 매핑표 · 프론트 연결 관리자 매핑표 API — 끝
- 기능: 명세 기능 ID 추가 없음, 걸치는 기능 FN-ADM-080-01·02·03·04·05
- 기다리는 것: 프론트 SCR-ADM-080(끝, 가짜 응답 `features/adminAiRoute/api.js`)
- 완료 조건: `GET /api/admin/ai/routes?q=`(우선순위 순 전체 목록, `q`는 지시어 공백 무시 부분 일치, 한 줄은 `AI_ROUT_MPNG` 필드 `aiRoutMpngSn`·`domnNm`·`trgtScrnNm`·`scrnId`·`scrnParamCn`·`instKwrdCn`·`mvmnMthdCd`(AIMG09)·`rprsChipYn`·`prrtSeq`·`rmrkCn`·`useYn`·`mdfcnDt`), `POST /api/admin/ai/routes`·`PATCH /api/admin/ai/routes/{aiRoutMpngSn}`(본문에 `prrtSeq`를 받으면 그 자리에 넣고 나머지를 한 칸씩 밀어 1부터 빈틈없이, 등록 기본값은 맨 아래), `DELETE /api/admin/ai/routes/{aiRoutMpngSn}`(뒤 순위를 당김), 감사 로그. 지시어 저장 형식(프론트 가정: 쉼표 구분 한 줄)과 `domnNm` 정하는 규칙(프론트 가정: 화면 ID 가운데 세 글자), 화면 ID 선택지 출처를 정해 프론트에 알린다. AI 서버·대화창용 조회 API(FN-ADM-080-04)와 부록 A 초기 데이터 INSERT(FN-ADM-080-05). 나중에 우선순위를 지시어별로 둘지(프론트 후속 메모) 함께 본다
- 완료 조건 결과: 검증 `확인 못 함 있음`(2026-11-05, 1회차. 내 몫 확인 못 함 없음, 남은 것은 연결뿐), 사람 확인 2026-11-05. 정한 것: `ai` 도메인 `/api/admin/ai/routes` 네 개와 `/internal/ai/routes`(사용 중 행, `instKwrds` 배열), 계약은 `docs/api/ai.md`. 지시어는 쉼표 구분 한 줄(프론트 가정 그대로), `domnNm`은 서버가 `scrnId`의 `SCR-` 뒤 세 글자(없으면 `ETC`), 화면 ID 선택지는 서버 API 없이 프론트 목록, `rprsChipYn`·`useYn`은 true/false, 없는 행 404 `AI_ROUTE_NOT_FOUND`. 초기 데이터는 기준 데이터 v0.13 `[3]` 45행 그대로(공용 DB `PRRT_SEQ`는 첫 저장으로 1~45로 다시 매겨짐). 지시어별 우선순위는 하지 않음
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-080-01·02·03 (프론트 연결 `features/adminAiRoute/api.js` 목록·등록/수정 모달·삭제, `routeLabels.js` 'Y'/'N' 비교, 프론트 저장소에서 /start)
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-080-04 (ai 연결 `app/chat/rules.py` `routing_table()`이 `data/routing.yaml` 대신 `GET /internal/ai/routes`를 읽게, ai 저장소에서 /start)

## SCR-MAN-001 메인 · 반려동물 바로가기 조회·저장 API — 끝
- 기능: 명세 기능 ID 추가 없음(팀 회의 2026-11-08 메인 개편, 메인페이지_기능명세서 v0.10 미반영), 걸치는 기능 FN-MAN-008
- 기다리는 것: 없음(테이블·공통코드·기본값·도메인은 2026-11-09 사람 결정)
- 완료 조건: `PUT /api/pets/main-shortcuts`로 반려동물별 바로가기 순서를 저장하면 `GET`이 같은 순서로 주고, 저장한 적 없는 반려동물은 기본값을 준다
- 완료 조건 결과: 검증 `통과`(2026-11-09, 2회차. 1회차는 공용 DB에 v0.14 (1) 미실행으로 화면 확인 못 함), 사람 확인 2026-11-09(Postman: 저장 전 `[MANC0008]`, 순서 저장·조회, `[]` 저장 뒤 `[]`, 400 세 가지·403·404). 정한 것: 새 테이블 `PET_MAIN_SHRTC`(종류 전부를 행으로, 보이는 것만 `INDCT_YN='Y'`), 공통코드 MANG02·MANC0008~0010, 기본값은 서버가 `[MANC0008]`, `pet` 도메인 `GET·PUT /api/pets/main-shortcuts`, DB 기준 파일 v0.14로 올림(사람 결정). 본문이 배열이라 `@Valid` 대신 서비스가 검사하고 칸 이름은 `[i].petSn` 형식. 계약은 `docs/api/pet.md`
- 추가: 추가-1 기초 데이터 v0.14 머리말 원천 문구(`./gradlew build -q` 0, 재검증은 사람이 생략)
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-MAN-008 (프론트 연결 `features/dashboard/api.js`·`shortcutTypes.js`, 프론트 저장소에서 /start)

## SCR-MAN-001 메인 · AI 건강분석 리포트 내부 API — 끝
- 기능: 명세 기능 ID 추가 없음(명세 밖 추가 요청, ai-f2 2026-11-04), 걸치는 기능 FN-MAN-006(AI 건강분석 리포트 위젯 MANC0007)
- 기다리는 것: 없음. 정본 초안은 ai 저장소 `docs/api/internal.md` 맨 아래 두 행과 `docs/api/healthreport.md`
- 완료 조건: `GET /internal/ai/pets/{petSn}/health-report-input?baseYmd=`가 양육 회원에게 `{ input, report, rfrshPsblYn, autoRgnrPsblYn }`(14일 기록·최근 검진 참고 범위 밖 수치·저장본)을 주고, `PUT /internal/ai/pets/{petSn}/health-report`가 반려동물당 1행에 덮어쓰며 기준일별 새로고침 1회·자동 재생성 5회를 센다. `docs/api/issues.md` 4번을 닫는다
- 결정: 하루 값은 체중 그날 마지막 기록·식사량·음수량·산책 그날 합계·배변 기록마다 한 줄, 검진은 `baseYmd` 이전 가장 최근 완료(HLTC0006) 1회, `ageMm`·`tips` 이름 유지. 초안에 더한 것: PUT 새로고침 두 번째·자동 재생성 6회째 409(`HEALTH_REPORT_REFRESH_LIMIT`·`HEALTH_REPORT_AUTO_LIMIT`), 저장본보다 이른 기준일 400. DB v0.12 (6) `AI_HLTH_RPT`(공용 DB 실행함 2026-11-04)
- 완료 조건 결과: 검증 `통과`(2026-11-04, 2회차. 1회차는 공용 DB에 `AI_HLTH_RPT` 미반영으로 화면 확인 못 함 → 사람이 v0.12 (6) SQL 실행 뒤 재검증, 문서 400 코드 `BAD_REQUEST`로 고침), 사람 확인 2026-11-04

## SCR-ADM-081 키워드 사전 · 프론트 연결 관리자 키워드 사전 API — 끝
- 기능: 명세 기능 ID 추가 없음, 걸치는 기능 FN-ADM-081-01·02·03
- 기다리는 것: 프론트 SCR-ADM-081(끝, 가짜 응답 `features/adminAiKeyword/api.js`)
- 완료 조건: `GET /api/admin/ai/keywords?dictUsgCd=&kwrdClsfNm=`(용도·분류가 같은 행, `sortSeq`·`kwrdDictSn` 순, 한 줄은 `KWRD_DICT` 필드 `kwrdDictSn`·`dictUsgCd`·`kwrdClsfNm`·`artclNm`·`kwrdCn`·`intrpRsltCn`·`mpngCd`·`sortSeq`·`rmrkCn`·`useYn`), `POST /api/admin/ai/keywords`(본문 `dictUsgCd`·`kwrdClsfNm`·`artclNm`·`kwrdCn`·`intrpRsltCn`·`mpngCd`·`rmrkCn`, 새 행 `sortSeq`는 프론트 가정 그 탭 맨 아래), `PATCH`·`DELETE /api/admin/ai/keywords/{kwrdDictSn}`, 감사 로그. 프론트 탭은 AIMC0037의 등록 동사·날짜·주기·일정 종류·검진유형(판정 규칙·시간 행은 뺌)과 AIMC0038 "가계부 카테고리". 가계부 분류(AIMC0038) 초기 키워드 INSERT. AI 서버·대화창용 조회 API: 예시 문구 형식 차이: AI 서버 `ai/data/register_dict.yaml`은 정규식(`(잡아|등록해)(줘|주|줄)`·`\d+일후`), DB `KWRD_CN`은 부록 B 예시 문구(`잡아줘, 등록해줘`·`○일 후`)라 그대로 못 쓴다. 사전에 정규식을 저장할지, 예시를 정규식으로 바꾸는 규칙을 둘지 정한다
- 완료 조건 결과: 검증 `확인 못 함 있음`(2026-11-05, 2회차. 1회차는 공용 DB에 v0.13 (2) 미실행 → 사람이 실행 뒤 재검증, 내 몫 확인 못 함 없음), 사람 확인 2026-11-05. 정한 것: `useYn`은 true/false, 행에 `mpngCdNm` 추가, 404 `AI_KEYWORD_NOT_FOUND`, 다루는 분류는 AIMC0037 등록 동사·날짜·주기·일정 종류·검진유형과 AIMC0038 가계부 카테고리('판정 규칙'·'시간'은 목록에 없고 수정·삭제 404, 그 분류로 등록하면 400), 새 행 `sortSeq`는 탭 최댓값+1(빈 탭 10), 가계부 분류 초기 데이터 6건(v0.13 (2), 기타 없음). AI 서버용 `GET /internal/ai/keywords?dictUsgCd=`는 사용 중 행을 예시 문구 그대로 준다(결정 ① 추천안). 계약은 `docs/api/ai.md`
- 연결 남음: 없음(2026-11-16 키워드 사전 삭제로 프론트·ai 연결 둘 다 필요 없어짐, 아래 "API 삭제" 절)

## SCR-ADM-082 처리 현황 · 영수증 OCR 현황 API — 끝
- 기능: 명세 기능 ID 추가 없음, 걸치는 기능 FN-ADM-082-01
- 기다리는 것: 프론트 SCR-ADM-082(가짜 응답으로 완료, `features/adminProcessing/api.js`)
- 완료 조건: `GET /api/admin/processing/receipts?fromYmd=&toYmd=&ocrRqstSrcCd=&ocrPrcsSttsCd=&page=&size=`가 기간·출처 기준 summary(`totCnt`·`scsCnt`·`failCnt`·`prcsCnt`, 상태 필터와 무관)와 상태까지 건 목록(`recptSn`·`mbrSn`·`mbrNcnm`·`ocrRqstSrcCd`·`ocrPrcsSttsCd`·`frstRegDt`)을 준다. `GET /api/admin/processing/receipts/{recptSn}/image`가 비공개 원본 이미지를 준다. 가계부 출처 코드를 정한다
- 완료 조건 결과: 검증 `통과`(2026-11-05, 1회차), 사람 확인 2026-11-05. 정한 것: 필드·파라미터 이름은 DB 컬럼대로 `ocrDmndSrcCd`·`regDt`(가정 `ocrRqstSrcCd`·`frstRegDt`와 다름), 가계부 출처 `AIMC0027`, summary는 현재 상태 기준 `scsCnt`(AIMC0002·0003·0007)·`failCnt`(AIMC0004)·`prcsCnt`(AIMC0001)에 `errCnt`(AIMC0005) 추가, 모르는 출처·상태 코드와 `fromYmd > toYmd`는 400. 계약은 `docs/api/receipt.md` `/admin/processing/receipts` 두 행
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-082-01 (프론트 연결 `features/adminProcessing/api.js` `getAdminReceipts`·`processingLabels.js` 출처·상태 코드·`ReceiptImageModal.jsx`, 프론트 저장소에서 /start)

## SCR-ADM-082 처리 현황 · 캐릭터 생성 현황 API — 끝
- 기능: 명세 기능 ID 추가 없음, 걸치는 기능 FN-ADM-082-02
- 기다리는 것: 프론트 SCR-ADM-082(가짜 응답으로 완료)
- 완료 조건: `GET /api/admin/processing/character-jobs?jobSttsCd=&page=&size=`가 상태별 건수 `sttsCnts`([{ jobSttsCd, cnt }])와 목록(`charCrtJobSn`·`mbrNcnm`·`jobSttsCd`·`failRsn`·`otoInqrySn`·`frstRegDt`)을 준다. 결과 이미지는 주지 않는다. CHAR_CRT_JOB 상태 공통코드를 정한다
- 완료 조건 결과: 검증 `통과`(2026-11-05, 1회차), 사람 확인 2026-11-05. 정한 것: 필드·파라미터 이름은 DB 컬럼대로 `crtJobSttsCd`·`regDt`(가정 `jobSttsCd`·`frstRegDt`와 다름), 행에 `mbrSn` 포함, 상태 코드는 기존 CHRG01(CHRC0001 요청·0002 생성 중·0003 생성 완료·0004 생성 실패, 새 공통코드 없음), `sttsCnts`는 네 상태를 순서대로 늘 주고 없는 상태 0, 모르는 상태 코드 400. 계약은 `docs/api/pet.md` `/admin/processing/character-jobs` 행
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-082-02 (프론트 연결 `features/adminProcessing/api.js` `getAdminCharacterJobs`·`processingLabels.js` `CHAR_JOB_STTS`·`CharacterJobTable.jsx`, 프론트 저장소에서 /start)

## SCR-ADM-082 처리 현황 · 검사결과지 분석 현황 API — 끝
- 기능: 명세 기능 ID 추가 없음, 걸치는 기능 FN-ADM-082-03
- 기다리는 것: 프론트 SCR-ADM-082(가짜 응답으로 완료)
- 완료 조건: Python→Java 통지 내부 API로 EXTL_API_CALL_LOG에 PDF 분석 호출이 쌓인다(검사결과지가 아닌 파일은 제외). `GET /api/admin/processing/pdf-analyses?fromYmd=&toYmd=&page=&size=`가 summary(`totCnt`·`scsCnt`·`tmotCnt`·`errCnt`)와 실패 목록(`extlApiCallLogSn`·`callRsltCd`·`failRsn`·`callDt`)을 준다. 분석 결과 내용은 주지 않는다
- 완료 조건 결과: 검증 `통과`(2026-11-05, 1회차), 사람 확인 2026-11-05. 정한 것: 통지는 기존 `POST /internal/ai/external-api-calls`(SYSC0025) 그대로, 검사결과지가 아닌 파일은 Python이 성공(SYSC0021)으로 통지해 실패에서 빠진다(새 컬럼·코드 없음). 기간은 `fromYmd`·`toYmd` 모두 선택, 호출일 양끝 포함. 계약은 `docs/api/global.md` `/admin/processing/pdf-analyses` 행
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-082-03 (프론트 연결 `features/adminProcessing/api.js` `getAdminPdfAnalyses` 검사결과지 분석 탭, 프론트 저장소에서 /start)
- 연결 남음: FN-ADM-082-03 (ai 연결 `app/checkup` PDF 분석 호출마다 SYSC0025 통지, 검사결과지 아님 판정은 SYSC0021, ai 저장소에서 /start)

## SCR-ADM-001 대시보드 · 운영 현황·처리 대기 API — 끝
- 기능: 명세 기능 ID 추가 없음, 걸치는 기능 FN-ADM-001-02·03
- 기다리는 것: 프론트 SCR-ADM-001(끝, 가짜 응답 `features/adminDashboard/api.js`)
- 완료 조건: `GET /api/admin/dashboard`(기간 무관)가 운영 현황 `totMbrCnt`·`nrmlMbrCnt`·`stopMbrCnt`·`todayJoinCnt`·`weekJoinCnt`·`totPstCnt`, 최근 가입 회원 5명 `recentMbrs`[`mbrSn`·`mbrNcnm`·`regDt`], 최근 게시글 5건 `recentPsts`[`pstSn`·`bbsCd`·`bbsNm`·`pstTtl`·`regDt`], 처리 대기 `dclrRcptCnt`(CMUC0015)·`unansInqryCnt`(CSCC0012)·`pixelInqryCnt`(그중 CSCC0006)·`charFailCnt`·`ocrFailCnt`(AIMC0004)·`notiFailCnt`(AIMC0019, 최근 24시간)·`btchFailCnt`를 준다. 처리 대기 건수는 각 목록 화면 필터 건수와 같다. 일반 회원은 403
- 완료 조건 결과: 검증 `통과`(2026-11-05, 2회차. 1회차는 게시글 수가 삭제 글을 빼 관리자 게시글 목록과 달라 실패), 사람 확인 2026-11-05. 정한 것: `admin` 패키지 `GET /api/admin/dashboard`, 회원 수는 일반 회원(USRC0004)만·가입 수는 상태 무관, 게시글은 관리자 게시글 목록 기본 조건(삭제 글 포함), 배치 실패는 마지막 실행이 실패한 배치 수, 알림 실패는 지금-24시간. 계약은 `docs/api/admin.md`
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-001-02·03 (프론트 연결 `features/adminDashboard/api.js` `getAdminDashboard` 운영 현황·처리 대기 카드, 프론트 저장소에서 /start)

## SCR-ADM-001 대시보드 · 이용 통계 API — 끝
- 기능: 명세 기능 ID 추가 없음, 걸치는 기능 FN-ADM-001-04·05
- 기다리는 것: 프론트 SCR-ADM-001(끝, 가짜 응답 `features/adminDashboard/api.js`)
- 완료 조건: `GET /api/admin/dashboard/stats?fromYmd=&toYmd=`(양끝 포함, 최대 90일)가 `daily`[`ymd`·`joinCnt`·`whdwlCnt`·`aiChatCnt`·`ocrRqstCnt`](날짜 순서대로 빠짐없이, 없는 날은 0), `pstCntByBbs`[`bbsCd`·`bbsNm`·`cnt`], `expnsCntByCtgry`[`ctgryCd`·`ctgryNm`·`cnt`], `petDstrb`[`petSeNm`·`vrtyNm`·`cnt`], `fvrtPlcs`[`plcSn`·`plcNm`·`cnt`]를 준다. 기간이 잘못되면 400
- 완료 조건 결과: 검증 `통과`(2026-11-06, 1회차), 사람 확인 2026-11-06. 정한 것: 새 `AdminDashboardStatsController`·`AdminDashboardStatsService`로 분리(기존 대시보드 테스트가 생성자·mock bean을 직접 써서). 종료일은 오늘까지, 날짜 형식 오류도 400. 가입은 일반 회원·상태 무관, AI 대화는 사용자 메시지 수(지운 대화방은 빠짐), OCR 요청은 영수증 등록 수, 게시글은 상태 무관, 지출은 지출일자·삭제 제외, 게시판·카테고리는 사용 중인 코드 전부(0 포함). 종·품종 분포(상위 20, 품종 없음은 "직접 입력")와 즐겨찾기 상위 장소(상위 10)는 기간 무관. 계약은 `docs/api/admin.md`
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-001-04·05 (프론트 연결 `features/adminDashboard/api.js` 이용 통계 그래프·표·기간 선택, 프론트 저장소에서 /start)

## SCR-MYP-010 픽셀 캐릭터 관리 · 착용 모습 대표 이미지·전체 굽기 관리자 허용·얼굴 영역 — 끝
- 기능: 명세 기능 ID 추가 없음(명세 밖 추가 요청, ai-f2 2026-11-04), 걸치는 기능 FN-MYP-010-16·13, FN-ADM-070-02
- 기다리는 것: 없음. 정본 초안은 ai 저장소 `docs/api/internal.md` 32~36행. Python 합성은 AI PR #37 병합됨
- 완료 조건: `PUT /internal/ai/characters/{pixelCharSn}/equipped-image`(multipart `image` 512×512 PNG·`itemSns`)가 지금 착용 목록과 같을 때만 대표 이미지를 저장하고 다르면 409 `EQUIPPED_ITEMS_CHANGED`, `PUT equipped-items` 때 대표 이미지가 지워지며, `GET /api/pets/{petSn}/character-image`는 저장본이 있으면 그것을 준다. 관리자 쿠키로 남의 캐릭터 시트 4개 API를 부를 수 있다. 얼굴 영역이 `(96, 32, 320, 320)`이다
- 남김: 무료 재생성 계약 FN-MYP-010-23(SCR-ADM-042 전), 신발 정리(`SCR-ADM-070 아이템 · 신발 부위 제외` 절)
- 완료 조건 결과: 검증 1회차 `실패`(2026-11-04, 추가-① 화면 확인 못 함: 검증의 공용 DB 쓰기 거부·로컬 DB에 v0.13 (1) 없음, 추가-0·②·③은 확인함), 사람이 공용 DB로 확인함(2026-11-04). 함께 정한 것: DB 기준 파일 v0.13(사람 결정), 이전 대표 이미지 파일은 디스크에 남김(`FileStore` 삭제 없음)
- 완료 조건 결과(2회차): 검증 `통과`(2026-11-04, 2회차, 로컬 DB v0.13 (1) 적용·8082에서 추가-0·①·②·③ 확인), 사람 확인 2026-11-04(공용 DB 8080). PR #149 병합. 기준 변경 목록의 `DailyHealthRecordServiceTest`는 develop 병합으로 들어온 JAJ PR #148 변경이라 세지 않음
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): 추가-② FN-ADM-070-02 (프론트 연결 SCR-ADM-070 전체 굽기 나눠 호출, 프론트 저장소에서 /start)
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-MYP-010-16 (프론트 연결 꾸미기 화면 착용 확정 뒤 Python 대표 이미지 합성 요청·이미지 다시 불러오기, 화면 SJM, 프론트 저장소에서 /start)
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): 추가-①·③ (ai 저장소 `internal.md` 32~36행 확정·`schemas.py` FACE·나눠 굽기, ai 세션 #149 병합 뒤 /start)

## SCR-AIM-011 AI 대화창 · 가계부·반려동물·커뮤니티·플레이스·FAQ 읽기 도구 표시 — 끝
- 기능: 명세 기능 ID 추가 없음(설계 `nyangmeong-ai` `docs/design/tool-catalog.md` 2-1절·8절 4번 건강 외 도메인), 걸치는 기능 FN-AIM-004-02
- 기다리는 것: 없음(Python 설명이 없는 도구는 Python이 싣지 않으므로 먼저 붙여도 지금 동작은 그대로. 도메인을 여는 시점은 ai `tool_eval` 기준)
- 완료 조건: `GET /internal/ai/tools`에 설계 2-1절 가계부·반려동물·캐릭터·커뮤니티·플레이스·고객센터(FAQ) 조회 API가 `kind: READ`로 쿼리 칸·필수·코드 값과 함께 있고, 기존 15개는 그대로다. 제외(알림·1:1 채팅)는 없다. 기동 로그에 `[AiTool] 제외`가 없다
- 완료 조건 결과: 검증 `통과`(2026-11-06, 1회차), 사람 확인 2026-11-06(도구 42개 = 건강 15 + pet 10 + community 8 + expense 6 + place 2 + support 1). 정한 것: 검색 조건 6곳에 `@ModelAttribute`(없으면 도구 목록이 칸을 오류 없이 뺀다), `YearMonth` 칸은 `string` + pattern(새 타입 이름 없음), 보유 아이템 GET이 없어 `get_pixel_character`·`list_shop_items`(`hldYn`)로 대신, `GET /api/caregiver-invitations`는 보낸 초대라 `list_sent_caregiver_invitations`. YearMonth 테스트는 기존 `AiToolCatalogControllerTest` 대신 `PetAiToolCatalogTest`에 둠(기존 기대값 유지)
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-AIM-004-02 (ai 연결 27개 도구 Python 설명 `data/tool_prompts.yaml`·스냅샷, READ 실행 경로 뒤, 설계 2-1절 held-items·받은 초대 표기 수정, LJS ai 저장소에서 /start)

## SCR-AIM-012 AI 일정 생성 확인 · 건강 쓰기 도구 표시 — 끝
- 기능: 명세 기능 ID 추가 없음(설계 `nyangmeong-ai` `docs/design/tool-catalog.md` 2-2절 건강·3-3절·8절 5번), 걸치는 기능 FN-AIM-012-05·06·07·13
- 기다리는 것: 관찰 회차 등록(`POST /observation-cycles`)은 `@NotNull MultipartFile file`이라 도구 목록이 타입 미지원으로 뺀다 — 사진 선택으로 바꿀지·이번에 뺄지·파일 칸을 지원할지(사람). 대화로 쓴 기록의 출처 코드는 `SCHDL.SCHDL_SRC_CD`만 있어 다른 테이블은 DB 변경이 필요하다(사람). 프론트 범용 카드·응답 계약(프론트·ai)은 Python 설명이 없는 도구를 싣지 않으므로 먼저 붙여도 지금 동작은 그대로
- 완료 조건: `GET /internal/ai/tools`에 일정 수정(`PATCH /{schdlSn}`)·케어 항목 수정·케어 완료 체크·건강 일지 기록·반려동물 정보 수정(`PATCH /api/pets/{petSn}`)(+ 정한 경우 관찰 회차 추가)이 `kind: CARD`로 칸·필수·규칙과 함께 있고, 그 서비스 검사 400이 `data: [{field, message}]`에 칸 이름을 담는다. 기존 READ 40개·CARD 2개는 그대로, 기동 로그에 `[AiTool] 제외`가 없다
- 완료 조건 결과: 검증 `통과`(2026-11-06, 2회차. 1회차는 종료된 관찰 항목 400에 칸 이름 없음으로 실패 뒤 수정), 도구 52개(READ 40·CARD 12), 사람 확인 2026-11-06. 관찰 회차는 파일 칸(`type: file`)으로 넣음, 출처 코드(DB 변경)는 이번 범위 밖
- 연결 남음: FN-AIM-012-05·06·07·13 (프론트 연결 쓰기 도구 범용 확인 카드: multipart·array·generated 키 채우기·지출 중복 확인 먼저, 프론트 저장소에서 /start)
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-AIM-012-05·06·07·13 (ai 연결 10개 도구 설명 `data/tool_prompts.yaml`·`file`·`array` 타입 지원, ai 저장소에서 /start)

## SCR-AIM-012 AI 일정 생성 확인 · 가계부 쓰기 도구 표시 — 끝
- 합침: 2026-11-06 사람 결정으로 `건강 쓰기 도구 표시` 절에서 함께 한다(기획은 handoff). 그 절이 끝나면 이 절도 끝
- 기능: 명세 기능 ID 추가 없음(설계 2-2절 가계부·3-3절), 걸치는 기능 FN-AIM-012-05·06·07, FN-AIM-013(영수증 저장)
- 기다리는 것: 건강 쓰기 도구 절(같은 방식으로 붙인다). 지출 등록 전 중복 확인(`/duplicate-check`)을 카드 흐름에서 어떻게 부를지(ai·LJS)
- 완료 조건: `GET /internal/ai/tools`에 지출 등록(`POST /api/expenses`)·지출 수정(`PATCH /{expndSn}`)·월 지출 한도(`PUT /api/members/me/expense-limit`)·영수증 인식 결과 저장(`POST /api/receipts/{recptSn}/save`)이 `kind: CARD`로 있고, 그 서비스 검사 400이 칸 이름을 담는다. 기동 로그에 `[AiTool] 제외`가 없다
- 완료 조건 결과: 건강 쓰기 도구 절과 함께 끝(2026-11-06). 중복 확인은 도구로 싣지 않고 React가 `draft_expense` 전에 부른다(결정 G)
- 연결 남음: FN-AIM-012-05·06·07, FN-AIM-013 (프론트·ai 연결은 건강 쓰기 도구 절과 같음)

## SCR-ADM-110 운영 설정 · 대시보드 케어 최대 노출 수 삭제 — 끝
- 기능: 명세 기능 ID 추가 없음, 걸치는 기능 FN-ADM-110-01·02
- 기다리는 것: 없음(메인 표시 제거 백엔드 PR #205 병합됨)
- 완료 조건: `GET`·`PATCH /api/admin/settings`에 `dshbdCareMaxExpsrCnt`가 없다(보내면 무시). `src`·`docs/api`에 `SYS_STNG.DSHBD_CARE_MAX_EXPSR_CNT` 참조가 없고, 기준 SQL 변경 절 `v0.14 (7)`·본문·시드가 같다. CARE_ARTCL 메인 표시 컬럼은 범위 밖(JAJ)
- 완료 조건 결과: 검증 `통과`(2026-11-10, 2회차. 1회차는 로컬 DB에 v0.14 (7) 미실행), 사람 확인 2026-11-10. 추가-1: `docs/api/issues.md` 20번 결정 정리. 공용 DB에 v0.14 (7) 실행함(2026-11-10)
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-110-01·02 (프론트 연결 관리자 운영 설정 화면, 프론트 기존 절 `SCR-ADM-110 운영 설정 · 운영 설정 API 연결`, 프론트 저장소에서 /start. 프론트에는 이 칸이 원래 없다)

## SCR-ADM-082 처리 현황 · 캐릭터 생성 현황 기간 조회 — 끝
- 기능: 명세 기능 ID 추가 없음, 걸치는 기능 FN-ADM-082-02
- 기다리는 것: 프론트 SCR-ADM-082 캐릭터 생성 현황 API 연결 추가-1(끝 2026-11-10, 필터 줄에서 `fromYmd`·`toYmd`를 이미 보냄)
- 완료 조건: `GET /api/admin/processing/character-jobs`가 `fromYmd`·`toYmd`(둘 다 선택, `YYYY-MM-DD`)를 받아 `REG_DT` 날짜 기준 양끝 포함으로 목록을 거른다. `fromYmd > toYmd`면 400 `INVALID_INPUT_VALUE`. `sttsCnts`는 기간만 따르고 `crtJobSttsCd`와는 무관(영수증 OCR summary와 같은 규칙). 응답 모양은 그대로. `docs/api/pet.md` character-jobs 행·`AdminCharacterJobSearchCond`에 기간 칸을 적는다
- 완료 조건 결과: 검증 `통과`(2026-11-10, 1회차), 사람 확인 2026-11-10. 정한 것: 건수는 새 쿼리 `selectAdminJobStatusCountsInPeriod`(기간만), 기존 `selectAdminJobStatusCounts`는 대시보드 `charFailCnt`(기간 없이 전체)용으로 남김. `docs/api/admin.md` `charFailCnt`에 기간 없는 값이라고 적음
- 연결 남음: 없음(프론트 SCR-ADM-082 캐릭터 생성 현황 API 연결 추가-1이 이미 `fromYmd`·`toYmd`를 보냄. 프론트 세션에 알리기만)

## SCR-HLT-003 토탈 케어리스트 · 메인 표시 컬럼 DB 기준 파일 정리 — 끝
- 기능: 명세 기능 ID 추가 없음, 걸치는 기능 FN-HLT-003(케어 항목). Java 코드 정리는 JAJ PR #212(병합됨 2026-11-11), 이 절은 `db/` 기준 SQL·시드만(사람 결정 2026-11-10)
- 기다리는 것: 없음(JAJ PR #212 병합됨 2026-11-11). 구현 커밋 `fce54b0`, 검증·사람 확인 남음. 2026-11-11 사람 결정으로 SCR-MAN-001 바로가기 세부 메뉴 공통코드 뒤로 미룸
- 완료 조건: 기준 SQL 본문 `CARE_ARTCL`에 `MAIN_EXPSR_YN`·`MAIN_SORT_SEQ`·체크 `CK_CARE_ARTCL_MAIN_EXPSR_YN`이 없고 `IDX_CARE_ARTCL_1`이 `(PET_SN, DEL_YN)`이라 공용 DB와 같다. 변경 절 `v0.14 (10)`이 있다. 시드 `CARE_ARTCL` INSERT에서 두 칸이 빠지고 행 수는 그대로다
- 완료 조건 결과: 검증 `통과`(2026-11-11, 1회차), 사람 확인 2026-11-11. 변경 절 번호를 (8) → (10)으로 고침(기준 데이터 파일의 SJM (8)·SCR-MAN-001 (9)와 겹침). 공용 DB `information_schema`가 본문과 같음(검증 에이전트가 읽기만 해서 확인)
- 연결 남음: 없음

## SCR-MAN-001 메인 · 바로가기 세부 메뉴 공통코드 — 끝
- 기능: 명세 기능 ID 추가 없음(프론트 요청 2026-11-11), 걸치는 기능 FN-MAN-008. `db/` 기준 데이터만, Java 수정 없음(사람 결정)
- 기다리는 것: 없음. 공용 DB 실행은 사람
- 완료 조건: 기준 데이터 v0.14에 MANG02 하위 MANC0011~0018(정렬 40~110)이 변경 절 (9)와 본문에 있고, 공용 DB 반영 뒤 `PUT /api/pets/main-shortcuts`가 그 코드를 받아 저장한다
- 완료 조건 결과: 검증 `통과`(2026-11-11, 2회차. 1회차는 공용 DB에 (9) 미실행), 사람 확인 2026-11-11. 공용 DB에 (9) 실행함(2026-11-11)
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-MAN-008 (프론트 연결 `features/dashboard/shortcutTypes.js` 가정 코드 주석 정리·실제 저장 확인, 프론트 저장소에서 /start)

## SCR-AIM-004 AI 대화 · 대화창 도구 조건 조정 — 끝
- 기능: 명세 기능 ID 추가 없음(ai-cb 요청 2026-11-11, 플레이스 변경은 YAY 확인 2026-11-11), 걸치는 기능 FN-AIM-004-02, FN-HOS-001-03~07·17
- 기다리는 것: 없음
- 완료 조건: `GET /internal/ai/tools`에 `list_care_schedules`가 없다. `GET /api/places`는 좌표 6칸 없이 `plcClsfCd`(+`keyword`)만으로 200이고 `distance`가 null이다. 좌표가 일부만 오거나, 좌표 없이 `sort=DISTANCE`가 오면 400이다. `GET /api/place-bookmarks`는 `plcClsfCd` 없이 전체 분류를 준다. 좌표·분류를 보내는 기존 요청의 응답은 그대로다
- 완료 조건 결과: 검증 `통과`(2026-11-11, 1회차, 8082에서 실제 카카오·fake 둘 다 확인), 사람 확인 2026-11-11. 정한 것: 좌표 일부만 오면 400 `data[].field`에 빠진 칸, 좌표 없이 `DISTANCE`는 400 `field`=`sort`, 좌표 없으면 카카오에 `rect`·`x`·`y`를 보내지 않음(전국 정확도순), 즐겨찾기 `plcClsfCd`는 빈 값도 전체 분류, `list_care_schedules`의 `CareScheduleSearchCond` `@AiCode`는 남김. 계약은 `docs/api/place.md`·`ai.md`·`health.md`
- 추가: 추가-1 `FakePlaceSearchClient` 좌표 없음 처리, 추가-2 `PlaceAiToolCatalogTest` required 표시, 추가-3 `PlaceControllerTest` 좌표 없이 분류만 → 서비스로 넘김
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): 걸치는 기능 FN-AIM-004-02 (ai 저장소 `tool_prompts.yaml`의 `list_places`·`list_place_bookmarks` skip 해제·스냅샷 갱신, ai-cb)

## SCR-MAN-001 메인페이지 · 새 반려동물 기본 바로가기 없애기 — 끝
- 기능: 명세 기능 ID 추가 없음(사람 요청 2026-11-12, 걸치는 기능 FN-MAN-008). `PetShortcutService.search`가 바로가기 행이 없는 반려동물에 MANC0008(종합 건강기록)을 기본으로 넣는 것을 빼고 빈 목록을 준다
- 기다리는 것: 없음(프론트 작업 2026-11-13 끝, 주석 정리만, 프론트 코드 변경 없음)
- 완료 조건: `GET /api/pets/main-shortcuts`에서 바로가기를 저장한 적 없는 반려동물이 `shrtcCds: []`로 온다. 새로 등록한 반려동물 타일이 메인에 안 생긴다. 이미 행 없이 기본값을 받던 반려동물의 종합 건강기록도 사라져도 된다(사람 결정 2026-11-12, 데이터 옮기기 없음)
- 완료 조건 결과: 검증 `통과`(2026-11-13, 1회차, 8082에서 저장 안 한 반려동물 `[]`·저장 순서·PUT 400·403·404 확인), 사람 확인 2026-11-13. `MainShortcut` enum은 쓰는 곳이 없어져 지움. 계약은 `docs/api/pet.md` GET 행
- 연결 남음: 없음

## SCR-MAN-001 메인페이지 · 바로가기 예전 기본값 설명 정리 — 끝
- 기능: 명세 기능 ID 추가 없음(검증 에이전트 지적 2026-11-13, 걸치는 기능 FN-MAN-008). 저장한 적 없는 반려동물에 종합 건강기록을 준다는 예전 설명을 Swagger summary·클래스 주석·테스트 주석에서 지운다. 동작 변경 없음
- 기다리는 것: 없음
- 완료 조건: 세 파일에 "저장한 적 없으면 종합 건강기록" 뜻의 문장이 없고 `[]`를 준다고 적혀 있다. `./gradlew build -q` 통과
- 완료 조건 결과: 검증 `통과`(2026-11-13, 1회차, 8082에서 `/v3/api-docs` summary 새 문구 확인), 사람 확인 2026-11-13. pet 패키지 `grep "종합 건강기록"` 결과 없음, `PetShortcutServiceTest` 통과
- 연결 남음: 없음

## SCR-ADM-110 운영 설정 · 거래완료 글 숨김 기준 일수 검토·검증 서버 반영 — 끝
- 기능: 명세 기능 ID 추가 없음. 걸치는 기능 FN-ADM-110-01~04
- 기다리는 것: 프론트 SCR-ADM-110 거래완료 글 숨김 기준 칸(끝 2026-11-16, 프론트 `features/setting/shared/settingFields.js`)
- 완료 조건: KSJ가 고친 global/setting의 `dlngCmptnHideCrtrDayCnt`를 담당자로서 검토한다(1~99 검증, 400 칸 오류 field 이름이 `dlngCmptnHideCrtrDayCnt`, 감사 로그 포함, 값이 null이면 7). 검증 백엔드 8081을 이 코드로 다시 띄우고 프론트 세션에 알린다
- 이미 바뀐 것: `global/setting/AdminSettingResponse.java`·`AdminSettingUpdateRequest.java`·`AdminSystemSettingService.java`·`SystemSetting.java`, `mapper/global/SystemSettingMapper.xml`, 테스트 `AdminSettingHideDaysTest`(KSJ, `13794f1`)

## SCR-ADM-070 아이템 · 굽기를 그림 참고로만 — 끝
- 기능: 명세 기능 ID 추가 없음, 걸치는 기능 FN-ADM-070-01·02·03, FN-MYP-011-01
- 기다리는 것: 없음
- 완료 조건: 굽기 지시(`BAKE_HINT`) 컬럼·요청·응답이 없어지고, 굽기 대상은 `BAKE_IMG_REF_YN='Y'` 아이템만이다. 이미 구운 착용 시트는 그대로다(사람 결정 2026-11-17)
- 완료 조건 결과: 검증 `통과`(2026-11-17, 1회차, 8082에서 목록·등록 201·bake-items·PATCH 200 확인), 사람 확인 2026-11-17. 기준 SQL v0.14 (19) `BAKE_HINT` 삭제(기존 아이템을 `Y`로 옮기지 않음, 공용 DB 실행은 사람), 굽기 대상 아이템(수정 후 `Y`)의 그림을 바꾸면 그 아이템 착용 시트를 지움, 굽기 여부만 바꾸면 그대로. ERDCloud `ITEM.BAKE_HINT` 삭제·`BAKE_IMG_REF_YN` 추가
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-070-03 (프론트 연결 관리자 아이템 수정 모달에서 굽기 대상 아이템의 그림을 바꿔 저장하면 전체 굽기 다시 시작, 프론트 저장소에서 /start)

## SCR-MYP-010 픽셀 캐릭터 관리 · 리팩토링(동작 변경 없음) — 끝
- 기능: 명세 기능 ID 추가 없음. 픽셀 캐릭터 service·domain 정리(안 쓰는 메서드, 오류 확인 중 판정, 작업 상태 이력 생성)
- 기다리는 것: 없음
- 완료 조건: API·SQL 변경 없이 `./gradlew build -q` 통과, 기존 테스트 수정 없음

## SCR-ADM-111 배치 현황 · 수동 실행 거부 정리 — 끝
- 기능: 명세 기능 ID 추가 없음, 걸치는 기능 FN-ADM-111-03
- 기다리는 것: 없음
- 완료 조건: 수동 실행 풀이 작업을 거부해도 잠금이 풀리고 실행 이력이 실행중으로 남지 않고 실패로 기록된다. `SchedulingConfig` 주석이 지금 방식(예약 등록)과 맞는다
- 완료 조건 결과: 검증 `통과`(2026-11-19, 1회차, 거부는 테스트로만 확인. 8082에서 SYSC0009 수동 실행 회귀 200·이력 성공·`runningYn` false), 사람 확인 2026-11-19. `BatchRunner.reject`가 실패 사유 "실행 스레드가 없어 시작하지 못함"으로 이력을 남기고 잠금을 푼다. `AdminBatchService` 커밋 뒤 콜백이 `TaskRejectedException`을 잡는다(응답은 그대로 200, API 계약 변경 없음)
- 연결 남음: 없음

## SCR-ADM-070 아이템 · 순서 저장 400 칸 이름 — 끝
- 기능: 명세 기능 ID 추가 없음, 걸치는 기능 FN-ADM-070-04
- 기다리는 것: 없음
- 완료 조건: `PUT /api/admin/items/order` 400 `INVALID_INPUT_VALUE`의 `data`에 틀린 칸 이름(`itemSns` 또는 `itemRegnCd`)이 실린다
- 완료 조건 결과: `AdminItemService.saveOrder`가 빠짐·중복·다른 부위면 `itemSns`, `checkRegion`이 없는 부위·신발이면 `itemRegnCd`(목록 조회·등록·수정도 같은 칸 이름). 빠진 아이템 번호는 싣지 않는다. 검증 `통과`(2026-11-19, 1회차, 8082에서 빠진 목록·신발·바른 목록 확인), 사람 확인 2026-11-19
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-070-04 (프론트 연결 관리자 아이템 순서 저장 실패 문구를 `data[0].field`로 가르기, 프론트 저장소에서 /start)

## SCR-ADM-010 회원 · 잘못 인코딩된 요청 값 400 — 끝
- 기능: 명세 기능 ID 추가 없음, 걸치는 기능 FN-ADM-010 검색(처음 발견한 곳. 고치는 곳은 `global/error`라 쿼리 문자열·폼 값을 받는 모든 API에 적용)
- 기다리는 것: 없음
- 완료 조건: UTF-8로 풀리지 않는 요청 값(예: `?q=%FF`)을 보내면 500이 아니라 400 `BAD_REQUEST`다
- 완료 조건 결과: `GlobalExceptionHandler`가 Tomcat `InvalidParameterException`을 400 `BAD_REQUEST`로 바꾼다. 검증 `통과`(1회차, 8082에서 닉네임 중복 확인·관리자 회원 목록 `?q=%FF` 400 확인), 사람 확인 2026-11-19

## SCR-ADM-001 대시보드 · 전체 게시글 수 삭제 글 제외 — 끝
- 기능: 명세 기능 ID 추가 없음, 걸치는 기능 FN-ADM-001-02·04
- 기다리는 것: 없음
- 완료 조건: `GET /api/admin/dashboard`의 `totPstCnt`·`recentPsts`와 `GET /api/admin/dashboard/stats`의 `pstCntByBbs`가 삭제(CMUC0005) 글을 빼고 정상·블라인드 글만 센다. `totPstCnt` = `GET /api/admin/posts?status=CMUC0003` + `?status=CMUC0004`의 `totalElements` 합
- 완료 조건 결과: 검증 `통과`(2026-11-19, 1회차), 사람 확인 2026-11-19. 정한 것: 매퍼는 `excludeSttsCd` 파라미터로 받고 서비스가 `PostStatus.DELETED.getCode()`를 넘긴다, 게시판별 수는 LEFT JOIN ON 조건이라 글 없는 게시판 0 유지. 남김: `AdminDashboardPostResponse` 클래스 주석의 "삭제 글 전부"는 기획 밖이라 고치지 않았다

## SCR-MAN-001 메인 · 서비스 튜토리얼 봤음 조회·저장 API — 끝
- 기능: 명세 기능 ID 추가 없음(프론트 LJS 요청 2026-11-20, 기능명세서·화면설계서에 튜토리얼 기능 ID 없음, 문서는 사람이 추가 예정)
- 기다리는 것: 없음
- 완료 조건: 신규 가입 회원은 `GET /api/members/me/tutorial`이 `tutrlViewYn=false`, `PUT` 뒤 true를 주고 PUT을 다시 불러도 200 같은 응답. 기존 회원(변경 SQL 실행 전 가입)은 처음부터 true
- 완료 조건 결과: 검증 `통과`(2026-11-20, 2회차. 1회차는 공용 DB에 컬럼이 없어 `확인 못 함 있음`, 2회차는 로컬 임시 스키마로 확인), 사람 확인 2026-11-20. 정한 것: 신규 가입 회원만 본다(MBR `TUTRL_VIEW_YN` 기본 'N', 기존 회원은 변경 SQL에서 'Y'), 저장 시점은 프론트의 모달 닫힘 전부(X·[시작해 볼게요]·바깥 클릭·ESC·[?] 다시 보기 뒤 닫기), 저장은 멱등, 필드 이름은 README 규칙대로 `tutrlViewYn`(프론트 제안 `tutorialSeenYn` 아님). DB v0.14 (26)(공용 DB 실행됨, 2026-11-20 확인). `member` 도메인(YAY)에 추가. 계약 `docs/api/member.md`
- 추가: 추가-1 DB 기준 파일 v0.15로 올림(v0.14 두 파일은 `db/archive/v0.14/`, 사람 결정 2026-11-20)
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): 새 기능(ID 없음) 조회·저장 (프론트 연결 `features/dashboard/api.js` 튜토리얼 가짜 API를 `GET·PUT /api/members/me/tutorial`로, 프론트 저장소에서 /start)

## SCR-AIM-012 AI 일정 생성 확인 · 같은 이름 반려동물 구별(종·품종) — 끝
- 기능: 명세 기능 ID 추가 없음(ai-6a 요청 2026-11-23), 걸치는 기능 FN-AIM-012-04
- 기다리는 것: 없음
- 완료 조건: `GET /internal/ai/register-context` 각 원소에 `petSeNm`(PETG01 코드 이름)·`vrtyNm`(품종 이름, 없으면 직접 입력 품종, 둘 다 없으면 null)이 실리고 기존 칸은 그대로다
- 완료 조건 결과: 검증 `통과`(2026-11-23, 2회차, 1회차는 기획 밖 `logback-spring.xml` 변경으로 실패), 사람 확인 2026-11-23(Postman: 회원 1 같은 이름 "연탄" 고양이/코리안 숏헤어·강아지/말티즈, 회원 2 직접 입력 품종 "믹스", 쿠키 없이 401). 정한 것: 종 이름은 `CommonCodeService.search("PETG01")` 맵(공통코드에 없는 코드는 null), 반려동물이 없으면 공통코드 조회 안 함, `pet.domain` 코드 enum은 쓰지 않음(다른 도메인은 service로만)
- 추가: 없음
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-AIM-012-04 (ai 저장소 `docs/api/internal.md` register-context 행·확인 카드 칩에 종·품종 표시, ai-6a. PR 번호 알림 LJS)

## SCR-AIM-013 대화창 · 검사결과지 PDF 검사 수치 저장 확인 카드 도구 — 끝
- 기능: 명세 기능 ID 추가 없음(ai-6a 요청 2026-11-23, 사람 결정 2026-11-23 대화창 PDF 첨부 허용), 걸치는 기능 FN-HLT-007-02~05(API는 JAJ, `@AiTool` 추가는 #175 일정·케어 항목과 같은 방식)
- 할 것: `InspectionValueController.create`(`POST /api/pets/{petSn}/inspection-values`)에 `@AiTool(name = "draft_inspection_values", domain = "health", kind = AiToolKind.CARD)`. `GET /internal/ai/tools` 본문 칸 규칙: `ckupRcdSn`(long, 필수), `values`(array, 필수, minItems 1) 항목 `inspArtclCd`(code HLTG12, 최대 8)·`inspArtclDrctInptNm`(최대 40)·`rsltNvl`(decimal, 필수, 0 이상, 정수 7자리·소수 2)·`unitNm`(필수, 최대 20)·`refLlmtNvl`·`refUplmtNvl`(decimal, 0 이상, 소수 2)·`memoCn`(최대 200). "코드·직접입력명 중 하나 필수"는 rules로 표현되면 넣는다. 400 `INVALID_INPUT_VALUE` data에 `values[0].rsltNvl` 꼴 칸 이름(서비스 검증 포함)
- 바꾸지 않는 것: 저장 동작(이미 있는 항목 제외·삭제된 항목 복구), 요청 DTO 모양
- 확인한 것: `list_checkups`(`GET /api/pets/{petSn}/checkups`) `CheckupSummary`에 `ckupYmd`(null 가능)·`hsptlNm`이 있다(`docs/api/health.md`)
- 기다리는 것: 없음
- 완료 조건: 도구 목록에 `draft_inspection_values`가 위 칸 규칙으로 실린다. 잘못된 행을 보내면 400 data에 `values[i].<칸>`이 실린다
- 완료 조건 결과: 검증 `통과`(2026-11-23, 1회차), 사람 확인 2026-11-23(테스트 3종 12건 재실행 통과). 정한 것: 행 안 "코드·직접입력명 중 하나 필수"는 rules로 싣지 못해(카탈로그 rules는 본문 맨 위 칸만) 서비스 400 `values[i].inspArtclCd`로 알림, 행 DTO `@DecimalMin("0")` → `@Min(0)`(도구 목록에 `min: 0`, 400 문구만 바뀜), 하한 > 상한이면 두 칸, 수정(PATCH) 경로는 그대로. 기존 테스트 `HealthAiToolCatalogTest` CARD 7→8 기대값 변경(사람 승인). 계약 `docs/api/ai.md`·`docs/api/health.md`
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): 걸치는 기능 FN-HLT-007-02~05 (ai 저장소 `data/tools.snapshot.json` 갱신·`draft_inspection_values` 카드 연결, ai-6a, ai 세션. 병합되면 ai 세션에 알림)

## SCR-AIM-013 대화창 · 피부 사진 분석 지속 관찰 저장 확인 카드 도구 — 끝
- 기능: 명세 기능 ID 추가 없음(ai-23 요청 2026-11-24, 사람 결정 2026-11-24 새 테이블 없이 지속 관찰에 저장), 걸치는 기능 FN-HLT-002-20~25·32(API는 JAJ, `@AiTool` 추가는 #293과 같은 방식)
- 할 것: `ObservationController.createItem`에 `@AiTool draft_observation_item`(CARD), `obsrvRegnCd` `@AiCode("HLTG16")`
- 기다리는 것: 없음
- 완료 조건: 도구 목록에 `draft_observation_item`이 multipart·칸 규칙으로 실린다. 저장 동작은 그대로
- 추가: 추가-1 `HealthCardAiToolCatalogTest` CARD 목록 기대값 7→8(사람 승인 2026-11-24)
- 완료 조건 결과: 검증 `통과`(2026-11-24, 1회차), 사람 확인 2026-11-24. 기존 테스트 `HealthAiToolCatalogTest` CARD 8→9·전체 20→21 기대값 변경(사람 승인). 저장 동작·DTO 모양·DB 변경 없음
- 연결 남음: 걸치는 기능 FN-HLT-002-20~25·32 (ai 저장소 스냅샷 갱신·피부 분석 뒤 `draft_observation_item`·`draft_observation_cycle` 확인 카드, ai-23, ai 세션)

## SCR-AIM-012 AI 일정 생성 확인 · 건강 등록·종료 카드 — 끝
- 기능: 명세 기능 ID 추가 없음(사이트 기능 전체 표 프론트 `docs/ai-coverage.md` health 쓰기 카드 후보 중 6개, 사람 2026-11-27 "다른 도메인 쓰기 카드 해도 괜찮아"), 걸치는 기능 FN-AIM-012-05·06·07·13
- 기다리는 것: 없음(Python 설명이 없는 도구는 Python이 싣지 않으므로 먼저 붙여도 지금 동작은 그대로. 설명·tool_eval은 ai 세션). health 담당 JAJ에게 알린다(DTO 표시·서비스 400 칸 이름만, 동작 변화 없음)
- 완료 조건: `GET /internal/ai/tools`에 새 CARD 6개(검진기록 직접 등록·처방약 추가·기타검사 입력·반복 예방 등록·관찰 종료·투약 오늘 마지막 1회 취소)가 칸·필수·코드·규칙과 함께 실리고, 등록 경로 서비스 검사 400이 `data: [{field, message}]`에 칸 이름을 담는다. 기존 도구 정의는 그대로, 기동 로그에 `[AiTool] 제외`가 없다
- 완료 조건 결과: 검증 `통과`(2026-11-27, 1회차), 사람 확인 2026-11-27(`GET /internal/ai/tools` 200·도구 104개, 새 6개 칸·코드·규칙, 등록 400 `data[0].field`). 정한 것: 검진기록 등록 400 칸 이름은 직접 등록만(영수증 저장은 `pets[i]…`라 비움), 기존 테스트 2개 도구 수 기대값 변경(HealthAiToolCatalogTest 38→44·HealthCardAiToolCatalogTest CARD 15→17). 계약은 `docs/api/ai.md`
- 추가: 없음
- 연결 남음: FN-AIM-012-05·06·07·13 (ai 저장소 `tool_prompts.yaml` 6개 설명·확인 말·스냅샷·`tool_eval`, ai 세션)
- 연결 남음: FN-AIM-012-05·06·07·13 (프론트 연결 대화창 확인 카드로 새 6개 실행 확인(본문 없는 POST·DELETE 포함), 프론트 저장소에서 /start)

## SCR-AIM-012 AI 일정 생성 확인 · 반려동물 쓰기 카드 — 끝
- 기능: 명세 기능 ID 추가 없음(사이트 기능 전체 표 프론트 `docs/ai-coverage.md` pet 쓰기 카드 후보 12개 중 8개, 사람 2026-11-27 "다른 도메인 쓰기 카드 해도 괜찮아"), 걸치는 기능 FN-AIM-012-05·06·07·13
- 할 것: `@AiTool` CARD 8개(domain pet). `draft_pet`(반려동물 등록)·`set_representative_pet`(대표 지정, 본문 없는 POST)·`draft_caregiver_invitation`(초대 발송)·`accept_caregiver_invitation`(수락, `petSns` 목록)·`reject_caregiver_invitation`·`cancel_caregiver_invitation`(본문 없는 POST)·`draft_equipped_items`(착용 저장 PUT)·`draft_item_purchase`(구매, `idmptDmndId` `@AiGenerated`)
- 붙이지 않는 것: 반려동물 삭제·공동양육 해제·취소한 초대 삭제(앞 차수에서 뺌), 메인 바로가기 저장(본문이 최상위 배열이라 도구 목록이 싣지 못함)
- 기다리는 것: 없음(Python 설명이 없는 도구는 Python이 싣지 않으므로 먼저 붙여도 지금 동작은 그대로. 설명·tool_eval은 ai 세션). pet 담당 SJM에게 알린다(DTO 표시·서비스 400 칸 이름만, 동작 변화 없음)
- 완료 조건: `GET /internal/ai/tools`에 새 CARD 8개가 칸·필수·코드·규칙과 함께 실리고, 초대 수락 서비스 검사 400이 `data: [{field: "petSns"}]`를 담는다. 기존 도구 정의는 그대로, 기동 로그에 `[AiTool] 제외`가 없다
- 완료 조건 결과: 검증 `통과`(2026-11-27, 잠금 해제 뒤 1회차. 앞선 1회차는 기존 `PetCardAiToolCatalogTest`를 덮어써 실패, 사람이 잠금 해제 후 되돌리고 새 테스트는 `PetWriteCardAiToolCatalogTest`로), 사람 확인 2026-11-27(`GET /internal/ai/tools` 112개·새 8개 칸·코드·규칙, 수락 400 `data[0].field`=petSns). 정한 것: 번호 목록 칸 `List<Long>`·`List<Integer>`는 `array`+`itemType`(문자열 값 목록은 코드 값 모양을 정하기 전이라 여전히 뺀다), 기존 테스트 1개 도구 수 기대값 변경(PetAiToolCatalogTest 14→22). 계약은 `docs/api/ai.md`
- 추가: 추가-1 도구 목록 번호 목록 칸 지원(`Param.itemType`, 사람 2026-11-27 B안)
- 연결 남음: FN-AIM-012-05·06·07·13 (ai 저장소 `tool_prompts.yaml` 8개 설명·확인 말·스냅샷·`tool_eval`, 새 칸 모양 `array`+`itemType` 처리, ai 세션)
- 연결 남음: FN-AIM-012-05·06·07·13 (프론트 연결 대화창 확인 카드로 새 8개 실행 확인(본문 없는 POST·번호 목록 칸 포함), 프론트 저장소에서 /start)

## SCR-AIM-012 AI 일정 생성 확인 · 플레이스 즐겨찾기 저장 카드 — 끝
- 기능: 명세 기능 ID 추가 없음(사이트 기능 전체 표 프론트 `docs/ai-coverage.md` place 쓰기 카드 후보 1개, 사람 2026-11-27 "다른 도메인 쓰기 카드 해도 괜찮아"), 걸치는 기능 FN-AIM-012-05·06·07·13
- 할 것: `@AiTool` CARD 1개(domain place). `draft_place_bookmark`(장소 즐겨찾기 저장, 본문 `plcSn`)
- 붙이지 않는 것: 고객센터 1:1 문의 작성·수정·삭제(실제 문의가 접수되는 일이라 AI로 하지 않는다, 사람 2026-11-27)
- 기다리는 것: 없음(Python 설명이 없는 도구는 Python이 싣지 않으므로 먼저 붙여도 지금 동작은 그대로. 설명·tool_eval은 ai 세션). place 담당 YAY에게 알린다(컨트롤러 표시만, 동작 변화 없음)
- 완료 조건: `GET /internal/ai/tools`에 새 CARD `draft_place_bookmark`가 POST /api/place-bookmarks, 칸 `plcSn` long 필수와 함께 실린다. 기존 도구 정의는 그대로, 기동 로그에 `[AiTool] 제외`가 없다
- 완료 조건 결과: 검증 `통과`(2026-11-27, 1회차), 사람 확인 2026-11-27(테스트 2개 통과, 도구 113개). 정한 것: 고객센터 1:1 문의 쓰기 3개는 뺌(사람 2026-11-27), 기존 테스트 1개 도구 수 기대값 변경(PlaceAiToolCatalogTest 3→4). 계약은 `docs/api/ai.md`
- 추가: 없음
- 연결 남음: FN-AIM-012-05·06·07·13 (ai 저장소 `tool_prompts.yaml` `draft_place_bookmark` 설명·확인 말·스냅샷·`tool_eval`, ai 세션)
- 연결 남음: FN-AIM-012-05·06·07·13 (프론트 연결 대화창 확인 카드로 `draft_place_bookmark` 실행 확인, 프론트 저장소에서 /start)

## SCR-AIM-012 AI 일정 생성 확인 · 회원 닉네임·회원정보 수정 카드 — 끝
- 기능: 명세 기능 ID 추가 없음(사이트 기능 전체 표 프론트 `docs/ai-coverage.md` member 쓰기 카드 후보 2개, 사람 2026-11-27), 걸치는 기능 FN-AIM-012-05·06·07·13
- 할 것: `@AiTool` CARD 2개(domain member). `draft_member_nickname_update`(닉네임 변경, 본문 `mbrNcnm`)·`draft_member_profile_update`(프로필 사진 변경 multipart, `mblTelno`는 `@AiExclude`)
- 기다리는 것: 없음(Python 설명이 없는 도구는 싣지 않아 지금 동작은 그대로). member 담당 YAY, 회원정보 수정 담당 SJM에게 알린다
- 완료 조건: `GET /internal/ai/tools`에 두 CARD가 칸과 함께 실린다(`mblTelno` 없음), 사진·기본 이미지 동시 400에 칸 이름, 기동 로그에 `[AiTool] 제외`가 없다
- 완료 조건 결과: 검증 `통과`(2026-11-27, 1회차), 사람 확인 2026-11-27(테스트 2개 통과, 도구 115개). 정한 것: 휴대전화번호 `mblTelno`는 `@AiExclude`(외부 AI에 보내지 않음, 기획 추천 그대로), 사진·되돌리기 동시 400은 코드 `BAD_REQUEST` 그대로 칸 이름만 추가, 기존 테스트 기대값 변경 없음. 계약은 `docs/api/ai.md`·`docs/api/member.md`
- 추가: 없음
- 연결 남음: FN-AIM-012-05·06·07·13 (ai 저장소 `tool_prompts.yaml` 두 도구 설명·확인 말·스냅샷·`tool_eval`, ai 세션)
- 연결 남음: FN-AIM-012-05·06·07·13 (프론트 연결 대화창 확인 카드로 두 도구 실행, 프로필 사진은 사진 선택, 프론트 저장소에서 /start)

## SCR-AIM-012 AI 일정 생성 확인 · 도구 목록 소수 최소·최대값 — 끝
- 기능: 명세 기능 ID 추가 없음(핸드오프 "선택: 도구 목록이 `@DecimalMin`을 싣지 않는다"), 걸치는 기능 FN-AIM-012-05·06·07·13
- 할 것: `AiToolCatalogService`가 `@DecimalMin`·`@DecimalMax`를 `min`·`max`에 싣는다(값이 정수일 때만, `inclusive = false`이거나 소수면 싣지 않는다)
- 기다리는 것: 없음(칸 모양은 그대로, 값만 늘어남)
- 완료 조건: `GET /internal/ai/tools`에서 `draft_inspection_value_update.rsltNvl.min` 0, `draft_pet`·`draft_pet_update` 몸무게 칸 `max` 200, `list_places` 위도·경도 칸 `min`·`max` ±90·±180. 다른 도구 정의는 그대로, 기동 로그에 `[AiTool] 제외`가 없다
- 완료 조건 결과: 검증 `통과`(2026-11-27, 1회차), 사람 확인 2026-11-27(테스트 3개 통과, 도구 115개). 정한 것: 소수 경계값·`inclusive = false`는 싣지 않음, 기존 테스트 기대값 변경 없음. 계약은 `docs/api/ai.md`
- 추가: 없음
- 연결 남음: FN-AIM-012-05·06·07·13 (ai 저장소 `tools.snapshot.json` 갱신, `structureVersion` 바뀜, ai 세션)

## SCR-AIM-012 AI 일정 생성 확인 · 도구 목록 enum 칸·알림 설정 저장 카드 — 끝
- 기능: 명세 기능 ID 추가 없음(AI 매니저 대응 범위 다음, 사람 2026-11-27 "3번으로"), 걸치는 기능 FN-AIM-012-05·06·07·13
- 기다리는 것: 없음(Python 설명이 없는 도구는 싣지 않아 지금 동작은 그대로. 새 칸 모양 `values`는 백엔드가 먼저 정하고 ai 세션에 알린다)
- 할 것:
  - 도구 목록 enum 칸: Java enum 칸 → `type: string` + `values`(enum 상수 이름 목록, 선언 순서). `List<enum>` → `array` + `itemType: string` + `values`. `Param` 끝에 `values` 추가(값이 없으면 싣지 않아 기존 도구 모양·해시 그대로). `List<String>`은 여전히 뺀다. 바꿀 파일: `global/aitool/AiToolResponse.java`, `global/aitool/AiToolCatalogService.java`. 완료 조건: `명령:` `./gradlew build -q` 종료 코드 0, 새 테스트 `AiToolCatalogEnumParamTest`(enum 칸·enum 목록 칸·`List<String>` 도구 제외)
  - 알림 설정 저장 CARD `draft_notification_settings`(domain notification, `PUT /api/members/me/notification-settings`, 본문 8칸 모두 필수, `leadTimes`는 `array`+`itemType: string`+`values` TODAY·D1·D3·D7). 바꿀 파일: `notification/controller/NotificationSettingController.java`(`@AiTool`만), `notification/service/NotificationService.java`(케어 일정 ON인데 `leadTimes` 빈 400에 `data[0].field`=leadTimes, 오류 코드 그대로). 완료 조건: `화면:` 8082 `GET /internal/ai/tools`에 새 CARD와 `leadTimes` 칸이 실리고 기동 로그에 `[AiTool] 제외`가 없다, PUT에 `careSchdlNotiRcptnYn`=true·`leadTimes`=[]이면 400 `data[0].field`=leadTimes. `명령:` 새 테스트 `NotificationSettingAiToolCatalogTest`(기존 `NotificationAiToolCatalogTest`는 그대로 둔다), 서비스 400 칸 이름 테스트
  - 계약: `docs/api/ai.md` Param 절에 `values`, 145줄 "문자열 값 목록" 문장, 알림 CARD 2→3개, "알림 설정 저장은 도구가 아니다" 문장 지움. 31줄 `GET /internal/ai/tools` 설명에 enum 칸
  - 기존 도구 수를 세는 테스트(`AiToolCatalogControllerTest` 등)가 새 도구 때문에 깨지면 기대값만 바꾸고 사람 승인을 받는다
- 완료 조건: 위 둘
- 새 의존성: 없음
- 완료 조건 결과: 검증 `통과`(2026-11-27, 1회차, 8082 도구 123개·`[AiTool] 제외` 없음·PUT 400 `data[0].field`=leadTimes), 사람 확인 2026-11-27(테스트로만 확인하는 `AiToolCatalogEnumParamTest` 5개·`NotificationSettingLeadTimeFieldTest` 1개 통과). 정한 것: 칸 모양 `values`(enum 상수 이름, 선언 순서)는 백엔드가 먼저 정함, `List<String>`은 여전히 뺌, 기존 테스트 변경 없음. 계약은 `docs/api/ai.md` Param 절·알림 CARD 3개
- 추가: 없음
- 연결 남음: FN-AIM-012-05·06·07·13 (ai 세션: Param 파서에 `values`, `tool_prompts.yaml` `draft_notification_settings` 설명·확인 말·스냅샷·`tool_eval`, LJS)
- 연결 남음: FN-AIM-012-05·06·07·13 (프론트 연결 범용 확인 카드에서 `values` 칸 선택 표시·알림 설정 저장 카드 실행 확인, 프론트 저장소에서 /start)

## SCR-AIM-012 AI 일정 생성 확인 · 반려동물 삭제·연동 해제·초대 삭제 카드 — 끝
- 기능: 명세 기능 ID 추가 없음(사이트 기능 전체 표 3번 "아직 정하지 않음" 7개를 모두 붙이기로 함, 사람 2026-11-27 "3번도 전부 하자"), 걸치는 기능 FN-AIM-012-05·06·07·13
- 기다리는 것: 없음(Python 설명이 없는 도구는 싣지 않아 지금 동작은 그대로. 설명·tool_eval은 ai 세션)
- 할 것: `@AiTool` CARD 3개(domain pet). `DELETE /api/pets/{petSn}`(PetController), `DELETE /api/pets/{petSn}/caregivers/{brupRelSn}`(PetController), `DELETE /api/caregiver-invitations/{jntBrupInvtnSn}`(CaregiverInvitationController). 되돌리기 어려운 일이라 확인 카드로만. pet 담당 SJM에게 알린다
- 완료 조건: `GET /internal/ai/tools`에 세 CARD가 경로 칸과 함께 실린다, 기동 로그에 `[AiTool] 제외`가 없다
- 완료 조건 결과: 검증 `통과`(2026-11-27, 1회차), 사람 확인 2026-11-27(테스트 2개 통과, 도구 118개). 정한 것: 이름 `delete_pet`·`unlink_caregiver`·`delete_caregiver_invitation`(DELETE 경로 칸만, 서비스·DTO 변경 없음), 기존 테스트 1개 도구 수 기대값 변경(PetAiToolCatalogTest 22→25). 계약은 `docs/api/ai.md`
- 추가: 없음
- 연결 남음: FN-AIM-012-05·06·07·13 (ai 저장소 `tool_prompts.yaml` 세 도구 설명·확인 말(삭제 결과 경고)·스냅샷·`tool_eval`, ai 세션)
- 연결 남음: FN-AIM-012-05·06·07·13 (프론트 연결 대화창 확인 카드로 본문 없는 DELETE 세 개 실행 확인, 프론트 저장소에서 /start)

## SCR-AIM-012 AI 일정 생성 확인 · 튜토리얼 봤음 저장 카드 — 끝
- 기능: 명세 기능 ID 추가 없음(사이트 기능 전체 표 3번 "아직 정하지 않음" 7개를 모두 붙이기로 함, 사람 2026-11-27 "3번도 전부 하자"), 걸치는 기능 FN-AIM-012-05·06·07·13
- 기다리는 것: 없음(Python 설명이 없는 도구는 싣지 않아 지금 동작은 그대로. 설명·tool_eval은 ai 세션)
- 할 것: `@AiTool` CARD 1개(domain member). `PUT /api/members/me/tutorial`(MemberController)
- 완료 조건: `GET /internal/ai/tools`에 CARD가 실린다, 기동 로그에 `[AiTool] 제외`가 없다
- 완료 조건 결과: 검증 `통과`(2026-11-27, 1회차, 도구 119개), 사람 확인 2026-11-27(MemberCardAiToolCatalogTest 통과). 정한 것: 이름 `mark_service_tutorial_viewed`(PUT 본문 없음·칸 없음·멱등, 서비스·DTO 변경 없음). 계약은 `docs/api/ai.md` 회원 CARD 3개
- 추가: 없음
- 연결 남음: FN-AIM-012-05·06·07·13 (ai 저장소 `tool_prompts.yaml` `mark_service_tutorial_viewed` 설명·확인 말·스냅샷·`tool_eval`, ai 세션)

## SCR-AIM-012 AI 일정 생성 확인 · 케어 캘린더 일정 목록 읽기 도구 — 끝
- 기능: 명세 기능 ID 추가 없음(사이트 기능 전체 표 3번 "아직 정하지 않음" 7개를 모두 붙이기로 함, 사람 2026-11-27 "3번도 전부 하자"), 걸치는 기능 FN-AIM-012-05·06·07·13
- 기다리는 것: 없음(Python 설명이 없는 도구는 싣지 않아 지금 동작은 그대로. 설명·tool_eval은 ai 세션)
- 할 것: 붙이지 않음(2026-11-27 기획 승인). `GET /api/pets/{petSn}/care-schedules`는 `list_my_care_schedules`(`GET /api/care-schedules`, `petSns=1`로 한 마리도 읽음)와 조건·정렬·응답이 같다. `docs/api/health.md`·`docs/api/ai.md`의 "1마리 주소는 AI 도구가 아니다(2026-11-11)" 그대로. 코드 변경 없음, JAJ에게 알릴 것 없음
- 완료 조건: `./gradlew build -q` 종료 코드 0(코드 변경 없음)
- 연결 남음: 없음(기능 ID 추가 없음) (프론트 연결 `docs/ai-coverage.md` 1마리 일정 목록 GET을 `EXCLUDES` 뺌으로, 프론트 저장소에서 /start)

## SCR-AIM-012 AI 일정 생성 확인 · 가계부 중복 확인·영수증 저장 전 확인·영수증 직접 입력 검진 등록 도구 — 끝
- 기능: 명세 기능 ID 추가 없음(사이트 기능 전체 표 3번 "아직 정하지 않음" 7개를 모두 붙이기로 함, 사람 2026-11-27 "3번도 전부 하자"), 걸치는 기능 FN-AIM-012-05·06·07·13
- 기다리는 것: 없음(Python 설명이 없는 도구는 싣지 않아 지금 동작은 그대로. 설명·tool_eval은 ai 세션)
- 할 것: `@AiTool` 3개(domain expense). `POST /api/expenses/duplicate-check`(ExpenseController), `POST /api/receipts/{recptSn}/save-check`·`POST /api/receipts/{recptSn}/checkups`(ReceiptSaveController). 두 확인은 저장하지 않는 검사라 READ로 둘지 기획 때 정한다. 가계부 담당 SJM에게 알린다
- 완료 조건: `GET /internal/ai/tools`에 세 도구가 칸과 함께 실린다, 기동 로그에 `[AiTool] 제외`가 없다
- 완료 조건 결과: 검증 `통과`(2026-11-27, 1회차, 도구 122개), 사람 확인 2026-11-27(테스트 3개 통과). 정한 것: 두 확인은 저장하지 않아 READ(`check_expense_duplicates`·`check_receipt_save`), 직접 입력 검진은 CARD `draft_receipt_checkup`(`ReceiptCheckupCreateRequest`에 `@AiGenerated`·`@AiCode("HLTG01")`), `docs/api/ai.md`의 "영수증 직접 입력 검진기록은 도구가 아니다" 문구 삭제, 기존 테스트 2개 기대값 변경(ExpenseAiToolCatalogTest 9→10·READ 6→7, ExpenseCardAiToolCatalogTest CARD 5→6)
- 추가: 없음
- 연결 남음: FN-AIM-012-05·13 (ai 저장소 `tool_prompts.yaml` 세 도구 설명·확인 말·스냅샷·`tool_eval`, ai 세션)

## SCR-AIM-012 AI 일정 생성 확인 · 멀티모달 GET 관찰 사진 — 끝
- 기능: 명세 기능 ID 추가 없음(핸드오프 "AI 매니저 대응 범위 다음" 멀티모달 GET 7개 중 관찰 사진부터, 사람 2026-11-27 "1번 ㄱㄱ"), 걸치는 기능 FN-AIM-012-05·13, FN-HLT-002-20~25
- 기다리는 것: 없음(Python 설명이 없는 도구는 싣지 않아 지금 동작은 그대로. 새 칸 `response`는 백엔드가 먼저 정하고 ai 세션에 알린다. ai image 블록은 ai 세션)
- 완료 조건: `GET /internal/ai/tools`에 READ `get_observation_photo`가 `response: "file"`과 함께 실리고, 기존 도구 정의는 그대로(`response`는 파일을 돌려주는 도구에만 싣는다), 기동 로그에 `[AiTool] 제외`가 없다
- 결과 (2026-12-01): 검증 통과(1회차), 사람 확인. `AiToolResponse.response`(`ResponseEntity<byte[]>` 반환만 `file`), `get_observation_photo` READ, 새 `AiToolCatalogFileResponseTest`, `HealthAiToolCatalogTest` READ 14→15. 추가-1: ai 세션에 계약·할 일 메시지(수신 확인)
- 연결 남음: FN-AIM-012-05·13·FN-HLT-002-20~25 (ai 실행기 image 블록·`tool_prompts.yaml` 설명·스냅샷·tool_eval, LJS ai)

## SCR-AIM-012 AI 일정 생성 확인 · 받은 공동양육 초대 읽기 도구·라우팅 플레이스 행 — 끝
- 기능: 명세 기능 ID 추가 없음(AI 매니저 쓰기 카드 후속 — ai 핸드오프 "새 도구 싣기 후속 ①"·"백엔드 기준 데이터"), 걸치는 기능 FN-AIM-012-19(공동양육 초대 수락·거절 카드), FN-MYP-005-05~08, FN-AIM-004-01·09(라우팅 매핑표)
- 요청: LJS(2026-12-01, 문서 최신화 뒤 남은 백엔드 1·2번)
- 기다리는 것: 없음
- 완료 조건: `/start` 기획의 완료 조건을 따른다.
- 결과 (2026-12-01): 검증 통과(2회차 — 1회차는 변경 절 (3) UPDATE를 PRRT_SEQ로 찾아 공용 DB 0건, 화면 ID·화면 이름으로 고침), 사람 확인. 테스트는 기존 파일을 건드리지 않고 새 `CaregiverInvitationReceivedServiceTest`
- 연결 남음: B-01 (ai 저장소 `list_received_caregiver_invitations` 설명·스냅샷·tool_eval T135, LJS ai)
- 연결 남음: B-02 (공용 DB 변경 절 v0.15 (3) 실행, 사람 / ai `data/routes.snapshot.json` 갱신, LJS ai)

## SCR-AIM-012 AI 일정 생성 확인 · 멀티모달 GET 나머지 파일 6개 — 끝
- 기능: 명세 기능 ID 추가 없음(핸드오프 "멀티모달 GET 7개" 중 관찰 사진 다음 6개), 걸치는 기능 FN-AIM-012-05·13
- 요청: ai-95(2026-12-01, PDF는 (b) 실패로 돌림 — 사람 결정)
- 기다리는 것: 없음
- 완료 조건: `GET /internal/ai/tools`에 파일 GET 6개가 `response: "file"`과 함께 실리고 기존 도구 정의는 그대로, 기동 로그에 `[AiTool] 제외`가 없다
- 결과 (2026-12-01): 검증 통과(1회차), 사람 확인. 컨트롤러 6개에 `@AiTool` 한 줄, 기존 테스트 기대값 변경(Health READ 15→16·Expense READ 7→8·전체 12→13·Pet READ 14→16·전체 26→28·FileResponse 도구 3→4, Support에 검사 추가), `docs/api/ai.md`
- 연결 남음: M-01~06 (ai `tool_prompts.yaml` 설명·스냅샷, LJS ai)

## 제외
- FN-COM-002-01·03·04·05·06·07·08·10·12·13·14·16·17·18·19·20·21·22·23: 화면만 있다(서버 동작 없음)
- FN-COM-002-11: 채팅 안 읽은 수 API는 KSJ(채팅, 마일스톤 담당 표 COM-009)
- FN-COM-003-02·03·04·06·08·09: 화면만 있다(복귀 파라미터·랜딩 이동은 프론트)
- FN-COM-003-05: 로그인 처리는 YAY(로그인·로그아웃 API). 복귀 이동은 화면만
- FN-COM-003-10: AI 대화창 세션은 Python AI 서버와 프론트(이 저장소 아님)
- FN-COM-004-01·15·16: 화면만 있다
- FN-COM-004-14: 채팅방을 보는 동안 거래 알림을 만들지 않는 판단은 알림을 발행하는 채팅 쪽 KSJ
- FN-COM-005-01·03·04·05·06·08·10: 화면만 있다
- FN-COM-005-07: 로그아웃 API는 YAY(`POST /auth/logout`)
- FN-COM-005-09: AI 대화 이력은 Python AI 서버(이 저장소 아님)
- FN-COM-006-01~09: 화면만 있다(GNB 2차 메뉴)
- FN-COM-007-01~07: 화면만 있다(AI 새 창 런처)
- FN-COM-008-01·15·17·18·21: 화면만 있다
- FN-COM-009-01~20: 채팅 모달 API는 KSJ(마일스톤 담당 표 COM-009)
- FN-AIM-011-01~06·17·18·20: 화면만 있다(새 창, 사이드바, 창 종료·세션 공유는 프론트와 Python 미들웨어)
- FN-AIM-011-15·16: AI 컨텍스트 범위·개인 데이터 비전달은 Python AI 서버(이 저장소 아님)
- FN-AIM-001-01~06, FN-AIM-002-01~11, FN-AIM-004-01~13, FN-AIM-005-01~07: AI매니저 대화 API는 Python AI 서버(이 저장소 아님, 마일스톤 담당 표 LJS 줄)
- FN-AIM-012-01~03·05~07·09~12·15~18: AI매니저 대화의 일정 생성 확인은 Python AI 서버(이 저장소 아님, 04·08은 내부 API만 LJS)
- FN-AIM-012-13·14: 일정 저장은 JAJ(`health` 일정 등록 재사용, 마일스톤 담당 표 AIM-012-13·14)
- FN-AIM-006-08: SNS 가입 이메일 확보는 YAY(가입), 발송 쪽 서버 동작 없음
- FN-AIM-008-01: 진입 버튼과 등록 방법 선택은 JAJ(FN-HLT-002-33)
- FN-AIM-008-08: 직접 입력은 JAJ의 검진기록 등록·수정 모달
- FN-AIM-009-05·06·14·15·25: 화면만 있다(행 추가·삭제, 점선 표기, 다시 촬영, 저장 안내)
- FN-AIM-010-02·03: 화면만 있다(실패 안내, 재촬영 전환)
- FN-AIM-010-04: 직접 입력은 JAJ의 검진기록 등록·수정 모달(FN-HLT-002-26~31)
- FN-MYP-001-02~05: 마이페이지 홈은 SJM(캐릭터 얼굴인 001-01만 LJS)
- FN-MYP-002-01·03~08: 반려동물 프로필은 SJM(캐릭터 얼굴인 002-02만 LJS)
- FN-MYP-003-01~07, FN-MYP-004-01~04, FN-MYP-005-01~08, FN-MYP-006-01~05: 반려동물·공동양육은 SJM
- FN-MYP-010-05: 대표 반려동물 지정은 SJM(마일스톤 담당 표 "MYP-010, 05 제외")
- FN-MYP-010-15·22: 화면만 있다(상점 열기, 0마리 안내)
- FN-MYP-011-01·04: 화면만 있다(임시 착용 미리보기, 담은 목록)
- FN-MYP-020-01~10: 포인트·케어미션은 SJM
- FN-MYP-030-01~21, FN-MYP-031-01~06: 가계부는 SJM
- FN-MYP-040-01~12: 회원정보 수정은 SJM
- FN-AIM-013-01·02·03·05·07: 대화창 화면과 Python AI 서버(첨부 버튼·분기·반려동물 되묻기·결과 카드·실패 안내). 파일 검증과 결과 데이터는 SCR-AIM-008 `POST /receipts` 그대로
- FN-AIM-013-09: 요약 메시지 작성은 Python AI 서버, 저장은 SCR-AIM-011 대화 저장 내부 API 그대로
- FN-HLT-002-01·05·06·09~33, FN-HLT-003-01·12·13·21~24·29~40, FN-HLT-005-01~05·11~15, FN-HLT-007-01~06, FN-HLT-011-01~10: 건강기록은 JAJ(영수증 결과 확인인 002-34~46만 LJS)
- FN-ADM-060-01~05: 장소 화면은 사람 결정 2026-11-04로 없앴다(사용자 장소는 카카오 로컬 검색을 바로 쓴다. 프론트 메뉴·`docs/routes.md` 행 삭제). 기능명세서·화면설계서에서 빼는 것은 문서 담당이 DMS에서 한다

## 대조
- 공통레이아웃: 명세 117 = 마일스톤 35 + 제외 82
- AI매니저: 명세 138 = 마일스톤 63 + 제외 75
- 마이페이지: 명세 112 = 마일스톤 23 + 제외 89
- AI매니저 v0.10 SCR-AIM-013(v0.9 신설): 명세 9 = 마일스톤 3 + 제외 6
- 건강기록: 명세 86 = 마일스톤 13 + 제외 73
- 관리자: 명세 135 = 마일스톤 123 + 제외 12 (FN-ADM-100-01~04 공통코드 화면, 2026-11-01 사람 결정: 코드 변경이 드물어 SQL로 처리 / FN-ADM-023-07·050-04·073-01, 2026-10-30 결정, 구현 계획 B-3·B-4·B-5 / FN-ADM-060-01~05 장소 화면, 2026-11-04 사람 결정). 기능명세서 v0.4 사본 기준, DMS 업로드 전

## SCR-AIM-012 AI 일정 생성 확인 · 도구 목록 내부 API — 끝
- 기능: 명세 기능 ID 추가 없음(설계 `nyangmeong-ai` `docs/design/tool-catalog.md` 8절 2번, 8절 0번 기능 ID 추가 전. ai-50 요청 2026-11-05), 걸치는 기능 FN-AIM-012-05·06·07·13
- 기다리는 것: 없음(ai 저장소 8절 1번은 가짜 Java 응답으로 진행 중)
- 완료 조건: 쿠키 없이 `GET /internal/ai/tools`가 200으로 `version`·`structureVersion`·`tools`를 주고, `tools`에 `draft_schedule`(`POST /api/pets/{petSn}/care-schedules`)·`draft_care_item`(`POST /api/pets/{petSn}/care-items`)이 `kind: CARD`로 칸·필수·조건부 규칙·공통코드 값과 함께 있다
- 완료 조건 결과: 검증 `통과`(2026-11-05, 1회차), 사람 확인 2026-11-05(Postman: 쿠키 없이 `GET /internal/ai/tools` 200·두 도구 응답, 등록 API 두 개의 빈 본문 400 칸이 도구 목록 `required`와 같음). 정한 것: 어노테이션·수집·API는 `global/aitool`(health 2층이 붙이므로 ai 3층에 두지 않음), 400 오류 모양은 기존 `data: [{field, message}]` 유지, 칸 type에 `datetime`, `@Min`·`@Max` → `min`·`max`, 응답은 `ApiResponse`로 감쌈·도구 이름순, 해시는 `TokenHashUtil`(SHA-256), 열린 경로는 `SecurityPathProperties` 기본값과 `.example`(설정 방식 유지). 계약은 `docs/api/ai.md`
- 추가: 추가-1 로컬 `application.properties`(git 제외) 열린 경로에 `/api/auth/sns-login`·`/internal/ai/tools`
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): 걸치는 기능 FN-AIM-012-05·06·07·13 (ai 저장소 가짜 응답 `data/tools.snapshot.json` → 실제 `GET /internal/ai/tools`, ai `docs/api/internal.md` 행 확정, 설계 8절 3번, ai 세션)

## SCR-AIM-012 AI 일정 생성 확인 · 서비스 검사 오류 칸 이름 — 끝
- 기능: 명세 기능 ID 추가 없음(ai 저장소 `docs/design/tool-catalog.md` 3-3절 "오류에 필드 이름", 2026-11-05 사람 결정으로 분리), 걸치는 기능 FN-AIM-012-05·06·07·13
- 기다리는 것: 없음
- 완료 조건: 서비스 검사로 나는 400 `INVALID_INPUT_VALUE`도 `data: [{field, message}]`에 칸 이름을 담는다. 정기관리 케어 항목 등록에 `careCycleCd` 없이 보내면 `data[0].field`가 `careCycleCd`다
- 완료 조건 결과: 검증 `통과`(2026-11-06, 1회차), 사람 확인 2026-11-06(Postman: 일정 등록 칸 빠짐 400 `data[0].field`). 정한 것: `message`는 `ErrorCode` 문구, 칸 없는 예외는 `data` 없이 그대로, 범위는 AI 도구가 붙은 일정·케어 항목 서비스만(다른 `INVALID_INPUT_VALUE`는 그대로), 테스트는 서비스 테스트에(컨트롤러 테스트는 서비스를 목으로 바꿔 칸을 확인 못 함)
- 추가: 없음

## SCR-AIM-012 AI 일정 생성 확인 · 가계부 검사 오류 칸 이름 — 끝
- 기능: 명세 기능 ID 추가 없음(ai `docs/design/tool-catalog.md` 3-3절, 2026-11-06 사람 결정), 걸치는 기능 FN-AIM-012-05·06·07·13, FN-AIM-004-02
- 기다리는 것: 없음
- 완료 조건: 가계부 도구 경로의 서비스 검사 400 `INVALID_INPUT_VALUE`가 `data: [{field, message}]`에 칸 이름을 담는다. `GET /api/expenses/statistics?yearMonth=2099-01`이 400 `data[0].field`=`yearMonth`다
- 완료 조건 결과: 검증 `통과`(2026-11-09, 1회차), 사람 확인 2026-11-09. 정한 것: 칸은 `petSn`·`common`(함께 거름), `expndClsfCd`, `yearMonth`(빈 값·형식·미래 달), `get_receipt`의 `petSn`, 영수증 저장 `pets[i].schdlSn`(저장 상태 변경 전 검사, `CheckupService.isMovableSchedule` 공개). 업로드 `ReceiptService.create`·검진 직접 등록 `schdlSn`·`pets[i].ckupTypeCd`(DTO `@Pattern`)는 그대로
- 추가: 없음
- 연결 남음: 걸치는 기능 FN-AIM-012-05·06·07·13, FN-AIM-004-02 (ai-50에 칸 이름 범위 알림, LJS)

## SCR-AIM-011 AI 대화창 · 건강 읽기 도구 표시 — 끝
- 기능: 명세 기능 ID 추가 없음(설계 `nyangmeong-ai` `docs/design/tool-catalog.md` 8절 4번 건강 도메인, 8절 0번 기능 ID 추가 전), 걸치는 기능 FN-AIM-004-02
- 기다리는 것: 없음(8절 3번 연결은 ai 저장소에서 따로. Python 설명이 없는 도구는 Python이 싣지 않으므로 먼저 붙여도 지금 동작은 그대로)
- 완료 조건: `GET /internal/ai/tools`에 건강 조회 API 13개가 `kind: READ`로 쿼리 칸(검색 조건·페이지)·필수·코드 값과 함께 있고, 기존 `draft_schedule`·`draft_care_item`은 그대로다. 기동 로그에 `[AiTool] 제외`가 없다
- 완료 조건 결과: 검증 `통과`(2026-11-06, 1회차), 사람 확인 2026-11-06(Postman: 쿠키 없이 `GET /internal/ai/tools` 200·도구 15개, 카드 2개는 바뀌기 전과 같음, 기동·첫 호출 뒤 `[AiTool] 제외` 없음). 정한 것: 경로 변수와 같은 이름의 검색 조건 필드는 뺌(서비스가 덮어씀), `PageQuery`는 `page`·`size`(max 50)만, 읽기 결과 자르기는 Java 기존 상한 그대로·나머지 Python 요약, 기존 테스트 `search_fake` 기대값 변경(사람 결정, 별도 커밋). 계약은 `docs/api/ai.md`
- 추가: 없음
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): 걸치는 기능 FN-AIM-004-02 (ai 저장소 ① READ 실행 경로 → ② `data/tool_prompts.yaml` 13개 설명·스냅샷 갱신, ai 세션)

## SCR-MYP-011 아이템 상점 모달 · 픽셀 아이템 그림 참고 굽기 내부 API — 끝
- 기능: 명세 기능 ID 추가 없음(ai 저장소 설계 `docs/design/pixel-character-engine.md` 9절, 사람 결정 2026-11-11 "굽기에 상점 그림을 둘째 그림으로"), 걸치는 기능 FN-MYP-011-01, FN-ADM-070-02
- 기다리는 것: 없음. AI 서버 마일스톤 "SCR-MYP-011 아이템 굽기 · 픽셀 아이템 그림을 참고로 굽기 — 대기"가 이 작업을 기다린다
- 완료 조건: 그림 참고로 등록한 아이템(`bakeHint` 없음, `bakeImgRefYn` true)이 `GET /internal/ai/characters/bake-items`에 `bakeImgRefYn: true`·`atchFileSn`과 함께 나오고, `GET /internal/ai/items/{itemSn}/bake-image`가 그 그림 바이트를 준다. 기존 아이템은 `bakeImgRefYn: false`로 늘어난 칸 말고 그대로다. 굽기 지시도 그림 참고도 없는 아이템은 목록에 없고 `bake-image`·착용 시트 저장이 404 `ITEM_NOT_FOUND`다. DB 기준 SQL v0.14 (11) `ITEM.BAKE_IMG_REF_YN`
- 완료 조건 결과: 검증 `통과`(2026-11-12, 3회차. 1회차는 서버가 바뀌기 전 코드, 2회차는 공용 DB에 그림 참고 아이템이 없어 실측 못 함 — 둘 다 코드 수정 없음), 사람 확인 2026-11-12(공용 DB 8080). 정한 것: 판별 컬럼 `ITEM.BAKE_IMG_REF_YN`(기존 아이템 'N'), 그림은 새 내부 API `GET /internal/ai/items/{itemSn}/bake-image`(회원·관리자 쿠키, 저장된 형식 그대로 응답), 그림 참고 아이템의 `bakeHint`는 선택, `bakeImgRefYn`을 바꿔도 이미 구운 착용 시트는 지우지 않음(다시 굽기 범위 밖). 기존 테스트 `AdminItemServiceTest` 생성자 호출 6곳에 `null` 인자 추가(사람 승인, 기대값 그대로). 확인용 아이템 47·48은 공용 DB에서 지움(첨부 4531·4532 기록은 남음)
- 추가: 없음
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-070-02 (프론트 연결 관리자 아이템 등록·수정 화면 "그림 참고 굽기" 칸, 프론트 저장소에서 /start)
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-MYP-011-01 (ai 연결 `docs/api/internal.md` bake-items 행·새 `bake-image` 행과 그림 참고 굽기 구현, LJS ai 저장소에서 /start)

## SCR-MYP-010 픽셀 캐릭터 관리 · 파일 저장 경로 재구성 — 끝
- 기능: 명세 기능 ID 추가 없음(공통 모듈 정리, 2026-11-12 설계·2026-11-13 기획 대화). 저장 경로를 회원 > 도메인 > 용도로 바꾸고(공개·비공개 접두어 없음), 열람 범위는 코드(`FileCategory`)가 정한다. 공지·뉴스·아이템은 `assets/`
- 완료 조건: 새로 올린 파일의 `ATCH_FILE.PHYS_STRG_PATH`가 `{회원번호}/{도메인}/…`(반려동물 파일은 주양육자 번호), `assets/{item|notice|news}/…`를 따르고 기존 파일은 그대로 열린다. `GET /api/files/{atchFileSn}`은 로그인해야 열리고 도메인 API 전용 파일(채팅·문의·영수증·검진·관찰·시트)은 404 `FILE_NOT_FOUND`다. 로그인 없이 열리는 파일 주소가 없다
- 완료 조건 결과: 검증 `확인 못 함 있음`(2026-11-13, 1회차, 연결 남음만), 사람 확인 2026-11-13(8080). 정한 것: 공개·비공개 접두어 없음, 로그인 없이 여는 파일 없음, 공통 주소 `/api/files/{atchFileSn}`, 예전 `/api/files/public/{atchFileSn}`은 프론트가 옮길 때까지 같은 동작(로그인 필요), `assets` 안은 `item`·`notice`·`news`, 아이템 URL 유지. 기존 테스트 17개는 새 `store` 시그니처·`PetService` 목 인자·`loadShared` 기대로 바꿈(사람 승인, 기대값 그대로). 로컬 `application.properties`의 permit-all에서 `/api/files/public/**`를 사람이 뺌
- 추가: 없음
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): 파일 저장 경로 재구성 (프론트 연결 이미지 URL `/api/files/public/{번호}` → `/api/files/{번호}`, 공통 파일 이미지 컴포넌트·관리자 공지 편집기·뉴스 등록·사용자 공지·뉴스 화면, 프론트 저장소에서 /start)

## SCR-MYP-011 아이템 상점 모달 · 포인트·연동 양육자 가짜 연결 — 끝
- 기능: 명세 기능 ID 추가 없음(연결 남음 정리, 2026-11-13 대화). 걸치는 기능 FN-MYP-011-05 구매(포인트 차감), FN-AIM-006-01·02·20 사전 알림 수신자(화면은 SCR-AIM-006)
- 기다리는 것: 없음. SJM의 `PointService.use`·`getHldPnt`, `PetService.searchCaregiverMbrSns`가 이미 있다
- 완료 조건: 아이템 구매가 실제 보유 포인트를 깎고 `PNT_GNLGR`에 구매 원장(`ITEM_PURCHASE`)을 남긴다. 상점 목록의 보유 포인트가 실제 값이다. 09:00 사전 알림이 주양육자와 연동 중 공동양육자에게 간다. `PointFake`·`CaregiverFake`가 없다
- 완료 조건 결과: 검증 `통과`(2026-11-13, 1회차), 사람 확인 2026-11-13(8080). 정한 것: 구매 원장 메모 `아이템 구매 · {이름들}`(1000자에서 자름), `PointService`·`PetService`는 고치지 않음. 이미 쓴 `idmptDmndId`로 다른 아이템을 사면 포인트 없이 아이템이 생기는 문제는 사람이 직접 확인·수정하기로 범위 밖으로 뺌. 기존 테스트 4개는 목 인자만 실제 서비스로 바꿈(사람 승인, 기대값 그대로)
- 추가: 없음

## SCR-MYP-011 아이템 상점 모달 · 구매 멱등키 재사용 막기 — 끝
- 기능: 명세 기능 ID 추가 없음(버그 수정, 2026-11-13 대화). 걸치는 기능 FN-MYP-011-05 구매
- 기다리는 것: 없음. `PointService`는 SJM 코드라 PR 전에 알린다
- 완료 조건: 이미 원장에 있는 `idmptDmndId`로 내용(회원·거래 종류·금액·메모)이 다른 구매를 보내면 409 `IDEMPOTENCY_KEY_REUSED`이고 포인트·보유 아이템이 그대로다. 같은 내용으로 다시 보내면 지금처럼 한 번만 차감한다. 미션·검진 적립은 그대로
- 완료 조건 결과: 검증 `통과`(2026-11-13, 2회차. 1회차는 새 조회를 `resultType`으로 받아 늘 null → 같은 키 다른 아이템이 500, `resultMap`으로 고침), 사람 확인 2026-11-13(8080). 정한 것: 같은 키·같은 내용이면 지금처럼 건너뜀, 적립(미션·검진)은 손대지 않음, 동시 두 요청은 범위 밖(원장 유니크 키로 전체 롤백). 기존 테스트 1개는 목만 새 조회로 바꿈(사람 승인, 기대값 그대로)
- 추가: 없음
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-MYP-011-05 (프론트 연결 `features/pet/character/ItemShopModal.jsx` `IDEMPOTENCY_KEY_REUSED` 처리, 프론트 저장소에서 /start)

## SCR-MYP-010 픽셀 캐릭터 관리 · 예전 공용 파일 주소 삭제 — 끝
- 기능: 명세 기능 ID 추가 없음(파일 저장 경로 재구성의 후속). 프론트가 공용 파일 이미지 주소를 `/api/files/{atchFileSn}`로 옮겨(프론트 PR #383, develop 병합 확인 2026-11-16) 예전 주소 `GET /api/files/public/{atchFileSn}`을 지운다
- 완료 조건: 로그인해서 `GET /api/files/public/{번호}`를 부르면 404 `NOT_FOUND`, `GET /api/files/{번호}`는 그대로 200·비로그인 401·전용 파일 404 `FILE_NOT_FOUND`
- 완료 조건 결과: 검증 `통과`(2026-11-16, 1회차), 사람 확인 2026-11-16(8080). `FileControllerTest`의 예전 주소 검사 삭제·404 검사 추가는 사람 승인(없앤 기능의 검사). 검증 중 8082 서버가 기본 프로필로 떠 공용 DB 회원 1 프로필 사진이 바뀌었고 사람이 되돌린다
- 추가: 없음
- 연결 남음: 없음

## SCR-MYP-010 픽셀 캐릭터 관리 · 무료 재생성 Python 연결 — 끝
- 기능: 명세 기능 ID 추가 없음. FN-MYP-010-23 무료 재생성, FN-ADM-042-07(화면은 SCR-ADM-042)
- 기다리는 것: 없음. Python 재생성 API와 원본 사진 보내기는 ai 저장소, 관리자 화면 호출은 프론트 저장소
- 완료 조건: 가짜 생성기(`CharacterCreationWorker`·`CharacterGenerator`·`FakeCharacterGenerator`·`app.character.generator`) 삭제, 무료 재생성이 regen-start·original-photo·success/failure로 동작
- 완료 조건 결과: 검증 `통과`(2026-11-16, 2회차. 1회차는 공용 DB 정상 흐름 확인 못 함으로 실패, 사람이 확인용 데이터 생성 허용), 사람 확인 2026-11-16. 기존 테스트 변경(가짜 생성기·`start`·`complete`·Worker 테스트 삭제, 나머지 시그니처)은 사람 확인. 기획의 `CharacterRegenStartResponse`는 필드가 같은 `CharacterJobResponse`를 그대로 씀. 검증 서버 기동 때 새 시간 초과 규칙이 공용 DB의 오래된 REQUESTED 작업 44건(2026-09~10월)을 `CHARACTER_TIMEOUT`으로 실패 처리함
- 추가: 추가-1 무료 재생성 멱등 ID `REGEN-{직전 작업 번호}`(동시 다시 처리 409 `PIXEL_CHARACTER_CREATING`), 검증 통과
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-ADM-042-07 (프론트 연결 관리자 1:1 문의 상세 캐릭터 오류 처리 뒤 Python `POST /ai/admin/characters/jobs/{regenJobSn}/regenerate` 호출·재생성 상태(`regenJobSttsCd`) 표시·실패 때 다시 처리 버튼, 프론트 저장소에서 /start)
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-MYP-010-23 (ai 연결 첫 생성 success에 `photo` 파트 보내기, ai 저장소에서 /start. 재생성 입구 regenerate·regen-start·original-photo 호출은 ai-39가 구현함)

## SCR-ADM-110 운영 설정 · 거래완료 숨김 일수 검토 — 끝
- 기능: FN-ADM-110-01 설정 조회, FN-ADM-110-02 설정 수정(KSJ 13794f1이 `community.dlngCmptnHideCrtrDayCnt`를 넣음, `global/setting` 담당 LJS 검토. frontend-07 요청, 사람 합의 2026-11-16)
- 함께 만드는 것: 없음
- 기다리는 것: 없음
- 완료 조건: `PATCH /api/admin/settings`가 `dlngCmptnHideCrtrDayCnt` 0·100을 400 `data[0].field`=`dlngCmptnHideCrtrDayCnt`로 막고 1·99는 받는다. 바뀐 값이 감사 로그에 남고, 값이 없으면 7이다
- 완료 조건 결과: 검증 `통과`(2026-11-16, 1회차), 사람 확인 2026-11-16. 코드 수정 없음, `AdminSystemSettingControllerTest` 경계값 테스트 2개 추가
- 연결 남음: 없음(프론트 입력칸은 handoff/KSJ.md·milestones/KSJ.md의 연결 남음 그대로)

## SCR-ADM-081 키워드 사전 · 관리자·내부 키워드 사전 API 삭제 — 끝
- 기능: 명세 기능 ID 추가 없음(frontend-07 요청, 사람 결정 2026-11-16), 걸치는 기능 FN-ADM-081-01·02·03
- 함께 만드는 것: 없음
- 기다리는 것: 없음(프론트 화면 삭제는 따로, 순서 의존 없음)
- 완료 조건: `/api/admin/ai/keywords`·`/internal/ai/keywords` 코드와 `docs/api/ai.md` 행·DTO 절이 없어지고, `KWRD_DICT`를 쓰는 커뮤니티 뉴스 키워드(`/api/admin/news/keywords`)와 라우팅 매핑표(`/api/admin/ai/routes`)는 그대로 동작한다
- 완료 조건 결과: 검증 `통과`(2026-11-16, 1회차), 사람 확인 2026-11-16. 정한 것: AIMC0037·0038 공통코드와 그 `KWRD_DICT` 행은 DB에 남김(추천안대로, `db/` SQL 변경 없음). 기능명세서·화면설계서 반영은 사람
- 연결 남음: 없음(프론트 화면 삭제는 프론트 저장소가 따로 진행)

## SCR-ADM-051 약관 · 버전 이력 종류 키 누락 400 코드 맞추기 — 끝
- 기능: 명세 기능 ID 추가 없음(핸드오프 판단 필요 항목, 사람 결정 2026-11-16: B 코드를 고친다), 걸치는 기능 FN-ADM-051-03
- 함께 만드는 것: 없음
- 기다리는 것: 없음
- 완료 조건: `GET /api/admin/terms/history`에 `trmsFixIdntfKey`가 없거나 공백이면 400 `INVALID_INPUT_VALUE`(문서 `docs/api/member.md` 그대로), 키가 있으면 기존처럼 이력 목록
- 완료 조건 결과: 검증 `통과`(2026-11-16, 1회차), 사람 확인 2026-11-16. 컨트롤러 `@RequestParam(required = false)`, 새 `AdminTermsControllerTest` 4건. `docs/api/member.md` 변경 없음
- 연결 남음: 없음

## SCR-ADM-050 펫뉴스 · 썸네일 파일 번호 검사 — 끝
- 기능: 명세 기능 ID 추가 없음(핸드오프 "남김" 항목, 사람 결정 2026-11-17: 뉴스 썸네일 검사만, `byte[]` 상한 검사는 하지 않는다), 걸치는 기능 FN-ADM-050-02
- 함께 만드는 것: 없음
- 기다리는 것: 없음
- 완료 조건: `POST /api/admin/news`·`PATCH /api/admin/news/{newsSn}`의 `atchFileSn`이 사용 중인 뉴스 썸네일 파일(`assets/news/` 또는 기존 `public/`)이 아니면 400 `INVALID_INPUT_VALUE`, 맞으면 기존처럼 등록·수정
- 완료 조건 결과: 검증 `통과`(2026-11-17, 1회차, 8082에서 없는 번호·프로필·새 경로 커뮤니티 사진 400, 업로드 번호 201·200, 없는 기사 404 확인), 사람 확인 2026-11-17. 새 `FileStoreRequireStoredTest`·`AdminNewsThumbnailTest`, `docs/api/community.md` 두 행 400 조건 추가. 기존 `public/` 파일은 통과(옛 커뮤니티 사진도 받음, 공개 파일 이동 때 뺀다)
- 연결 남음: 없음

## SCR-COM-004 알림 드롭다운 · 모두 읽음 — 끝
- 기능: 명세 기능 ID 추가 없음(프론트 요청·사람 요청 2026-11-17, FN-COM-004에 "모두 읽음" 기능 ID 추가는 사람이 DMS에서), 걸치는 기능 FN-COM-004-02·05·06·12
- 함께 만드는 것: 없음
- 기다리는 것: 없음. 열린 질문(사람 결정): 헤더 목록 5건 제한을 두고 [전체 보기] 화면을 만들지, 제한을 늘릴지(API에는 영향 적음)
- 완료 조건: `POST /api/notifications/read-all`(로그인 회원 본인, 제안 계약, 기획에서 확정)이 탭과 상관없이 읽지 않았고 숨김 기준(`NOTI_HIDE_CRTR_DAY_CNT`) 안에 있는 내 인앱 알림 전부의 `PRSL_DT`를 지금 시각으로 바꾸고, 0건이어도 성공한다. 그 뒤 미읽음 개수가 0
- 완료 조건 결과: 검증 `통과`(2026-11-17, 1회차, 8082에서 회원 93 미읽음 7건 → `{count:7}` → 미읽음 0 → 다시 `{count:0}`, 숨김 미읽음·남의 알림 그대로, 비로그인 401), 사람 확인 2026-11-17. 응답 `NotificationReadAllResponse(int count)`, 새 기능 ID FN-COM-004-17은 DMS 추가 전(사람)
- 연결 끝(2026-11-24 프론트·ai develop에서 확인): FN-COM-004-17 (프론트 연결 헤더 알림 드롭다운 "모두 읽음" 버튼, 프론트 저장소에서 /start. 프론트 마일스톤 절 있음)

## SCR-MYP-010 픽셀 캐릭터 관리 · 기본 캐릭터 도트 그림 — 끝
- 기능: 명세 기능 ID 추가 없음(프론트 frontend-7b 요청·사람 승인 2026-11-19: 네모 임시 그림을 없애고 도트 그림으로), 걸치는 기능 FN-MYP-010-03·12·23
- 함께 만드는 것: 없음
- 기다리는 것: 없음
- 완료 조건: 캐릭터가 없거나 오류 확인 중인 강아지·고양이에게 `GET /api/pets/{petSn}/character-image`가 `?part=full`이면 도트 전신 512×512, `?part=face`면 도트 얼굴 256×256 PNG를 200으로 준다
- 완료 조건 결과: 검증 `통과`(2026-11-19, 1회차, 8082에서 회원 13의 반려동물 43(캐릭터 없는 강아지)·44(오류 확인 중 강아지)·40(캐릭터 없는 고양이) full·face 200, 받은 그림이 새 파일과 같음, `part=bad` 400), 사람 확인 2026-11-19. `resources/character/default-*.png`를 프론트 `default-character-*-full.png`로 교체(1안). 코드·`docs/api/pet.md`는 그대로
- 연결 남음: 없음(프론트 할 일 없음)

## SCR-COM-004 알림 드롭다운 · 목록 더 불러오기 — 끝
- 기능: 명세 기능 ID 추가 없음(사람 결정 2026-11-19: 헤더 목록 5건 제한을 없애고 목록 끝에서 더 불러오기. 알림함 전체 페이지는 두지 않음, FN-COM-004-16 그대로), 걸치는 기능 FN-COM-004-04·05·12·15
- 함께 만드는 것: 없음
- 기다리는 것: 없음
- 완료 조건: `GET /api/notifications?tab=&page=&size=`가 `PageResponse<NotificationSummary>`(기본 5건, 최대 50)를 돌려주고, 안 읽음 우선·최신순 정렬과 탭 필터, 7일 숨김이 페이지를 넘겨도 이어진다. 마지막 페이지는 `hasNext` false
- 완료 조건 결과: 검증 `통과`(2026-11-19, 1회차, 8082에서 회원 23 7건 1쪽 5건·hasNext true·2쪽 2건·false, 회원 6 38건 8쪽 겹침 없음·안 읽음 우선, tab=CARE 3건, 숨김 제외, 0건 회원 빈 목록, size=100→50, page=0→1쪽, tab=BAD 400), 사람 확인 2026-11-19. `docs/api/notification.md` 행 변경, 테스트 3개 새 계약으로 고침
- 연결 끝: FN-COM-004-05 (프론트 연결 헤더 알림 드롭다운 목록 더 불러오기, 프론트 병합 2026-11-19)

## SCR-ADM-030 신고 처리 · SQL 경계 로컬 DB 확인(테스트 부족 3건) — 끝
- 기능: 명세 기능 ID 추가 없음, 걸치는 기능 FN-MYP-010(캐릭터 생성 시간 초과)·FN-ADM-030-07·FN-ADM-013(탈퇴 회원 목록)
- 기다리는 것: 없음
- 완료 조건: 캐릭터 작업 시간 초과 조회, 자동 블라인드·자동 삭제 판별, 탈퇴 회원 보관 기간 조건이 로컬 MySQL 임시 스키마에서 경계 행을 기대대로 넣고 뺀다. 다시 돌릴 수 있는 SQL과 결과는 `docs/sql-check/20261120-sql-boundary.md`에 남긴다. Java 코드 변경 없음
- 완료 조건 결과: 검증 `통과`(2026-11-20, 1회차. 앞선 기획은 결과를 기준 파일에만 남기게 해 검증 1회차 실패, 루프를 버리고 다시 기획), 사람 확인 2026-11-20(실행은 AI, 사람이 결과 확인). 세 조건 모두 기대대로, 틀린 동작 없음. 정한 것: DB에 붙는 자동 테스트 대신 다시 돌릴 SQL을 `docs/sql-check/`에 남긴다, 탈퇴 보관 일수는 서비스가 넘기는 `SYS_STNG` 기본 30(서비스 테스트의 45 아님), 같은 시각 경계는 연산자로 기록(자동 삭제 댓글 같은 초만 행으로 확인)

## SCR-ADM-042 1:1 문의 · 펫돌봄 분쟁 작성자 매칭 목록 — 끝
- 기능: 명세 기능 ID 추가 없음, 걸치는 기능 FN-ADM-042-08 펫돌봄 분쟁 연결·FN-ADM-022-01 펫돌봄 모집글 목록 (위 `## SCR-ADM-042 1:1 문의 — 끝` 절의 「연결 남음: FN-ADM-042-08」을 푼다)
- 기다리는 것: 없음
- 완료 조건: `GET /api/admin/care-matches?mbrSn=`이 그 회원이 보호자(모집글 작성자)이거나 매칭 상대(채팅방 `CTPT_MBR_SN`)인 모집글만 준다. `mbrSn`이 없으면 지금과 같다
- 완료 조건 결과: 검증 `통과`(2026-11-24, 1회차), 사람 확인 2026-11-24. 정한 것: 정상 글만(블라인드 글은 넣지 않음), 응답에 역할 칸 없음(행 `mbrSn`으로 보호자·돌보미 구분), 채팅만 한 회원은 넣지 않음, 없는 회원은 빈 목록, 0 이하 400. DB 변경 없음
- 연결 남음: FN-ADM-042-08 (프론트 연결 관리자 1:1 문의 상세 `features/adminInquiry` 「분쟁」 문의 작성자 옆 「펫돌봄 매칭 보기」 → `features/adminCommunity` 펫돌봄 목록 `?mbrSn=`·보호자/돌보미 표시, 프론트 저장소에서 /start)

## SCR-AIM-011 AI 대화창 (대화 요약 저장 내부 API) — 끝
- 기능: 명세 기능 ID 없음. ai 세션 요청(2026-11-24, nyangmeong-ai-1a): 긴 대화의 앞부분 요약을 방마다 하나 저장하고 대화 상세에 실어 준다. 정본 초안 ai `docs/api/internal.md` "Python → Java"의 GET·PUT …/summary 행
- 함께 만드는 것: 테이블 `AI_CNVRS_SMRY`(v0.15 변경 절), `AiConversationService`·`FieldCryptoService` 재사용
- 기다리는 것: 없음(ai 저장소 Python 구현은 끝, 가짜 Java로 테스트 통과)
- 완료 조건: `PUT /internal/ai/conversations/{aiCnvrsRoomSn}/summary`가 행이 없으면 넣고, 새 경계선이 더 클 때만 요약·경계선을 한 SQL 문으로 바꾸고 200. 남의·없는 방 404 `NOT_FOUND`. `GET …/{aiCnvrsRoomSn}`에 `smryCn`·`smryEndMsgSeq`(없으면 null). 방 삭제·회원 파기 때 요약 행도 지워짐
- 연결 남음: 기능 ID 없음 (ai 저장소가 실제 Java PUT …/summary·GET 상세 요약 필드를 부르는 확인과 ai `docs/api/internal.md` 초안 행 확정, ai 세션)

## SCR-AIM-012 AI 일정 생성 확인 · 대화창 수정·삭제 도구 — 끝
- 기능: 명세 기능 ID 추가 없음(대조 수 그대로). ai 세션 요청(2026-11-25, ai-ce): ai tool-catalog.md 2-3절 "삭제는 navigate만"을 바꿔 회원 데이터 수정·삭제를 대화창 확인 카드로
- 할 것: `@AiTool` 17개(모두 CARD, domain health·expense·place). 수정 6: `draft_daily_health_record_update`·`draft_checkup_update`·`draft_prescription_update`·`draft_etc_inspection_update`·`draft_inspection_value_update`(refRange 중첩 skip 허용)·`draft_observation_cycle_update`(multipart, clearFields skip 허용). 삭제 11: `delete_schedule`·`delete_care_item`·`cancel_care_completion`·`delete_daily_health_record`·`delete_checkup`·`delete_prescription`·`delete_etc_inspection`·`delete_observation_cycle`·`delete_repeat_prevention`·`delete_expense`·`delete_place_bookmark`. 이름은 ai `data/tool_prompts.yaml` 키와 짝이라 그대로
- 함께 할 것: 일지·검진·처방·기타검사·검사 수치·관찰·반복 예방·지출·즐겨찾기 서비스 검사 400에 칸 이름 담기(ai tool-catalog.md 3-3절, PR #175 `CareScheduleService` 방식)
- 붙이지 않는 것: 반려동물 삭제, 지출 전체 삭제, 공동양육 해제·초대 삭제, 회원정보·비밀번호·닉네임, 검사 수치 묶음 삭제, 검진 첨부, 커뮤니티 계열(다음 차수), 관리자·내부
- 기다리는 것: 없음(ai 쪽은 스냅샷·가짜 도구 목록으로 구현 중)
- 완료 조건: `GET /internal/ai/tools`에 17개가 CARD로 실리고, 경로 칸만 있는 삭제 도구도 정상으로 실린다. 위 서비스 검사 400에 칸 이름이 실린다
- 완료 조건 결과: 검증 `통과`(2026-11-25, 1회차), 사람 확인 2026-11-25(Postman: `GET /internal/ai/tools` 71개·새 17개 CARD, 8080 재기동 뒤). 정한 것: 칸 제외 어노테이션 `@AiExclude`(지원 안 하는 칸이 있으면 도구 전체가 빠지던 것을 그 칸만 빼게, `refRange`·`clearFields`), 수정 DTO 코드 칸 `@AiCode` 4개, 400 칸 이름은 수정 경로만(삭제 경로는 서비스 400 없음, 처방 일괄 저장 행은 그대로). 기존 도구 목록 테스트 5개 기대값 변경(기획 승인)
- 추가: 없음
- 연결 남음: 대화창 수정·삭제 카드 (ai 세션 ai-ce에 PR 번호·`@AiExclude`·칸 이름 범위 알림, `data/tools.snapshot.json` 갱신은 ai 세션)
- 연결 남음: 대화창 수정·삭제 카드 (프론트 연결 대화창 범용 확인 카드가 본문 없는 DELETE call을 실행하는지, 프론트 저장소에서 /start)

## SCR-SEED 시연용 시드 데이터 재구성 (1차: 생성기·주인공·시연 화면) — 끝
- 기능: 명세 기능 ID 없음(공용 DB 시연 데이터). 생성기(`src/seed`) 되살리기·고치기, 업무 데이터만 골라 비우기(기준값·장소·뉴스·관리자 기록·테스트 계정·백업 테이블·사람이 쓴 공지 1·FAQ 51은 남김, 아이템 전부 비움), 주인공(회원 1)과 반려동물 3마리 3개월치, 남긴 회원 6·93·201~216 엑스트라 데이터
- 기다리는 것: 없음
- 완료 조건: 공용 DB 덤프를 넣은 로컬 DB에서 `seedClean` → `seedData` 뒤 남기는 행 수 그대로, 회원 1 로그인으로 메인·건강·가계부·커뮤니티·알림·문의 API가 빈 아닌 목록, 생성기가 만든 `ATCH_FILE`·사진 테이블 행 0

## SCR-SEED 시연용 시드 데이터 재구성 (2차: 엑스트라·관리자) — 끝
- 기능: 명세 기능 ID 없음. 새 회원으로 엑스트라 50명 이상을 실제 사용자처럼(사람 2026-11-26): 회원마다 반려동물·지역·활동량(자주 씀·가끔·눈팅·휴면)·가입일이 서로 맞고, 닉네임·글·댓글은 사람이 쓴 말투로("회원23"·"시드용" 같은 티 나는 값 없음, 사진 없이 글만), 커뮤니티 양은 그 활동량에서 나온 만큼, 관리자 화면용(신고·자동 블라인드·자동 삭제, 정지·탈퇴 회원, 답변 대기 문의, 대시보드 통계)
- 기다리는 것: 1차
- 완료 조건: 관리자 목록 API(회원·신고·문의·대시보드)가 빈 아닌 목록, 자동 블라인드 탭에 시드 행이 보인다
- 완료 조건 결과: 검증 `통과`(2026-11-26, 2회차), 사람 확인 2026-11-26(로컬 DB 시드로 관리자 신고·자동 블라인드·정지·탈퇴·문의·대시보드 API). 정한 것: 활동량 눈팅·휴면 추가, 정지·탈퇴는 새 회원만, 감사 로그·채팅 상대 신고는 넣지 않음, 조회수·좋아요는 글쓴이 활동량 비례(주인공 글 제외)
- 추가: 없음

## SCR-SEED 시연용 시드 데이터 재구성 (3차: 배포 서버 아이템 남기기) — 끝
- 기능: 명세 기능 ID 없음. `seedClean`이 아이템을 전부 지우지 않게(사람 2026-12-01): 판매 중(`NTSL_YN='Y'`) 아이템과 판매 중지여도 실제 그림이 있어 사람이 남기기로 한 아이템은 남기고, 나머지 판매 중지 아이템만 지운다. 남긴 아이템의 그림 `ATCH_FILE` 행도 남긴다
- 요청: LJS(2026-12-01, 공용 DB에 11-30 관리자 화면으로 만든 판매 아이템 58~87)
- 기다리는 것: 없음
- 완료 조건: `/start` 기획의 완료 조건을 따른다.
- 결과 (2026-12-01): 검증 통과(2회차 — 1회차는 로컬 확인 근거 없음, 검증 에이전트가 공용 DB 덤프를 넣은 로컬 DB에서 seedClean·seedData 직접 확인), 사람 확인. 배포 서버 확인으로 판매 중지 1~57은 그림 파일이 없어 `KEPT_ITEMS`는 빈 목록. 새 테스트 `SeedTablesTest`

## SCR-ADM-114 감사 로그 · 30일 보관 후 삭제 — 끝
- 기능: FN-ADM-114-04 수정·삭제 불가(보관 기간을 영구에서 30일로, 30일 지난 행은 배치가 지운다. 사람 2026-11-26)
- 기다리는 것: 없음
- 완료 조건: 감사 로그 정리 배치(SYSC0034)가 30일 지난 행만 지우고 배치 실행 이력에 남는다

## SCR-AIM-011 AI 대화창 · 전 도메인 읽기 도구·알림 카드 — 끝
- 기능: 명세 기능 ID 추가 없음(사이트 기능 전체 표 프론트 `docs/ai-coverage.md` 읽기 후보 25개 + notification 카드 2개, 사람 2026-11-27 B안), 걸치는 기능 FN-AIM-004-02
- 기다리는 것: 없음(Python 설명이 없는 도구는 Python이 싣지 않으므로 먼저 붙여도 지금 동작은 그대로. 설명·tool_eval은 ai 세션)
- 완료 조건: `GET /internal/ai/tools`에 새 도구 27개(READ 25·CARD 2)가 실리고 기존 도구 정의는 그대로, 기동 로그에 `[AiTool] 제외`가 없다
- 완료 조건 결과: 검증 `통과`(2026-11-27, 1회차), 사람 확인 2026-11-27(`GET /internal/ai/tools` 200·도구 98개, 새 27개 call·칸, `[AiTool] 제외` 없음). 정한 것: 읽기 후보 12개 뺌(바이너리 7·채팅 3·`GET /members/me`·1마리 일정 목록), `list_notifications`의 `tab`은 `@AiExclude`, 알림 설정 저장은 `leadTimes` 때문에 뺌, 문의·공지 검색 조건에 `@ModelAttribute` 명시, 기존 테스트 3개 도구 수 기대값 변경(사람 승인, 별도 커밋). 계약은 `docs/api/ai.md`
- 추가: 없음
- 연결 남음: FN-AIM-004-02 (ai 저장소 `tool_prompts.yaml` 27개 설명·스냅샷·`tool_eval`, ai 세션)

## SCR-ADM-111 배치 현황 · 배치 목록 API 설명 정정 — 끝
- 기능: 명세 기능 ID 추가 없음, 걸치는 기능 FN-ADM-111-01
- 기다리는 것: 없음
- 완료 조건: `docs/api/global.md` `GET /admin/batches` 행 설명이 개수를 박지 않고 코드에 있는 배치 전부(`BatchType`)를 준다고 적는다. 코드 변경 없음
- 완료 조건 결과: 검증 `통과`(2026-11-27, 1회차), 사람 확인 2026-11-27. 관리자 `GET /api/admin/batches` 13건(마지막 SYSC0034). DMS 기능명세서 12종 정정은 사람(핸드오프)

## SCR-AIM-012 AI 일정 생성 확인 · 가계부 여러 건·조건 전체 삭제 카드 — 끝
- 기능: 명세 기능 ID 추가 없음(AI 매니저 대응 범위 다음 남은 후보, 사람 2026-11-27 "1번으로 가자"), 걸치는 기능 FN-AIM-012-05·06·07·13, FN-MYP-030-17·18·19·21
- 기다리는 것: 없음(Python 설명이 없는 도구는 싣지 않아 지금 동작은 그대로. 새 칸 모양 쿼리 배열은 백엔드가 먼저 정하고 ai 세션에 알린다)
- 할 것:
  - 도구 목록 쿼리 배열 칸: `@RequestParam List<Long>`·`List<Integer>` → `in: query` + `type: array` + `itemType`(long·int). 실행하는 쪽은 같은 이름을 되풀이해 보낸다(`?expndSn=1&expndSn=2`). 그 밖의 목록 타입은 지금처럼 뺀다. 바꿀 파일: `global/aitool/AiToolCatalogService.java`. 완료 조건: `명령:` `./gradlew build -q` 종료 코드 0, 새 테스트 `AiToolCatalogQueryArrayParamTest`(`List<Long>` 쿼리 칸, 지원하지 않는 목록 쿼리 칸 도구 제외)
  - 여러 건 삭제 CARD `delete_expenses`(domain expense, `DELETE /api/expenses`, 쿼리 `expndSn` 번호 목록 필수). 번호는 `list_expenses`에서. 바꿀 파일: `expense/controller/ExpenseController.java`(`@AiTool`만). 완료 조건: `화면:` 8082 `GET /internal/ai/tools`에 `delete_expenses`가 `params.expndSn` = `in: query`·`type: array`·`itemType: long`·`required: true`로 실린다
  - 조건 전체 삭제 CARD `delete_expenses_by_condition`(domain expense, `POST /api/expenses/bulk-delete`, 본문 `ExpenseBulkDeleteRequest` 그대로). `expectedCnt`는 같은 조건의 `get_expense_total` `expndCnt` − 제외 수, 다르면 409 `EXPENSE_BULK_DELETE_CHANGED`(그대로). 바꿀 파일: `expense/controller/ExpenseController.java`(`@AiTool`), `expense/dto/ExpenseBulkDeleteRequest.java`(`expndClsfCd`에 `@AiCode("MYPG05")`만, 검사 변경 없음). 완료 조건: `화면:` 8082 `GET /internal/ai/tools`에 실리고 `expectedCnt` 필수·`excludeExpndSn` `array`+`itemType: long`·`expndClsfCd` `code`+MYPG05, 기동 로그에 `[AiTool] 제외`가 없다
  - 테스트: 새 `ExpenseBulkDeleteAiToolCatalogTest`(두 CARD 모양). 기존 `ExpenseDeleteAiToolCatalogTest.지출_여러_건_삭제는_도구로_싣지_않는다`는 이번 결정과 반대라 "여러 건 삭제가 쿼리 배열로 실린다"로 바꾸고, `ExpenseAiToolCatalogTest` 이름 목록·expense 수(10→12)는 기대값만 바꾼다. 둘 다 사람 승인을 받는다
  - 계약: `docs/api/ai.md` Param 절에 쿼리 배열 칸, 136줄 가계부 CARD 6→8개(`delete_expense` 뒤 "여러 건 삭제는 도구가 아니다" 지움), 31줄 `GET /internal/ai/tools` 설명에 쿼리 배열
- 완료 조건: 위 셋
- 새 의존성: 없음
- 완료 조건 결과: 검증 `통과`(2026-11-27. 1회차 실패는 기획 밖 기존 테스트 `ExpenseCardAiToolCatalogTest` 기대값 변경 → 추가-1로 받아 재검증, 8082 두 CARD 모양 확인·`[AiTool] 제외` 없음), 사람 확인 2026-11-27(`AiToolCatalogQueryArrayParamTest` 통과). 정한 것: 쿼리 번호 목록 칸은 `List<Long>`·`List<Integer>`만, 필수면 `minItems` 1, 실행은 같은 이름 되풀이. 서비스 변경 없음, DTO는 `@AiCode("MYPG05")`만. 기존 테스트 3개 기대값 변경(ExpenseDelete·ExpenseAi·ExpenseCard). 계약은 `docs/api/ai.md` Param 절·가계부 CARD 8개
- 추가: 추가-1 `ExpenseCardAiToolCatalogTest` CARD 6→8·메서드 이름 `가계부_쓰기_CARD_8개가_실린다`(사람 2026-11-27 15:08 "추천안대로")
- 연결 남음: FN-AIM-012-05·06·07·13 (ai 세션: Param 파서 쿼리 배열 칸, `tool_prompts.yaml` `delete_expenses`·`delete_expenses_by_condition` 설명·확인 말·스냅샷·`tool_eval`, LJS)
- 연결 남음: FN-AIM-012-05·06·07·13 (프론트 연결 대화창 확인 카드의 쿼리 배열 DELETE·조건 전체 삭제 POST 실행 확인, 프론트 저장소에서 /start)
