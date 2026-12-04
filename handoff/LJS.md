# LJS 핸드오프

## 지금 하는 것

코드 튜터 가운데 층 — 구현 중 (승인 2026-12-04 14:31, 시작 2026-12-04 14:31)

화면 ID 없음(팀 도구 `.claude/mods/nyangmeong-tutor`, 0.3.1 → 0.4.0). 프론트·ai 저장소 변경 없음, 프론트 연결 없음.

- 입력 칸 `stages[].io`(선택): `{ kind: 'http' | 'call' | 'sql', head, in?, out?, fail? }`. `head`는 http면 `POST /api/...`, call이면 `메서드(인자)`, sql이면 `INSERT HLTH_LOG`처럼 SQL 종류·테이블. `in` 들어오는 것(요청 바디·넘기는 값·WHERE 조건), `out` 나가는 것(응답·돌려받는 값·바뀐 행), `fail` 실패(상태 코드·예외, http는 필수 권장). kind가 enum 밖이거나 head가 비면 `tutor_chain`이 거절한다 — 바꿀 파일: `hooks/register.tsx`(스키마·`StageInput`·`makeStages`), `types/index.d.ts`(`ChainStage.io`, `StageIo`) / 완료 조건 `명령:` mod 테스트(plugin-authoring 테스트 실행, `hooks/*.test.tsx` 전부 통과) + `./gradlew build -q` 종료 0
- 가운데 층 그리기: 오른쪽 칸 맨 위(단계 설명·갈림길 아래, 코드 박스 위)에 둥근 테두리 칸 하나. 첫 줄 `⇄ HTTP`·`→ 호출`·`▤ SQL` + head(단계 레인 색), 이어서 `들어옴:`·`나감:`·`실패:`(빨강) 줄, 칸 폭에 맞춰 줄바꿈. io 없는 단계는 칸을 그리지 않는다. 세로선 줄 수(`stageRows`)에 이 칸 줄 수를 더한다. 패널 폭이 좁아 세 칸 가로 배치는 하지 않는다(레일 | 가운데 층+코드). 소스 보기(`fileView`) 중에는 그리지 않는다 — 바꿀 파일: `hooks/register.tsx` / 완료 조건 `명령:` 새 테스트 `hooks/stages.test.tsx` "가운데 층": http 단계에 메서드·경로·들어옴·나감·실패 글자가 보이고, io 없는 단계로 옮기면 안 보이고, sql 단계는 `▤ SQL`과 테이블이 보인다. `화면:` /reload-plugins 뒤 튜터로 한 기능 띄워 가운데 층 확인
- 레일 카드 이름만(C안, 기획 제안): 카드에서 박스 번호 줄과 `↳` 갈림길 줄을 뺀다. 갈림길은 오른쪽(이미 `↳ 갈림길:`로 보임), 박스 번호는 머리 줄 `단계 2/5 · API 요청 (②③)`에 남는다. 카드 높이 3줄 고정이라 레일이 짧아진다 — 바꿀 파일: `hooks/register.tsx`(`showNums`·`branchRows`·`railRows`), `hooks/stages.test.tsx`(0.3.1 "박스 번호 줄" 테스트 기대를 C안에 맞게 고침: 카드엔 이름만, 갈림길은 오른쪽에) / 완료 조건 `명령:` 테스트 통과
- 글자 그림(`asText`, 도구 결과로 돌아가는 요약)에 단계마다 io 한 줄(`⇄ POST /api/... · 실패 400`) — 바꿀 파일: `hooks/register.tsx` / 완료 조건 `명령:` 테스트에서 `tutor_chain` 결과 글자에 head가 보인다
- SKILL.md 4-5에 io 규칙: 단계마다 넣는다(첫 단계가 사용자 행동뿐이면 생략 가능). 저장소를 넘는 단계는 http(메서드·경로, 바디 칸 이름 2~4개, 응답 칸, 실패 상태 코드), 같은 저장소는 call(넘기는 값·돌려받는 값), Mapper SQL 단계는 sql(SELECT/INSERT/UPDATE + 테이블, `DEL_YN` 조건 같은 핵심 WHERE). 값은 이번에 읽은 코드에서만(DTO 칸 이름은 Read로 확인). 5절 설명 형식에 "들어옴/나감" 한 줄 — 바꿀 파일: `skills/tutor/SKILL.md`, `README.md`(패널 모양 0.4.0 줄), `.claude-plugin/plugin.json` version 0.4.0 / 완료 조건 `화면:` 튜터 실행 시 도구 호출에 io가 들어간다

### 추가 요청

| 추가-1 | `hooks/register.tsx`, `types/index.d.ts`, `hooks/stages.test.tsx`, `skills/tutor/SKILL.md`, `README.md` | `명령:` mod 테스트 통과(가운데 층 칸 이름이 영어 `Input:`·`Body:`·`Output:`·`Error:`, `io.body` 여러 줄이 줄마다 그대로 보이고 긴 줄은 들여쓴 채 줄바꿈, 자르지 않음) + `./gradlew build -q` 0. `화면:` 튜터로 http 단계에 Body가 여러 줄로 보인다 | 요청 2026-12-04 14:44 "튜터 스킬 자체 수정: 인풋·바디·아웃풋을 영어로, 바디는 안 잘리게 정리" |
| 추가-2 | `hooks/register.tsx`, `hooks/stages.test.tsx`, `skills/tutor/SKILL.md` | `명령:` mod 테스트 통과(http 단계 `Output`을 한 줄로 줘도 JSON·`{ }`·`[ ]` 모양이면 칸마다 줄바꿈·2칸 들여쓰기로 보인다. Body도 같은 규칙) + `./gradlew build -q` 0 | 요청 2026-12-04 14:47 "응답 바디는 한 줄이 아니라 줄바꿈 적용" |

새 의존성: 없음

## 다음에 할 것

- 코드 튜터 0.3.1 머지 뒤(사람): 각자 튜터 실행 → 최신화 안내 → `/reload-plugins`. 이 PC는 설치 캐시 0.3.0 폴더를 작업본으로 덮어써 확인했다(머지 뒤 자동 최신화로 바뀜)
- SCR-AIM-012 파일 GET 6개 연결 남음: ai 세션(ai-95) — `tool_prompts.yaml` 6개 설명(PDF 첨부는 열 수 없음, `part`는 full·face)·`tools.snapshot.json`. PR을 올리면 ai-95에 브랜치·PR 번호를 알린다. PR 본문에 알림: JAJ(`CheckupAttachmentController.getFile`)·SJM(`ReceiptController.getImage`·`PetCharacterController.getCharacterImage`·`ItemController.getImage`)·KSJ(`InquiryController.getImage`)에 `@AiTool` 한 줄, 경로·응답 변경 없음. 관찰 사진 `get_observation_photo`는 ai 연결 끝(2026-12-01, ai-95)
- SCR-AIM-012 받은 공동양육 초대 읽기 도구 연결 남음: ai 세션 `data/tool_prompts.yaml` `list_received_caregiver_invitations` 설명·`tools.snapshot.json`·`tool_eval` T135(수락·거절 카드가 이 도구로 초대 번호를 얻는다, 응답 `ReceivedCaregiverInvitationSummary` — `docs/api/pet.md`). PR 본문에 SJM 알림: pet 도메인 컨트롤러·서비스·매퍼에 받은 초대 목록 메서드 하나씩 추가, 기존 메서드 변경 없음
- 라우팅 플레이스 행 연결 남음: 공용 DB에 기준 데이터 변경 절 v0.15 (3) UPDATE 2개 실행(사람, 병합 뒤. 화면 ID·화면 이름으로 찾음 — 공용 DB 순서 값은 5·27로 바뀌어 있음. 이미 실행했으면 이 줄을 지운다), ai 저장소 `data/routes.snapshot.json` 갱신(ai 세션)
- AI 매니저 대응 범위 다음(사람 결정 2026-11-26·27): 도메인별 쓰기 카드 후보를 도메인마다 /start(pet은 2026-11-27 8개 끝·메인 바로가기 저장은 최상위 배열이라 뺌, health는 2026-11-27 6개 끝, 나머지 health 후보 8개는 뺌, place는 2026-11-27 즐겨찾기 저장 1개 끝, support 1:1 문의 쓰기 3개는 뺌(사람 2026-11-27). 회원은 2026-11-27 닉네임·프로필 사진 2개 끝(휴대전화번호는 뺌). 가계부 여러 건·조건 전체 삭제는 2026-11-27 끝(쿼리 번호 목록 칸), 남은 쓰기 카드 후보 없음. JAJ에게 표시·400 칸 이름만 바뀌었다고 알린다. 프론트 `milestones/LJS.md`에 `건강 등록·종료 카드 실행 확인 — 대기` 절 넣음. 서비스 400 칸 이름 포함, 남의 도메인은 담당과 먼저). 알림 설정 저장 카드는 2026-11-27 끝(enum 칸 `values`). 멀티모달 GET 7개는 2026-12-01 끝(채팅 사진·관리자·내부 파일 GET은 뺌). 채팅 읽기·`GET /members/me`는 일부러 뺌(상대 회원 글·복호화 개인정보). 표의 뺌(인증·탈퇴·비밀번호·이메일 변경·채팅 쓰기·신고·차단·좋아요·커뮤니티 글·댓글 쓰기·펫돌봄 거래 단계)에는 붙이지 않는다
- 공용 DB 시드 적용함(2026-12-03 11:41~11:49, 백업 뒤 seedClean·seedData 종료 0). 남은 README 적용 순서: 9 캐릭터, 10 사진, 11 FAQ 51. 시드가 fixed-accounts의 관리자 비밀번호를 fixed-password로 바꿔 랜딩 [관리자 로그인](프론트 데모 비밀번호는 app.seed.password 값)이 막혔다 → 사람이 시드 전 해시로 되돌림. 이 PC 로컬 설정은 fixed-accounts에서 관리자를 뺐다. 팀 공유 설정도 같은 문제(관리자를 빼거나 프론트 데모 관리자 비밀번호를 맞춘다) — 디스코드 공유본 고칠지 정하기(아이템은 판매 중 58~87이 남는다, 2026-12-01). 로컬 확인용 `nyangmeong_check`는 확인 뒤 DROP. 먼저 팀에 알린다(테스트 계정 201~216의 반려동물·글이 새 데이터로 바뀌고 가짜 장소 512곳이 지워진다), 공용 DB 전체 mysqldump 백업
- 정하기(사람): 남긴 테스트 계정 닉네임(냥멍44975548·bbbbbbbbbb·냥멍TEST·dev60 등)이 주인공 알림·댓글에 보인다. 시연 전에 바꿀지
- 도메인별 시드 확인 요청(PR에서): member YAY, pet·expense SJM, health JAJ, community·support KSJ
- 정리(사람): 로컬 확인용 DB `nyangmeong_demo_seed`·`nyangmeong_seedcheck`와 로컬에 받은 공용 DB 덤프(암호문 있음)를 지운다
- 채팅 상대 회원 신고 관리자 화면(KSJ 요청, 2026-11-24): 프론트 연결 관리자 신고 화면 ① 대상 종류 「회원」 필터·표시(`targetType=MEMBER`) ② 회원 신고 상세에서 「블라인드」 선택지 숨김 ③ 회원 신고 상세에 대상 회원·채팅방(`otoChatRoomSn`, 목록 대상 내용은 그 방의 돌봄 글 제목) 표시, LJS 프론트 저장소에서 /start. 백엔드(`ReportMapper.xml` 대상 3분기, `AdminReportService` 회원 정지·블라인드 400·복구 409, `MemberSuspensionService.suspendBySystem`, DCLR v0.15 변경 절)는 KSJ가 고친다. KSJ 백엔드는 develop에 병합됨(1b477ce, 2026-11-24 확인), 연결 가능
- 작업 트리(사람): 작업 전부터 있던 `src/main/resources/logback-spring.xml` 변경(`jdbc.resultsettable` 로거 삭제, root에 `ROLLING_FILE`)은 `git stash`에 보관(2026-11-23 "LJS: 기획 밖 logback-spring.xml 변경 보관…"). 쓰려면 `git stash pop` 후 따로 커밋
- 사람(SCR-MAN-001 튜토리얼): ERDCloud `MBR`에 `TUTRL_VIEW_YN`은 넣었고(2026-11-20, 도메인 `여부C1`·기본 'N'·NOT NULL) 맨 끝에 붙어 있어 화면에서 `D7_BFHD_NOTI_YN` 뒤로 옮긴다. ERD 버전 v0.15 여부 정하기. YAY에게 `member`에 컬럼 하나·API 두 개 추가를 알린다. 공용 DB 시드 회원 12(씩씩한산책러)는 확인용으로 'N'으로 바꿔 둠(2026-11-20), 되돌리려면 `UPDATE MBR SET TUTRL_VIEW_YN='Y' WHERE MBR_SN=12;`
- 사람(SCR-ADM-070 굽기를 그림 참고로만): (공용 DB 기준 SQL v0.14 (19)는 실행돼 있음, 검증용 아이템 55는 2026-11-19 지움·첨부파일 4922 `USE_YN=N`) ERDCloud `ITEM.BAKE_IMG_REF_YN`이 맨 끝에 붙어 있어 화면에서 `NTSL_YN` 뒤로 옮긴다. 기존 아이템은 서버 관리자 화면에서 픽셀 그림을 새로 올리며 굽기를 켠다(그 전에는 새 캐릭터에 굽지 않음, 서버의 옛 아이템 그림 경로 문제로 1번 main에서 49·51·53 bake-image 실패 보고 있음)
- 선택(ai, SCR-ADM-070 생성기 정리): `POST /ai/items/bake-hints` 삭제, `POST /ai/items/trial-preview`는 `bakeHint`만 받아 그림 참고 없이 구우므로 쓰려면 그림 참고로 바꾼다(프론트는 시험 굽기를 쓰지 않음). 2026-11-24 ai develop에 둘 다 남아 있음
- 남김(SCR-MYP-010 파일 저장 경로 재구성 범위 밖): 기존 공지·뉴스 이미지(`public/…`) 이동(옮긴 뒤 `FileStore.requireStored`의 `public/` 허용을 뺀다. 지금은 `public/` 아래면 뉴스 이미지가 아니어도 뉴스 썸네일로 받는다, 파일 이동·`PHYS_STRG_PATH` UPDATE·공지 본문 URL 교체, 운영 디스크 작업이라 사람), 영수증 원본 저장 중단(따로 기획), 지운·교체한 파일 정리 배치, 채팅·문의 이미지 상한 상수 10
- 참고(검증 에이전트, 2026-11-10): `application-local.properties`의 `jdbc:log4jdbc:` 주소로 bootRun하면 "Failed to determine a suitable driver class"로 뜨지 않았다. 검증은 `--spring.datasource.url=jdbc:mysql://...`로 덮어써 띄웠다. 원인은 확인하지 않음
- 확인 필요(사람) SCR-AIM-012 쓰기 도구 연결: 2026-11-24 프론트 develop에 multipart·uuid·중복 확인 처리가 없다. 그 뒤 카드 실행이 채팅 확인(`done.execute`, Python 실행)으로 바뀌어 필요 없어졌는지 정한다. 원래 항목: FN-AIM-012-05·06·07·13, FN-AIM-013 (프론트 연결 쓰기 도구 범용 확인 카드, 프론트 저장소에서 /start. 프론트 `milestones/LJS.md`에 `쓰기 도구 범용 확인 카드 — 대기` 절 넣음): `call.contentType` multipart면 form-data·`type: file`은 사진 선택, `type: array`는 `items` 줄 목록, `generated: "uuid"`는 실행 때 채움, `draft_expense` 전에 `/api/expenses/duplicate-check`
- 정하기(사람): 대화로 쓴 기록의 출처 코드를 일정 외 테이블에도 남길지(DB 변경, 2026-11-06 범위 밖으로 뺌)
- SCR-AIM-011 ai 설계 문서 정리 남음(도구 설명·스냅샷 연결은 끝, 2026-11-24 확인): ai `docs/design/tool-catalog.md` 2-1절 고칠 것: `/{pixelCharSn}/held-items`는 GET이 없다(보유는 `get_pixel_character`·`list_shop_items`의 `hldYn`), `GET /api/caregiver-invitations`는 보낸 초대(`list_sent_caregiver_invitations`)
- 선택(가계부 담당 SJM, 테스트 중 문제가 생기면 진행. 사람 2026-11-06): `get_expense_statistics.yearMonth`는 `String`이라 도구 목록에 `pattern`이 안 실리고, 틀린 형식은 서비스 `YearMonth.parse` 실패로 칸 이름 없는 `INVALID_INPUT_VALUE` 400이 된다(`ExpenseQueryService.parseMonth`). ai 도구 설명에 YYYY-MM이 이미 있고 Python은 `pattern`을 쓰지 않는다. `@Pattern`을 붙이면 400에 칸 이름이 실린다
- SCR-ADM-082 연결 남음: FN-ADM-082-03 ai 연결(프론트 검사결과지 분석 탭은 끝, 2026-11-24 확인): `app/checkup` PDF 분석 호출마다 `POST /internal/ai/external-api-calls` `{ extlApiSeCd: "SYSC0025", callRsltCd, rspnsMs, httpSttsVl, failRsn }` 통지, 검사결과지 아님 판정은 SYSC0021(성공), 시간초과 SYSC0023, API 오류 SYSC0022, ai 저장소에서 /start. 2026-11-24 ai develop에 이 통지 없음
- 데이터 문제(SCR-ADM-071, SJM·팀과 정한다): 공용 DB `CARE_MSN`을 다시 넣어 번호가 22부터라 옛 `DAY_MSN` 22,772행이 없는 `CARE_MSN_SN`(1~21)을 가리킨다. 케어미션 배치는 11-10 이후 다시 성공한다(2026-11-16 확인, 실패는 11-11~13의 3건). 남은 것은 이 옛 행을 지울지 정하는 것
- SCR-ADM-051 남김: FN-ADM-051-04 기능별 동의 2종(펫돌봄 이용수칙 `CARE_RULE`·실종 개인정보 공개 동의 `LOST_PRIVACY`). 커뮤니티가 동의 문구를 `TRMS`에서 읽게 될 때(KSJ) 넣는다. 그때 가입 쪽 쿼리 4개(`TermsMapper.xml` 가입 목록·가입 동의 검사·복구 빠진 필수 약관·관리자 회원 상세 약관 동의)가 섞이지 않게 가르는 방법(컬럼 추가 등)을 YAY와 정한다
- 정하기: 뉴스 제외 키워드(AIMC0040) 편집 화면. 기준 데이터 주석에 "관리자 SCR-ADM-050에서 편집"이라고 돼 있지만 기능명세서·화면설계서·프론트 가정에 없어 만들지 않았다. 넣는다면 명세에 기능 ID를 추가하고 같은 키워드 API에 용도 구분을 더한다
- SCR-MYP-031 연결 남음: FN-AIM-013-06 가계부 출처 영수증 다시 열기 (프론트 연결 가계부 화면의 영수증 다시 열기, 화면 SJM, 프론트 저장소에서 /start). SJM에게 알린다: `GET /api/receipts/{recptSn}`을 `petSn` 없이 부르면 된다(응답 `petSn` null, `docs/api/receipt.md`). 프론트 저장소 가계부 담당(SJM) 마일스톤 `## 제외` 앞에 넣을 절(사람): `## SCR-MYP-031 영수증 업로드 · 가계부 출처 영수증 다시 열기 연결 — 대기`(기능: 명세 기능 ID 추가 없음, 걸치는 기능 FN-AIM-013-06·FN-MYP-031-03 / 기다리는 것: 백엔드 SCR-MYP-031 가계부 출처 다시 열기(LJS, 끝) / 완료 조건: 가계부 화면에서 올린 영수증을 `petSn` 없이 다시 열어 인식 결과 확인 모달이 뜬다)
- 참고(SCR-ADM-070): 새 아이템 12개는 이미지가 빨간 리본·노란 우비와 같다(디자인 이미지가 오면 교체)
- 굽기 켜기 전(AI 저장소와 함께): 백그라운드 호출이 쿠키를 쓰므로 `access_token`(30분)이 생성·굽기 중에 만료되면 성공 보고·시트 저장이 401이다. 성공 보고를 잃은 작업은 10분 뒤 시간 초과로 실패하고 다시 요청할 수 있다
- 실제 DB 확인 범위(SCR-ADM-020): 사람 확인 내용은 `확인`이라고만 기록됐다. 검증 에이전트는 공용 DB라 블라인드·복구·댓글 삭제 성공 경로를 실행하지 않았다
- 실행해 보지 못한 SQL(SCR-ADM-011): 재동의 시 최신 1행, 동의 기록 없는 약관(`TermsMapper.selectAdminAgreementList`), 해제된 연동 제외(`PetMapper.selectAdminList`). 자동 테스트는 매퍼 목이고 공용 DB에 해당 데이터가 없어 SQL 읽기로만 확인했다. 파기 회원 상세도 데이터가 없어 코드로만 확인했다
- 판단 필요(SCR-ADM-113): 지정 기록이 없는 기존 관리자는 `apntDt`가 null이다. `MBR_AUTHRT_CD`에 인덱스가 없어 해제 트랜잭션 동안 `MBR`의 많은 행이 잠길 수 있다(부하 상황 확인 안 함)
- 탈퇴 파기 남은 범위: 채팅 원문(REQ-NFR-002, 채팅 구현 뒤 KSJ와 `scheduler`로 묶는다), 프로필 파일 실물(`FileStore`에 삭제 없음, 지금은 연결만 끊는다), 게시물·댓글·포인트·반려동물·건강기록(정책 미확정, `docs/api/issues.md` 8번)
- 판단 필요: 구현 계획에는 정지 안내 알림이 있으나 기능명세서에 없어 넣지 않았다. `suspnDayCnt`가 빠진 정지 요청은 영구 정지로 처리된다(프론트 계약). 만료 배치는 하루 한 번이라 00:00에 서버가 내려가 있으면 수동 실행 전까지 정지가 이어진다
- SCR-ADM-112 연결 남음: FN-ADM-112-02 ai 연결(프론트 화면은 끝, 프론트 #491): Python이 `POST /internal/ai/external-api-calls`를 부른다, 호출마다 쿠키가 있어야 하고 쿠키 없는 백그라운드 호출은 기록되지 않는다, ai 세션. 토큰은 수만 본다: 입력 = input + 캐시 읽기 + 캐시 쓰기, 출력 = output, 캐시 칸은 추가하지 않는다(사람 2026-11-24, ai-23에 전달). 2026-11-24 ai develop에 호출 없음
- 배치 위험(판단 필요): 서버 기동 때 공용 DB의 실행중 행을 서버 구분 없이 실패로 바꾼다(끝나면 실제 결과로 덮어씀)
- PR 전 확인(사람): `LoginService`에 관리자 로그인 기록을 넣은 것을 YAY와 협의. 저장소에 협의 기록 없음
- 관리자 다음 마일스톤 전 확인(사람): 구현 계획 6절 확인 항목(인기 포토 제외·RSS 피드·알림 기본값 저장 위치, 기준정보 28번). REQ-ADM-014~022 요구사항정의서 반영은 별도 에이전트가 맡는다(2026-10-30 사람). 다른 담당 도메인 화면은 계획 2절 "협의" 표대로 먼저 이야기한다. 감사 로그가 필요한 관리자 기능은 `AdminTaskLogService.record`를 `@Transactional` 안에서 부른다
- SCR-AIM-002 연결 남음: FN-AIM-002-02·11 (Python AI 서버가 `GET /internal/ai/settings`를 붙인다, ai 세션). PR을 올리면 ai 세션에 PR 번호와 계약(경로·응답 `AiSettingResponse`)을 알린다(ai 저장소 `docs/api/internal.md`와 같은 때 병합) 2026-11-24 ai develop `get_ai_settings()`는 아직 고정값
- 운영(사람): 서버에 저장 폴더와 쓰기 권한, nginx `client_max_body_size` 10m 이상. SJM에게 알린다: 캐릭터 결과·착용 이미지는 로그인 회원 누구나(`FileCategory` SHARED), 착용 시트는 도메인 API 전용이다. 공동양육자에게만 보이게 하려면 `FileCategory`를 OWNER로 바꾸고 캐릭터 이미지 API로 준다
- 프론트 저장소: 같은 이름 스크립트에 같은 macOS 수정(`$( )` 안 `case (패턴)`, `sed -E`, `sed -i` 대신 임시 파일·`mv`, `{…;}`, 한글 앞 `cut -c` 대신 `sed`)을 적용하고, 커밋 전인 `verify-loop.sh` `scripts` 보호·verify·end 스킬 수정과 함께 프론트 PR
- 하네스 아직 못 돌려 본 것: `pr-prep.sh --allow-dirty`(다음 PR 때), 검증 3회 실패 넘기기(다음 화면 작업) / 정하기: 프론트 `start` 스킬에도 `docs/api`(백엔드 저장소) 기준 줄을 넣을지
- 정하기: 휴대폰 일정 가져오기(기획에 없음, JAJ 영역). 넣는다면 QR 짝짓기 `.ics` 업로드, iPhone 단축어, 웹 → 휴대폰은 `webcal://` 구독 QR
- 정하기: 파일 저장소 운영(지금 서버 로컬 디스크 폴더. 서버 여러 대·재배포 대비 영구 볼륨 또는 S3), 영상 업로드 형식·용량
- 정하기: HLD_ITEM 유일 키 `UK_HLD_ITEM_1`에 DEL_YN이 없다. 보유 아이템 소프트 삭제가 생기면 재구매가 막히므로 그때 키를 고친다
- 디스코드 공유 `application.properties`: `app.front-base-url=http://localhost:5173` 추가, 팀 공용 `app.crypto.*`·`app.jwt.secret-base64` 키를 정해 넣고 `mybatis.configuration.map-underscore-to-camel-case`는 넣지 않는다. 팀 안건: application.properties를 일반 설정(커밋) + git 제외 `application-secret.properties`로 나눌지 `docs/OPEN_ISSUES.md`에 올린다
