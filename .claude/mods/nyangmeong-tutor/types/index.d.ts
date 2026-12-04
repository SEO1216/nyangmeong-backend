export type Lane = 'front' | 'ai' | 'back' | 'db'

/** 박스 한 개: 실제 파일에서 잘라 온 줄 */
export type ChainLine = { n: number; text: string; isMarked: boolean } | { gap: true }

export type ChainBox = {
  title: string
  /** 저장소 기준 상대 경로(표시용) */
  label: string
  /** 파일의 절대 경로(열기 링크용) */
  path: string
  /** 열기 링크가 여는 줄: 첫 짚는 줄, 없으면 첫 줄 */
  openLine: number
  lane: Lane
  lines: ChainLine[]
  /** 다음 박스로 넘어가는 화살표 설명. 마지막 박스는 없음 */
  arrow?: string
  /** 파일을 못 읽었을 때 이유 */
  error?: string
}

export type IoKind = 'http' | 'call' | 'sql'

/** 가운데 층: 단계에 들어오는 것·나가는 것 */
export type StageIo = {
  /** http: 저장소를 넘는 요청, call: 같은 저장소 안 호출, sql: DB 쿼리 */
  kind: IoKind
  /** http면 "POST /api/...", call이면 "메서드(인자)", sql이면 "INSERT HLTH_LOG" */
  head: string
  /** 들어오는 것(쿼리·경로 값·넘기는 값·WHERE 조건) */
  in?: string
  /** http 요청 바디. JSON이면 펴서 줄마다 보인다 */
  body?: string
  /** 나가는 것(응답·돌려받는 값·바뀐 행) */
  out?: string
  /** 실패(상태 코드·예외) */
  fail?: string
}

/** 큰 흐름 한 단계: 박스 1개 이상을 묶는다 */
export type ChainStage = {
  name: string
  lane: Lane
  /** 이 단계의 박스 번호(0부터, 오름차순) */
  boxes: number[]
  /** 단계 설명 한 줄 */
  desc?: string
  /** 갈림길 한 줄 */
  branch?: string
  /** 가운데 층(들어옴·나감·실패). 없으면 그리지 않는다 */
  io?: StageIo
}

export type Chain = {
  feature: string
  boxes: ChainBox[]
  /** 큰 흐름 단계. 입력에 없으면 박스 하나 = 단계 하나 */
  stages: ChainStage[]
  /** 단계를 입력으로 받지 않고 박스에서 만들었는지 */
  isAutoStages: boolean
  /** 지금 단계(0부터) */
  stage: number
  /** 지금 설명 중인 박스(0부터) */
  current: number
  /** 패널 화면: flow = 전체 흐름도, stage = 단계 읽기. 없으면 stage(옛 저장값) */
  view?: 'flow' | 'stage'
  /** 세로 레일 접힘. null이면 패널 폭으로 정한다(좁으면 접힘) */
  isRailFolded: boolean | null
}

/** 앱 안 파일 보기 패널 */
export type FileView = {
  path: string
  label: string
  /** 처음 연 줄(강조, 가운데로 스크롤) */
  line: number
  /** 같이 강조할 짚는 줄 */
  marks: number[]
  /** 보여 주는 범위(1부터, 끝 포함) */
  from: number
  to: number
  total: number
  lines: string[]
}

declare module 'claude-code' {
  interface PluginState {
    'nyangmeong-tutor': { chain: Shaped<Chain | null>; file: Shaped<FileView | null> }
  }
}
