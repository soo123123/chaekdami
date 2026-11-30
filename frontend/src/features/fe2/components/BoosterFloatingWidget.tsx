
import React, {
  useCallback,
  useEffect,
  useLayoutEffect,
  useRef,
  useState,
} from 'react';
import {
  Animated,
  AppState,
  Easing,
  Image,
  StyleSheet,
  Text,
  View,
  useWindowDimensions,
  type GestureResponderEvent,
} from 'react-native';
import { usePathname } from 'expo-router';
import { useSafeAreaInsets } from 'react-native-safe-area-context';

import { BOTTOM_TAB_BAR_HEIGHT } from '@/components/BottomTabBar';
import { ROUTES } from '@/constants/routes';
import {
  getRewardStatus,
  subscribeBoosterUsed,
  type RewardStatusView,
} from '@/features/fe2/api/rewardApi';
import {
  getReadingTimerState,
  readingElapsedSeconds,
  subscribeReadingTimer,
  type TimerSnapshot,
} from '@/features/fe1/hooks/reading/useReadingTimer';
import { getAccessToken } from '@/utils/tokenStorage';

/**
 * 개발 전용 테스트 모드
 *
 * true  : 실제 부스터 없이 5분 동안 표시
 * false : 실제 서버 API 결과 사용
 */
const TEST_MODE = false;
const TEST_DURATION_MINUTES = 5;

const BLUE_FLAME_IMAGE = require(
  '../../../../assets/images/blue-flame.png'
);

const WIDGET_SIZE = 76;
const EDGE_MARGIN = 12;
const INITIAL_TOP = 120;
const REFRESH_INTERVAL = 30000;
// 손을 뗀 뒤 가장자리까지 미끄러지는 시간 (TODO-48)
const SNAP_DURATION = 200;

// 하단 탭바가 있는 화면 (탭을 추가하면 BottomTabBar의 TABS와 함께 추가한다)
const TAB_BAR_PATHS: string[] = [
  ROUTES.home,
  '/home',
  ROUTES.fe1.library,
  ROUTES.fe1.community,
  ROUTES.fe2.mypage,
];

type Position = {
  x: number;
  y: number;
};

// 손을 뗀 위젯이 붙어 있는 가장자리와 높이
type Anchor = {
  side: 'left' | 'right';
  y: number;
};

function clamp(
  value: number,
  minimum: number,
  maximum: number
): number {
  return Math.min(
    Math.max(value, minimum),
    maximum
  );
}

// 독서를 끝낸 뒤 보상을 받기 전까지 머무는 화면 (읽은 만큼 줄인 값을 계속 보여준다)
const READING_FINISH_PATHS: string[] = [
  ROUTES.fe1.readingEnd,
  ROUTES.fe2.readingComplete,
];

// 부스터 시간은 책을 읽는 동안에만 줄어든다 (스펙 009). 서버는 독서 완료 보상 때만 남은 시간을 줄이므로,
// 그 전까지는 위젯이 "서버 값 − 이번 독서에서 읽은 시간"을 계산해 보여준다.
type BoosterState = {
  // 서버가 준 남은 시간(초). 모르거나 로그아웃이면 null
  serverSeconds: number | null;
  // 독서 화면에 있는 동안: 들어온 순간의 읽은 초(이어 읽기로 되살린 시간은 빼지 않는다)와 지금 타이머 상태
  reading: { baselineSeconds: number; timer: TimerSnapshot } | null;
  // 독서 화면을 떠난 뒤 서버가 아직 줄이지 않은 시간. 그때의 서버 값과 같을 때만 쓴다
  pending: { usedSeconds: number; serverSeconds: number | null } | null;
};

function usedSeconds(
  reading: NonNullable<BoosterState['reading']>,
  now: number
): number {
  return Math.max(
    0,
    readingElapsedSeconds(reading.timer, now) -
      reading.baselineSeconds
  );
}

// 독서 타이머가 바뀔 때 다음 상태
function nextReadingState(
  current: BoosterState,
  timer: TimerSnapshot | null
): BoosterState {
  if (timer) {
    return {
      ...current,
      reading: current.reading
        ? { ...current.reading, timer }
        : { baselineSeconds: readingElapsedSeconds(timer), timer },
      pending: null,
    };
  }

  if (!current.reading) {
    return current;
  }

  return {
    ...current,
    reading: null,
    pending: {
      usedSeconds: usedSeconds(current.reading, Date.now()),
      serverSeconds: current.serverSeconds,
    },
  };
}

function formatRemainingTime(
  milliseconds: number
): string {
  const totalSeconds = Math.max(
    0,
    Math.ceil(milliseconds / 1000)
  );

  const hours = Math.floor(totalSeconds / 3600);
  const minutes = Math.floor(
    (totalSeconds % 3600) / 60
  );
  const seconds = totalSeconds % 60;

  const pad = (number: number) =>
    String(number).padStart(2, '0');

  if (hours > 0) {
    return (
      `${pad(hours)}:` +
      `${pad(minutes)}:` +
      `${pad(seconds)}`
    );
  }

  return `${pad(minutes)}:${pad(seconds)}`;
}

export default function BoosterFloatingWidget() {
  const pathname = usePathname();
  const { width, height } = useWindowDimensions();
  const insets = useSafeAreaInsets();

  const isTestMode = __DEV__ && TEST_MODE;

  // 노치·제스처 바를 뺀 안전 영역 안에서만 움직인다
  // 하단 탭바가 있는 화면에서는 탭바 위까지만 움직인다
  const bottomInset = TAB_BAR_PATHS.includes(pathname)
    ? BOTTOM_TAB_BAR_HEIGHT + Math.max(insets.bottom, 8)
    : insets.bottom;

  const minX = insets.left + EDGE_MARGIN;
  const minY = insets.top + EDGE_MARGIN;

  const maxX = Math.max(
    minX,
    width - insets.right - WIDGET_SIZE - EDGE_MARGIN
  );

  const maxY = Math.max(
    minY,
    height - bottomInset - WIDGET_SIZE - EDGE_MARGIN
  );

  const clampPosition = (next: Position): Position => ({
    x: clamp(next.x, minX, maxX),
    y: clamp(next.y, minY, maxY),
  });

  const [anchor, setAnchor] = useState<Anchor>({
    side: 'right',
    y: INITIAL_TOP,
  });

  // 끄는 동안의 위치 (끌지 않으면 null)
  const [drag, setDrag] = useState<Position | null>(null);

  // 화면이나 이동 범위가 바뀌어도 항상 범위 안에 그린다
  const position = clampPosition(
    drag ?? {
      x: anchor.side === 'left' ? minX : maxX,
      y: anchor.y,
    }
  );

  // 가장자리로 붙는 동안 그려진 위치와 붙을 위치의 차이 (0으로 줄어든다)
  const [slide] = useState(() => new Animated.ValueXY({ x: 0, y: 0 }));
  // 다음 렌더 직후 시작할 미끄러짐 (렌더 전에 시작하면 한 프레임 튄다)
  const pendingSlideRef = useRef<Position | null>(null);

  const dragStartRef = useRef<{
    touch: Position;
    position: Position;
    moved: boolean;
    // 미끄러지는 중에 잡았는지 (그러면 떼기만 해도 다시 붙인다)
    interrupted: boolean;
  } | null>(null);
  const requestIdRef = useRef(0);
  const mountedRef = useRef(true);

  const [booster, setBooster] = useState<BoosterState>(() =>
    nextReadingState(
      {
        serverSeconds: isTestMode
          ? TEST_DURATION_MINUTES * 60
          : null,
        reading: null,
        pending: null,
      },
      getReadingTimerState()
    )
  );

  const [now, setNow] = useState(() => Date.now());

  // 이번 독서에서 읽었지만 서버가 아직 줄이지 않은 시간
  const unsavedSeconds = booster.reading
    ? usedSeconds(booster.reading, now)
    : booster.pending &&
        booster.pending.serverSeconds === booster.serverSeconds &&
        READING_FINISH_PATHS.includes(pathname)
      ? booster.pending.usedSeconds
      : 0;

  const remaining =
    booster.serverSeconds === null
      ? 0
      : Math.max(0, booster.serverSeconds - unsavedSeconds);

  const isReadingNow =
    booster.reading !== null &&
    booster.reading.timer.runningSince !== null;

  const hideWidget = useCallback(() => {
    setBooster((current) => ({ ...current, serverSeconds: null }));
    setDrag(null);
    slide.stopAnimation();
    slide.setValue({ x: 0, y: 0 });
  }, [slide]);

  // 가장자리 위치로 다시 그린 직후, 손을 뗀 자리에서 미끄러지기 시작한다
  useLayoutEffect(() => {
    const offset = pendingSlideRef.current;

    if (!offset) {
      return;
    }

    pendingSlideRef.current = null;
    slide.setValue(offset);
    Animated.timing(slide, {
      toValue: { x: 0, y: 0 },
      duration: SNAP_DURATION,
      easing: Easing.out(Easing.cubic),
      useNativeDriver: false,
    }).start();
  }, [anchor, slide]);

  useEffect(() => () => slide.stopAnimation(), [slide]);

  /**
   * 실제 서버에서 부스터 상태 조회
   */
  const refreshReward = useCallback(async () => {
    if (isTestMode) {
      return;
    }

    const requestId = ++requestIdRef.current;

    try {
      const accessToken = await getAccessToken();

      if (
        !mountedRef.current ||
        requestId !== requestIdRef.current
      ) {
        return;
      }

      // 로그인 전이나 로그아웃 후에는 조회하지 않고 위젯을 숨긴다
      if (!accessToken) {
        hideWidget();
        return;
      }

      const reward: RewardStatusView =
        await getRewardStatus();

      if (
        !mountedRef.current ||
        requestId !== requestIdRef.current
      ) {
        return;
      }

      const serverSeconds = reward.expBuffActive
        ? reward.boosterRemainingSeconds
        : 0;

      // 서버 값이 바뀌었으면(보상으로 줄었거나 부스터를 더 씀) 독서 뒤 남겨 둔 차감은 버린다
      setBooster((current) => ({
        ...current,
        serverSeconds,
        pending:
          current.pending &&
          current.pending.serverSeconds === serverSeconds
            ? current.pending
            : null,
      }));
      setNow(Date.now());
    } catch (error) {
      console.warn(
        '[BoosterFloatingWidget] 보상 상태 조회 실패:',
        error
      );
    }
  }, [isTestMode, hideWidget]);

  useEffect(() => {
    mountedRef.current = true;

    return () => {
      mountedRef.current = false;
      requestIdRef.current += 1;
    };
  }, []);

  /**
   * 화면 전환 시 상태 동기화
   */
  useEffect(() => {
    const timer = setTimeout(() => {
      void refreshReward();
    }, 0);

    return () => {
      clearTimeout(timer);
    };
  }, [pathname, refreshReward]);

  /**
   * 부스터를 쓴 직후 상태 갱신
   */
  useEffect(
    () =>
      subscribeBoosterUsed(() => {
        void refreshReward();
      }),
    [refreshReward]
  );

  /**
   * 30초마다 서버 상태 갱신
   */
  useEffect(() => {
    if (isTestMode) {
      return;
    }

    const interval = setInterval(() => {
      void refreshReward();
    }, REFRESH_INTERVAL);

    return () => {
      clearInterval(interval);
    };
  }, [isTestMode, refreshReward]);

  /**
   * 앱이 활성화될 때 서버 상태 확인
   */
  useEffect(() => {
    if (isTestMode) {
      return;
    }

    const subscription = AppState.addEventListener(
      'change',
      (state) => {
        if (state === 'active') {
          void refreshReward();
        }
      }
    );

    return () => {
      subscription.remove();
    };
  }, [isTestMode, refreshReward]);

  /**
   * 독서 타이머 상태 (FE1, 스펙 009 3.2). 독서 화면에 들어오고 나가거나 시작·일시정지할 때 바뀐다
   */
  useEffect(
    () =>
      subscribeReadingTimer(() => {
        const timer = getReadingTimerState();

        setBooster((current) =>
          nextReadingState(current, timer)
        );
        setNow(Date.now());
      }),
    []
  );

  /**
   * 책을 읽는 동안에만 1초마다 남은 시간을 줄여 보여준다 (일시정지하면 멈춘다)
   */
  useEffect(() => {
    if (!isReadingNow) {
      return;
    }

    const interval = setInterval(() => {
      setNow(Date.now());
    }, 1000);

    return () => {
      clearInterval(interval);
    };
  }, [isReadingNow]);

  /**
   * 터치 및 마우스 드래그
   */
  const draggedPosition = (
    event: GestureResponderEvent
  ): Position | null => {
    const start = dragStartRef.current;

    if (!start) {
      return null;
    }

    const { pageX, pageY } = event.nativeEvent;

    return clampPosition({
      x: start.position.x + pageX - start.touch.x,
      y: start.position.y + pageY - start.touch.y,
    });
  };

  const handleDragStart = (event: GestureResponderEvent) => {
    const { pageX, pageY } = event.nativeEvent;
    let start = position;
    let interrupted = false;

    // 미끄러지는 중에 잡으면 지금 보이는 자리에서 멈추고 이어서 끈다
    slide.stopAnimation(({ x, y }) => {
      if (x !== 0 || y !== 0) {
        interrupted = true;
        start = clampPosition({
          x: position.x + x,
          y: position.y + y,
        });
      }
    });
    slide.setValue({ x: 0, y: 0 });

    if (interrupted) {
      setDrag(start);
    }

    dragStartRef.current = {
      touch: { x: pageX, y: pageY },
      position: start,
      moved: false,
      interrupted,
    };
  };

  const handleDragMove = (event: GestureResponderEvent) => {
    const next = draggedPosition(event);

    if (!next || !dragStartRef.current) {
      return;
    }

    dragStartRef.current.moved = true;
    setDrag(next);
  };

  // 손을 떼면 가까운 좌우 가장자리로 미끄러져 붙는다 (세로 위치는 유지)
  const handleDragEnd = () => {
    const start = dragStartRef.current;
    const released =
      start && (start.moved || start.interrupted)
        ? position
        : null;

    if (released) {
      const side: Anchor['side'] =
        released.x + WIDGET_SIZE / 2 < width / 2
          ? 'left'
          : 'right';
      const target = clampPosition({
        x: side === 'left' ? minX : maxX,
        y: released.y,
      });

      pendingSlideRef.current = {
        x: released.x - target.x,
        y: released.y - target.y,
      };
      setAnchor({ side, y: released.y });
    }

    dragStartRef.current = null;
    setDrag(null);
  };

  // 남은 시간이 없으면 숨긴다. 읽는 중에 0이 되면 독서 화면에 있는 동안 숨긴 채로 둔다
  if (remaining <= 0) {
    return null;
  }

  return (
    <View
      pointerEvents="box-none"
      style={StyleSheet.absoluteFill}
    >
      <Animated.View
        onStartShouldSetResponder={() => true}
        onMoveShouldSetResponder={() => true}
        onResponderGrant={handleDragStart}
        onResponderMove={handleDragMove}
        onResponderRelease={handleDragEnd}
        onResponderTerminate={handleDragEnd}
        onResponderTerminationRequest={() => false}
        style={[
          styles.widget,
          {
            left: position.x,
            top: position.y,
            transform: slide.getTranslateTransform(),
          },
        ]}
      >
        <View style={styles.circle}>
          <Image
            source={BLUE_FLAME_IMAGE}
            style={styles.flameImage}
            resizeMode="contain"
          />

          <Text
            style={styles.timer}
            numberOfLines={1}
            adjustsFontSizeToFit
          >
            {formatRemainingTime(remaining * 1000)}
          </Text>

          {isTestMode && (
            <Text style={styles.testLabel}>
              TEST
            </Text>
          )}
        </View>
      </Animated.View>
    </View>
  );
}

const styles = StyleSheet.create({
  widget: {
    position: 'absolute',
    width: WIDGET_SIZE,
    height: WIDGET_SIZE,
    zIndex: 9999,
    elevation: 20,
  },

  circle: {
    width: WIDGET_SIZE,
    height: WIDGET_SIZE,
    borderRadius: WIDGET_SIZE / 2,
    backgroundColor: '#EAF7FF',
    borderWidth: 1.5,
    borderColor: '#A5D9F5',
    alignItems: 'center',
    justifyContent: 'center',

    shadowColor: '#407FB0',
    shadowOffset: {
      width: 0,
      height: 3,
    },
    shadowOpacity: 0.15,
    shadowRadius: 5,
    elevation: 8,
  },

  flameImage: {
    width: 45,
    height: 45,
    marginTop: -5,
    marginBottom: -4,
  },

  timer: {
    color: '#245B88',
    fontSize: 11,
    fontWeight: '800',
    textAlign: 'center',
  },

  testLabel: {
    color: '#6799BA',
    fontSize: 7,
    fontWeight: '700',
    marginTop: 1,
    letterSpacing: 0.5,
  },
});
