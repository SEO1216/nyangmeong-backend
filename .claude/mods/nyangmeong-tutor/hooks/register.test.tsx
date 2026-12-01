import { expect, test } from 'claude-code/testing'

const PANE = {
  plugin: 'nyangmeong-tutor',
  component: 'Pane',
  requestId: 'nyangmeong-tutor',
  props: {
    title: '튜터 · 코드 체인',
    isFocused: false,
    bodyColumns: 60,
    placement: 'dock',
    scroll: { offset: 0, bodyRows: 40 },
    view: {},
  },
} as const

const FILE = ['a', 'b', 'c', '  onElapsedRef.current();', 'e', 'f'].join('\n')

test('코드 체인이 패널에 실제 줄로 그려지고 강조가 옮겨진다', async ($, on) => {
  on('command.register', () => ({ value: { command: 'tutor-panel' } }))
  on('tool.register', (_, e) => ({ value: { tool: 'mcp__nyangmeong-tutor__' + e.name } }))
  on('ui.open', () => ({ value: { isPlaced: true } }))
  on('session.start', (_, e) => ({ cwd: e.cwd }))
  on('fs.read', () => ({ value: FILE }))

  await $.session.start({ cwd: '/', surface: 'desktop', isInteractive: true })
  const res: any = await $.tool.call({
    tool: 'mcp__nyangmeong-tutor__tutor_chain',
    feature: '화면 이동 안내',
    boxes: [
      { title: '카운트다운', file: '/x.js', label: 'frontend/x.js', lane: 'front', ranges: [[1, 2], [4, 5]], marks: [4], arrow: '함수 호출' },
      { title: '이동', file: '/y.js', lane: 'front', ranges: [[1, 1]] },
    ],
  })
  expect(JSON.stringify(res)).toContain('onElapsedRef.current()')

  for (const surface of ['terminal', 'desktop', 'vscode'] as const) {
    const ui = await $.ui.mount({ ...PANE, surface })
    expect((await ui.find({ type: 'Text', text: /단계 1\/2/ }))?.text).toBeTruthy()
    expect((await ui.find({ type: 'Text', text: /▶   4/ }))?.text).toContain('onElapsedRef')
    await ui.unmount()
  }

  await $.tool.call({ tool: 'mcp__nyangmeong-tutor__tutor_focus', index: 1 })
  const ui = await $.ui.mount({ ...PANE, surface: 'desktop' })
  expect((await ui.find({ type: 'Text', text: /단계 2\/2/ }))?.text).toBeTruthy()
  await ui.unmount()
})

test('체인 전에는 안내 문구만 보인다', async $ => {
  const ui = await $.ui.mount({ ...PANE, surface: 'desktop' })
  expect((await ui.find({ type: 'Text', text: /코드 체인이 그려집니다/ }))?.text).toBeTruthy()
  await ui.unmount()
})
