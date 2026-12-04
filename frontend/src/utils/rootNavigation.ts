import { router } from 'expo-router';
import {
  CommonActions,
  type NavigationContainerRef,
} from 'expo-router/react-navigation';

/**
 * 앱 최상위 Stack(app/_layout.tsx)의 기록을 비우고 한 화면만 남긴다 (ISSUE-DATA-4)
 *
 * router.replace는 맨 위 화면만 바꿔, 로그아웃·세션 만료 뒤에도 아래에 앞 계정의 화면이 남는다.
 * 그러면 Android 뒤로 가기로 그 화면에 돌아갈 수 있다.
 * router.dismissAll은 "가장 가까운" Stack(예: fe2/ 안쪽)만 비워 최상위 기록이 남는다.
 */

/** 최상위 Stack의 라우트 이름 (app/ 아래 파일 경로) */
export type RootRouteName = 'auth/login' | 'home';

const FALLBACK_HREF: Record<RootRouteName, '/auth/login' | '/home'> = {
  'auth/login': '/auth/login',
  home: '/home',
};

// 루트 레이아웃이 등록하는 내비게이션 컨테이너
let containerRef: NavigationContainerRef<any> | null = null;

/** app/_layout.tsx가 useNavigationContainerRef()로 받은 값을 등록한다 */
export function setRootNavigationContainer(ref: NavigationContainerRef<any>) {
  containerRef = ref;
}

/**
 * 최상위 Stack을 그 화면 하나로 바꾼다.
 * 아직 준비되지 않았으면(첫 렌더 전 등) 지금처럼 router.replace로 이동한다.
 */
export function resetRootTo(name: RootRouteName): void {
  const ref = containerRef;

  if (ref?.isReady()) {
    // 컨테이너의 첫 단계는 expo-router가 감싼 라우트이고, 그 안이 app/_layout.tsx의 Stack이다
    const rootState = ref.getRootState();
    const wrapper = rootState?.routes[rootState.index ?? 0];
    const stackKey = wrapper?.state?.key;

    if (stackKey) {
      ref.dispatch({
        ...CommonActions.reset({ index: 0, routes: [{ name }] }),
        target: stackKey,
      });
      return;
    }
  }

  router.replace(FALLBACK_HREF[name]);
}
