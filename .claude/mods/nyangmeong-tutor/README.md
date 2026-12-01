# nyangmeong-tutor

냥멍케어 팀용 코드 튜터입니다. AI가 짠 우리 코드를 다시 파악하려고 만들었습니다. `/tutor`를 실행하고 도메인별 큰 기능을 고르면, 실제 코드 줄을 잘라 만든 박스를 호출 순서대로 이은 "코드 체인"이 옆 패널에 뜹니다. 박스를 하나씩 읽고 줄 찾기 퀴즈로 확인합니다. 코드는 고치지 않습니다.

- 스킬: `skills/tutor/SKILL.md`, 기능 지도: `skills/tutor/references/feature-map.md`
- 패널(mod): `hooks/register.tsx`. 도구 `tutor_chain`, `tutor_focus`와 명령 `/tutor-panel`(패널 다시 열기)을 등록합니다.
- 설치: 세 저장소의 `.claude/settings.json`이 켜 둡니다. 폴더를 신뢰하면 설치를 묻고, 직접 하려면 `/plugin install nyangmeong-tutor@nyangmeong-backend`.
