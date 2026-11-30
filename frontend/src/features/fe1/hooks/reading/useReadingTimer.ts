import { useCallback, useEffect, useRef, useState, useSyncExternalStore } from 'react';
import { MAX_READING_SECONDS } from '../../constants/config';

const TICK_MS = 250;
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

function publishTimer(owner: object, next: TimerSnapshot | null) {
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

/** 컴포넌트에서 지금 독서 타이머 상태를 읽는다. 독서 화면 밖이면 null */
export function useReadingTimerState(): TimerSnapshot | null {
  return useSyncExternalStore(subscribeReadingTimer, getReadingTimerState, getReadingTimerState);
}

/** 타이머 상태로 지금까지 읽은 초를 계산한다 (2시간 상한 포함) */
export function readingElapsedSeconds(state: TimerSnapshot, now: number = Date.now()): number {
  const running = state.runningSince !== null ? Math.max(0, now - state.runningSince) : 0;
  return Math.floor(Math.min(state.accumulatedMs + running, MAX_MS) / 1000);
}

/**
 * 독서 타이머.
 *
 * 경과 시간을 렌더링/interval 횟수로 누적하지 않고 기준 시각으로 계산한다.
 *   elapsed = accumulatedMs + (runningSince ? now - runningSince : 0)
 * - 앱이 백그라운드에 있던 시간도 실행 중이었다면 정확히 반영된다.
 * - 일시정지 중에는 runningSince가 null이므로 시간이 증가하지 않는다.
 * - 재개 시 accumulatedMs에서 이어서 측정한다.
 * - 리렌더링으로 값이 초기화되지 않도록 ref에 보관한다.
 * - 2시간(MAX_READING_SECONDS)에 닿으면 멈추고 더 이상 재개하지 않는다 (ISSUE-LIMIT-5). 서버가 2시간이 넘는 기록을 거부한다.
 */
export function useReadingTimer() {
  const accumulatedMsRef = useRef(0);
  const runningSinceRef = useRef<number | null>(null);
  const [isRunning, setIsRunning] = useState(false);
  const [elapsedTime, setElapsedTime] = useState(0); // 초
  const [hasReachedLimit, setHasReachedLimit] = useState(false);
  const ownerRef = useRef({});

  /** 지금 타이머 상태를 다른 화면에 알린다 (스펙 009 R3.3) */
  const publish = useCallback(() => {
    publishTimer(ownerRef.current, { accumulatedMs: accumulatedMsRef.current, runningSince: runningSinceRef.current });
  }, []);

  // 독서 화면에 들어오면 알리고, 떠나면 비운다
  useEffect(() => {
    const owner = ownerRef.current;
    publish();
    return () => publishTimer(owner, null);
  }, [publish]);

  const computeElapsedMs = useCallback(() => {
    const since = runningSinceRef.current;
    return Math.min(accumulatedMsRef.current + (since !== null ? Date.now() - since : 0), MAX_MS);
  }, []);

  const pauseTimer = useCallback(() => {
    if (runningSinceRef.current === null) return;
    accumulatedMsRef.current = computeElapsedMs();
    runningSinceRef.current = null;
    publish();
    setIsRunning(false);
    setElapsedTime(Math.floor(accumulatedMsRef.current / 1000));
    if (accumulatedMsRef.current >= MAX_MS) setHasReachedLimit(true);
  }, [computeElapsedMs, publish]);

  useEffect(() => {
    if (!isRunning) return;
    const id = setInterval(() => {
      const elapsedMs = computeElapsedMs();
      if (elapsedMs >= MAX_MS) pauseTimer();
      else setElapsedTime(Math.floor(elapsedMs / 1000));
    }, TICK_MS);
    return () => clearInterval(id);
  }, [isRunning, computeElapsedMs, pauseTimer]);

  const startTimer = useCallback(() => {
    if (runningSinceRef.current !== null) return;
    if (accumulatedMsRef.current >= MAX_MS) {
      setHasReachedLimit(true);
      return;
    }
    runningSinceRef.current = Date.now();
    publish();
    setIsRunning(true);
  }, [publish]);

  /** 실행 중이면 멈추고, 최종 경과 시간(초)을 반환한다. */
  const finishReading = useCallback((): number => {
    pauseTimer();
    return Math.floor(accumulatedMsRef.current / 1000);
  }, [pauseTimer]);

  const resetTimer = useCallback(() => {
    accumulatedMsRef.current = 0;
    runningSinceRef.current = null;
    publish();
    setIsRunning(false);
    setElapsedTime(0);
    setHasReachedLimit(false);
  }, [publish]);

  /** 보관해 둔 시간으로 되살린다. 일시정지 상태로 두며, 사용자가 '이어서 읽기'를 눌러야 재개된다. */
  const restoreTimer = useCallback((seconds: number) => {
    accumulatedMsRef.current = Math.min(Math.max(0, seconds) * 1000, MAX_MS);
    runningSinceRef.current = null;
    publish();
    setIsRunning(false);
    setElapsedTime(Math.floor(accumulatedMsRef.current / 1000));
    setHasReachedLimit(accumulatedMsRef.current >= MAX_MS);
  }, [publish]);

  const getSnapshot = useCallback(
    (): TimerSnapshot => ({ accumulatedMs: accumulatedMsRef.current, runningSince: runningSinceRef.current }),
    [],
  );

  return { elapsedTime, isRunning, hasReachedLimit, startTimer, pauseTimer, finishReading, resetTimer, restoreTimer, getSnapshot };
}
