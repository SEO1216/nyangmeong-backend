# AI 대화(ai) 내부 API·DTO

공통 규칙(응답 껍데기, `Yn` 필드, 정본)은 `docs/api/README.md`에 있다. 이 파일은 Python AI 서버가 호출하는 대화 저장·조회, AI 설정값 조회, AI 건강분석 리포트 입력·저장, 라우팅 매핑표 조회 내부 API와 관리자 라우팅 매핑표 API(SCR-ADM-080)를 담는다. 구현된 API의 정본은 Swagger(`/swagger-ui.html`)다.

## 호출 규칙

- 경로는 `/api` 접두어가 없는 `/internal/ai/conversations`·`/internal/ai/settings`다(`/internal/auth/check`와 같다). nginx 밖에서만 부른다.
- 회원은 쿠키로 판정한다(2026-10-27 ai 저장소 합의). Python은 React에서 받은 `Cookie` 헤더(`access_token`)를 그대로 실어 부르고, 요청에 `mbrSn`을 넣지 않는다. 회원 번호를 받으면 서버 간 키가 없는 상태에서 누구나 남의 대화를 읽고 지울 수 있다.
- 인증 실패는 기존 필터와 같다: 세션 폐기 401 `UNAUTHORIZED`, 정지·탈퇴 403 `MEMBER_INACTIVE`(쿠키 삭제 `Set-Cookie`). Python은 이 본문을 그대로 React에 넘긴다.
- 상태를 바꾸는 요청(POST·PUT·PATCH·DELETE)은 `X-Requested-With: XMLHttpRequest` 헤더가 필요하다(`RequestedWithFilter`). Python은 React의 헤더를 같이 넘긴다.
- 제목·메시지 내용은 서버가 `app.crypto.aes-key-base64`로 암호화해 저장하고 응답에서 복호화한다. Python은 평문만 다룬다.
- 남의 대화나 없는 번호는 같은 404 `NOT_FOUND`다. 없는 반려동물 `petSn`과 양육하지 않는 반려동물 `petSn`도 존재 여부를 알려 주지 않으려고 같은 404 `NOT_FOUND`다(생성·목록 조회 공통).
- `roleCd`는 공통코드 AIMG06이다: `AIMC0024` 사용자, `AIMC0025` AI.

## API 목록

| 메서드 | 경로 | 설명 | 기능 ID | 담당 | 요청 DTO | 응답 DTO |
| --- | --- | --- | --- | --- | --- | --- |
| POST | /internal/ai/conversations | 대화 생성(방과 첫 메시지를 한 트랜잭션으로 저장, 201) | AIM-011-07·11·14 | LJS | ConversationCreateRequest | ConversationSummary |
| GET | /internal/ai/conversations?petSn= | 대화 목록(최신순). petSn을 주면 그 태그만(태그 없는 「전체」 대화 제외) | AIM-011-08·09 | LJS | - | List<ConversationSummary> |
| GET | /internal/ai/conversations/{aiCnvrsRoomSn} | 대화 상세(메시지 `msgSeq` 오름차순, 저장된 요약과 요약 경계선 포함) | AIM-011-10 | LJS | - | ConversationResponse |
| POST | /internal/ai/conversations/{aiCnvrsRoomSn}/messages | 메시지 추가(사용자·AI, 순서는 서버가 매김, 201) | AIM-011-10·14 | LJS | ConversationMessageCreateRequest | ConversationMessageResponse |
| PATCH | /internal/ai/conversations/{aiCnvrsRoomSn} | 대화 제목 수정(첫 답변 요약 제목, Python이 1회 호출, 200) | AIM-011-11 | LJS | ConversationTitleUpdateRequest | ConversationSummary |
| PUT | /internal/ai/conversations/{aiCnvrsRoomSn}/summary | 대화 요약 저장(방마다 1행, `AI_CNVRS_SMRY`). 행이 없으면 등록, 있으면 새 `smryEndMsgSeq`가 저장된 값보다 클 때만 요약·경계선을 함께 바꾸고(비교와 쓰기는 한 UPDATE 문), 같거나 작으면 그대로. 응답 200 data 없음. 남의·없는 대화 404 `NOT_FOUND`, `smryEndMsgSeq`가 그 대화의 마지막 `msgSeq`(완료 여부 무관)보다 크면 400 `INVALID_INPUT_VALUE`. `X-Requested-With` 필요. 명세 기능 ID 없음(ai 세션 요청 2026-11-24) | - | LJS | ConversationSmrySaveRequest | - |
| DELETE | /internal/ai/conversations/{aiCnvrsRoomSn} | 대화 삭제(물리 삭제, 메시지·요약 CASCADE, 200) | AIM-011-13 | LJS | - | - |
| GET | /internal/ai/settings | AI 설정값(응답 토큰 상한·대화 턴 수). 설정 행이 없으면 기본 4500·6 | AIM-002-02·11 | LJS | - | AiSettingResponse |
| GET | /internal/ai/register-context | 등록 카드 컨텍스트. 쿠키 회원이 양육하는 반려동물 전부(공동양육 포함)와 각자의 케어 항목 이름. 반려동물이 없으면 빈 배열. 반려동물 목록은 외부 AI에 보내지 않는다 | AIM-012-04·08 | LJS | - | List<RegisterContextPet> |
| GET | /internal/ai/pets/{petSn}/health-report-input?baseYmd= | AI 건강분석 리포트의 분석 입력과 저장본. 쿠키 회원이 양육하는 반려동물만(남의 반려동물 403 `PET_ACCESS_DENIED`, 없는 반려동물 404 `PET_NOT_FOUND`). `baseYmd`(KST 오늘, 필수, 없거나 형식이 틀리면 400 `BAD_REQUEST`) 포함 14일 일상기록과 `baseYmd` 이전 가장 최근 완료(HLTC0006) 검진 1회의 참고 범위 밖 검사 수치. `rfrshPsblYn`은 저장본이 없거나 저장 기준일이 `baseYmd`와 다르거나 그날 새로고침 0회면 true, `autoRgnrPsblYn`은 저장본이 없거나 저장 기준일이 다르거나 그날 자동 재생성 5회 미만이면 true. 명세 밖 추가 요청(ai 저장소 `docs/api/healthreport.md`) | MAN-006 | LJS | - | HealthReportContextResponse |
| PUT | /internal/ai/pets/{petSn}/health-report | AI 건강분석 리포트 저장. 반려동물당 1행 덮어쓰기(`AI_HLTH_RPT`). 저장본이 없거나 기준일이 바뀌면 두 횟수를 0부터 센다. `rfrshYn: true`면 새로고침 횟수 +1(그날 이미 1회면 409 `HEALTH_REPORT_REFRESH_LIMIT`), 같은 기준일에 `rfrshYn: false`면 자동 재생성 횟수 +1(그날 이미 5회면 409 `HEALTH_REPORT_AUTO_LIMIT`). 그날 첫 생성은 세지 않는다. 저장본보다 이른 기준일·형식 오류는 400 `INVALID_INPUT_VALUE`. 응답 200 data 없음. `X-Requested-With` 필요 | MAN-006 | LJS | HealthReportSaveRequest | - |
| GET | /internal/ai/routes | 라우팅 매핑표(FN-AIM-004-09에서 쓰는 지시어 → 화면). 사용 중(`USE_YN='Y'`) 행만 `prrtSeq`·`aiRoutMpngSn` 순. 이동 방식이 라우팅 대상 아님·제외·보류(AIMC0034~0036)인 행도 준다(Python이 이동하지 않는 행으로 거른다). 관리자가 바꾸면 다음 호출부터 반영(캐시 없음). Python은 DB에 붙지 않아 `data/routing.yaml` 대신 이 API를 쓴다(연결은 ai 저장소) | ADM-080-04 | LJS | - | List<AiRouteResponse> |
| GET | /internal/ai/tools | AI 매니저 도구 목록. `@AiTool`을 붙인 컨트롤러 메서드의 호출 경로·칸(경로 변수·쿼리·요청 본문 camelCase)·필수·검증(`@Size`→`minLength`·`maxLength`, `@Min`·`@Max`→`min`·`max`, `@DecimalMin`·`@DecimalMax`→`min`·`max`(경계 포함·정수 값일 때만, `@Min`·`@Max`가 먼저), `@Positive`→`positive`, `@Pattern`→`pattern`, `@Digits`→`precision`·`scale`)·조건부 규칙(`@AiRequiredIf`·`@AiOneOf`)·공통코드 값(`@AiCode`, 사용 중 코드만). **쿠키 없이** 부른다(`app.security.permit-all-paths`, Python 기동 때 호출). 쿼리 칸은 `@RequestParam`, `@ModelAttribute` 검색 조건의 필드(경로 변수와 이름이 같은 필드는 서비스가 경로 값으로 덮어쓰므로 뺀다), `PageQuery`의 `page`(min 1)·`size`(min 1·max 50, `sort`는 싣지 않음)에서 온다. 목록·중첩 객체 칸이 있는 도구는 빼고 WARN 로그. `version`은 코드 값 포함, `structureVersion`은 코드 값 제외 SHA-256. 400 오류 모양은 기존 그대로(`data: [{field, message}]`). 일정·케어 항목 등록의 서비스 검사(공통코드 값·조건부 필수)도 `data`에 칸 이름을 담는다(쓰기 도구가 붙은 서비스 범위는 아래 Param 절). multipart 칸은 `file`, 목록 칸은 `array`+`items`(번호 목록은 `array`+`itemType`, 쿼리 번호 목록 `@RequestParam List<Long>`·`List<Integer>`도 `in: query`+`array`+`itemType`), Java enum 칸은 `string`+`values`(enum 목록은 `array`+`itemType: string`+`values`), 중복 방지 키는 `generated`. 명세 기능 ID 추가 전(ai 저장소 `docs/design/tool-catalog.md` 3절) | AIM-012-05·06·07·13 | LJS | - | AiToolCatalogResponse |

탈퇴 회원 대화 파기(AIM-011-19)는 API가 아니라 `scheduler/AiConversationPurgeJob`이 매일 03:00 KST에 한다. Python의 `DELETE /internal/v1/members/{mbrSn}/conversations`는 쓰지 않는다.

미완료(`cmptnYn=false`) 메시지를 완료로 바꾸는 API는 두지 않는다. [다시 생성]은 새 메시지를 덧붙이고, Python이 미완료 메시지를 AI 컨텍스트에서 뺀다(2026-10-28 ai 세션 합의, FN-AIM-002-07).

## 관리자 API

관리자 쿠키로 부른다(`/api` 접두어, 아래 경로는 `/api` 뒤). 일반 회원은 403 `ADMIN_ONLY`. 등록·수정·삭제는 `X-Requested-With` 필요, 감사 로그(`MNGR_TASK_LOG`, 대상 `AI_ROUT_MPNG`)를 남긴다. 우선순위 `prrtSeq`는 삭제 안 된 행 전체에서 1부터 빈틈없이 매기고, 등록·수정·삭제 때마다 다시 매긴다(기준 데이터의 No×10은 첫 저장 때 1~N으로 바뀐다). 같은 길이로 일치하면 위쪽 행이 먼저다(FN-ADM-080-03). 화면 ID 선택지는 서버가 주지 않는다(프론트 `docs/routes.md` 기준 목록). 초기 데이터는 기준 데이터 `[3] AI 라우팅 매핑`(부록 A, FN-ADM-080-05)

| 메서드 | 경로 | 설명 | 기능 ID | 담당 | 요청 DTO | 응답 DTO |
| --- | --- | --- | --- | --- | --- | --- |
| GET | /admin/ai/routes?q= | 라우팅 매핑표. 사용 안 함 포함, `prrtSeq`·`aiRoutMpngSn` 순, 페이지 없음. `q`는 공백을 뺀 값이 공백을 뺀 지시어(`instKwrdCn`)에 들어 있는 행, 없거나 공백뿐이면 전체 | ADM-080-01 | LJS | - | List<AdminAiRouteSummary> |
| POST | /admin/ai/routes | 매핑 등록(201). `prrtSeq` 자리에 넣고 나머지를 한 칸씩 민다(없으면 맨 아래, 행 수보다 크면 맨 아래). `domnNm`은 서버가 `scrnId`의 `SCR-` 뒤 세 글자로 정한다(없거나 모양이 다르면 `ETC`). 형식이 틀리면 400 `INVALID_INPUT_VALUE` | ADM-080-02·03 | LJS | AdminAiRouteSaveRequest | AdminAiRouteCreateResponse |
| PATCH | /admin/ai/routes/{aiRoutMpngSn} | 매핑 수정(보낸 칸만). `prrtSeq`를 보내면 그 자리로 옮기고 나머지를 민다. 아무 칸도 없거나 형식이 틀리면 400 `INVALID_INPUT_VALUE`, 없는·삭제된 행 404 `AI_ROUTE_NOT_FOUND` | ADM-080-02·03 | LJS | AdminAiRouteSaveRequest | AdminAiRouteSummary |
| DELETE | /admin/ai/routes/{aiRoutMpngSn} | 매핑 삭제(`DEL_YN='Y'`), 뒤 순위를 한 칸씩 당긴다. 응답 200 data 없음. 없는·이미 삭제된 행 404 `AI_ROUTE_NOT_FOUND` | ADM-080-02 | LJS | - | - |

## DTO

### ConversationCreateRequest
쓰는 API: POST /internal/ai/conversations
| 필드 | 타입 | 필수 | 검증·설명 | 근거 |
| --- | --- | --- | --- | --- |
| petSn | Long | N | null이면 「전체」 대화. 값이 있으면 양육자만 | AI_CNVRS_ROOM.PET_SN, AIM-011-08 |
| cnvrsTtl | String | Y | 1~200자, 서버가 암호화 | AI_CNVRS_ROOM.CNVRS_TTL_ENC, AIM-011-11 |
| cnvrsCn | String | Y | 1~1000자, 첫 메시지(사용자 역할, `msgSeq` 1) | AI_CNVRS_MSG.CNVRS_CN_ENC, AIM-011-07 |

### ConversationMessageCreateRequest
쓰는 API: POST /internal/ai/conversations/{aiCnvrsRoomSn}/messages
| 필드 | 타입 | 필수 | 검증·설명 | 근거 |
| --- | --- | --- | --- | --- |
| roleCd | String | Y | `AIMC0024`·`AIMC0025` | AI_CNVRS_MSG.ROLE_CD |
| cnvrsCn | String | Y | 사용자(`AIMC0024`) 1~1,000자, AI(`AIMC0025`) 1~10,000자. 넘으면 400 `INVALID_INPUT_VALUE`. AI 답변은 의료 고지를 포함해 자르지 않고 저장한다 | AI_CNVRS_MSG.CNVRS_CN_ENC, AIM-001-04, AIM-002-03 |
| cmptnYn | Boolean | N | 기본 true. false면 미완료 답변 | AI_CNVRS_MSG.CMPTN_YN, AIM-002-07 |

### ConversationTitleUpdateRequest
쓰는 API: PATCH /internal/ai/conversations/{aiCnvrsRoomSn}
| 필드 | 타입 | 필수 | 검증·설명 | 근거 |
| --- | --- | --- | --- | --- |
| cnvrsTtl | String | Y | 1~200자, 공백만 불가, 서버가 암호화 | AI_CNVRS_ROOM.CNVRS_TTL_ENC, AIM-011-11 |

### ConversationSmrySaveRequest
쓰는 API: PUT /internal/ai/conversations/{aiCnvrsRoomSn}/summary
| 필드 | 타입 | 필수 | 검증·설명 | 근거 |
| --- | --- | --- | --- | --- |
| smryCn | String | Y | 1~2,000자, 공백만 불가, 서버가 암호화 | AI_CNVRS_SMRY.SMRY_CN_ENC |
| smryEndMsgSeq | Integer | Y | 1 이상, 요약에 넣은 마지막 메시지의 `msgSeq`. 그 대화의 마지막 `msgSeq`보다 크면 400 | AI_CNVRS_SMRY.SMRY_END_MSG_SEQ |

### ConversationSummary
쓰는 API: POST·PATCH·GET /internal/ai/conversations
| 필드 | 타입 | 필수 | 검증·설명 | 근거 |
| --- | --- | --- | --- | --- |
| aiCnvrsRoomSn | Long | Y | | AI_CNVRS_ROOM.AI_CNVRS_ROOM_SN |
| petSn | Long | N | 태그 없으면 null | AI_CNVRS_ROOM.PET_SN |
| cnvrsTtl | String | Y | 복호화한 제목 | AI_CNVRS_ROOM.CNVRS_TTL_ENC |
| regDt | LocalDateTime | Y | | AI_CNVRS_ROOM.REG_DT |

### ConversationResponse
쓰는 API: GET /internal/ai/conversations/{aiCnvrsRoomSn}. ConversationSummary 필드 + 아래.
| 필드 | 타입 | 필수 | 검증·설명 | 근거 |
| --- | --- | --- | --- | --- |
| messages | List<ConversationMessageResponse> | Y | `msgSeq` 오름차순 | AI_CNVRS_MSG |
| smryCn | String | N | 복호화한 요약. 요약이 없으면 null | AI_CNVRS_SMRY.SMRY_CN_ENC |
| smryEndMsgSeq | Integer | N | 요약에 넣은 마지막 메시지의 `msgSeq`. 요약이 없으면 null | AI_CNVRS_SMRY.SMRY_END_MSG_SEQ |

### ConversationMessageResponse
쓰는 API: GET 상세, POST .../messages
| 필드 | 타입 | 필수 | 검증·설명 | 근거 |
| --- | --- | --- | --- | --- |
| aiCnvrsMsgSn | Long | Y | | AI_CNVRS_MSG.AI_CNVRS_MSG_SN |
| roleCd | String | Y | `AIMC0024`·`AIMC0025` | AI_CNVRS_MSG.ROLE_CD |
| cnvrsCn | String | Y | 복호화한 내용 | AI_CNVRS_MSG.CNVRS_CN_ENC |
| msgSeq | Integer | Y | 대화 안의 순서(1부터) | AI_CNVRS_MSG.MSG_SEQ |
| cmptnYn | boolean | Y | 완료 여부 | AI_CNVRS_MSG.CMPTN_YN |
| regDt | LocalDateTime | Y | | AI_CNVRS_MSG.REG_DT |

### AiSettingResponse
쓰는 API: GET /internal/ai/settings
| 필드 | 타입 | 필수 | 검증·설명 | 근거 |
| --- | --- | --- | --- | --- |
| aiTknUplmtCnt | int | Y | 응답 최대 생성 토큰 수(기본 4500) | SYS_STNG.AI_TKN_UPLMT_CNT, AIM-002-02 |
| aiCnvrsTurnCnt | int | Y | 컨텍스트로 넘기는 최근 대화 턴 수(기본 6) | SYS_STNG.AI_CNVRS_TURN_CNT, AIM-002-11 |

### RegisterContextPet
쓰는 API: GET /internal/ai/register-context
| 필드 | 타입 | 필수 | 검증·설명 | 근거 |
| --- | --- | --- | --- | --- |
| petSn | Long | Y | | PET.PET_SN, AIM-012-04 |
| petNm | String | Y | 문장 속 이름과 대조 | PET.PET_NM, AIM-012-04 |
| petSeNm | String | N | 종 이름(공통코드 PETG01 이름, 예: 강아지·고양이). 같은 이름 반려동물 구별용. 코드가 공통코드에 없으면 null | PET.PET_SE_CD → COM_CD.COM_CD_NM, AIM-012-04 |
| vrtyNm | String | N | 품종 이름. 없으면 직접 입력 품종, 둘 다 없으면 null. 같은 이름 반려동물 구별용 | VRTY.VRTY_NM / PET.VRTY_DRCT_INPT_NM, AIM-012-04 |
| careArtclNms | List<String> | Y | 그 반려동물의 케어 항목 이름(삭제 제외, 등록순). 없으면 빈 배열. 케어 항목 목록 service(JAJ) 연결 전까지 빈 배열 | CARE_ARTCL.CARE_ARTCL_NM, AIM-012-08 |

### AiToolCatalogResponse
쓰는 API: GET /internal/ai/tools
| 필드 | 타입 | 필수 | 검증·설명 | 근거 |
| --- | --- | --- | --- | --- |
| version | String | Y | 도구 목록(코드 값 포함) 키 정렬 JSON의 SHA-256(64자) | tool-catalog.md 3-2 |
| structureVersion | String | Y | 코드 값을 뺀 같은 해시. 스냅샷 비교용 | tool-catalog.md 3-2 |
| tools | List<AiToolResponse> | Y | 도구 이름순 | |

### AiToolResponse
쓰는 API: GET /internal/ai/tools
| 필드 | 타입 | 필수 | 검증·설명 | 근거 |
| --- | --- | --- | --- | --- |
| name | String | Y | Python 설명과 짝짓는 키(예: `draft_schedule`, `draft_care_item`, `list_my_care_schedules`). 건강 READ 16개: `list_my_care_schedules`(회원 단위, 1마리 주소 `/pets/{petSn}/care-schedules`는 도구가 아니다)·`list_care_items`·`list_care_completions`·`list_daily_health_records`·`list_checkups`·`get_checkup`·`list_prescriptions`·`list_inspection_values`·`list_etc_inspections`·`list_repeat_preventions`·`get_health_indicators`·`list_observation_items`·`list_observation_cycles`·`get_observation_photo`(관찰 회차 사진 이미지, `response: "file"`, 회차 번호 `obsrvCyclSn`은 `list_observation_cycles`에서, 2026-12-01)·`get_checkup_attachment_file`(검진기록 첨부 파일, `response: "file"`, 이미지 또는 PDF — ai 실행기는 image/*가 아니면 열 수 없음으로 돌린다, 번호 `ckupRcdAtchSn`은 `list_checkup_attachments`에서, 2026-12-01). 가계부 READ 9개: `list_expenses`·`get_expense_total`·`list_expense_months`·`get_expense_statistics`·`list_expense_pets`·`get_receipt`·`get_receipt_image`(영수증 원본 이미지, `response: "file"`, 2026-12-01)·저장 전 확인 `check_expense_duplicates`(POST `/expenses/duplicate-check`, `draft_expense`와 같은 본문, 저장하지 않음)·`check_receipt_save`(POST `/receipts/{recptSn}/save-check`, 저장하지 않음, 2026-11-27). 반려동물 READ 13개: `list_pets`·`get_pet`·`list_caregivers`·`list_sent_caregiver_invitations`(보낸 초대)·`list_received_caregiver_invitations`(받은 만료 전 대기 초대 — 수락·거절 카드의 초대 번호, 2026-12-01)·`list_daily_missions`·`get_points`·`list_point_ledgers`·`list_pixel_characters`·`get_pixel_character`·`list_shop_items`(보유 여부 `hldYn`, 보유 아이템 GET이 따로 없다)·`get_pet_character_image`(캐릭터 이미지, `response: "file"`, 쿼리 `part`는 문자열 full 전신·face 얼굴, 기본 full)·`get_item_image`(아이템 이미지, `response: "file"`, 번호는 `list_shop_items`에서, 2026-12-01). 커뮤니티 READ 8개: `list_posts`·`list_health_tips`·`get_popular_photo`·`get_post`·`list_comments`·`list_lost_reports`·`list_care_recruitments`·`list_news`. 플레이스 READ 2개: `list_places`·`list_place_bookmarks`. 고객센터 READ 1개: `list_faqs`. 파일 READ(`response: "file"`, 2026-12-01): 고객센터 `get_inquiry_image`(내 1:1 문의 첨부 이미지, 번호는 `get_inquiry`에서)·`get_shared_file`(공용 파일 `GET /api/files/{atchFileSn}`, 공지 본문 `![](/api/files/{n})` 이미지, domain 목록에 global이 없어 support). 사이트 기능 전체 표(프론트 `docs/ai-coverage.md`)의 읽기 후보 25개(2026-11-27): 커뮤니티 `get_care_match`·`get_care_recruitment`·`get_minimum_wage`·`get_chat_unread_count`(수만)·`get_today_story`·`get_lost_report`·`get_news`, 건강 `get_health_dashboard_widgets`·`get_care_mission_progress`·`list_checkup_attachments`(첨부 목록, 파일 자체는 `get_checkup_attachment_file`), 회원 `get_service_tutorial`·`list_terms`·`get_terms`, 알림 `list_notifications`(탭 `tab`은 싣지 않는다, 행마다 `tab`이 있다)·`get_unread_notification_count`·`get_notification_settings`, 반려동물 `list_breeds`·`get_caregiver_invitation`(받은 초대)·`get_pet_limit`·`list_main_shortcuts`·`list_point_ledger_months`, 고객센터 `list_inquiries`·`get_inquiry`·`list_notices`·`get_notice`. 건강 CARD 30개: `draft_schedule`·`draft_schedule_update`·`draft_care_item`·`draft_care_item_update`·`draft_care_completion`·`draft_daily_health_record`·`draft_daily_health_record_update`·`draft_checkup_update`·`draft_prescription_update`·`draft_etc_inspection_update`·`draft_inspection_value_update`(참고범위 `refRange`는 싣지 않는다)·`draft_observation_cycle_update`(multipart, 비우기 `clearFields`는 싣지 않는다)·삭제 `delete_schedule`·`delete_care_item`·`cancel_care_completion`·`delete_daily_health_record`·`delete_checkup`·`delete_prescription`·`delete_etc_inspection`·`delete_observation_cycle`·`delete_repeat_prevention`(DELETE, 본문 없이 경로 칸만)·`draft_observation_item`(multipart, 관찰 항목 + 1회차. 대화창 피부 사진 분석 결과를 지속 관찰에 남길 때도 쓴다, 부위 `obsrvRegnCd` HLTG16)·`draft_observation_cycle`(multipart)·`draft_inspection_values`(검사결과지 PDF 검사 수치 저장, `values[]` 줄 목록. 코드·직접입력명 중 하나 필수는 rules로 싣지 못해 서비스 400 `values[i].inspArtclCd`로 알린다)·등록 `draft_checkup`(검진기록 직접 등록, 옮겨 연결할 일정 `schdlSn`)·`draft_prescription`·`draft_etc_inspection`·`draft_repeat_prevention`(직접입력 주기 HLTC0042면 `cycleDrctInptDayCnt` 필수)·종료·취소 `end_observation_item`(POST, 본문 없이 경로 칸만)·`cancel_last_dose`(투약 오늘 마지막 1회 취소, DELETE, 경로 칸만). 일괄 등록(건강 일지 `bulk`·처방약 `bulk-save`)·화면 설정 저장(케어리스트 표시 항목·대시보드 항목)·검진 첨부는 도구가 아니다(2026-11-27, 영수증 직접 입력 검진기록은 가계부 CARD `draft_receipt_checkup`). 반려동물 CARD 12개: `draft_pet_update`·`draft_pet`(반려동물 등록, 품종 `vrtySn`·`vrtyDrctInptNm` 중 하나, 털색 직접입력 PETC0017이면 `colrDrctInptNm`, 범위 직접 입력 `bdwgRngDrctInptYn`=Y면 `minBdwg`·`maxBdwg` 필수)·`set_representative_pet`(대표 지정, POST 경로 칸만)·`draft_caregiver_invitation`(공동양육 초대 발송, 이메일로 알림이 간다)·`accept_caregiver_invitation`(`petSns` 고른 반려동물, 고르지 않은 것은 거절)·`reject_caregiver_invitation`·`cancel_caregiver_invitation`(보낸 초대 취소, 둘 다 POST 경로 칸만)·`draft_equipped_items`(착용 저장 PUT, 목록에 없는 보유 아이템은 해제·빈 목록이면 전부 해제)·`draft_item_purchase`(아이템 구매, 포인트 차감, `idmptDmndId` generated)·삭제 `delete_pet`(반려동물 삭제, 주양육자만, 캐릭터·건강기록까지 지워진다)·`unlink_caregiver`(공동양육 연동 해제, `brupRelSn`은 `list_caregivers`에서)·`delete_caregiver_invitation`(취소한 보낸 초대 삭제, 셋 다 DELETE 경로 칸만). 메인 바로가기 저장(본문이 최상위 배열)은 도구가 아니다(2026-11-27). 가계부 CARD 8개: `draft_expense`(실행 전 React가 같은 본문으로 `/duplicate-check`)·`draft_expense_update`·`draft_expense_limit`·`draft_receipt_save`·`draft_receipt_checkup`(영수증 인식 실패 뒤 직접 입력 검진기록 등록, 쿼리 `petSn`, `idmptDmndId` generated, 가계부 없음)·`delete_expense`(한 건)·`delete_expenses`(여러 건 삭제 DELETE `/expenses`, 쿼리 번호 목록 `expndSn` 필수, 번호는 `list_expenses`에서, 2026-11-27)·`delete_expenses_by_condition`(조건 전체 삭제 POST `/expenses/bulk-delete`, `expectedCnt`는 같은 조건 `get_expense_total`의 `expndCnt` − 제외 수, 다르면 409 `EXPENSE_BULK_DELETE_CHANGED`, 2026-11-27). 플레이스 CARD 2개: `delete_place_bookmark`·`draft_place_bookmark`(장소 즐겨찾기 저장, 본문 `plcSn`). 고객센터 1:1 문의 작성·수정·삭제는 도구가 아니다(실제 문의가 접수되는 일, 2026-11-27). 회원 CARD 3개: `draft_member_nickname_update`(닉네임 변경, 본문 `mbrNcnm`)·`draft_member_profile_update`(프로필 사진 변경 multipart, `profilePhoto`·`profilePhotoReset`. 휴대전화번호 `mblTelno`는 외부 AI에 보내지 않으려고 싣지 않는다)·`mark_service_tutorial_viewed`(튜토리얼 봤음 저장 PUT, 본문 없음, 멱등). 알림 CARD 3개: `mark_all_notifications_read`(본문 없음)·`mark_notification_read`(경로 칸만)·`draft_notification_settings`(알림 설정 저장 PUT, 본문 8칸 모두 필수, 사전 알림 시점 `leadTimes`는 `array`+`itemType: string`+`values` TODAY·D1·D3·D7, 케어 일정 ON인데 비면 400 `data[0].field`=leadTimes, 2026-11-27). 수정 도구의 서비스 검사 400은 `data[].field`에 칸 이름을 담는다. 도구 목록이 싣지 못하는 칸은 `@AiExclude`로 그 칸만 뺀다. 1:1 채팅(쓰기·목록·상세·메시지, 상대 회원이 보낸 글), 내 회원정보 조회 `GET /members/me`(복호화한 이메일·휴대전화), 채팅 사진·관리자·내부(`/internal`) 파일 GET은 도구가 아니다. 읽기 결과 자르기는 Java가 기존 `size`·페이지 상한 그대로, 그 밖은 Python 요약(tool-catalog.md 9절) | `@AiTool.name` |
| domain | String | Y | `health`·`expense`·`pet`·`community`·`place`·`support`·`member`·`notification` | `@AiTool.domain` |
| kind | String | Y | `READ`(Python이 바로 실행)·`CARD`(확인 카드) | `@AiTool.kind` |
| call | Object | Y | `{method, path, contentType}`. path는 `{petSn}` 같은 경로 변수 그대로. `contentType`은 multipart 요청일 때만 `multipart/form-data`(그 밖은 키째 없다) | 컨트롤러 매핑 |
| params | Map<String, Param> | Y | 키는 칸 이름. 값은 아래 Param. 값이 없는 속성은 키째 없다 | |
| rules | List<Rule> | Y | `{requiredIf: {field, when, equals}}` 또는 `{oneOf: [칸…]}`. 조건 값이 여럿이면 값마다 한 줄. 없으면 빈 배열 | `@AiRequiredIf`·`@AiOneOf` |
| response | String | N | 응답 종류. 파일(이미지 등 바이트)을 돌려주는 도구만 `file`, 그 밖(JSON `ApiResponse`)은 키째 없다. `file`이면 실행하는 쪽은 본문을 JSON이 아닌 파일로 받고 `Content-Type`으로 종류를 안다(예: `get_observation_photo`·`get_checkup_attachment_file`·`get_receipt_image`·`get_inquiry_image`·`get_pet_character_image`·`get_item_image`·`get_shared_file`, 2026-12-01) | 컨트롤러 반환 타입 `ResponseEntity<byte[]>` |

Param: `in`(`path`·`query`·`body`. multipart 요청의 칸도 `body`), `type`(`string`·`long`·`int`·`decimal`·`boolean`·`date`·`time`·`datetime`·`code`·`file`·`array`), `group`(코드 그룹), `required`(true일 때만), `minLength`·`maxLength`, `min`·`max`, `positive`, `pattern`(`YearMonth` 칸은 `string` + `^\d{4}-(0[1-9]|1[0-2])$`), `precision`·`scale`, `codes`(`[{cd, nm}]`, `code` 칸만), `minItems`(`array` 칸, `@NotEmpty` → 1, `@Size(min)`), `itemType`(`array` 칸이 번호 목록 `List<Long>`·`List<Integer>`일 때 한 값의 타입 `long`·`int`, enum 목록 `List<enum>`이면 `string`. 이때 `items`는 없다. 예: `petSns`·`itemSns`·`leadTimes`), `values`(고를 수 있는 값 목록. Java enum 칸(`string`)이나 enum 목록 칸(`array`+`itemType: string`)일 때만, enum 상수 이름을 선언 순서대로. 요청 본문에 그 이름 그대로 보낸다. 예: `leadTimes` TODAY·D1·D3·D7, 2026-11-27), `items`(`array` 칸 한 줄의 칸들. 같은 Param 모양이고 `in`이 없다. 중첩 가능, 예: `draft_receipt_save`의 `pets[].drugs[]`), `generated`(`@AiGenerated`, 실행하는 쪽이 만드는 값. 지금은 `uuid`뿐, 이 칸은 `required`를 싣지 않는다. 예: 중복 방지 키 `idmptDmndId`).

- `file`은 multipart 요청 본문에만 싣는다(쿼리·`items` 안이면 도구를 뺀다). `array`는 `List<record>`(`items`)와 번호 목록 `List<Long>`·`List<Integer>`와 enum 목록 `List<enum>`(`itemType`)만(고를 값을 모르는 `List<String>` 등은 도구를 뺀다). 쿼리 칸 `array`는 `@RequestParam` 번호 목록(`List<Long>`·`List<Integer>`)만, 필수면 `minItems` 1. 실행하는 쪽은 같은 이름을 되풀이해 보낸다(`?expndSn=1&expndSn=2`, 2026-11-27)
- 요청 본문 칸 중 경로 변수와 이름이 같은 칸은 뺀다(INFO 로그 `[AiTool] 경로 변수와 같은 본문 칸 뺌`). 예: 일정 수정 본문 `petSn`(다른 반려동물로 옮기기)은 AI 도구로 쓰지 않는다
- 서비스 검사 400의 칸 이름(`data: [{field, message}]`)은 일정·케어 항목에 더해 일상 건강기록 등록·관찰 회차 추가·반려동물 수정(등록도 같은 검사)·공동양육 초대 수락(대상 아닌 반려동물 `petSns`)·지출 등록·수정·영수증 저장도 담는다. 목록 칸은 `lines[1].petSn`·`pets[0].drugs[0].mdcnEndYmd`처럼 Bean Validation과 같은 모양

### HealthReportContextResponse
쓰는 API: GET /internal/ai/pets/{petSn}/health-report-input
| 필드 | 타입 | 필수 | 검증·설명 | 근거 |
| --- | --- | --- | --- | --- |
| input | HealthReportInputResponse | Y | 분석 입력 | MAN-006 |
| report | HealthReportResponse | N | 그 반려동물의 저장본(기준일과 관계없이 최근 1건). 없으면 null | AI_HLTH_RPT |
| rfrshPsblYn | Boolean | Y | `baseYmd`에 새로고침할 수 있는가 | AI_HLTH_RPT.RFRSH_NMTM |
| autoRgnrPsblYn | Boolean | Y | `baseYmd`에 자동 재생성할 수 있는가 | AI_HLTH_RPT.AUTO_RGNR_NMTM |

### HealthReportInputResponse
쓰는 API: GET /internal/ai/pets/{petSn}/health-report-input
| 필드 | 타입 | 필수 | 검증·설명 | 근거 |
| --- | --- | --- | --- | --- |
| petNm | String | Y | | PET.PET_NM |
| petSeCd | String | Y | PETG01 | PET.PET_SE_CD |
| vrtyNm | String | N | 품종 이름, 품종이 없으면 직접 입력명 | VRTY.VRTY_NM, PET.VRTY_DRCT_INPT_NM |
| ageMm | Integer | Y | `baseYmd` 기준 만 개월 | PET.PET_BRDT |
| nutrYn | Boolean | Y | 중성화 | PET.NUTR_YN |
| goalBdwg | BigDecimal | N | 목표체중 | PET.GOAL_BDWG |
| weights | List<HealthReportDailySummary> | Y | 체중(HLTC0014). 그날 마지막 기록. 날짜 오름차순, 기록 없는 날은 빠짐 | DAILY_HLTH_RCD |
| meals | List<HealthReportDailySummary> | Y | 식사량(HLTC0015). 그날 합계 | DAILY_HLTH_RCD |
| waters | List<HealthReportDailySummary> | Y | 음수량(HLTC0016). 그날 합계 | DAILY_HLTH_RCD |
| walks | List<HealthReportDailySummary> | Y | 산책(HLTC0018). 그날 합계 | DAILY_HLTH_RCD |
| stools | List<HealthReportStoolSummary> | Y | 배변(HLTC0017). 기록마다 한 줄, 기록 시각 오름차순 | DAILY_HLTH_RCD |
| latestCkupYmd | LocalDate | N | `baseYmd` 이전 가장 최근 완료 검진일. 없으면 null | SCHDL.SCHDL_DT |
| inspOutOfRange | List<HealthReportInspectionSummary> | Y | 그 검진의 참고 범위 밖 검사 수치. 없으면 빈 배열 | INSP_NVL |

### HealthReportDailySummary
쓰는 API: GET /internal/ai/pets/{petSn}/health-report-input
| 필드 | 타입 | 필수 | 검증·설명 | 근거 |
| --- | --- | --- | --- | --- |
| ymd | LocalDate | Y | 기록일 | DAILY_HLTH_RCD.RCD_DT |
| rcdNvl | BigDecimal | Y | 하루 값 | DAILY_HLTH_RCD.RCD_NVL |

### HealthReportStoolSummary
쓰는 API: GET /internal/ai/pets/{petSn}/health-report-input
| 필드 | 타입 | 필수 | 검증·설명 | 근거 |
| --- | --- | --- | --- | --- |
| ymd | LocalDate | Y | 기록일 | DAILY_HLTH_RCD.RCD_DT |
| crsdSttsCdNm | String | Y | 배변 상태 이름(HLTG10) | DAILY_HLTH_RCD.CRSD_STTS_CD |

### HealthReportInspectionSummary
쓰는 API: GET /internal/ai/pets/{petSn}/health-report-input
| 필드 | 타입 | 필수 | 검증·설명 | 근거 |
| --- | --- | --- | --- | --- |
| inspArtclNm | String | Y | 검사항목 이름(HLTG12), 직접 입력 항목이면 직접 입력명 | INSP_NVL.INSP_ARTCL_CD·INSP_ARTCL_DRCT_INPT_NM |
| rsltNvl | BigDecimal | Y | | INSP_NVL.RSLT_NVL |
| unitNm | String | Y | | INSP_NVL.UNIT_NM |
| refLlmtNvl | BigDecimal | N | | INSP_NVL.REF_LLMT_NVL |
| refUplmtNvl | BigDecimal | N | | INSP_NVL.REF_UPLMT_NVL |

### HealthReportResponse
쓰는 API: GET /internal/ai/pets/{petSn}/health-report-input
| 필드 | 타입 | 필수 | 검증·설명 | 근거 |
| --- | --- | --- | --- | --- |
| rptTtl | String | Y | | AI_HLTH_RPT.RPT_TTL |
| tips | List<String> | Y | | AI_HLTH_RPT.ANLS_CN(JSON 배열) |
| inputHash | String | Y | 소문자 16진 64자 | AI_HLTH_RPT.INPT_HASH |
| crtDt | LocalDateTime | Y | 리포트를 저장한 시각 | AI_HLTH_RPT.CRT_DT |

### HealthReportSaveRequest
쓰는 API: PUT /internal/ai/pets/{petSn}/health-report
| 필드 | 타입 | 필수 | 검증·설명 | 근거 |
| --- | --- | --- | --- | --- |
| baseYmd | LocalDate | Y | 기준일(KST 오늘). 저장본보다 이르면 400 | AI_HLTH_RPT.BASE_YMD |
| rptTtl | String | Y | 1~20자 | AI_HLTH_RPT.RPT_TTL |
| tips | List<String> | Y | 1~3개, 각 1~40자 | AI_HLTH_RPT.ANLS_CN |
| inputHash | String | Y | 16진 64자(SHA-256), 소문자로 저장 | AI_HLTH_RPT.INPT_HASH |
| rfrshYn | Boolean | Y | 새로고침으로 만든 리포트인가 | AI_HLTH_RPT.RFRSH_NMTM |

### AiRouteResponse
쓰는 API: GET /internal/ai/routes
| 필드 | 타입 | 필수 | 검증·설명 | 근거 |
| --- | --- | --- | --- | --- |
| aiRoutMpngSn | Long | Y | | AI_ROUT_MPNG.AI_ROUT_MPNG_SN |
| trgtScrnNm | String | Y | | AI_ROUT_MPNG.TRGT_SCRN_NM |
| scrnId | String | N | | AI_ROUT_MPNG.SCRN_ID |
| scrnParamCn | String | N | 예 `cat=hospital` | AI_ROUT_MPNG.SCRN_PARAM_CN |
| instKwrds | List<String> | Y | 지시어를 쉼표로 나눠 앞뒤 공백을 뺀 배열, 빈 값 제외. 지시어가 없으면 빈 배열 | AI_ROUT_MPNG.INST_KWRD_CN |
| mvmnMthdCd | String | Y | AIMG09: AIMC0032 화면 이동, AIMC0033 모달 열기, AIMC0034 라우팅 대상 아님, AIMC0035 제외, AIMC0036 보류 | AI_ROUT_MPNG.MVMN_MTHD_CD |
| rprsChipYn | boolean | Y | 대표 칩 | AI_ROUT_MPNG.RPRS_CHIP_YN |
| prrtSeq | Integer | Y | 작을수록 먼저 | AI_ROUT_MPNG.PRRT_SEQ |

### AdminAiRouteSummary
쓰는 API: GET /admin/ai/routes, PATCH /admin/ai/routes/{aiRoutMpngSn}
| 필드 | 타입 | 필수 | 검증·설명 | 근거 |
| --- | --- | --- | --- | --- |
| aiRoutMpngSn | Long | Y | | AI_ROUT_MPNG.AI_ROUT_MPNG_SN, ADM-080-01 |
| domnNm | String | Y | 서버가 화면 ID로 정함 | AI_ROUT_MPNG.DOMN_NM |
| trgtScrnNm | String | Y | | AI_ROUT_MPNG.TRGT_SCRN_NM |
| scrnId | String | N | | AI_ROUT_MPNG.SCRN_ID |
| scrnParamCn | String | N | | AI_ROUT_MPNG.SCRN_PARAM_CN |
| instKwrdCn | String | N | 쉼표 구분 한 줄 | AI_ROUT_MPNG.INST_KWRD_CN |
| mvmnMthdCd | String | Y | AIMG09 | AI_ROUT_MPNG.MVMN_MTHD_CD |
| rprsChipYn | boolean | Y | | AI_ROUT_MPNG.RPRS_CHIP_YN |
| prrtSeq | Integer | Y | 1부터 | AI_ROUT_MPNG.PRRT_SEQ, ADM-080-03 |
| rmrkCn | String | N | | AI_ROUT_MPNG.RMRK_CN |
| useYn | boolean | Y | | AI_ROUT_MPNG.USE_YN |
| mdfcnDt | LocalDateTime | Y | | AI_ROUT_MPNG.MDFCN_DT |

### AdminAiRouteSaveRequest
쓰는 API: POST /admin/ai/routes, PATCH /admin/ai/routes/{aiRoutMpngSn}
| 필드 | 타입 | 필수 | 검증·설명 | 근거 |
| --- | --- | --- | --- | --- |
| trgtScrnNm | String | 등록 Y | 100자, 공백만이면 400 | AI_ROUT_MPNG.TRGT_SCRN_NM |
| scrnId | String | N | 100자. 이동 방식이 AIMC0032·AIMC0033이면 필수. 모양은 검사하지 않는다(제외 행에 `SCR-ACC-001 / 002` 같은 값이 있음). 수정에서 빈 문자열은 비움 | AI_ROUT_MPNG.SCRN_ID |
| scrnParamCn | String | N | 200자. 수정에서 빈 문자열은 비움 | AI_ROUT_MPNG.SCRN_PARAM_CN |
| instKwrdCn | String | N | 1000자, 쉼표 구분 한 줄. 이동 방식이 AIMC0032·AIMC0033이면 필수. 수정에서 빈 문자열은 비움 | AI_ROUT_MPNG.INST_KWRD_CN |
| mvmnMthdCd | String | 등록 Y | AIMG09 다섯 값, 아니면 400 | AI_ROUT_MPNG.MVMN_MTHD_CD |
| rprsChipYn | Boolean | N | 등록 기본 false | AI_ROUT_MPNG.RPRS_CHIP_YN |
| prrtSeq | Integer | N | 1 이상. 등록 기본 맨 아래, 수정에서 없으면 순위 그대로 | AI_ROUT_MPNG.PRRT_SEQ, ADM-080-03 |
| rmrkCn | String | N | 1000자. 수정에서 빈 문자열은 비움 | AI_ROUT_MPNG.RMRK_CN |
| useYn | Boolean | N | 등록 기본 true | AI_ROUT_MPNG.USE_YN |

### AdminAiRouteCreateResponse
쓰는 API: POST /admin/ai/routes
| 필드 | 타입 | 필수 | 검증·설명 | 근거 |
| --- | --- | --- | --- | --- |
| aiRoutMpngSn | Long | Y | 등록한 매핑 번호 | AI_ROUT_MPNG.AI_ROUT_MPNG_SN |
