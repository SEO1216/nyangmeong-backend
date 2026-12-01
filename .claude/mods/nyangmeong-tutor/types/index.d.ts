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

export type Chain = {
  feature: string
  boxes: ChainBox[]
  /** 지금 설명 중인 박스(0부터) */
  current: number
}

declare module 'claude-code' {
  interface PluginState {
    'nyangmeong-tutor': { chain: Shaped<Chain | null> }
  }
}
