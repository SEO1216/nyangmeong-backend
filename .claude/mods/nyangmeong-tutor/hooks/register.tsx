import { atom, read, update } from 'claude-code'
import type { Register } from 'claude-code'

import type { Chain, ChainBox, ChainLine, FileView, Lane } from '../types'

const PANE = 'nyangmeong-tutor'
const TITLE = '튜터 · 코드 체인'
const MAX_LINES = 14
const chain = atom({ plugin: 'nyangmeong-tutor', key: 'chain' } as const, null, {
  shape: 'chain-1',
})

const FILE_STEP = 80
const fileView = atom({ plugin: 'nyangmeong-tutor', key: 'file' } as const, null, { shape: 'file-1' })

const LANE_NAME: Record<Lane, string> = { front: '프론트', ai: 'AI 서버', back: '백엔드', db: 'DB' }
const LANE_COLOR: Record<Lane, string> = { front: 'cyan', ai: 'magenta', back: 'green', db: 'yellow' }
const NUM = ['①', '②', '③', '④', '⑤', '⑥', '⑦', '⑧', '⑨', '⑩', '⑪', '⑫']

type BoxInput = {
  title: string
  file: string
  label?: string
  lane: Lane
  ranges: [number, number][]
  marks?: number[]
  arrow?: string
}

const CHAIN_SCHEMA = {
  type: 'object',
  required: ['feature', 'boxes'],
  properties: {
    feature: { type: 'string', description: '큰 기능 이름 (예: "AI 매니저 · 화면 이동 안내")' },
    boxes: {
      type: 'array',
      minItems: 1,
      maxItems: 12,
      items: {
        type: 'object',
        required: ['title', 'file', 'lane', 'ranges'],
        properties: {
          title: { type: 'string', description: '박스 제목, 한 줄 (예: "3초 카운트다운")' },
          file: { type: 'string', description: '파일의 절대 경로' },
          label: { type: 'string', description: '표시용 경로 (예: "frontend/src/features/ai/chat/useRouteCountdown.js")' },
          lane: { type: 'string', enum: ['front', 'ai', 'back', 'db'] },
          ranges: {
            type: 'array',
            description: '보여 줄 줄 범위 [시작, 끝] 목록(1부터, 끝 포함). 범위 사이는 … 으로 접힌다. 합쳐 14줄 이하',
            items: { type: 'array', items: { type: 'integer' }, minItems: 2, maxItems: 2 },
          },
          marks: { type: 'array', items: { type: 'integer' }, description: '짚는 줄 번호(2~3개). 다음 박스로 이어지는 줄을 꼭 넣는다' },
          arrow: { type: 'string', description: '다음 박스로 무엇이 넘어가는지 한 줄. 마지막 박스는 비운다' },
        },
      },
    },
  },
}

async function readLines($: any, path: string): Promise<string[]> {
  const got: any = await $.fs.read(path)
  const text: string = typeof got === 'string' ? got : (got?.text ?? '')
  return text.replace(/\r\n/g, '\n').split('\n')
}

async function buildBox($: any, b: BoxInput): Promise<ChainBox> {
  const label = b.label ?? b.file
  const marks = new Set(b.marks ?? [])
  const openLine = [...marks].sort((x, y) => x - y)[0] ?? b.ranges[0]?.[0] ?? 1
  try {
    const all = await readLines($, b.file)
    const lines: ChainLine[] = []
    const ranges = [...b.ranges].sort((x, y) => x[0] - y[0])
    let count = 0
    ranges.forEach(([from, to], i) => {
      if (i > 0) lines.push({ gap: true })
      for (let n = Math.max(1, from); n <= Math.min(to, all.length) && count < MAX_LINES; n++, count++) {
        lines.push({ n, text: (all[n - 1] ?? '').replace(/\t/g, '  '), isMarked: marks.has(n) })
      }
    })
    return { title: b.title, label, path: b.file, openLine, lane: b.lane, lines: dedent(lines), arrow: b.arrow }
  } catch (err) {
    return { title: b.title, label, path: b.file, openLine, lane: b.lane, lines: [], arrow: b.arrow, error: String(err) }
  }
}

/** 화면에서 차지하는 칸 수: 한글·한자·전각은 2칸 */
function cellWidth(ch: string): number {
  const c = ch.codePointAt(0) ?? 0
  return (c >= 0x1100 && c <= 0x115f) || (c >= 0x2e80 && c <= 0xa4cf) || (c >= 0xac00 && c <= 0xd7a3) ||
    (c >= 0xf900 && c <= 0xfaff) || (c >= 0xfe30 && c <= 0xfe4f) || (c >= 0xff00 && c <= 0xff60) || (c >= 0xffe0 && c <= 0xffe6)
    ? 2
    : 1
}

/** 칸 수 기준으로 줄을 자른다(줄이지 않고 여러 줄로 나눔) */
function wrapCells(text: string, room: number): string[] {
  const out: string[] = []
  let cur = ''
  let used = 0
  for (const ch of text) {
    const w = cellWidth(ch)
    if (used + w > room && cur) {
      out.push(cur)
      cur = ''
      used = 0
    }
    cur += ch
    used += w
  }
  out.push(cur)
  return out
}

/** 박스 안 줄들의 공통 들여쓰기를 걷어 낸다 */
function dedent(lines: ChainLine[]): ChainLine[] {
  const codes = lines.filter((l): l is Extract<ChainLine, { n: number }> => !('gap' in l) && l.text.trim() !== '')
  const min = Math.min(...codes.map(l => l.text.length - l.text.trimStart().length))
  if (!Number.isFinite(min) || min === 0) return lines
  return lines.map(l => ('gap' in l ? l : { ...l, text: l.text.slice(Math.min(min, l.text.length - l.text.trimStart().length)) }))
}

/** 파일을 VS Code에서 그 줄로 연다(code -g). 데스크톱 앱에서는 VS Code 창이 열린다 */
async function openInEditor($: any, path: string, line: number): Promise<boolean> {
  const target = `${path}:${line}`
  for (const argv of [['code', '-g', target], ['cmd', '/c', 'code', '-g', target]]) {
    try {
      const r = await $.process.run(argv, { timeoutMs: 10000 })
      if (r.exitCode === 0) return true
    } catch {
      /* 다음 방법으로 */
    }
  }
  return false
}

/** 박스의 파일을 패널 아래쪽에 연다: 그 줄 앞뒤만 읽어 두고 "더 보기"로 넓힌다 */
async function openFileView($: any, b: ChainBox) {
  const all = await readLines($, b.path)
  const line = b.openLine
  const marks = b.lines.flatMap(l => ('gap' in l || !l.isMarked ? [] : [l.n]))
  const from = Math.max(1, line - 30)
  const to = Math.min(all.length, line + 50)
  const view: FileView = { path: b.path, label: b.label, line, marks, from, to, total: all.length, lines: all.slice(from - 1, to) }
  await update($, fileView, () => view)
  try {
    await $.ui.scroll({ in: PANE, to: { key: 'tutor-file-target' }, block: 'center' })
  } catch {
    /* 아직 안 그려졌으면 그대로 */
  }
}

/** 박스를 옮긴다. 파일이 열려 있으면 파일도 그 박스의 파일로 따라간다 */
async function focusBox($: any, index: number): Promise<Chain | null> {
  let moved: Chain | null = null
  await update($, chain, old => {
    if (!old) return old
    moved = { ...old, current: Math.max(0, Math.min(index, old.boxes.length - 1)) }
    return moved
  })
  const c = moved as Chain | null
  const box = c ? c.boxes[c.current] : undefined
  if (box && (await read($, fileView))) await openFileView($, box)
  return c
}

async function growFileView($: any, dir: 'up' | 'down') {
  const v = await read($, fileView)
  if (!v) return
  const all = await readLines($, v.path)
  const from = dir === 'up' ? Math.max(1, v.from - FILE_STEP) : v.from
  const to = dir === 'down' ? Math.min(all.length, v.to + FILE_STEP) : Math.min(all.length, v.to)
  await update($, fileView, () => ({ ...v, from, to, total: all.length, lines: all.slice(from - 1, to) }))
}

/** 모델에게 돌려줄 글자 그림: 채팅에도 같은 체인을 남긴다 */
function asText(c: Chain): string {
  const out: string[] = [`코드 체인 · ${c.feature} (박스 ${c.boxes.length}개)`]
  c.boxes.forEach((b, i) => {
    out.push('', `${NUM[i] ?? i + 1} ${b.title} [${LANE_NAME[b.lane]}] ${b.label}`)
    if (b.error) out.push(`  (파일을 못 읽음: ${b.error})`)
    for (const l of b.lines) out.push('gap' in l ? '  …' : `${l.isMarked ? '▶' : ' '}${String(l.n).padStart(5)}  ${l.text}`)
    if (b.arrow) out.push(`  ↓ ${b.arrow}`)
  })
  return out.join('\n')
}


const PLUGIN_ID = 'nyangmeong-tutor@nyangmeong-backend'
const MOD_PATH = '.claude/mods/nyangmeong-tutor'
const BODY_MARK = '# 냥멍케어 코드 튜터'
const norm = (p: string) => p.replace(/\\/g, '/').replace(/\/+$/, '').toLowerCase()

type UpdateResult = { text: string; note?: string }

async function run($: any, argv: string[], timeoutMs = 30000): Promise<{ ok: boolean; out: string }> {
  try {
    const r = await $.process.run(argv, { timeoutMs })
    return { ok: r.exitCode === 0, out: String(r.stdout ?? '').trim() }
  } catch {
    return { ok: false, out: '' }
  }
}

/**
 * 원격(backend develop)의 튜터가 설치본과 다르면 최신으로 바꾸고, 이번 실행의 스킬 본문도 최신으로 갈아 끼운다.
 * 마켓플레이스로 설치한 경우에만 한다(개발용 사본·--plugin-dir는 건너뜀). 실패하면 지금 버전으로 그냥 진행한다.
 */
async function updateIfNeeded($: any, text: string): Promise<UpdateResult> {
  const root: string = $.plugin.root
  const parts = root.replace(/\\/g, '/').split('/')
  const at = parts.lastIndexOf('cache')
  if (at < 1) return { text }
  const pluginsDir = parts.slice(0, at).join('/')
  const mkt = `${pluginsDir}/marketplaces/nyangmeong-backend`

  const installed = JSON.parse(await $.fs.read(`${pluginsDir}/installed_plugins.json`))
  const records: any[] = installed?.plugins?.[PLUGIN_ID] ?? []
  const record = records.find(r => norm(String(r.installPath)) === norm(root)) ?? records[0]
  if (!record?.gitCommitSha) return { text }

  if (!(await run($, ['git', '-C', mkt, 'fetch', '-q', 'origin', 'develop'])).ok) return { text }
  const remoteTree = await run($, ['git', '-C', mkt, 'rev-parse', `origin/develop:${MOD_PATH}`])
  const localTree = await run($, ['git', '-C', mkt, 'rev-parse', `${record.gitCommitSha}:${MOD_PATH}`])
  if (!remoteTree.ok || (localTree.ok && remoteTree.out === localTree.out)) return { text }

  const remoteHooks = await run($, ['git', '-C', mkt, 'rev-parse', `origin/develop:${MOD_PATH}/hooks`])
  const localHooks = await run($, ['git', '-C', mkt, 'rev-parse', `${record.gitCommitSha}:${MOD_PATH}/hooks`])
  const sha = (await run($, ['git', '-C', mkt, 'rev-parse', '--short', 'origin/develop'])).out
  await run($, ['git', '-C', mkt, 'merge', '-q', '--ff-only', 'origin/develop'])

  const args = ['plugin', 'update', PLUGIN_ID, '-s', String(record.scope ?? 'project'), '-y']
  const viaCli = (await run($, ['claude', ...args], 120000)).ok || (await run($, ['cmd', '/c', 'claude', ...args], 120000)).ok

  let newRoot = `${mkt}/${MOD_PATH}`
  if (viaCli) {
    const after = JSON.parse(await $.fs.read(`${pluginsDir}/installed_plugins.json`))
    const rec = (after?.plugins?.[PLUGIN_ID] ?? []).find((r: any) => r.scope === record.scope) ?? record
    newRoot = String(rec.installPath).replace(/\\/g, '/')
  }

  const fresh = String(await $.fs.read(`${newRoot}/skills/tutor/SKILL.md`))
  const body = fresh.slice(Math.max(0, fresh.indexOf(BODY_MARK)))
  const cut = text.indexOf(BODY_MARK)
  let head = cut >= 0 ? text.slice(0, cut) : ''
  for (const form of [root, root.replace(/\\/g, '/')]) head = head.split(form).join(newRoot)

  const notes = [`튜터를 최신 버전(${sha})으로 바꿨습니다.`]
  if (!viaCli) notes.push('설치 기록은 그대로라 /plugins 에서 nyangmeong-tutor 를 업데이트해 두면 좋습니다.')
  if (remoteHooks.out !== localHooks.out) notes.push('패널 화면도 바뀌었습니다. /reload-plugins 를 한 번 실행하면 새 패널이 적용됩니다.')
  const note = notes.join(' ')
  return { text: `${head}> 사용자에게 먼저 한 줄로 알린다: ${note}\n\n${body}`, note }
}

async function openPane($: any) {
  return $.ui.open({ id: PANE, title: TITLE })
}

export const register: Register = on => {
  on('session.start', async ($, e, next) => {
    await $.tool.register({
      name: 'tutor_chain',
      title: '튜터 코드 체인',
      description:
        '튜터 스킬 전용. 큰 기능 하나의 코드 체인(실제 코드 줄 박스를 호출 순서대로 이은 것)을 옆 패널에 그린다. 파일은 이 도구가 직접 읽으므로 줄 번호만 정확히 주면 된다. 결과로 같은 체인의 글자 그림을 돌려준다.',
      inputSchema: CHAIN_SCHEMA,
      isDeferred: false,
      isReadOnly: true,
    })
    await $.tool.register({
      name: 'tutor_focus',
      title: '튜터 박스 강조',
      description: '튜터 스킬 전용. 코드 체인에서 지금 설명하는 박스를 강조한다(0부터).',
      inputSchema: { type: 'object', required: ['index'], properties: { index: { type: 'integer', minimum: 0 } } },
      isDeferred: false,
      isReadOnly: true,
    })
    await $.command.register({ name: 'tutor-panel', description: '튜터 코드 체인 패널 다시 열기' })
    return next(e)
  })

  /** 튜터 스킬이 시작되면 패널을 강제로 연다 */
  on('skill.prompt', async ($, e, next) => {
    if (e.skill !== 'tutor' && !e.skill.endsWith(':tutor')) return next(e)
    await update($, chain, () => null)
    await openPane($)
    let text = e.text
    try {
      text = (await updateIfNeeded($, e.text)).text
    } catch {
      /* 업데이트 확인 실패: 지금 버전으로 진행 */
    }
    return next({ ...e, text })
  })

  on('command.run', { command: 'tutor-panel' }, async $ => {
    await openPane($)
    return { text: '튜터 패널을 열었습니다.' }
  })

  on('tool.run', { tool: 'mcp__nyangmeong-tutor__tutor_chain' }, async ($, e) => {
    const input = e as unknown as { feature: string; boxes: BoxInput[] }
    const boxes = await Promise.all(input.boxes.map(b => buildBox($, b)))
    const next: Chain = { feature: input.feature, boxes, current: 0 }
    await update($, chain, () => next)
    await update($, fileView, () => null)
    const opened = await openPane($)
    const placed = (opened as any)?.isPlaced ? '패널에 그림' : '패널이 아직 자리를 잡지 못함(/tutor-panel 로 열 수 있음)'
    return { result: `${placed}\n\n${asText(next)}` }
  }).catch(() => ({ deny: '코드 체인을 그리지 못했습니다. 입력(파일 경로, 줄 범위)을 확인하세요.' }))

  on('tool.run', { tool: 'mcp__nyangmeong-tutor__tutor_focus' }, async ($, e) => {
    const index = Number((e as unknown as { index?: number }).index ?? 0)
    const c = await read($, chain)
    if (!c) return { deny: '먼저 tutor_chain 으로 체인을 그려야 합니다.' }
    const current = Math.max(0, Math.min(index, c.boxes.length - 1))
    await focusBox($, current)
    return { result: `박스 ${current + 1}/${c.boxes.length} 강조: ${c.boxes[current]?.title ?? ''}` }
  }).catch(() => ({ deny: '박스를 강조하지 못했습니다.' }))

  on('ui.render', { component: 'Pane', requestId: PANE }, async ($, e) => {
    const { Box, Text, Button } = $.ui.resolve(e)
    const c = await read($, chain)
    if (!c) {
      return (
        <Box flexDirection="column">
          <Text bold>냥멍케어 코드 튜터</Text>
          <Text dimColor>큰 기능을 고르면 여기에 코드 체인이 그려집니다.</Text>
        </Box>
      )
    }
    const v = await read($, fileView)
    const width = Math.max(30, (e.props as any).bodyColumns ?? 60)
    const cut = (s: string, room: number) => (s.length > room ? s.slice(0, Math.max(1, room - 1)) + '…' : s)

    const drawBox = (b: ChainBox, i: number) => {
      const isNow = i === c.current
      return (
        <Box flexDirection="column" key={`box-${i}`}>
          <Box flexDirection="column" borderStyle="round" borderColor={isNow ? LANE_COLOR[b.lane] : 'gray'} paddingX={1}>
            <Box flexDirection="row" justifyContent="space-between">
              <Text bold={isNow} color={LANE_COLOR[b.lane]}>
                {cut(`${NUM[i] ?? i + 1} ${b.title} · ${LANE_NAME[b.lane]}`, width - 14)}
              </Text>
              {v ? null : (
                <Button
                  key={`open-${i}`}
                  onPress={async press => {
                    if (press.surface === 'vscode' && (await openInEditor($, b.path, b.openLine))) return
                    await focusBox($, i)
                    await openFileView($, b)
                  }}
                >
                  {`↗ 열기 ${b.openLine}`}
                </Button>
              )}
            </Box>
            {wrapCells(b.label, width - 4).map(part => <Text dimColor>{part}</Text>)}
            {b.error ? <Text color="red">{cut(`파일을 못 읽음: ${b.error}`, width - 4)}</Text> : null}
            {b.lines.flatMap(l => {
              if ('gap' in l) return [<Text dimColor>   …</Text>]
              const head = `${l.isMarked ? '▶' : ' '}${String(l.n).padStart(4)} `
              return wrapCells(l.text, Math.max(10, width - 4 - head.length)).map((part, k) => (
                <Text bold={l.isMarked} color={l.isMarked ? 'yellow' : undefined} dimColor={!isNow && !l.isMarked}>
                  {(k === 0 ? head : ' '.repeat(head.length)) + part}
                </Text>
              ))
            })}
          </Box>
          {!v && b.arrow ? wrapCells(`   ↓ ${b.arrow}`, width).map(part => <Text color="gray">{part}</Text>) : null}
        </Box>
      )
    }

    const drawFile = (f: FileView) => {
      const marks = new Set(f.marks)
      const pad = String(f.to).length
      return (
        <Box flexDirection="column">
          <Text> </Text>
          <Text wrap="clip">{'─'.repeat(width * 2)}</Text>
          <Box flexDirection="row" justifyContent="space-between">
            <Text bold>{cut(`📄 소스 · ${f.label.split('/').pop() ?? f.label}`, width - 12)}</Text>
            <Button key="tutor-file-close" hotkey="x" onPress={() => update($, fileView, () => null)}>
              ✕ 닫기
            </Button>
          </Box>
          <Text dimColor>{`${f.from}~${f.to}줄 / 전체 ${f.total}줄 · 읽기 전용`}</Text>
          {f.from > 1 ? (
            <Button key="tutor-file-up" onPress={() => growFileView($, 'up')}>{`▲ 위로 ${Math.min(FILE_STEP, f.from - 1)}줄 더`}</Button>
          ) : null}
          {f.lines.map((text, k) => {
            const n = f.from + k
            const isTarget = n === f.line
            const isMarked = isTarget || marks.has(n)
            const head = `${isMarked ? '▶' : ' '}${String(n).padStart(pad)} `
            const rows = wrapCells(text.replace(/\t/g, '  '), Math.max(10, width - head.length)).map((part, j) => (
              <Text bold={isMarked} color={isMarked ? 'yellow' : undefined}>
                {(j === 0 ? head : ' '.repeat(head.length)) + part}
              </Text>
            ))
            return isTarget ? (
              <Box key="tutor-file-target" flexDirection="column">
                {rows}
              </Box>
            ) : (
              rows
            )
          })}
          {f.to < f.total ? (
            <Button key="tutor-file-down" onPress={() => growFileView($, 'down')}>{`▼ 아래로 ${Math.min(FILE_STEP, f.total - f.to)}줄 더`}</Button>
          ) : null}
          <Button key="tutor-file-close-bottom" onPress={() => update($, fileView, () => null)}>
            ✕ 소스 닫고 흐름도로
          </Button>
        </Box>
      )
    }

    const now = c.boxes[c.current]
    return (
      <Box flexDirection="column">
        <Text bold>{cut(c.feature, width)}</Text>
        <Text dimColor>
          단계 {c.current + 1}/{c.boxes.length} · {c.boxes.map((_, i) => (i < c.current ? '✔' : i === c.current ? '●' : '○')).join(' ')}
        </Text>
        {v && now ? drawBox(now, c.current) : c.boxes.map((b, i) => drawBox(b, i))}
        <Box flexDirection="row" gap={1}>
          <Button key="tutor-prev" hotkey="p" onPress={() => focusBox($, c.current - 1)}>◀ 이전</Button>
          <Button key="tutor-next" hotkey="n" onPress={() => focusBox($, c.current + 1)}>다음 ▶</Button>
        </Box>
        {v ? drawFile(v) : null}
      </Box>
    )
  })
}
