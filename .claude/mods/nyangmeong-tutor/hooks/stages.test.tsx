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
    scroll: { offset: 0, bodyRows: 40 },
    view: {},
  },
} as const

const FILE = ['a', 'b', 'c', 'd', 'e', 'f'].join('\n')

const BOXES = [
  { title: '누름', file: '/a.js', lane: 'front', ranges: [[1, 2]], marks: [1] },
  { title: '요청', file: '/b.js', lane: 'front', ranges: [[1, 2]] },
  { title: '받음', file: '/c.java', lane: 'back', ranges: [[1, 2]] },
  { title: '검사', file: '/d.java', lane: 'back', ranges: [[1, 2]] },
  { title: '저장', file: '/e.xml', lane: 'db', ranges: [[1, 2]] },
]
const STAGES = [
  { name: '화면 입력', lane: 'front', boxes: [0], desc: '값을 넣은 줄만 보낸다' },
  { name: 'API 요청', lane: 'front', boxes: [1], branch: '400 칸별 오류' },
  { name: '서버 검사', lane: 'back', boxes: [3, 2] },
  { name: 'DB 저장', lane: 'db', boxes: [4] },
]

function setup(on: any) {
  on('command.register', () => ({ value: { command: 'tutor-panel' } }))
  on('tool.register', (_: any, e: any) => ({ value: { tool: 'mcp__nyangmeong-tutor__' + e.name } }))
  on('ui.open', () => ({ value: { isPlaced: true } }))
  on('session.start', (_: any, e: any) => ({ cwd: e.cwd }))
  on('fs.read', () => ({ value: FILE }))
  on('ui.toast', () => ({ value: undefined }))
  on('ui.scroll', () => ({}) as any)
}

test('단계를 주면 세로 레일에 단계가 보이고 오른쪽엔 지금 단계 박스만 보인다', async ($, on) => {
  setup(on)
  await $.session.start({ cwd: '/', surface: 'desktop', isInteractive: true })
  const res: any = await $.tool.call({ tool: 'mcp__nyangmeong-tutor__tutor_chain', feature: '저장', boxes: BOXES, stages: STAGES })
  const text = JSON.stringify(res)
  expect(text).toContain('1. 화면 입력(①)')
  expect(text).toContain('3. 서버 검사(③④)')
  expect(text).toContain('400 칸별 오류')

  await $.tool.call({ tool: 'mcp__nyangmeong-tutor__tutor_focus', stage: 0 })
  const ui = await $.ui.mount({ ...PANE, surface: 'desktop' })
  expect((await ui.find({ type: 'Text', text: /단계 1\/4/ }))?.text).toBeTruthy()
  expect((await ui.find({ type: 'Button', key: 'stage-0' } as any))?.text).toContain('1. 화면 입력')
  expect((await ui.find({ type: 'Button', key: 'stage-2' } as any))?.text).toContain('3. 서버 검사')
  expect((await ui.find({ type: 'Text', text: /값을 넣은 줄만/ }))?.text).toBeTruthy()
  expect((await ui.find({ type: 'Text', text: /① 누름/ }))?.text).toBeTruthy()
  expect(await ui.find({ type: 'Text', text: /② 요청/ })).toBeFalsy()

  await ui.press({ key: 'tutor-next' } as any)
  await ui.unmount()
  const ui2 = await $.ui.mount({ ...PANE, surface: 'desktop' })
  expect((await ui2.find({ type: 'Text', text: /단계 2\/4/ }))?.text).toBeTruthy()
  expect((await ui2.find({ type: 'Text', text: /② 요청/ }))?.text).toBeTruthy()
  expect(await ui2.find({ type: 'Text', text: /① 누름/ })).toBeFalsy()
  expect((await ui2.find({ type: 'Text', text: /갈림길: 400 칸별 오류/ }))?.text).toBeTruthy()

  await ui2.press({ key: 'tutor-rail-fold' } as any)
  await ui2.unmount()
  const ui3 = await $.ui.mount({ ...PANE, surface: 'desktop' })
  expect((await ui3.find({ type: 'Button', key: 'stage-2' } as any))?.text).toBe('○ 3')
  expect((await ui3.find({ type: 'Button', key: 'stage-1' } as any))?.text).toBe('● 2')
  await ui3.unmount()
})

test('tutor_focus: 박스 번호는 그 박스의 단계로, stage는 그 단계로 옮긴다', async ($, on) => {
  setup(on)
  await $.session.start({ cwd: '/', surface: 'desktop', isInteractive: true })
  await $.tool.call({ tool: 'mcp__nyangmeong-tutor__tutor_chain', feature: '저장', boxes: BOXES, stages: STAGES })
  const r1: any = await $.tool.call({ tool: 'mcp__nyangmeong-tutor__tutor_focus', index: 3 })
  expect(JSON.stringify(r1)).toContain('단계 3/4')
  const ui = await $.ui.mount({ ...PANE, surface: 'desktop' })
  expect((await ui.find({ type: 'Text', text: /③ 받음/ }))?.text).toBeTruthy()
  expect((await ui.find({ type: 'Text', text: /④ 검사/ }))?.text).toBeTruthy()
  await ui.unmount()
  const r2: any = await $.tool.call({ tool: 'mcp__nyangmeong-tutor__tutor_focus', stage: 3 })
  expect(JSON.stringify(r2)).toContain('단계 4/4')
})

test('단계 입력이 틀리면 거절하고, 좁은 패널은 레일을 처음부터 접는다', async ($, on) => {
  setup(on)
  await $.session.start({ cwd: '/', surface: 'desktop', isInteractive: true })
  const bad: any = await $.tool.call({
    tool: 'mcp__nyangmeong-tutor__tutor_chain',
    feature: '저장',
    boxes: BOXES,
    stages: [{ name: '앞', lane: 'front', boxes: [0, 1] }, { name: '뒤', lane: 'back', boxes: [2, 9] }],
  })
  expect(JSON.stringify(bad)).toContain('범위')
  const missing: any = await $.tool.call({
    tool: 'mcp__nyangmeong-tutor__tutor_chain',
    feature: '저장',
    boxes: BOXES,
    stages: [{ name: '앞', lane: 'front', boxes: [0, 1] }],
  })
  expect(JSON.stringify(missing)).toContain('어느 단계에도 없는 박스')

  await $.tool.call({ tool: 'mcp__nyangmeong-tutor__tutor_chain', feature: '저장', boxes: BOXES, stages: STAGES })
  await $.tool.call({ tool: 'mcp__nyangmeong-tutor__tutor_focus', stage: 0 })
  const ui = await $.ui.mount({ ...PANE, surface: 'desktop', props: { ...PANE.props, bodyColumns: 40 } } as any)
  expect((await ui.find({ type: 'Button', key: 'stage-0' } as any))?.text).toBe('● 1')
  await ui.unmount()
})

test('레일: 경계선, 단계 카드를 누르면 이동, 지난 단계 ✔ 없음, 카드엔 이름만', async ($, on) => {
  setup(on)
  await $.session.start({ cwd: '/', surface: 'desktop', isInteractive: true })
  await $.tool.call({ tool: 'mcp__nyangmeong-tutor__tutor_chain', feature: '저장', boxes: BOXES, stages: STAGES })
  await $.tool.call({ tool: 'mcp__nyangmeong-tutor__tutor_focus', stage: 0 })
  const ui = await $.ui.mount({ ...PANE, surface: 'desktop' })
  const railBox: any = await ui.find({ type: 'Box', key: 'tutor-rail' } as any)
  expect(railBox?.props?.borderStyle).toBeFalsy()
  const card: any = await ui.find({ type: 'Box', key: 'stage-card-0' } as any)
  expect(card?.props?.borderStyle).toBe('round')
  const divider: any = await ui.find({ type: 'Box', key: 'tutor-divider' } as any)
  expect(divider).toBeTruthy()
  expect((await ui.findAll({ type: 'Text', text: /^│$/ })).length).toBeGreaterThan(5)
  expect((await ui.find({ type: 'Button', key: 'stage-2' } as any))?.text).toBe('○ 3. 서버 검사')
  expect((await ui.find({ type: 'Button', key: 'stage-1' } as any))?.text).toBe('○ 2. API 요청')
  expect(await ui.find({ type: 'Text', text: /400 칸별/ })).toBeFalsy()
  await ui.press({ key: 'stage-2' } as any)
  await ui.unmount()
  const ui2 = await $.ui.mount({ ...PANE, surface: 'desktop' })
  expect((await ui2.find({ type: 'Text', text: /단계 3\/4/ }))?.text).toContain('(③④)')
  expect((await ui2.find({ type: 'Text', text: /③ 받음/ }))?.text).toBeTruthy()
  expect(await ui2.find({ type: 'Text', text: /✔/ })).toBeFalsy()
  await ui2.unmount()
})

test('머리에 체인에 나오는 저장소만 범례로 보인다', async ($, on) => {
  setup(on)
  await $.session.start({ cwd: '/', surface: 'desktop', isInteractive: true })
  await $.tool.call({ tool: 'mcp__nyangmeong-tutor__tutor_chain', feature: '저장', boxes: BOXES, stages: STAGES })
  await $.tool.call({ tool: 'mcp__nyangmeong-tutor__tutor_focus', stage: 0 })
  const ui = await $.ui.mount({ ...PANE, surface: 'desktop' })
  expect((await ui.find({ type: 'Text', text: /^● 프론트$/ }))?.props).toMatchObject({ color: 'cyan' })
  expect((await ui.find({ type: 'Text', text: /^● 백엔드$/ }))?.props).toMatchObject({ color: 'green' })
  expect((await ui.find({ type: 'Text', text: /^● DB$/ }))?.props).toMatchObject({ color: 'yellow' })
  expect(await ui.find({ type: 'Text', text: /^● AI 서버$/ })).toBeFalsy()
  await ui.unmount()
})

test('레일 카드 사이에 다음 단계로 넘어가는 화살표가 보인다', async ($, on) => {
  setup(on)
  await $.session.start({ cwd: '/', surface: 'desktop', isInteractive: true })
  const boxes = BOXES.map((b, i) => (i === 1 ? { ...b, arrow: 'POST /bulk' } : b))
  await $.tool.call({ tool: 'mcp__nyangmeong-tutor__tutor_chain', feature: '저장', boxes, stages: STAGES })
  await $.tool.call({ tool: 'mcp__nyangmeong-tutor__tutor_focus', stage: 0 })
  const ui = await $.ui.mount({ ...PANE, surface: 'desktop' })
  expect(await ui.find({ type: 'Text', text: /↓ POST/ })).toBeFalsy()
  expect((await ui.findAll({ type: 'Text', text: /^  ↓$/ })).length).toBe(3)
  await ui.unmount()
})

test('가운데 층: 단계마다 Input·Output·Error가 코드 박스 위에 보이고 io 없는 단계엔 없다', async ($, on) => {
  setup(on)
  await $.session.start({ cwd: '/', surface: 'desktop', isInteractive: true })
  const stages = STAGES.map((s, i) =>
    i === 1
      ? { ...s, io: { kind: 'http', head: 'POST /api/logs', in: 'petSn, memo', out: 'logSn', fail: '400 칸별 오류' } }
      : i === 3
        ? { ...s, io: { kind: 'sql', head: 'INSERT HLTH_LOG', in: 'petSn, memo' } }
        : s,
  )
  const res: any = await $.tool.call({ tool: 'mcp__nyangmeong-tutor__tutor_chain', feature: '저장', boxes: BOXES, stages })
  expect(JSON.stringify(res)).toContain('⇄ HTTP 2단계: POST /api/logs · Error 400 칸별 오류')
  expect(JSON.stringify(res)).toContain('▤ SQL 4단계: INSERT HLTH_LOG')

  await $.tool.call({ tool: 'mcp__nyangmeong-tutor__tutor_focus', stage: 0 })
  const ui = await $.ui.mount({ ...PANE, surface: 'desktop' })
  expect(await ui.find({ type: 'Box', key: 'tutor-io' } as any)).toBeFalsy()
  await ui.press({ key: 'tutor-next' } as any)
  await ui.unmount()

  const ui2 = await $.ui.mount({ ...PANE, surface: 'desktop' })
  expect((await ui2.find({ type: 'Box', key: 'tutor-io' } as any))?.props?.borderStyle).toBe('round')
  expect((await ui2.find({ type: 'Text', text: /^⇄ HTTP POST \/api\/logs$/ }))?.props).toMatchObject({ color: 'cyan' })
  expect((await ui2.find({ type: 'Text', text: /^Input: petSn, memo$/ }))?.text).toBeTruthy()
  expect((await ui2.find({ type: 'Text', text: /^Output: logSn$/ }))?.text).toBeTruthy()
  expect((await ui2.find({ type: 'Text', text: /^Error: 400 칸별 오류$/ }))?.props).toMatchObject({ color: 'red' })
  expect(await ui2.find({ type: 'Text', text: /들어옴|나감|실패/ })).toBeFalsy()
  expect((await ui2.find({ type: 'Text', text: /② 요청/ }))?.text).toBeTruthy()
  await ui2.unmount()

  await $.tool.call({ tool: 'mcp__nyangmeong-tutor__tutor_focus', stage: 3 })
  const ui3 = await $.ui.mount({ ...PANE, surface: 'desktop' })
  expect((await ui3.find({ type: 'Text', text: /^▤ SQL INSERT HLTH_LOG$/ }))?.text).toBeTruthy()
  expect(await ui3.find({ type: 'Text', text: /^Output:/ })).toBeFalsy()
  await ui3.unmount()

  await $.tool.call({ tool: 'mcp__nyangmeong-tutor__tutor_focus', stage: 2 })
  const ui4 = await $.ui.mount({ ...PANE, surface: 'desktop' })
  expect(await ui4.find({ type: 'Box', key: 'tutor-io' } as any)).toBeFalsy()
  await ui4.unmount()

  const bad: any = await $.tool.call({
    tool: 'mcp__nyangmeong-tutor__tutor_chain',
    feature: '저장',
    boxes: BOXES,
    stages: STAGES.map((s, i) => (i === 1 ? { ...s, io: { kind: 'http', head: '  ' } } : s)),
  })
  expect(JSON.stringify(bad)).toContain('io.head가 비었습니다')
})

test('가운데 층 Body: JSON은 펴서 줄마다, 긴 줄은 자르지 않고 들여쓴 채 줄바꿈', async ($, on) => {
  setup(on)
  await $.session.start({ cwd: '/', surface: 'desktop', isInteractive: true })
  const memo = 'm'.repeat(90) + 'END'
  const stages = STAGES.map((s, i) =>
    i === 0
      ? { ...s, io: { kind: 'http', head: 'POST /api/logs', in: 'petSn (path)', body: JSON.stringify({ petSn: 3, memo, tags: ['walk'] }), out: '{\n  status: "success",\n  data: { logSn: 7 }\n}' } }
      : s,
  )
  const res: any = await $.tool.call({ tool: 'mcp__nyangmeong-tutor__tutor_chain', feature: '저장', boxes: BOXES, stages })
  expect(String(res.result)).toContain('    Body:\n      {\n        "petSn": 3,')

  await $.tool.call({ tool: 'mcp__nyangmeong-tutor__tutor_focus', stage: 0 })
  const ui = await $.ui.mount({ ...PANE, surface: 'desktop' })
  expect((await ui.find({ type: 'Text', text: /^Body:$/ }))?.text).toBeTruthy()
  expect((await ui.find({ type: 'Text', text: /^  \{$/ }))?.text).toBeTruthy()
  expect((await ui.find({ type: 'Text', text: /^    "petSn": 3,$/ }))?.text).toBeTruthy()
  const memoRows = await ui.findAll({ type: 'Text', text: /m{5}|END/ })
  expect(memoRows.length).toBeGreaterThan(1)
  expect(memoRows.map((r: any) => r.text.trim()).join('').replace(/\s/g, '')).toContain(memo)
  expect(memoRows[1].text.startsWith('      ')).toBe(true)
  expect(memoRows.some((r: any) => r.text.includes('…'))).toBe(false)
  expect((await ui.find({ type: 'Text', text: /^Output:$/ }))?.text).toBeTruthy()
  expect((await ui.find({ type: 'Text', text: /^    data: \{ logSn: 7 \}$/ }))?.text).toBeTruthy()
  await ui.unmount()
})

test('가운데 층 Output: 한 줄 응답 바디도 칸마다 줄바꿈·들여쓰기로 편다', async ($, on) => {
  setup(on)
  await $.session.start({ cwd: '/', surface: 'desktop', isInteractive: true })
  const stages = STAGES.map((s, i) =>
    i === 0
      ? { ...s, io: { kind: 'http', head: 'GET /ai/conversations', out: '{ status: "success", data: [ { aiCnvrsRoomSn: 12, cnvrsTtl: "산책, 기록" } ] }' } }
      : i === 1
        ? { ...s, io: { kind: 'http', head: 'GET /x', out: '{"httpCode":200,"data":{"logSn":7}}' } }
        : i === 2
          ? { ...s, io: { kind: 'call', head: 'f()', out: '대화 목록' } }
          : s,
  )
  await $.tool.call({ tool: 'mcp__nyangmeong-tutor__tutor_chain', feature: '저장', boxes: BOXES, stages })
  await $.tool.call({ tool: 'mcp__nyangmeong-tutor__tutor_focus', stage: 0 })
  const ui = await $.ui.mount({ ...PANE, surface: 'desktop' })
  expect((await ui.find({ type: 'Text', text: /^Output:$/ }))?.text).toBeTruthy()
  expect((await ui.find({ type: 'Text', text: /^  \{$/ }))?.text).toBeTruthy()
  expect((await ui.find({ type: 'Text', text: /^    status: "success",$/ }))?.text).toBeTruthy()
  expect((await ui.find({ type: 'Text', text: /^    data: \[$/ }))?.text).toBeTruthy()
  expect((await ui.find({ type: 'Text', text: /^        aiCnvrsRoomSn: 12,$/ }))?.text).toBeTruthy()
  expect((await ui.find({ type: 'Text', text: /^        cnvrsTtl: "산책, 기록"$/ }))?.text).toBeTruthy()
  expect((await ui.find({ type: 'Text', text: /^  \}$/ }))?.text).toBeTruthy()
  await ui.unmount()

  await $.tool.call({ tool: 'mcp__nyangmeong-tutor__tutor_focus', stage: 1 })
  const ui2 = await $.ui.mount({ ...PANE, surface: 'desktop' })
  expect((await ui2.find({ type: 'Text', text: /^    "httpCode": 200,$/ }))?.text).toBeTruthy()
  expect((await ui2.find({ type: 'Text', text: /^      "logSn": 7$/ }))?.text).toBeTruthy()
  await ui2.unmount()

  await $.tool.call({ tool: 'mcp__nyangmeong-tutor__tutor_focus', stage: 2 })
  const ui3 = await $.ui.mount({ ...PANE, surface: 'desktop' })
  expect((await ui3.find({ type: 'Text', text: /^Output: 대화 목록$/ }))?.text).toBeTruthy()
  await ui3.unmount()
})
