# nyangmeong-tutor

냥멍케어 팀용 코드 튜터입니다. AI가 짠 우리 코드를 다시 파악하려고 만들었습니다. `/tutor`를 실행하고 도메인별 큰 기능을 고르면, 실제 코드 줄을 잘라 만든 박스를 호출 순서대로 이은 "코드 체인"이 옆 패널에 뜹니다. 박스를 하나씩 읽고 줄 찾기 퀴즈로 확인합니다. 코드는 고치지 않습니다.

- 스킬: `skills/tutor/SKILL.md`, 기능 지도: `skills/tutor/references/feature-map.md`
- 패널(mod): `hooks/register.tsx`. 도구 `tutor_chain`, `tutor_focus`와 명령 `/tutor-panel`(패널 다시 열기)을 등록합니다.
- 패널 모양(0.3.0~): 왼쪽 세로 레일에 큰 흐름 단계(레인 색, 갈림길 `↳`), 오른쪽에 지금 단계의 코드 박스. 레일의 단계를 누르면 그 단계로 이동하고, [◀ 이전]/[다음 ▶](p/n)은 단계 단위, [« 접기](f)로 레일을 번호만 남기고 접습니다. 패널이 좁으면 처음부터 접혀 있습니다. 0.5.0부터 체인을 그리면 먼저 전체 흐름도(저장소마다 세로 줄, 단계 메모, 저장소 사이 화살표와 이름, 돌아오는 응답)가 보이고, 흐름도 아래에는 단계마다 번호를 붙인 한 줄 요약(단계 이름 — 설명)이 있습니다. 흐름도의 단계 이름을 누르면 그 단계 화면(코드)으로, 단계 화면 머리의 [전체 흐름](o)으로 다시 흐름도에 갑니다. 0.4.0부터 레일 카드는 단계 이름만 보이고, 오른쪽 코드 박스 위에 가운데 층(그 단계의 HTTP 요청·호출·SQL과 `Input`·`Body`·`Output`·`Error`)이 보입니다. Body는 JSON을 펴서 한 줄씩, 긴 줄은 자르지 않고 줄바꿈합니다.
- 설치: 세 저장소의 `.claude/settings.json`은 켜기만 하고 내려받지 않습니다. 쓰려는 저장소(frontend, backend, ai)마다 한 번 설치합니다.
  - VS Code: `/plugins` → Marketplaces 탭에서 `nyangmeong-backend` 새로 고침 → Plugins 탭에서 `nyangmeong-tutor` Install → "Install for this project"
  - Claude 데스크톱 앱: 입력창 옆 + → Plugins → 마켓플레이스가 없으면 Add marketplace에 `kkori-lab/nyangmeong-backend` → Add plugin에서 `nyangmeong-tutor`
  - 터미널: `claude plugin marketplace update nyangmeong-backend` 후 `claude plugin install nyangmeong-tutor@nyangmeong-backend --scope project`
- 실행: `/nyangmeong-tutor:tutor` (기능 이름을 붙이면 메뉴 없이 시작: `/nyangmeong-tutor:tutor 화면 이동 안내`). 패널을 닫았으면 `/tutor-panel`.
- 업데이트: `/nyangmeong-tutor:tutor`를 실행할 때마다 backend develop의 튜터와 설치본을 비교해 다르면 자동으로 최신화하고 최신 스킬로 진행합니다. 패널 화면(hooks)이 바뀐 경우에는 `/reload-plugins`를 한 번 실행해야 새 패널이 적용됩니다. 고쳐서 올릴 때는 `.claude-plugin/plugin.json`의 version도 올립니다.
- 세 저장소가 같은 상위 폴더에 나란히 있어야 프론트 → 백엔드 → DB 체인이 이어집니다.
