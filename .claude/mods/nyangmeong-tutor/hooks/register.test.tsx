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

const FILE = ['a', 'b', 'c', '  onElapsedRef.current();', 'e', '  ' + 'x'.repeat(120) + 'END'].join('\n')

test('코드 체인이 패널에 실제 줄로 그려지고 강조가 옮겨진다', async ($, on) => {
  on('command.register', () => ({ value: { command: 'tutor-panel' } }))
  on('tool.register', (_, e) => ({ value: { tool: 'mcp__nyangmeong-tutor__' + e.name } }))
  on('ui.open', () => ({ value: { isPlaced: true } }))
  on('session.start', (_, e) => ({ cwd: e.cwd }))
  on('fs.read', () => ({ value: FILE }))
  const runs: string[][] = []
  on('process.run', (_, e: any) => { runs.push(e.argv); return { value: { exitCode: 0, stdout: '', stderr: '', isStdoutTruncated: false, isStderrTruncated: false } } })
  on('ui.toast', () => ({ value: undefined }))
  on('ui.scroll', () => ({}) as any)

  await $.session.start({ cwd: '/', surface: 'desktop', isInteractive: true })
  const res: any = await $.tool.call({
    tool: 'mcp__nyangmeong-tutor__tutor_chain',
    feature: '화면 이동 안내',
    boxes: [
      { title: '카운트다운', file: '/x.js', label: 'frontend/x.js', lane: 'front', ranges: [[1, 2], [4, 6]], marks: [4], arrow: '함수 호출' },
      { title: '이동', file: '/y.js', lane: 'front', ranges: [[1, 1]] },
    ],
  })
  expect(JSON.stringify(res)).toContain('onElapsedRef.current()')

  for (const surface of ['terminal', 'desktop', 'vscode'] as const) {
    await $.tool.call({ tool: 'mcp__nyangmeong-tutor__tutor_focus', stage: 0 })
    const ui = await $.ui.mount({ ...PANE, surface })
    expect((await ui.find({ type: 'Text', text: /단계 1\/2/ }))?.text).toBeTruthy()
    expect((await ui.find({ type: 'Text', text: /▶   4/ }))?.text).toContain('onElapsedRef')
    expect((await ui.find({ type: 'Button', key: 'open-0' } as any)) ).toBeTruthy()
    expect((await ui.find({ type: 'Text', text: /END$/ }))?.text).toBeTruthy()
    await ui.unmount()
  }

  const pui = await $.ui.mount({ ...PANE, surface: 'vscode' })
  await pui.press({ key: 'open-0' } as any)
  expect(runs[0]).toEqual(['code', '-g', '/x.js:4'])
  await pui.unmount()

  const dui = await $.ui.mount({ ...PANE, surface: 'desktop' })
  await dui.press({ key: 'open-0' } as any)
  await dui.unmount()
  const fui = await $.ui.mount({ ...PANE, surface: 'desktop' })
  expect((await fui.find({ type: 'Text', text: /📄 소스 · x\.js/ }))?.text).toBeTruthy()
  expect(await fui.find({ type: 'Text', text: /② 이동/ })).toBeFalsy()
  expect(runs.length).toBe(1)
  await fui.press({ key: 'tutor-file-close' } as any)
  await fui.unmount()
  const cui = await $.ui.mount({ ...PANE, surface: 'desktop' })
  expect((await cui.find({ type: 'Button', key: 'stage-1' } as any))?.text).toContain('② 이동')
  expect(await cui.find({ type: 'Text', text: /소스 ·/ })).toBeFalsy()
  await cui.unmount()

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
