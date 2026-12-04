# 냥멍케어 큰 기능 지도

튜터 메뉴와 코드 체인의 출발점이다. **줄 번호는 적지 않는다**(코드가 바뀐다). 시작점과 거쳐 가는 곳은 힌트이고, 실제 체인은 튜터가 코드를 읽어 만든다.

- 경로 앞의 `front/`는 `frontend/src/`, `back/`은 `backend/src/main/java/com/nyangmeong/`, `ai/`는 `ai/app/`이다.
- 담당은 `backend/docs/convention/milestone.md`의 담당 표(2026-10-30 조정) 기준이다. 담당이 바뀌면 여기도 고친다.
- 묶음 기준: 사용자 행동 하나와 그 행동이 끝까지 타는 데이터 흐름. 기능 하나는 박스 4~10개로 그릴 수 있는 크기다.

## AI 매니저 (LJS)

| 큰 기능 | 한 줄 | 시작점 → 거쳐 가는 곳 |
|---|---|---|
| 대화창과 대화 기록 | 모달을 열고, 대화방을 만들고, 지난 대화를 보고 지운다 | front/pages/ai/AiChatModal.jsx, AiChatScreen.jsx, features/ai/chat/ConversationSidebar.jsx → ai/chat/router.py, repository.py → back/ai/controller/AiConversationController → AiConversationService → AiConversationMapper(XML) |
| 질문하고 답 받기 | 질문하면 AI가 내 데이터를 도구로 조회해 답을 스트리밍한다 | front/features/ai/chat/ChatInput.jsx, useAnswerStream.js → ai/chat/router.py(messages SSE), service.py, tools.py, clients.py → back/global/aitool/(@AiTool, AiToolCatalogController) |
| 화면 이동 안내 | "검진 기록 보여줘" → 해당 화면으로 보내고, 못 알아들으면 폴백 | ai/chat/rules.py → back/ai/controller/AiRouteController(AI_ROUT_MPNG) → front/features/ai/chat/RouteGuideBubble.jsx, useRouteCountdown.js, FallbackBubble.jsx, pages/ai/AiChatScreen.jsx(handleRouteElapsed) |
| 대화로 기록 등록 | "오늘 산책 30분 기록해줘" → 확인 카드 → 저장 | ai/chat/agentstate.py, service.py → front/features/ai/chat/ActionCard.jsx, useActionCards.js, actionForm.js → 각 도메인 Java 저장 API, back/ai/controller/AiRegisterContextController |
| 영수증 인식 | 영수증 사진으로 가계부 항목을 만든다(업로드 모달, 대화창 첨부) | front/features/ai/receipt/ReceiptUploadModal.jsx, features/ai/chat/useChatReceipt.js → ai/ocr/router.py, service.py, clients.py → back/expense/controller/ReceiptInternalController |
| 건강 자료 분석 | 검사결과지 PDF, 피부·눈 사진을 AI가 분석한다 | front/features/ai/chat/ImageIntentBubble.jsx, CheckupPdfBubble.jsx, useChatLesion.js → ai/checkup/, ai/skinlesion/, ai/eyelesion/ |
| AI 건강 리포트 | 반려동물 기록을 모아 AI가 요약 리포트를 쓴다(건강 대시보드) | front/features/health/dashboardApi.js → ai/healthreport/ → back/ai/controller/AiHealthReportController |

## 계정·회원 (YAY, 회원정보 수정은 SJM)

| 큰 기능 | 한 줄 | 시작점 → 거쳐 가는 곳 |
|---|---|---|
| 가입·로그인·토큰 | 가입하고 로그인하고, 토큰이 만료되면 다시 받는다 | front/pages/auth/, front/api/ → back/auth/(AuthLoginController, AuthController, AI 서버용 InternalAuthController), back/global/security/(filter, jwt, session, captcha, handler) |
| 회원정보·약관·인증 | 회원정보 수정, 약관 동의, 이메일 인증번호 | front/features/member/ → back/member/(MemberController, TermsController, EmailCertificationController) |

## 반려동물·마이페이지 (SJM, 픽셀 캐릭터·아이템은 LJS)

| 큰 기능 | 한 줄 | 시작점 → 거쳐 가는 곳 |
|---|---|---|
| 반려동물·공동양육 | 반려동물 등록·수정, 공동양육 초대 | front/features/pet/, pages/mypage/ → back/pet/(PetController, CaregiverInvitationController) |
| 픽셀 캐릭터·아이템 (LJS) | 캐릭터 생성을 요청하고 굽기를 기다리고, 아이템을 산다 | front/features/pet/ → back/pet/(PixelCharacterController, ItemController, CharacterInternalController) → ai/character/ |
| 포인트·케어미션 | 미션을 하면 포인트가 쌓인다 | front/features/point/ → back/pet/(PointController, PointLedgerController, CareMissionController) |
| 가계부 | 지출 기록과 한도 | front/features/expense/ → back/expense/(ExpenseController, ExpenseLimitController) |

## 건강기록 (JAJ)

| 큰 기능 | 한 줄 | 시작점 → 거쳐 가는 곳 |
|---|---|---|
| 건강 일지·지표 | 매일 기록과 체중 등 지표 | front/features/health/, pages/health/ → back/health/(DailyHealthRecordController, HealthIndicatorController, ObservationController) |
| 검진·검사 결과 | 검진 기록, 검사 수치, 첨부, 처방 | back/health/(CheckupController, InspectionValueController, CheckupAttachmentController, PrescriptionController) |
| 케어 캘린더·일정 | 케어 일정과 반복 | back/health/(CareScheduleController, CareItemController, MyCareScheduleController) |

## 커뮤니티 (KSJ)

| 큰 기능 | 한 줄 | 시작점 → 거쳐 가는 곳 |
|---|---|---|
| 게시글·댓글·신고 | 글과 댓글을 쓰고 신고한다 | front/features/community/, pages/community/ → back/community/(PostController, CommentController, ReportController) |
| 돌봄 매칭·실종 신고 | 돌봄 구인·매칭, 실종 신고와 만료 알림 | back/community/(CareRecruitmentController, CareMatchController, LostReportController, CareMatchNoResponseJob, LostReportExpiryAlarmJob) |
| 채팅 | 실시간 1:1 채팅(STOMP) | front/features/chat/, pages/chat/ → back/global/config/WebSocketConfig, back/community/(ChatRoomController, ChatMessageController) |
| 뉴스 | 뉴스 목록과 상세 | front/features/news/ → back/community/NewsController |

## 메인·공통 (메인·플레이스는 YAY, 알림·공통 기반은 LJS)

| 큰 기능 | 한 줄 | 시작점 → 거쳐 가는 곳 |
|---|---|---|
| 메인 대시보드·바로가기 | 메인 화면 조합, 위젯·바로가기 순서 저장 | front/pages/main/, features/dashboard/ → back/pet/PetShortcutController, back/health/HealthDashboardWidgetController |
| 알림 (LJS) | 알림함, 알림 설정, 케어 일정 사전 알림(배치·메일) | front/features/notification/ → back/notification/, back/global/batch/ |
| 플레이스 | 장소 검색과 북마크 | front/pages/place/, features/place/ → back/place/(PlaceController, PlaceBookmarkController) → back/global/external/(PlaceSearchClient, KakaoPlaceSearchClient) |
| 공통 기반 (LJS) | 요청 한 번이 지나는 길: axios, 인증 필터, 에러 응답, 파일, 공통 코드 | front/api/ → back/global/(security, config, file, 공통 코드) |

## 고객센터 (KSJ)

| 큰 기능 | 한 줄 | 시작점 → 거쳐 가는 곳 |
|---|---|---|
| 공지·FAQ·1:1 문의 | 공지와 FAQ를 보고 문의를 남긴다 | front/pages/notice/, faq/, inquiry/ → back/support/ |

## 관리자 (LJS)

| 큰 기능 | 한 줄 | 시작점 → 거쳐 가는 곳 |
|---|---|---|
| 대시보드·통계 | 관리자 첫 화면 숫자들 | front/pages/admin/, features/adminDashboard/ → back/admin/ |
| 회원·콘텐츠 관리 | 회원, 게시글, 신고 처리 | front/features/adminMember/, adminCommunity/, adminReport/ → 각 도메인의 Admin*Controller |
| 운영 | 배치 실행, 외부 API 사용량, 감사 로그, AI 라우팅 매핑표 | front/features/batch/, apiUsage/, audit/, adminAiRoute/ → back/global/(AdminBatchController, AdminExternalApiUsageController, AdminTaskLogController), back/ai/AdminAiRouteController |
