# SJM 핸드오프

## 지금 하는 것
SCR-MYP-005 보낸 공동양육 초대를 취소하면 받은 사람의 초대 인앱 알림 숨기기 (FN-MYP-005-03) — 끝 (승인 2026-12-02 11:32, 시작 2026-12-02 11:00)
- API: `POST /caregiver-invitations/{jntBrupInvtnSn}/cancel` (SJM). 경로·요청·응답 DTO는 그대로. 설명에 "받는 사람의 초대 인앱 알림은 숨긴다(읽음 여부 무관). 메일은 회수하지 않는다"를 덧붙인다 → `docs/api/pet.md`를 같은 PR에서 고친다
- **초안과 다르게 정한 것(의존 방향)**: `CaregiverInvitationService`(pet, 1층)가 `NotificationService`(notification, 2층)를 직접 부르면 낮은 층이 높은 층을 부르게 되어 `ArchitectureTest`가 실패한다. 그래서 알림 서비스를 부르지 않고 이벤트를 발행한다(초안 3번을 아래로 바꾼다)
- 바꿀 파일: `global/notification/NotificationHideEvent.java`(새 record: `mbrSn`, `mvmnPath`, null 불가) · `global/notification/EventPublisher.java` — `publish(NotificationHideEvent)` 추가(기존 오버로드와 같이 트랜잭션 검사)
- 바꿀 파일: `notification/mapper/NotificationMapper.java` · `mapper/notification/NotificationMapper.xml` — `updateHideByMvmnPath(mbrSn, mvmnPath)`: `MBR_SN`·`MVMN_PATH`가 같고 `AUTO_HIDE_DT > NOW()`인 알림의 `AUTO_HIDE_DT`·`MDFCN_DT`를 `NOW()`로 바꾼다(`PRSL_DT` 조건 없음). `updateReadByMvmnPath`와 같은 모양·주석. 기존 쿼리는 그대로. 컬럼·DB 변경 없음
- 바꿀 파일: `notification/service/NotificationService.java` — `hideByPath(mbrSn, mvmnPath)`(`@Transactional`, 0건이어도 성공, 바꾼 건수 반환, `markReadByPath`와 같은 모양) · `notification/service/NotificationEventListener.java` — `handle(NotificationHideEvent)`: 기존 핸들러와 같이 커밋 뒤 새 트랜잭션, 예외는 로그만(취소는 이미 커밋됨)
- 바꿀 파일: `pet/service/CaregiverInvitationService.java` — `cancelInvitation()`: 상태 변경·이력 저장 뒤 `invitation.getRcvrMbrSn()`이 있으면 `eventPublisher.publish(new NotificationHideEvent(수신자, INVITATION_PATH + jntBrupInvtnSn))`. 수신자가 없으면(미가입자 초대) 발행하지 않는다. 취소가 예외로 끝나는 경우(남의 초대·이미 취소·만료·처리됨)는 발행 전에 끝난다. 메서드 주석 "받는 사람 알림은 새로 보내지 않는다…"는 "새 알림은 보내지 않고 받은 사람의 초대 알림은 숨긴다"로 고친다. 초대 알림 경로는 발송(436행)과 같은 `INVITATION_PATH`를 쓴다
- 바꿀 파일(테스트): `CaregiverInvitationServiceTest` 취소 테스트 — 회원에게 보낸 초대 취소 시 숨김 이벤트를 수신자·경로로 발행 / 미가입자 초대 취소 시 발행 안 함 / 남의 초대·이미 취소·만료·처리됨은 발행 안 함. `NotificationMapperXmlTest` — 새 쿼리에 `AUTO_HIDE_DT = NOW()` 설정·`MVMN_PATH`·`MBR_SN` 조건이 있고 `PRSL_DT` 조건이 없는지(기존 읽음 쿼리 검사와 같은 방식). `ChatReadNotificationTest`와 같은 방식으로 `hideByPath`가 회원·경로를 그대로 Mapper에 넘기는지, 리스너가 이벤트를 `hideByPath`로 넘기는지
- 하지 않는다: 취소 알림 새로 보내기, 메일 변경, 프론트 변경, `docs/api/issues.md`·`milestones/LJS.md` 수정(팀장 담당). 같은 받은 사람의 다른 초대 알림은 경로가 달라 그대로 남는다
- 완료 조건: 명령: `./gradlew build -q` 종료 코드 0. 화면: 회원에게 보낸 초대를 취소하면 받은 사람의 알림 목록·미읽음 개수에서 그 초대 알림이 빠진다(읽은 것·안 읽은 것 모두). 같은 사람의 다른 초대 알림은 남는다. 미가입자에게 보낸 초대를 취소해도 오류 없이 끝난다
- 프론트 연결: 변경 없음(알림 목록·미읽음 API 응답 모양 그대로)
새 의존성: 없음

### 추가 요청
| 추가-1 | `notification/service/NotificationEventListener.java`, 리스너 테스트 | 명령: `./gradlew build -q` 0. 숨김 이벤트 처리가 `RuntimeException`을 잡아 `log.error`만 남기고(로그에 mbrSn·mvmnPath) 밖으로 던지지 않는다는 테스트 | 요청 2026-12-02 11:32 "숨김 이벤트 처리도 기존 handle처럼 예외를 잡아 로그만, 로그에 mbrSn·mvmnPath, 예외 안 던지는 테스트" |
- 사람 결정 2026-12-02: 회원 초대 취소 때 안 읽은·읽은 초대 알림 모두 받은 사람 목록·미읽음 개수에서 빠지고 같은 사람의 다른 초대 알림은 남음, 미가입자 초대 취소는 오류 없이 끝나고 메일 링크는 "취소된 초대예요"로 보임을 사람이 확인했다. 검증 통과 1회차. 추가-1(숨김 리스너 예외는 log.error만)도 사람이 직접 요청

## 다음에 할 것
- 캐릭터 이미지 조회 API(LJS 담당)의 권한 변경은 LJS에게 이미 알렸다(2026-12-02). 삭제된 초대·대상을 거르는 SQL 조건(`DEL_YN='N'`)은 단위 테스트로 덮이지 않아 미확인
- 관리자 케어미션 수정(FN-ADM-071-02): `cmpnPnt`는 출제 배점에 안 쓰이게 된다. 수정 화면·API에서 뺄지 정한다. 관리자 화면(CareMissionTable)에 아직 표시·수정됨, LJS 몫
- 받은 초대 목록 API를 만들 때: 취소·삭제된 초대는 넣지 않는다(대기 중만)
- 로컬 설정(SJM): `application.properties` permit-all-paths의 `/api/files/public/**`는 PR #234 병합 뒤 develop을 합칠 때 다시 지운다(git에 올라가지 않음)
- (남음: 건강기록 syncWeight가 아직 범위를 갱신하지 않음) JAJ에게 전달(건강기록 체중 범위 갱신, FN-MYP-003-04): 정상 범위 계산은 `com.nyangmeong.pet.service.PetBdwgRange`(public record `min`·`max`)에 있다. 사용: `PetBdwgRange r = PetBdwgRange.of(기준체중);` 후 `r.min()`·`r.max()`를 `PET.MIN_BDWG`·`MAX_BDWG`에 저장한다(다른 도메인이므로 `pet/service` 클래스를 바로 쓴다). 규칙: 최소 = 기준 체중 × 0.9, 최대 = × 1.1, 둘 다 소수 둘째 자리 HALF_UP(4.25 → 3.83 ~ 4.68). 아주 작은 체중은 최소를 0.01 이상, 최대를 최소+0.01 이상으로 보정한다(`CK_PET_WGHT_RANGE` 유지). 체중이 null이거나 0 이하면 `IllegalArgumentException`. 최대는 200kg(`PetBdwgRange.MAX_BDWG_LIMIT`)에서 자른다. 최소가 200 이상이면 199.99로 자른다. 갱신 전에 `PET.BDWG_RNG_DRCT_INPT_YN`을 확인해 `'Y'`(사용자 직접 입력)이면 범위를 바꾸지 않는다. 마이페이지(등록·수정)는 이미 이 메서드를 쓴다
- 팀에 알린다(시드): `db/seed/20261028_seed_data.sql`의 PET·체중 기록(HLTC0014)을 정리했고(품종 직접 입력명, 품종별 털색, 얼룩 미사용, 체중 소수 첫째 자리) `db/20261109_insert_base_data_v0.14.sql` 변경 절 v0.14 (8)로 얼룩(PETC0011)을 사용 중지했다. 공용 DB는 2026-11-10 반영 완료. 이미 시드를 넣은 로컬 DB는 시드를 다시 넣지 말고 팀에서 받은 정리 SQL로 맞춘다
- 확인: 등록 직후 출제(`PetCreatedEventListener`)가 UK_DAY_MSN_1 등으로 실패하면 `issueFor`가 리스너의 REQUIRES_NEW 트랜잭션에 합류해 롤백 전용이 되어, 커밋 때 `UnexpectedRollbackException` 로그가 함께 찍힐 수 있다(등록 응답에는 영향 없음, 다음 정각 배치가 채움). 거슬리면 `issueFor`를 `REQUIRES_NEW`로 바꾸는 것을 고려
- Postman 컬렉션: 3번 회원이 정지(`MEMBER_INACTIVE`)라 그 회원을 쓰는 변수(`mbrSnB`·`emailB`·`delCoMbrSn`·`delCoEmail`·`invReceiverMbrSn`·`infoOtherMbrSn`)가 있는 폴더는 403. 돌릴 때 정상 회원으로 바꾼다(이메일은 `GET /members/me`의 `acntEml`)
- YAY와 정하기(SCR-MYP-040): POST /members/me/password-verification은 서버에 상태를 남기지 않게 만들어졌고, PATCH /members/me는 본인 확인 통과를 검사하지 않는다. 이 방식으로 확정할지 정한다
- 화면 확인 필요(FN-MYP-002-08): 알림함 COM-004에 공동양육 연동 해제 알림(CO_PARENTING, 이동 경로 `/mypage/pets`)이 보이는지. 백엔드는 `PetService.java:273`에서 끝
- 화면 확인 필요(FN-MYP-030-08): 알림 목록 COM-004에 가계부 한도 알림이 보이는지. 백엔드는 `ExpenseService.java:313·316` 발행으로 끝
- 배포 후 케어미션 출제·정산 배치가 느리면 개선: 지금은 한 행씩 INSERT·UPDATE하고 전체가 한 트랜잭션이다(로컬 시드 약 960마리로 30분, 2026-10-27 확인). 여러 행을 한 번에 넣고 묶음마다 커밋하도록 `/start`로 기획. 배치는 prod에서만 켜지므로 그 전에는 하지 않는다
- 확인 못 함(화면): 공용 DB에 파기된 회원이 양육자인 반려동물이 없어 `GET /api/pets/{petSn}`의 「탈퇴한 회원」 표시를 실제 응답으로 보지 못함. 테스트와 커뮤니티의 같은 조각으로 판정
