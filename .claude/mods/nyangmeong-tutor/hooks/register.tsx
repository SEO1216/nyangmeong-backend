import { atom, read, update } from 'claude-code'
import type { Register } from 'claude-code'

import type { Chain, ChainBox, ChainLine, Lane } from '../types'

const PANE = 'nyangmeong-tutor'
const TITLE = '튜터 · 코드 체인'
const MAX_LINES = 14
const chain = atom({ plugin: 'nyangmeong-tutor', key: 'chain' } as const, null, {
  shape: 'chain-1',
})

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
    return { title: b.title, label, lane: b.lane, lines, arrow: b.arrow }
  } catch (err) {
    return { title: b.title, label, lane: b.lane, lines: [], arrow: b.arrow, error: String(err) }
  }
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
    if (e.skill === 'tutor' || e.skill.endsWith(':tutor')) {
      await update($, chain, () => null)
      await openPane($)
    }
    return next(e)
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
    const opened = await openPane($)
    const placed = (opened as any)?.isPlaced ? '패널에 그림' : '패널이 아직 자리를 잡지 못함(/tutor-panel 로 열 수 있음)'
    return { result: `${placed}\n\n${asText(next)}` }
  }).catch(() => ({ deny: '코드 체인을 그리지 못했습니다. 입력(파일 경로, 줄 범위)을 확인하세요.' }))

  on('tool.run', { tool: 'mcp__nyangmeong-tutor__tutor_focus' }, async ($, e) => {
    const index = Number((e as unknown as { index?: number }).index ?? 0)
    const c = await read($, chain)
    if (!c) return { deny: '먼저 tutor_chain 으로 체인을 그려야 합니다.' }
    const current = Math.max(0, Math.min(index, c.boxes.length - 1))
    await update($, chain, old => (old ? { ...old, current } : old))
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
    const width = Math.max(30, (e.props as any).bodyColumns ?? 60)
    const cut = (s: string, room: number) => (s.length > room ? s.slice(0, Math.max(1, room - 1)) + '…' : s)
    const move = (to: number) => update($, chain, old => (old ? { ...old, current: Math.max(0, Math.min(to, old.boxes.length - 1)) } : old))

    return (
      <Box flexDirection="column">
        <Text bold>{cut(c.feature, width)}</Text>
        <Text dimColor>
          단계 {c.current + 1}/{c.boxes.length} · {c.boxes.map((_, i) => (i < c.current ? '✔' : i === c.current ? '●' : '○')).join(' ')}
        </Text>
        {c.boxes.map((b, i) => {
          const isNow = i === c.current
          return (
            <Box flexDirection="column" key={String(i)}>
              <Box
                flexDirection="column"
                borderStyle="round"
                borderColor={isNow ? LANE_COLOR[b.lane] : 'gray'}
                paddingX={1}
              >
                <Text bold={isNow} color={LANE_COLOR[b.lane]}>
                  {cut(`${NUM[i] ?? i + 1} ${b.title} · ${LANE_NAME[b.lane]}`, width - 4)}
                </Text>
                <Text dimColor>{cut(b.label, width - 4)}</Text>
                {b.error ? <Text color="red">{cut(`파일을 못 읽음: ${b.error}`, width - 4)}</Text> : null}
                {b.lines.map(l =>
                  'gap' in l ? (
                    <Text dimColor>   …</Text>
                  ) : (
                    <Text bold={l.isMarked} color={l.isMarked ? 'yellow' : undefined} dimColor={!isNow && !l.isMarked}>
                      {cut(`${l.isMarked ? '▶' : ' '}${String(l.n).padStart(4)} ${l.text}`, width - 4)}
                    </Text>
                  ),
                )}
              </Box>
              {b.arrow ? <Text color="gray">{cut(`   ↓ ${b.arrow}`, width)}</Text> : null}
            </Box>
          )
        })}
        <Box flexDirection="row" gap={1}>
          <Button hotkey="p" onPress={() => move(c.current - 1)}>◀ 이전</Button>
          <Button hotkey="n" onPress={() => move(c.current + 1)}>다음 ▶</Button>
        </Box>
      </Box>
    )
  })
}
