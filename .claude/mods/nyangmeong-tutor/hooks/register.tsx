import { atom, read, update } from 'claude-code'
import type { Register } from 'claude-code'

import type { Chain, ChainBox, ChainLine, ChainStage, FileView, IoKind, Lane, StageIo } from '../types'

const PANE = 'nyangmeong-tutor'
const TITLE = '튜터 · 코드 체인'
const MAX_LINES = 14
/** 세로 레일 폭(칸, 단계 카드 테두리 양쪽 2칸 포함). 오른쪽 세로선 1칸은 따로. 접으면 번호만 */
const RAIL_WIDTH = 19
const RAIL_FOLDED_WIDTH = 6
/** 패널이 이 폭보다 좁으면 레일을 처음부터 접는다 */
const RAIL_AUTO_FOLD_BELOW = 50
const chain = atom({ plugin: 'nyangmeong-tutor', key: 'chain' } as const, null, {
  shape: 'chain-2',
})

const FILE_STEP = 80
const fileView = atom({ plugin: 'nyangmeong-tutor', key: 'file' } as const, null, { shape: 'file-1' })

const LANE_NAME: Record<Lane, string> = { front: '프론트', ai: 'AI 서버', back: '백엔드', db: 'DB' }
const LANE_COLOR: Record<Lane, string> = { front: 'cyan', ai: 'magenta', back: 'green', db: 'yellow' }
/** 범례 순서: 요청이 흐르는 순서 */
const LANES: Lane[] = ['front', 'ai', 'back', 'db']
/** 가운데 층 첫 줄 머리 */
const IO_HEAD: Record<IoKind, string> = { http: '⇄ HTTP', call: '→ 호출', sql: '▤ SQL' }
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

type StageInput = { name: string; lane: Lane; boxes: number[]; desc?: string; branch?: string; io?: StageIo }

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
    stages: {
      type: 'array',
      minItems: 1,
      maxItems: 12,
      description: '큰 흐름 단계(3~8개 권장). 모든 박스가 정확히 한 단계에 들어가야 한다. 없으면 박스 하나 = 단계 하나',
      items: {
        type: 'object',
        required: ['name', 'lane', 'boxes'],
        properties: {
          name: { type: 'string', description: '단계 이름, 짧게 (예: "서버 검사")' },
          lane: { type: 'string', enum: ['front', 'ai', 'back', 'db'] },
          boxes: { type: 'array', minItems: 1, items: { type: 'integer', minimum: 0 }, description: '이 단계의 박스 번호(0부터)' },
          desc: { type: 'string', description: '단계 설명 한 줄' },
          branch: { type: 'string', description: '갈림길 한 줄 (예: "400 칸별 오류 → ① 줄마다 표시")' },
          io: {
            type: 'object',
            required: ['kind', 'head'],
            description: '가운데 층: 이 단계에 들어오는 것·나가는 것. 저장소를 넘으면 http, 같은 저장소면 call, Mapper SQL이면 sql',
            properties: {
              kind: { type: 'string', enum: ['http', 'call', 'sql'] },
              head: { type: 'string', description: 'http: "POST /api/health-logs", call: "save(dto)", sql: "INSERT HLTH_LOG"' },
              in: { type: 'string', description: '들어오는 것 (쿼리·경로 값·헤더·넘기는 값·WHERE 조건). 요청 바디는 body에' },
              body: { type: 'string', description: 'http 요청 바디(POST·PUT·PATCH). JSON이나 한 줄 { } 모양을 주면 칸마다 줄바꿈·2칸 들여쓰기로 펴서 보인다. GET은 비운다' },
              out: { type: 'string', description: '나가는 것 (응답 바디·돌려받는 값·바뀐 행). { } [ ] 가 들어 있으면 한 줄로 줘도 칸마다 줄바꿈해 보인다' },
              fail: { type: 'string', description: '실패 (상태 코드·예외, 예: "400 칸별 오류 · 404 없는 반려동물")' },
            },
          },
        },
      },
    },
  },
}

/** 단계 입력을 검사해 정리한다. 없으면 박스 하나 = 단계 하나. 틀리면 이유 문자열 */
function makeStages(boxes: ChainBox[], input?: StageInput[]): { stages: ChainStage[]; isAuto: boolean } | string {
  if (!input || input.length === 0) {
    return { stages: boxes.map((b, i) => ({ name: b.title, lane: b.lane, boxes: [i] })), isAuto: true }
  }
  const owner = new Map<number, number>()
  for (const [si, s] of input.entries()) {
    for (const bi of s.boxes ?? []) {
      if (!Number.isInteger(bi) || bi < 0 || bi >= boxes.length) return `단계 ${si + 1}(${s.name})의 박스 번호 ${bi}가 범위(0~${boxes.length - 1}) 밖입니다.`
      if (owner.has(bi)) return `박스 ${bi}가 단계 ${(owner.get(bi) ?? 0) + 1}과 단계 ${si + 1}에 함께 있습니다.`
      owner.set(bi, si)
    }
    if (!s.boxes || s.boxes.length === 0) return `단계 ${si + 1}(${s.name})에 박스가 없습니다.`
    if (s.io) {
      if (!(s.io.kind in IO_HEAD)) return `단계 ${si + 1}(${s.name})의 io.kind는 http·call·sql 중 하나여야 합니다.`
      if (!s.io.head || !s.io.head.trim()) return `단계 ${si + 1}(${s.name})의 io.head가 비었습니다.`
    }
  }
  const missing = boxes.map((_, i) => i).filter(i => !owner.has(i))
  if (missing.length > 0) return `어느 단계에도 없는 박스가 있습니다: ${missing.join(', ')}`
  const stages = input.map(s => ({
    name: s.name,
    lane: s.lane,
    boxes: [...s.boxes].sort((x, y) => x - y),
    ...(s.desc ? { desc: s.desc } : {}),
    ...(s.branch ? { branch: s.branch } : {}),
    ...(s.io ? { io: cleanIo(s.io) } : {}),
  }))
  return { stages, isAuto: false }
}

/** 빈 칸을 빼고 가운데 층 입력을 정리한다 */
function cleanIo(io: StageIo): StageIo {
  return {
    kind: io.kind,
    head: io.head.trim(),
    ...(io.in ? { in: io.in } : {}),
    ...(io.out ? { out: io.out } : {}),
    ...(io.body ? { body: io.body } : {}),
    ...(io.fail ? { fail: io.fail } : {}),
  }
}

/** 가운데 층 글자 줄: 첫 줄 머리 + 들어옴·나감·실패 */
type IoRowKind = 'head' | 'in' | 'body' | 'out' | 'fail'
type IoLine = { text: string; kind: IoRowKind; indent: number }

/** JSON이 아닌 한 줄 객체 모양({ a, b: [ … ] })을 괄호·쉼표마다 줄바꿈하고 2칸씩 들여 쓴다. 따옴표 안은 건드리지 않는다 */
function formatLoose(text: string): string[] {
  const out: string[] = []
  let cur = ''
  let depth = 0
  let quote: string | null = null
  let prev = ''
  const push = () => {
    if (cur.trim()) out.push('  '.repeat(depth) + cur.trim())
    cur = ''
  }
  for (const ch of text) {
    if (quote) {
      cur += ch
      if (ch === quote && prev !== '\\') quote = null
    } else if (ch === '"' || ch === "'") {
      quote = ch
      cur += ch
    } else if (ch === '{' || ch === '[') {
      cur += ch
      push()
      depth++
    } else if (ch === '}' || ch === ']') {
      push()
      depth = Math.max(0, depth - 1)
      cur = ch
    } else if (ch === ',') {
      cur += ch
      push()
    } else {
      cur += ch
    }
    prev = ch
  }
  push()
  return out
}

/** JSON이면 2칸 들여쓰기로 펴고, 한 줄 객체 모양이면 괄호·쉼표마다 줄바꿈, 이미 여러 줄이면 받은 줄 그대로(탭은 2칸) */
function prettyBody(text: string): string[] {
  try {
    const parsed = JSON.parse(text)
    if (parsed !== null && typeof parsed === 'object') return JSON.stringify(parsed, null, 2).split('\n')
  } catch {
    /* JSON 아님 */
  }
  const lines = text.replace(/\r\n/g, '\n').replace(/\t/g, '  ').replace(/\n+$/, '').split('\n')
  if (lines.length === 1 && /[{[]/.test(text)) return formatLoose(text)
  return lines
}

/** 칸 하나: 한 줄 값은 "Label: 값", 여러 줄 값(Body는 항상)은 "Label:" 아래에 줄마다 2칸 들여 쓴다 */
function ioField(label: string, value: string, kind: IoRowKind, isBlock: boolean): IoLine[] {
  const lines = isBlock ? prettyBody(value) : value.replace(/\r\n/g, '\n').split('\n')
  if (!isBlock && lines.length === 1) return [{ text: `${label}: ${lines[0]}`, kind, indent: 0 }]
  return [{ text: `${label}:`, kind, indent: 0 }, ...lines.map(l => ({ text: l, kind, indent: 2 }))]
}

/** 가운데 층 글자 줄: 첫 줄 머리 + Input·Body·Output·Error */
function ioLines(io: StageIo): IoLine[] {
  const out: IoLine[] = [{ text: `${IO_HEAD[io.kind]} ${io.head}`, kind: 'head', indent: 0 }]
  if (io.in) out.push(...ioField('Input', io.in, 'in', false))
  if (io.body) out.push(...ioField('Body', io.body, 'body', true))
  /** 응답 바디처럼 { } [ ] 가 든 Output은 Body와 같이 줄바꿈해 편다 */
  if (io.out) out.push(...ioField('Output', io.out, 'out', /[{[]/.test(io.out)))
  if (io.fail) out.push(...ioField('Error', io.fail, 'fail', false))
  return out
}

/** 줄 하나를 폭에 맞춰 자르지 않고 나눈다. 이어지는 줄은 원래 들여쓰기 + 2칸 */
function wrapIoLine(l: IoLine, room: number): string[] {
  const own = l.text.length - l.text.trimStart().length
  const lead = ' '.repeat(l.indent + own)
  const body = l.text.trimStart()
  const first = wrapCells(body, Math.max(4, room - lead.length))
  if (first.length === 1) return [lead + body]
  const rest = wrapCells(body.slice(first[0].length), Math.max(4, room - lead.length - 2))
  return [lead + first[0], ...rest.map(p => lead + '  ' + p)]
}

/** 흐름도의 저장소 이동 하나: 단계 사이에서 레인이 바뀌는 곳, 끝에서 처음 레인으로 돌아오는 응답 */
type FlowHop = { from: Lane; to: Lane; label: string; before: number; isReturn: boolean }

/** 레인이 바뀌는 단계 사이마다 화살표. 이름은 다음 단계 io.head(http·sql), 없으면 앞 단계 마지막 박스 arrow */
function flowHops(c: Chain): FlowHop[] {
  const hops: FlowHop[] = []
  for (let i = 0; i + 1 < c.stages.length; i++) {
    const a = c.stages[i]
    const b = c.stages[i + 1]
    if (a.lane === b.lane) continue
    const io = b.io && b.io.kind !== 'call' ? b.io.head : ''
    const lastBox = c.boxes[a.boxes[a.boxes.length - 1] ?? -1]
    hops.push({ from: a.lane, to: b.lane, label: io || lastBox?.arrow || '', before: i + 1, isReturn: false })
  }
  const first = c.stages[0]
  const last = c.stages[c.stages.length - 1]
  if (first && last && first.lane !== last.lane) {
    hops.push({ from: last.lane, to: first.lane, label: '응답', before: c.stages.length, isReturn: true })
  }
  return hops
}

/** 박스가 들어 있는 단계 번호 */
function stageOf(c: Chain, box: number): number {
  const at = c.stages.findIndex(s => s.boxes.includes(box))
  return at < 0 ? 0 : at
}

/** 레일·글자 그림에 쓰는 단계 이름 */
function stageLabel(c: Chain, i: number): string {
  const s = c.stages[i]
  if (!s) return ''
  return c.isAutoStages ? `${NUM[s.boxes[0] ?? i] ?? i + 1} ${s.name}` : `${i + 1}. ${s.name}`
}

const boxNums = (s: ChainStage) => s.boxes.map(b => NUM[b] ?? String(b + 1)).join('')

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
    const current = Math.max(0, Math.min(index, old.boxes.length - 1))
    moved = { ...old, current, stage: stageOf(old, current), view: 'stage' }
    return moved
  })
  const c = moved as Chain | null
  const box = c ? c.boxes[c.current] : undefined
  if (box && (await read($, fileView))) await openFileView($, box)
  return c
}

/** 단계를 옮긴다: 그 단계의 첫 박스를 지금 박스로. 파일이 열려 있으면 그 박스 파일로 따라간다 */
async function goStage($: any, index: number): Promise<Chain | null> {
  const c = await read($, chain)
  if (!c) return null
  const stage = Math.max(0, Math.min(index, c.stages.length - 1))
  return focusBox($, c.stages[stage]?.boxes[0] ?? 0)
}

/** 전체 흐름도로 돌아간다 */
async function showFlow($: any) {
  await update($, chain, old => (old ? { ...old, view: 'flow' } : old))
  await update($, fileView, () => null)
}

async function toggleRail($: any, isFoldedNow: boolean) {
  await update($, chain, old => (old ? { ...old, isRailFolded: !isFoldedNow } : old))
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
  const out: string[] = [`코드 체인 · ${c.feature} (단계 ${c.stages.length}개, 박스 ${c.boxes.length}개)`]
  out.push('큰 흐름: ' + c.stages.map((s, i) => (c.isAutoStages ? stageLabel(c, i) : `${stageLabel(c, i)}(${boxNums(s)})`)).join(' → '))
  const hops = flowHops(c)
  if (hops.length > 0) {
    out.push('전체 흐름:')
    for (const h of hops) out.push(`  ${LANE_NAME[h.from]} → ${LANE_NAME[h.to]}: ${h.label || '(이름 없음)'}`)
  }
  c.stages.forEach((s, i) => {
    if (s.io) {
      out.push(`  ${IO_HEAD[s.io.kind]} ${i + 1}단계: ${s.io.head}${s.io.fail ? ` · Error ${s.io.fail}` : ''}`)
      if (s.io.body) out.push('    Body:', ...prettyBody(s.io.body).map(l => '      ' + l))
    }
    if (s.branch) out.push(`  ↳ ${i + 1}단계 갈림길: ${s.branch}`)
  })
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
      description: '튜터 스킬 전용. 코드 체인에서 지금 설명하는 단계(stage) 또는 박스(index)를 강조한다(모두 0부터). stage를 주면 그 단계로, index만 주면 그 박스가 든 단계로 옮긴다.',
      inputSchema: {
        type: 'object',
        properties: { index: { type: 'integer', minimum: 0 }, stage: { type: 'integer', minimum: 0 } },
      },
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
    const input = e as unknown as { feature: string; boxes: BoxInput[]; stages?: StageInput[] }
    const boxes = await Promise.all(input.boxes.map(b => buildBox($, b)))
    const made = makeStages(boxes, input.stages)
    if (typeof made === 'string') return { deny: `단계(stages)가 틀렸습니다: ${made}` }
    const next: Chain = {
      feature: input.feature,
      boxes,
      stages: made.stages,
      isAutoStages: made.isAuto,
      stage: 0,
      current: made.stages[0]?.boxes[0] ?? 0,
      isRailFolded: null,
      view: 'flow',
    }
    await update($, chain, () => next)
    await update($, fileView, () => null)
    const opened = await openPane($)
    const placed = (opened as any)?.isPlaced ? '패널에 그림' : '패널이 아직 자리를 잡지 못함(/tutor-panel 로 열 수 있음)'
    return { result: `${placed}\n\n${asText(next)}` }
  }).catch(() => ({ deny: '코드 체인을 그리지 못했습니다. 입력(파일 경로, 줄 범위)을 확인하세요.' }))

  on('tool.run', { tool: 'mcp__nyangmeong-tutor__tutor_focus' }, async ($, e) => {
    const input = e as unknown as { index?: number; stage?: number }
    const c = await read($, chain)
    if (!c) return { deny: '먼저 tutor_chain 으로 체인을 그려야 합니다.' }
    const moved = input.stage != null ? await goStage($, Number(input.stage)) : await focusBox($, Number(input.index ?? 0))
    const now = moved ?? c
    const s = now.stages[now.stage]
    return {
      result: `단계 ${now.stage + 1}/${now.stages.length} · ${s?.name ?? ''} (${s ? boxNums(s) : ''}) · 박스 ${now.current + 1}/${now.boxes.length} 강조: ${now.boxes[now.current]?.title ?? ''}`,
    }
  }).catch(() => ({ deny: '박스를 강조하지 못했습니다.' }))

  on('ui.render', { component: 'Pane', requestId: PANE }, async ($, e) => {
    const { Box, Text, Button } = $.ui.resolve(e)
    const c = await read($, chain)
    if (!c || !Array.isArray(c.stages)) {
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

    const drawBox = (b: ChainBox, i: number, w: number) => {
      const isNow = c.stages[c.stage]?.boxes.includes(i) ?? i === c.current
      const isFocus = i === c.current
      return (
        <Box flexDirection="column" key={`box-${i}`}>
          <Box flexDirection="column" borderStyle="round" borderColor={isNow ? LANE_COLOR[b.lane] : 'gray'} paddingX={1}>
            <Box flexDirection="row" justifyContent="space-between">
              <Text bold={isFocus} color={LANE_COLOR[b.lane]}>
                {cut(`${NUM[i] ?? i + 1} ${b.title} · ${LANE_NAME[b.lane]}`, w - 14)}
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
            {wrapCells(b.label, w - 4).map(part => <Text dimColor>{part}</Text>)}
            {b.error ? <Text color="red">{cut(`파일을 못 읽음: ${b.error}`, w - 4)}</Text> : null}
            {b.lines.flatMap(l => {
              if ('gap' in l) return [<Text dimColor>   …</Text>]
              const head = `${l.isMarked ? '▶' : ' '}${String(l.n).padStart(4)} `
              return wrapCells(l.text, Math.max(10, w - 4 - head.length)).map((part, k) => (
                <Text bold={l.isMarked} color={l.isMarked ? 'yellow' : undefined} dimColor={!isNow && !l.isMarked}>
                  {(k === 0 ? head : ' '.repeat(head.length)) + part}
                </Text>
              ))
            })}
          </Box>
          {!v && b.arrow ? wrapCells(`   ↓ ${b.arrow}`, w).map(part => <Text color="gray">{part}</Text>) : null}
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
    const st = c.stages[c.stage]
    const isFolded = c.isRailFolded ?? width < RAIL_AUTO_FOLD_BELOW
    const railW = isFolded ? RAIL_FOLDED_WIDTH : RAIL_WIDTH
    const mainW = Math.max(20, width - railW - 1)

    /** 박스 하나가 차지하는 줄 수(drawBox와 같은 줄바꿈 기준) */
    const boxRows = (b: ChainBox, w: number) => {
      let n = 2 + 1 + wrapCells(b.label, w - 4).length + (b.error ? 1 : 0)
      for (const l of b.lines) n += 'gap' in l ? 1 : wrapCells(l.text, Math.max(10, w - 4 - 6)).length
      if (b.arrow) n += wrapCells(`   ↓ ${b.arrow}`, w).length
      return n
    }

    /** 레일 카드는 이름만(C안). 박스 번호는 머리 줄, 갈림길은 오른쪽에 보인다. 카드 안 전체가 버튼 하나라 어디를 눌러도 이동 */
    const cardRoom = railW - 2

    /** 카드 사이 흐름 화살표(글자 없이 화살표만) */
    const flowRow = (s: ChainStage, i: number) => {
      if (i >= c.stages.length - 1) return null
      return '  ↓'
    }

    const drawRail = () => (
      <Box key="tutor-rail" flexDirection="column" width={railW}>
        <Button key="tutor-rail-fold" hotkey="f" onPress={() => toggleRail($, isFolded)}>
          {isFolded ? '»' : '« 접기'}
        </Button>
        {c.stages.flatMap((s, i) => {
          const isNow = i === c.stage
          const label = isFolded ? String(i + 1) : cut(stageLabel(c, i), cardRoom - 2)
          const card = (
            <Box
              key={`stage-card-${i}`}
              flexDirection="column"
              width={railW}
              borderStyle="round"
              borderColor={isNow ? LANE_COLOR[s.lane] : 'gray'}
            >
              <Button key={`stage-${i}`} plain onPress={() => goStage($, i)}>
                <Text bold={isNow} color={LANE_COLOR[s.lane]}>{isNow ? '●' : '○'}</Text>
                <Text bold={isNow}>{' ' + label}</Text>
              </Button>
            </Box>
          )
          const flow = flowRow(s, i)
          return flow ? [card, <Text key={`stage-flow-${i}`} dimColor>{flow}</Text>] : [card]
        })}
      </Box>
    )

    /** 가운데 층 줄(테두리 안 폭에 맞춰 줄바꿈) */
    const ioRoom = Math.max(10, mainW - 4)
    function ioRows(io: StageIo) {
      return ioLines(io).flatMap(l => wrapIoLine(l, ioRoom).map(part => ({ part, kind: l.kind })))
    }
    const drawIo = (s: ChainStage) =>
      s.io ? (
        <Box key="tutor-io" flexDirection="column" borderStyle="round" borderColor={LANE_COLOR[s.lane]} paddingX={1}>
          {ioRows(s.io).map(r => (
            <Text bold={r.kind === 'head'} color={r.kind === 'head' ? LANE_COLOR[s.lane] : r.kind === 'fail' ? 'red' : undefined}>
              {r.part}
            </Text>
          ))}
        </Box>
      ) : null

    const railRows =
      1 + c.stages.reduce((n, s, i) => n + 3 + (flowRow(s, i) ? 1 : 0), 0)
    const stageRows =
      (st?.desc ? wrapCells(st.desc, mainW).length : 0) +
      (st?.branch ? wrapCells(`↳ 갈림길: ${st.branch}`, mainW).length : 0) +
      (st?.io ? 2 + ioRows(st.io).length : 0) +
      (st?.boxes ?? [c.current]).reduce((n, i) => n + (c.boxes[i] ? boxRows(c.boxes[i], mainW) : 0), 0)

    /** 레일과 코드 사이 세로선: 둘 중 긴 쪽 줄 수만큼 */
    const drawDivider = () => (
      <Box key="tutor-divider" flexDirection="column" width={1}>
        {Array.from({ length: Math.max(railRows, stageRows) }, () => (
          <Text color="gray">│</Text>
        ))}
      </Box>
    )

    const drawStage = () => (
      <Box flexDirection="column" width={mainW}>
        {st?.desc ? wrapCells(st.desc, mainW).map(part => <Text>{part}</Text>) : null}
        {st?.branch ? wrapCells(`↳ 갈림길: ${st.branch}`, mainW).map(part => <Text color="red">{part}</Text>) : null}
        {st ? drawIo(st) : null}
        {(st?.boxes ?? [c.current]).map(i => (c.boxes[i] ? drawBox(c.boxes[i], i, mainW) : null))}
      </Box>
    )

    /** 전체 흐름도: 레인마다 세로 줄, 단계 메모, 레인이 바뀌는 곳 화살표 */
    const isFlow = c.view === 'flow' && !v
    const flowLanes = LANES.filter(l => c.stages.some(s => s.lane === l))
    const colW = Math.max(8, Math.floor(width / Math.max(1, flowLanes.length)))
    const flowW = colW * flowLanes.length
    const posOf = (l: Lane) => flowLanes.indexOf(l) * colW + 1
    /** start 칸 앞까지 세로 줄만 그린 머리(그 뒤에는 글자가 온다) */
    const lifeUntil = (start: number) => {
      let s = ''
      for (let x = 0; x < start; x++) s += flowLanes.some(l => posOf(l) === x) ? '│' : ' '
      return s
    }
    const lifeAll = () => lifeUntil(flowW).replace(/\s+$/, '')
    const arrowRow = (hop: FlowHop) => {
      const a = posOf(hop.from)
      const b = posOf(hop.to)
      const lo = Math.min(a, b)
      const hi = Math.max(a, b)
      const line = hop.isReturn ? '┄' : '─'
      let s = lifeUntil(lo)
      for (let x = lo; x <= hi; x++) {
        if (x === lo) s += a < b ? '├' : '│'
        else if (x === hi) s += a < b ? '│' : '┤'
        else if (a < b && x === hi - 1) s += '▶'
        else if (a > b && x === lo + 1) s += '◀'
        else if (flowLanes.some(l => posOf(l) === x)) s += '┼'
        else s += line
      }
      for (let x = hi + 1; x < flowW; x++) s += flowLanes.some(l => posOf(l) === x) ? '│' : ' '
      return s.replace(/\s+$/, '')
    }
    /** 글자 줄: start 칸에서 시작해 남은 폭에 맞춰 자르지 않고 나눈다 */
    const textRows = (start: number, text: string) =>
      wrapCells(text, Math.max(8, width - start)).map(part => lifeUntil(start) + part)

    const drawFlow = () => {
      const hops = flowHops(c)
      const rows: any[] = []
      c.stages.forEach((s, i) => {
        for (const hop of hops.filter(x => x.before === i && !x.isReturn)) {
          textRows(Math.min(posOf(hop.from), posOf(hop.to)) + 2, hop.label).forEach(t =>
            rows.push(<Text color={LANE_COLOR[hop.to]}>{t}</Text>),
          )
          rows.push(<Text color="gray">{arrowRow(hop)}</Text>)
        }
        const p = posOf(s.lane)
        rows.push(
          <Button key={`flow-stage-${i}`} plain onPress={() => goStage($, i)}>
            <Text dimColor>{lifeUntil(p)}</Text>
            <Text bold color={LANE_COLOR[s.lane]}>{`● ${i + 1}. ${s.name}`}</Text>
          </Button>,
        )
      })
      for (const hop of hops.filter(x => x.isReturn)) {
        rows.push(<Text color="gray">{arrowRow(hop) + ' ' + hop.label}</Text>)
      }
      return (
        <Box key="tutor-flow" flexDirection="column">
          <Text bold>
            {flowLanes
              .map(l => {
                const name = LANE_NAME[l]
                const cells = [...name].reduce((n, ch) => n + cellWidth(ch), 0)
                return name + ' '.repeat(Math.max(1, colW - cells))
              })
              .join('')
              .replace(/\s+$/, '')}
          </Text>
          <Text color="gray">{lifeAll()}</Text>
          {rows}
          <Text color="gray">{lifeAll()}</Text>
        </Box>
      )
    }

    return (
      <Box flexDirection="column">
        <Text bold>{cut(c.feature, width)}</Text>
        {isFlow ? (
          <Text dimColor>{cut(`전체 흐름 · 단계 ${c.stages.length}개 · 단계 이름(●)을 누르면 그 단계 코드로`, width)}</Text>
        ) : (
          <Box flexDirection="row" justifyContent="space-between">
            <Text dimColor>
              {cut(`단계 ${c.stage + 1}/${c.stages.length} · ${st ? stageLabel(c, c.stage) : ''}${st && !c.isAutoStages ? ` (${boxNums(st)})` : ''}`, width - 14)}
            </Text>
            <Button key="tutor-flow-open" hotkey="o" onPress={() => showFlow($)}>
              전체 흐름
            </Button>
          </Box>
        )}
        <Box key="tutor-legend" flexDirection="row" gap={1}>
          {LANES.filter(l => c.boxes.some(b => b.lane === l)).map(l => (
            <Text color={LANE_COLOR[l]}>{`● ${LANE_NAME[l]}`}</Text>
          ))}
        </Box>
        {isFlow ? (
          drawFlow()
        ) : v && now ? (
          drawBox(now, c.current, width)
        ) : (
          <Box flexDirection="row">
            {drawRail()}
            {drawDivider()}
            {drawStage()}
          </Box>
        )}
        {isFlow ? (
          <Box key="tutor-flow-summary" flexDirection="column">
            <Text> </Text>
            <Text bold>단계 요약</Text>
            {c.stages.flatMap((s, i) =>
              wrapCells(`${i + 1}. ${s.name}${s.desc ? ` — ${s.desc}` : ''}`, Math.max(10, width - 3)).map((part, k) => (
                <Text>{k === 0 ? part : '   ' + part}</Text>
              )),
            )}
          </Box>
        ) : (
          <Box flexDirection="row" gap={1}>
            <Button key="tutor-prev" hotkey="p" onPress={() => goStage($, c.stage - 1)}>◀ 이전</Button>
            <Button key="tutor-next" hotkey="n" onPress={() => goStage($, c.stage + 1)}>다음 ▶</Button>
          </Box>
        )}
        {v ? drawFile(v) : null}
      </Box>
    )
  })
}
