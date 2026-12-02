# SJM 핸드오프

## 지금 하는 것
SCR-MYP-005 초대 수락 화면에서 받는 사람에게 초대 반려동물 캐릭터 얼굴(아이템 없음) 보이기 (FN-MYP-005-05) — 끝 (승인 2026-12-02 10:43, 시작 2026-12-02, 검증 통과 2회차·사람 확인 2026-12-02)
- API: `GET /pets/{petSn}/character-image?part=face` (캐릭터 이미지 조회, 담당 LJS). 경로·요청·응답 DTO는 그대로(바이너리 이미지), 권한 규칙만 바뀐다 → `docs/api/pet.md`(또는 캐릭터 API 행)의 설명에 "받는 사람 허용"을 같은 PR에서 적는다
- 바꿀 파일: `pet/mapper/CaregiverInvitationMapper.java`·`mapper/pet/CaregiverInvitationMapper.xml` — `selectInvitationsByTargetPet(petSn)`: 그 반려동물이 대상(`INVTN_TRGT_PET.DEL_YN='N'`)인 초대 중 `JNT_BRUP_INVTN.DEL_YN='N'`인 것을 `JntBrupInvtn`으로 돌려준다
- 바꿀 파일: `pet/service/CaregiverInvitationService.java` — `isPendingInvitationRecipient(mbrSn, petSn)`(트랜잭션 읽기): 위 목록 중 `effectiveStatus == PENDING`이고 `isInvitedMember`가 true인 초대가 하나라도 있으면 true. 만료·이메일 비교는 기존 private 메서드를 그대로 써서 `getInvitation()`과 기준이 같다
- 바꿀 파일: `pet/service/PixelCharacterService.java` — `getCharacterImage`: 양육자면 기존 그대로. 양육자가 아니면 `part=FACE`이고 `isPendingInvitationRecipient`일 때만 `recipientFaceImage(petSn)`, 아니면 기존 거절(`checkCaregiver` 예외). 양육자 판정은 예외를 잡아 분기하지 않고 `petAuthorizer.searchCaregiverPetSns(mbrSn, List.of(petSn))`가 비어 있지 않은지로 한다(`PetAuthorizer`는 `global`이라 고치지 않는다). 받는 사람 허용이 아니면 `checkCaregiver`를 불러 지금과 같은 예외를 낸다
- `recipientFaceImage`: 캐릭터가 있고 오류 확인 중이 아니면 `selectCurrentPhoto`(NOW_INDCT_YN='Y', DEL_YN='N')의 파일을 불러 `CharacterSpec.cropFace`로 자른다. 착용 이미지(`WEAR_IMG_FILE_SN`)는 쓰지 않는다. 사진이 없거나 오류 확인 중이면 종별 기본 캐릭터 얼굴(`currentImage()`와 같은 대체)
- 의존: `PixelCharacterService`(pet) → `CaregiverInvitationService`(pet)는 같은 도메인이고 `CaregiverInvitationService`는 `PixelCharacterService`를 쓰지 않아 순환 없음
- 바꿀 파일: `src/test/.../PixelCharacterServiceTest.java`, `PetCharacterControllerTest.java`, `CaregiverInvitationServiceTest.java` — 받는 사람 face 허용(아이템 장착해도 `selectCurrentPhoto` 사용·`wearImgFileSn` 미사용), 캐릭터 없음·오류 확인 중이면 기본 얼굴, part=full 거절, 초대에 없는 반려동물·수락·거절·취소·만료·삭제된 초대·삭제된 대상 거절, 이메일 불일치 거절, 양육자 기존 동작 불변
- 다른 캐릭터 API 권한은 건드리지 않는다
- 완료 조건: 명령: `./gradlew build -q` 종료 코드 0. 화면: 받는 사람 계정으로 대기 중 초대의 반려동물 `part=face` 200(아이템 장착 캐릭터도 아이템 없는 얼굴, 캐릭터 미생성이면 종별 기본 얼굴), `part=full`·초대에 없는 반려동물·수락·거절·취소·만료 초대의 반려동물은 거절, 양육자 조회는 기존과 동일
- 프론트 연결: 변경 없음(`PetFace`가 이미 이 경로를 부른다)
새 의존성: 없음
- 사람 결정 2026-12-02: 받는 사람 계정(user0094)으로 초대 수락 화면(/mypage/invitations/281)에서 산이 얼굴이 실제 캐릭터로 표시됨(`part=face` 200)을 사람이 확인했다. 아이템 장착 캐릭터는 로컬에 아이템 이미지·캐릭터 파일이 없어 만들 수 없어서, "아이템 없는 얼굴"은 단위 테스트(`selectCurrentPhoto` 사용, `wearImgFileSn` 미사용)로 갈음한다. `part=full`·초대 밖 반려동물·다른 이메일·거절·취소 초대의 403도 단위 테스트로 갈음한다. 삭제된 초대·삭제된 대상을 거르는 SQL 조건(`DEL_YN='N'`)은 미확인으로 남긴다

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
