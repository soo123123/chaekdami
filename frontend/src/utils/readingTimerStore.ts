import { MAX_READING_SECONDS } from '@/constants/reading';

const MAX_MS = MAX_READING_SECONDS * 1000;

/** 기기에 보관하거나 되살릴 때 쓰는 타이머 상태 */
export type TimerSnapshot = { accumulatedMs: number; runningSince: number | null };

/*
 * 다른 화면(부스터 위젯 등)이 읽는 지금 독서 타이머 상태 (스펙 009 R3.3).
 * 독서 화면에 있을 때만 값이 있고, 떠나면 null이다. 시작·일시정지·되살리기처럼 상태가 바뀔 때만 알리므로
 * 초 단위 표시는 읽는 쪽이 readingElapsedSeconds()로 직접 계산한다.
 */
let sharedTimer: TimerSnapshot | null = null;
let sharedOwner: object | null = null;
const timerListeners = new Set<() => void>();

export function publishTimer(owner: object, next: TimerSnapshot | null) {
  // 화면이 바뀌며 새 타이머가 먼저 생긴 경우, 예전 타이머가 새 값을 지우지 않게 한다
  if (next === null && sharedOwner !== owner) return;
  sharedOwner = next === null ? null : owner;
  sharedTimer = next;
  timerListeners.forEach(listener => listener());
}

/** 지금 독서 타이머 상태. 독서 화면 밖이면 null */
export function getReadingTimerState(): TimerSnapshot | null {
  return sharedTimer;
}

/** 독서 타이머 상태가 바뀌면 알린다. 반환한 함수로 구독을 끊는다 */
export function subscribeReadingTimer(listener: () => void): () => void {
  timerListeners.add(listener);
  return () => {
    timerListeners.delete(listener);
  };
}

/** 타이머 상태로 지금까지 읽은 초를 계산한다 (2시간 상한 포함) */
export function readingElapsedSeconds(state: TimerSnapshot, now: number = Date.now()): number {
  const running = state.runningSince !== null ? Math.max(0, now - state.runningSince) : 0;
  return Math.floor(Math.min(state.accumulatedMs + running, MAX_MS) / 1000);
}
