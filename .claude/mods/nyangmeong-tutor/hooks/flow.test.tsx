import { expect, test } from 'claude-code/testing'

const PANE = {
  plugin: 'nyangmeong-tutor',
  component: 'Pane',
  requestId: 'nyangmeong-tutor',
  props: {
    title: '튜터 · 코드 체인',
    isFocused: false,
    bodyColumns: 80,
    placement: 'dock',
    scroll: { offset: 0, bodyRows: 60 },
    view: {},
  },
} as const

const BOXES = [
  { title: '누름', file: '/a.js', lane: 'front', ranges: [[1, 2]], marks: [1] },
  { title: '요청', file: '/b.js', lane: 'front', ranges: [[1, 2]], arrow: 'POST /api/logs' },
  { title: '받음', file: '/c.java', lane: 'back', ranges: [[1, 2]] },
  { title: '검사', file: '/d.java', lane: 'back', ranges: [[1, 2]], arrow: 'insertLog(log)' },
  { title: '저장', file: '/e.xml', lane: 'db', ranges: [[1, 2]] },
]
const STAGES = [
  { name: '화면 입력', lane: 'front', boxes: [0] },
  { name: 'API 요청', lane: 'front', boxes: [1] },
  { name: '서버 검사', lane: 'back', boxes: [2, 3], io: { kind: 'http', head: 'POST /api/logs', body: '{"petSn":3}' } },
  { name: 'DB 저장', lane: 'db', boxes: [4] },
]

function setup(on: any) {
  on('command.register', () => ({ value: { command: 'tutor-panel' } }))
  on('tool.register', (_: any, e: any) => ({ value: { tool: 'mcp__nyangmeong-tutor__' + e.name } }))
  on('ui.open', () => ({ value: { isPlaced: true } }))
  on('session.start', (_: any, e: any) => ({ cwd: e.cwd }))
  on('fs.read', () => ({ value: 'a\nb\nc' }))
  on('ui.toast', () => ({ value: undefined }))
  on('ui.scroll', () => ({}) as any)
}

test('체인 직후 첫 화면은 전체 흐름도: 레인 머리, 단계 메모, 레인이 바뀌는 곳 화살표, 돌아오는 응답', async ($, on) => {
  setup(on)
  await $.session.start({ cwd: '/', surface: 'desktop', isInteractive: true })
  const res: any = await $.tool.call({ tool: 'mcp__nyangmeong-tutor__tutor_chain', feature: '저장', boxes: BOXES, stages: STAGES })
  expect(String(res.result)).toContain('전체 흐름:\n  프론트 → 백엔드: POST /api/logs\n  백엔드 → DB: insertLog(log)\n  DB → 프론트: 응답')

  const ui = await $.ui.mount({ ...PANE, surface: 'desktop' })
  expect((await ui.find({ type: 'Text', text: /전체 흐름 · 단계 4개/ }))?.text).toBeTruthy()
  const head = (await ui.find({ type: 'Text', text: /^프론트\s+백엔드\s+DB$/ }))?.text
  expect(head).toBeTruthy()
  expect(await ui.find({ type: 'Text', text: /AI 서버/ })).toBeFalsy()
  expect((await ui.find({ type: 'Button', key: 'flow-stage-0' } as any))?.text).toContain('● 1. 화면 입력')
  expect((await ui.find({ type: 'Button', key: 'flow-stage-3' } as any))?.text).toContain('● 4. DB 저장')
  expect((await ui.find({ type: 'Text', text: /POST \/api\/logs$/ }))?.text).toBeTruthy()
  expect((await ui.findAll({ type: 'Text', text: /├─+▶│/ })).length).toBe(2)
  const back = (await ui.find({ type: 'Text', text: /◀┄+.*┤ 응답$/ }))?.text
  expect(back).toBeTruthy()
  expect(await ui.find({ type: 'Text', text: /① 누름/ })).toBeFalsy()
  expect(await ui.find({ type: 'Button', key: 'tutor-prev' } as any)).toBeFalsy()
  expect(await ui.find({ type: 'Button', key: 'tutor-flow-start' } as any)).toBeFalsy()
  await ui.unmount()
})

test('흐름도 아래 단계 요약: 버튼 없이 번호 붙은 글, desc 없으면 이름만, 긴 글은 들여쓴 채 줄바꿈', async ($, on) => {
  setup(on)
  await $.session.start({ cwd: '/', surface: 'desktop', isInteractive: true })
  const longDesc = '값을 검사하고 '.repeat(12) + '끝'
  const stages = STAGES.map((s, i) => (i === 0 ? { ...s, desc: '값을 넣은 줄만 보낸다' } : i === 2 ? { ...s, desc: longDesc } : s))
  await $.tool.call({ tool: 'mcp__nyangmeong-tutor__tutor_chain', feature: '저장', boxes: BOXES, stages })
  const ui = await $.ui.mount({ ...PANE, surface: 'desktop' })
  expect((await ui.find({ type: 'Text', text: /^단계 요약$/ }))?.text).toBeTruthy()
  expect((await ui.find({ type: 'Text', text: /^1\. 화면 입력 — 값을 넣은 줄만 보낸다$/ }))?.text).toBeTruthy()
  expect((await ui.find({ type: 'Text', text: /^2\. API 요청$/ }))?.text).toBeTruthy()
  expect((await ui.find({ type: 'Text', text: /^3\. 서버 검사 — 값을 검사하고/ }))?.text).toBeTruthy()
  const rest = await ui.findAll({ type: 'Text', text: /^   .*끝$/ })
  expect(rest.length).toBe(1)
  expect((await ui.find({ type: 'Text', text: /^4\. DB 저장$/ }))?.text).toBeTruthy()
  expect(await ui.find({ type: 'Button', key: 'tutor-flow-start' } as any)).toBeFalsy()
  await ui.unmount()
})

test('흐름도에서 단계 메모를 누르면 그 단계, [전체 흐름]으로 돌아오고, tutor_focus는 단계 화면으로', async ($, on) => {
  setup(on)
  await $.session.start({ cwd: '/', surface: 'desktop', isInteractive: true })
  await $.tool.call({ tool: 'mcp__nyangmeong-tutor__tutor_chain', feature: '저장', boxes: BOXES, stages: STAGES })
  const ui = await $.ui.mount({ ...PANE, surface: 'desktop' })
  await ui.press({ key: 'flow-stage-2' } as any)
  await ui.unmount()

  const ui2 = await $.ui.mount({ ...PANE, surface: 'desktop' })
  expect((await ui2.find({ type: 'Text', text: /단계 3\/4/ }))?.text).toBeTruthy()
  expect((await ui2.find({ type: 'Text', text: /③ 받음/ }))?.text).toBeTruthy()
  expect(await ui2.find({ type: 'Box', key: 'tutor-flow' } as any)).toBeFalsy()
  await ui2.press({ key: 'tutor-flow-open' } as any)
  await ui2.unmount()

  const ui3 = await $.ui.mount({ ...PANE, surface: 'desktop' })
  expect(await ui3.find({ type: 'Box', key: 'tutor-flow' } as any)).toBeTruthy()
  await ui3.press({ key: 'flow-stage-0' } as any)
  await ui3.unmount()

  const ui4 = await $.ui.mount({ ...PANE, surface: 'desktop' })
  expect((await ui4.find({ type: 'Text', text: /단계 1\/4/ }))?.text).toBeTruthy()
  await ui4.press({ key: 'tutor-flow-open' } as any)
  await ui4.unmount()

  await $.tool.call({ tool: 'mcp__nyangmeong-tutor__tutor_focus', stage: 1 })
  const ui5 = await $.ui.mount({ ...PANE, surface: 'desktop' })
  expect((await ui5.find({ type: 'Text', text: /단계 2\/4/ }))?.text).toBeTruthy()
  expect(await ui5.find({ type: 'Box', key: 'tutor-flow' } as any)).toBeFalsy()
  await ui5.unmount()
})

test('흐름도: 왼쪽으로 가는 화살표와 긴 이름은 자르지 않고 줄바꿈', async ($, on) => {
  setup(on)
  await $.session.start({ cwd: '/', surface: 'desktop', isInteractive: true })
  const long = 'GET /internal/ai/conversations/' + 'x'.repeat(80) + 'END'
  const stages = [
    { name: '서버', lane: 'back', boxes: [0, 1] },
    { name: '화면', lane: 'front', boxes: [2, 3], io: { kind: 'http', head: long } },
    { name: '저장', lane: 'db', boxes: [4] },
  ]
  await $.tool.call({ tool: 'mcp__nyangmeong-tutor__tutor_chain', feature: '역방향', boxes: BOXES, stages })
  const ui = await $.ui.mount({ ...PANE, surface: 'desktop' })
  expect((await ui.findAll({ type: 'Text', text: /│◀─+┤/ })).length).toBe(1)
  const parts = await ui.findAll({ type: 'Text', text: /x{5}|END|GET \/internal/ })
  expect(parts.length).toBeGreaterThan(1)
  expect(parts.map((p: any) => p.text.replace(/[│\s]/g, '')).join('')).toContain(long.replace(/\s/g, ''))
  expect(parts.some((p: any) => p.text.includes('…'))).toBe(false)
  await ui.unmount()
})
