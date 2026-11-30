/**
 * 로그인 세션이 끝나기 직전 알림 (TODO-50, ASK-17).
 *
 * 토큰 재발급이 거절돼 세션이 끝나면 apiClient가 토큰을 지우고 로그인 화면으로 보낸다.
 * 그 직전에 이 알림을 보내, 독서 화면이 입력 중인 기록을 기기에 저장하고 나가기 확인 창을 건너뛰게 한다.
 * 저장은 계정별 키(토큰의 사용자 번호)를 쓰므로 토큰을 지우기 전에 끝나야 한다.
 */

type SessionEndingListener = () => void | Promise<void>;

/** 저장을 기다리는 최대 시간. 늦어도 로그인 화면 이동은 막지 않는다 */
const MAX_WAIT_MS = 1000;

const listeners = new Set<SessionEndingListener>();

/** 세션이 끝나기 직전에 부를 함수를 등록한다. 반환한 함수로 해제한다 */
export function onSessionEnding(listener: SessionEndingListener): () => void {
  listeners.add(listener);
  return () => {
    listeners.delete(listener);
  };
}

/** 등록된 함수를 모두 부르고, 끝나거나 최대 시간이 지날 때까지 기다린다. 실패해도 넘어간다 */
export async function notifySessionEnding(): Promise<void> {
  if (listeners.size === 0) return;

  const work = Promise.allSettled(
    [...listeners].map(async listener => {
      await listener();
    })
  );

  let timer: ReturnType<typeof setTimeout> | undefined;
  const timeout = new Promise<void>(resolve => {
    timer = setTimeout(resolve, MAX_WAIT_MS);
  });

  await Promise.race([work, timeout]);
  clearTimeout(timer);
}
