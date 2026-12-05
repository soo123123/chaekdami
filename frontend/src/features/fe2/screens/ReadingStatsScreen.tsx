
import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import {
  ActivityIndicator,
  Image,
  ScrollView,
  StyleSheet,
  Text,
  TouchableOpacity,
  View,
} from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';
import { ROUTES } from '@/constants/routes';
import { goBackOr } from '@/utils/navigation';
import { HIT_SLOP } from '@/constants/layout';
import { router } from 'expo-router';
import { Ionicons } from '@expo/vector-icons';
import {
  getReadingStats,
  type ReadingStats,
} from '../api/readingStatsApi';
import { getDday } from '../api/ddayApi';
import { LoadFailedView } from '../components/LoadFailedView';

type Period = 'day' | 'week' | 'month';

type ChartItem = {
  label: string;
  minutes: number;
};

const C = {
  bg: '#FAF6F0',
  white: '#FFFDFB',
  green: '#315D49',
  greenDark: '#173F32',
  greenLight: '#C3D5C9',
  text: '#211E1B',
  muted: '#77736F',
  beige: '#E1C3A3',
  orange: '#E89A56',
  gray: '#D4D5D4',
  border: '#EFE8E0',
};

const ART = {
  banner: require('../../../../assets/images/stats/stats-banner.png'),
  cat: require('../../../../assets/images/stats/stats-cat.png'),
  bookshelf: require('../../../../assets/images/stats/stats-bookshelf.png'),
  chart: require('../../../../assets/images/stats/stats-chart-icon.png'),
};

function formatMinutes(value: number): string {
  const minutes = Math.max(0, Math.round(value || 0));
  const hours = Math.floor(minutes / 60);
  const rest = minutes % 60;

  if (hours === 0) return `${rest}분`;
  if (rest === 0) return `${hours}시간`;

  return `${hours}시간 ${rest}분`;
}

/**
 * 보고 있는 기간의 첫날 (그날 / 그 주 월요일 / 그달 1일)
 * offset 0 = 오늘이 속한 기간, -1 = 바로 앞 기간 (스펙 024)
 */
function getPeriodStart(period: Period, offset: number): Date {
  const today = new Date();
  today.setHours(0, 0, 0, 0);

  if (period === 'month') {
    return new Date(today.getFullYear(), today.getMonth() + offset, 1);
  }

  if (period === 'day') {
    const day = new Date(today);
    day.setDate(today.getDate() + offset);
    return day;
  }

  const monday = new Date(today);
  monday.setDate(today.getDate() - ((today.getDay() + 6) % 7) + offset * 7);
  return monday;
}

/** 서버 date 쿼리 값 (기기 시간 기준 YYYY-MM-DD) */
function toDateParam(date: Date): string {
  const month = String(date.getMonth() + 1).padStart(2, '0');
  const day = String(date.getDate()).padStart(2, '0');
  return `${date.getFullYear()}-${month}-${day}`;
}

function getPeriodTitle(period: Period, offset: number): string {
  const start = getPeriodStart(period, offset);

  if (period === 'month') {
    return `${start.getFullYear()}년 ${start.getMonth() + 1}월`;
  }

  if (period === 'day') {
    const sameYear = start.getFullYear() === new Date().getFullYear();
    return `${sameYear ? '' : `${start.getFullYear()}년 `}${start.getMonth() + 1}월 ${start.getDate()}일`;
  }

  const end = new Date(start);
  end.setDate(start.getDate() + 6);

  return (
    `${start.getMonth() + 1}/${start.getDate()}` +
    ` ~ ${end.getMonth() + 1}/${end.getDate()}`
  );
}

function ReadingBarChart({
  data,
  selectedIndex,
  onSelect,
}: {
  data: ChartItem[];
  selectedIndex: number | null;
  onSelect: (index: number) => void;
}) {
  const chartHeight = 172;

  const maxMinutes = Math.max(
    240,
    ...data.map((item) => item.minutes)
  );

  if (data.length === 0) {
    return (
      <View style={styles.emptyChart}>
        <Ionicons
          name="bar-chart-outline"
          size={34}
          color={C.greenLight}
        />
        <Text style={styles.emptyText}>
          이 기간의 상세 독서 기록이 없어요.
        </Text>
      </View>
    );
  }

  return (
    <>
      <View style={styles.graph}>
        <View style={styles.yLabels}>
          {[4, 3, 2, 1, 0].map((number) => (
            <Text key={number} style={styles.axisLabel}>
              {number === 0 ? '0' : `${number}시간`}
            </Text>
          ))}
        </View>

        <View style={styles.graphMain}>
          <View style={styles.gridLines}>
            {[0, 1, 2, 3, 4].map((index) => (
              <View key={index} style={styles.gridLine} />
            ))}
          </View>

          <View style={styles.barsRow}>
            {data.map((item, index) => {
              const height = Math.max(
                3,
                (item.minutes / maxMinutes) * chartHeight
              );

              return (
                <TouchableOpacity
                  key={`${item.label}-${index}`}
                  style={styles.barColumn}
                  onPress={() => onSelect(index)}
                  activeOpacity={0.7}
                >
                  <View
                    style={[
                      styles.bar,
                      {
                        height,
                        backgroundColor:
                          selectedIndex === index
                            ? C.green
                            : C.greenLight,
                      },
                    ]}
                  />
                </TouchableOpacity>
              );
            })}
          </View>
        </View>
      </View>

      <View style={styles.xAxis}>
        {data.length > 20 ? (
          <View style={styles.monthLabels}>
            {[1, 5, 10, 15, 20, 25, 30].map((day) => (
              <Text key={day} style={styles.monthLabel}>
                {day}
              </Text>
            ))}
          </View>
        ) : (
          <View style={styles.shortLabels}>
            {data.map((item, index) => (
              <Text
                key={`${item.label}-${index}`}
                style={styles.shortLabel}
                numberOfLines={1}
              >
                {item.label}
              </Text>
            ))}
          </View>
        )}
      </View>
    </>
  );
}

export default function ReadingStatsScreen() {
  const [period, setPeriod] = useState<Period>('month');
  const [stats, setStats] = useState<ReadingStats | null>(null);
  const [loading, setLoading] = useState(true);
  // 조회하지 못했으면 null
  const [streakDays, setStreakDays] = useState<number | null>(null);
  const [selectedBar, setSelectedBar] = useState<number | null>(null);
  // 기간 이동: 0 = 오늘이 속한 기간, 음수 = 지난 기간 (스펙 024)
  const [offset, setOffset] = useState(0);
  // 지난 기간 통계 (offset < 0일 때만 쓴다). key가 지금 요청과 같을 때만 그 결과를 쓴다
  const [pastResult, setPastResult] = useState<{
    key: string;
    stats: ReadingStats | null;
  } | null>(null);
  const [pastRetryKey, setPastRetryKey] = useState(0);

  const mountedRef = useRef(true);

  const load = useCallback(async () => {
    setLoading(true);

    try {
      const [result, dday] = await Promise.all([
        getReadingStats(),
        getDday().catch(() => null),
      ]);

      if (!mountedRef.current) return;

      setStats(result);
      setStreakDays(dday ? dday.currentStreak ?? 0 : null);
    } catch (error) {
      console.log('독서 통계 조회 실패:', error);
    } finally {
      if (mountedRef.current) setLoading(false);
    }
  }, []);

  useEffect(() => {
    mountedRef.current = true;

    const timer = setTimeout(() => {
      void load();
    }, 0);

    return () => {
      clearTimeout(timer);
      mountedRef.current = false;
    };
  }, [load]);

  // 지난 기간: 그 기간의 첫날을 date로 보내 차트 값만 다시 받는다.
  // 지금 기간(offset 0)은 처음 받은 값을 쓰고 date를 보내지 않는다 (기기·서버 날짜 차이로 미래 날짜 400 방지)
  const pastDate = offset < 0 ? toDateParam(getPeriodStart(period, offset)) : null;
  const pastKey = pastDate === null ? null : `${pastDate}#${pastRetryKey}`;

  useEffect(() => {
    if (pastDate === null || pastKey === null) return;

    let active = true;

    getReadingStats(pastDate)
      .then((result) => {
        if (active) setPastResult({ key: pastKey, stats: result });
      })
      .catch((error) => {
        console.log('지난 기간 독서 통계 조회 실패:', error);
        if (active) setPastResult({ key: pastKey, stats: null });
      });

    return () => {
      active = false;
    };
  }, [pastDate, pastKey]);

  const pastCurrent = pastKey !== null && pastResult?.key === pastKey ? pastResult : null;
  const pastLoading = pastKey !== null && pastCurrent === null;
  const pastFailed = pastCurrent !== null && pastCurrent.stats === null;
  const chartStats = offset === 0 ? stats : pastCurrent?.stats ?? null;

  const chartData = useMemo<ChartItem[]>(() => {
    if (!chartStats) return [];

    if (period === 'day') {
      return chartStats.daily;
    }

    if (period === 'week') {
      return chartStats.weekly;
    }

    return chartStats.monthly;
  }, [period, chartStats]);

  const totalMinutes = chartData.reduce((sum, item) => sum + item.minutes, 0);

  const selected =
    selectedBar === null
      ? null
      : chartData[selectedBar] ?? null;

  const changePeriod = (next: Period) => {
    setPeriod(next);
    setOffset(0);
    setSelectedBar(null);
  };

  const moveOffset = (step: -1 | 1) => {
    setOffset((current) => Math.min(0, current + step));
    setSelectedBar(null);
  };

  const canGoNext = offset < 0;

  const goBack = () => goBackOr(ROUTES.fe2.mypage);

  if (loading) {
    return (
      <View style={styles.loading}>
        <ActivityIndicator size="large" color={C.green} />
        <Text style={styles.loadingText}>
          독서 통계를 불러오는 중...
        </Text>
      </View>
    );
  }

  if (!stats) {
    return (
      <LoadFailedView
        title="독서 통계"
        message="독서 통계를 불러오지 못했어요."
        onRetry={() => void load()}
        onBack={goBack}
      />
    );
  }

  return (
    <SafeAreaView style={styles.screen} edges={['top', 'left', 'right', 'bottom']}>
      <ScrollView
        showsVerticalScrollIndicator={false}
        contentContainerStyle={styles.content}
      >
        {/* 상단 배너 */}
        <View style={styles.hero}>
          <Image
            source={ART.banner}
            style={styles.heroBackground}
            resizeMode="cover"
          />

          <View style={styles.heroOverlay} />

          <View style={styles.heroTextArea}>
            <View style={styles.heroTitleRow}>
              <TouchableOpacity
                style={styles.backButton}
                onPress={goBack}
                hitSlop={HIT_SLOP}
                accessibilityRole="button"
                accessibilityLabel="뒤로 가기"
              >
                <Ionicons
                  name="chevron-back"
                  size={26}
                  color={C.text}
                />
              </TouchableOpacity>

              <Text style={styles.heroTitle}>
                독서 통계
              </Text>
            </View>

            <Text style={styles.heroQuote}>
              조금씩, 꾸준히.{"\n"}
              그게 큰 변화를 만들어요.
            </Text>
          </View>
        </View>

        {/* 기간 선택 */}
        <View style={styles.periodContainer}>
          {(
            [
              { key: 'day', label: '일' },
              { key: 'week', label: '주' },
              { key: 'month', label: '달' },
            ] as const
          ).map((item) => (
            <TouchableOpacity
              key={item.key}
              style={[
                styles.periodButton,
                period === item.key && styles.periodActive,
              ]}
              onPress={() => changePeriod(item.key)}
            >
              <Text
                style={[
                  styles.periodLabel,
                  period === item.key &&
                    styles.periodLabelActive,
                ]}
              >
                {item.label}
              </Text>
            </TouchableOpacity>
          ))}
        </View>

        {/* 기간 이동 (스펙 024): 이전은 제한 없음, 오늘이 속한 기간에서는 다음 비활성 */}
        <View style={styles.dateNavigation}>
          <TouchableOpacity
            onPress={() => moveOffset(-1)}
            hitSlop={HIT_SLOP}
            accessibilityRole="button"
            accessibilityLabel="이전 기간"
          >
            <Ionicons name="chevron-back" size={22} color={C.text} />
          </TouchableOpacity>

          <Text style={styles.dateTitle}>
            {getPeriodTitle(period, offset)}
          </Text>

          <TouchableOpacity
            onPress={() => moveOffset(1)}
            disabled={!canGoNext}
            hitSlop={HIT_SLOP}
            accessibilityRole="button"
            accessibilityLabel="다음 기간"
            accessibilityState={{ disabled: !canGoNext }}
          >
            <Ionicons
              name="chevron-forward"
              size={22}
              color={canGoNext ? C.text : C.gray}
            />
          </TouchableOpacity>
        </View>

        {/* 독서량 차트 */}
        <View style={styles.card}>
          <Text style={styles.sectionTitle}>
            {period === 'month'
              ? '월별 독서량'
              : period === 'week'
                ? '주간 독서량'
                : offset === 0
                  ? '오늘의 독서량'
                  : '하루 독서량'}
          </Text>

          <View style={styles.chartSummary}>
            <View style={styles.chartSummaryText}>
              <Text style={styles.mutedLabel}>
                총 독서 시간
              </Text>

              <Text style={styles.totalValue}>
                {chartStats ? formatMinutes(totalMinutes) : '-'}
              </Text>
            </View>

            <View style={styles.tipBox}>
              <Image
                source={ART.chart}
                style={styles.tipIcon}
                resizeMode="contain"
              />

              <Text style={styles.tipText}>
                조금씩 쌓이는{'\n'}
                나만의 독서 기록!
              </Text>
            </View>
          </View>

          {pastFailed ? (
            <View style={styles.pastState}>
              <Text style={styles.pastStateText}>
                이 기간의 기록을 불러오지 못했어요.
              </Text>
              <TouchableOpacity
                style={styles.pastRetry}
                onPress={() => setPastRetryKey((key) => key + 1)}
                accessibilityRole="button"
              >
                <Text style={styles.pastRetryText}>다시 시도</Text>
              </TouchableOpacity>
            </View>
          ) : pastLoading || !chartStats ? (
            <View style={styles.pastState}>
              <ActivityIndicator color={C.green} />
            </View>
          ) : (
            <ReadingBarChart
              data={chartData}
              selectedIndex={selectedBar}
              onSelect={setSelectedBar}
            />
          )}

          {selected && (
            <Text style={styles.selectedInfo}>
              {selected.label}
              {period === 'month' && chartData.length > 20
                ? '일'
                : ''}
              {' · '}
              {formatMinutes(selected.minutes)}
            </Text>
          )}

        </View>

        {/* 하단 통계 카드 */}
        <View style={styles.bottomRow}>
          <View style={styles.infoCard}>
            <View style={styles.infoTop}>
              <Text style={styles.infoTitle}>
                일 평균 독서량
              </Text>

              <Image
                source={ART.chart}
                style={styles.infoIcon}
                resizeMode="contain"
              />
            </View>

            <Text style={styles.infoValue}>
              {formatMinutes(stats.averageMinutes)}
            </Text>

            <Text style={styles.infoDescription}>
              조금씩 성장하고 있어요!
            </Text>
          </View>

          <TouchableOpacity
            style={styles.infoCard}
            onPress={() => router.push('/fe2/reward/dday')}
          >
            <View style={styles.infoTop}>
              <Text style={styles.infoTitle}>
                연속 독서 기록
              </Text>

              <Ionicons
                name="flame"
                size={25}
                color={C.orange}
              />
            </View>

            <Text style={styles.infoValue}>
              {streakDays === null ? '-' : `${streakDays}일`}
            </Text>

            <Text style={styles.infoDescription}>
              지금처럼 꾸준히 이어가요!
            </Text>
          </TouchableOpacity>
        </View>

        {/* 하단 일러스트 */}
        <View style={styles.bottomDecoration}>
          <Image
            source={ART.cat}
            style={styles.bottomCat}
            resizeMode="contain"
          />

          <Image
            source={ART.bookshelf}
            style={styles.bottomBookshelf}
            resizeMode="contain"
          />
        </View>
      </ScrollView>
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  screen: {
    flex: 1,
    backgroundColor: C.bg,
  },
  content: {
    width: '100%',
    maxWidth: 560,
    alignSelf: 'center',
    paddingHorizontal: 14,
    paddingTop: 15,
    paddingBottom: 40,
  },
  loading: {
    flex: 1,
    justifyContent: 'center',
    alignItems: 'center',
    backgroundColor: C.bg,
  },
  loadingText: {
    marginTop: 12,
    color: C.muted,
  },
  hero: {
    width: '100%',
    height: 165,
    borderRadius: 23,
    backgroundColor: '#F2E5D5',
    marginBottom: 12,
    overflow: 'hidden',
    position: 'relative',
  },
  heroBackground: {
    position: 'absolute',
    top: 0,
    left: 0,
    width: '100%',
    height: '100%',
  },
  heroOverlay: {
    position: 'absolute',
    top: 0,
    left: 0,
    bottom: 0,
    width: '56%',
    backgroundColor: 'transparent',
  },
  heroTextArea: {
    position: 'relative',
    zIndex: 2,
    width: '65%',
    height: '100%',
    paddingLeft: 14,
    paddingTop: 15,
  },
  heroTitleRow: {
    flexDirection: 'row',
    alignItems: 'center',
  },
  backButton: {
    marginRight: 5,
    height: 44,
    justifyContent: 'center',
  },
  heroTitle: {
    fontSize: 23,
    fontWeight: '900',
    color: C.text,
  },
  heroQuote: {
    marginTop: 22,
    marginLeft: 4,
    fontSize: 13,
    lineHeight: 22,
    color: '#111111',
    fontWeight: '600',
  },
  periodContainer: {
    flexDirection: 'row',
    padding: 5,
    backgroundColor: '#EAE5DE',
    borderRadius: 30,
    marginBottom: 9,
  },
  periodButton: {
    flex: 1,
    height: 42,
    alignItems: 'center',
    justifyContent: 'center',
    borderRadius: 25,
  },
  periodActive: {
    backgroundColor: C.green,
  },
  periodLabel: {
    color: '#4B4743',
    fontSize: 15,
    fontWeight: '700',
  },
  periodLabelActive: {
    color: '#FFFFFF',
  },
  dateNavigation: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 20,
    marginBottom: 12,
  },
  dateTitle: {
    minWidth: 155,
    textAlign: 'center',
    fontSize: 19,
    fontWeight: '800',
    color: C.text,
  },
  card: {
    backgroundColor: C.white,
    borderRadius: 23,
    padding: 16,
    marginBottom: 13,
    borderWidth: 1,
    borderColor: C.border,
  },
  sectionTitle: {
    fontSize: 19,
    fontWeight: '900',
    color: C.text,
    marginBottom: 17,
  },
  chartSummary: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    alignItems: 'center',
    gap: 8,
    marginBottom: 19,
  },
  chartSummaryText: {
    flex: 1,
    minWidth: 0,
  },
  mutedLabel: {
    color: C.muted,
    fontSize: 12,
    marginBottom: 6,
  },
  totalValue: {
    color: C.greenDark,
    fontSize: 27,
    fontWeight: '900',
  },
  tipBox: {
    flexDirection: 'row',
    alignItems: 'center',
    backgroundColor: '#EEF1EA',
    borderRadius: 13,
    padding: 8,
    gap: 6,
  },
  tipIcon: {
    width: 28,
    height: 28,
  },
  tipText: {
    fontSize: 10,
    lineHeight: 16,
    color: C.greenDark,
  },
  graph: {
    flexDirection: 'row',
    height: 172,
  },
  yLabels: {
    width: 39,
    justifyContent: 'space-between',
    alignItems: 'flex-end',
    paddingRight: 5,
  },
  axisLabel: {
    fontSize: 9,
    color: C.muted,
  },
  graphMain: {
    flex: 1,
    height: 172,
    position: 'relative',
  },
  gridLines: {
    ...StyleSheet.absoluteFill,
    justifyContent: 'space-between',
  },
  gridLine: {
    height: 1,
    backgroundColor: '#EAE5DF',
  },
  barsRow: {
    flexDirection: 'row',
    alignItems: 'flex-end',
    height: 172,
  },
  barColumn: {
    flex: 1,
    minWidth: 0,
    height: '100%',
    justifyContent: 'flex-end',
    paddingHorizontal: 1,
  },
  bar: {
    width: '100%',
    borderTopLeftRadius: 5,
    borderTopRightRadius: 5,
  },
  xAxis: {
    marginLeft: 39,
    marginTop: 8,
  },
  monthLabels: {
    flexDirection: 'row',
    justifyContent: 'space-between',
    paddingHorizontal: 2,
  },
  monthLabel: {
    fontSize: 10,
    color: C.muted,
    textAlign: 'center',
  },
  shortLabels: {
    flexDirection: 'row',
  },
  shortLabel: {
    flex: 1,
    textAlign: 'center',
    fontSize: 10,
    color: C.muted,
  },
  pastState: {
    height: 160,
    alignItems: 'center',
    justifyContent: 'center',
    gap: 10,
  },
  pastStateText: {
    color: C.muted,
    fontSize: 13,
  },
  pastRetry: {
    paddingHorizontal: 16,
    paddingVertical: 8,
    borderRadius: 16,
    backgroundColor: C.green,
  },
  pastRetryText: {
    color: C.white,
    fontSize: 13,
    fontWeight: '700',
  },
  selectedInfo: {
    textAlign: 'center',
    color: C.green,
    fontSize: 12,
    fontWeight: '700',
    marginTop: 10,
  },
  emptyChart: {
    height: 160,
    alignItems: 'center',
    justifyContent: 'center',
    gap: 9,
  },
  emptyText: {
    color: C.muted,
    fontSize: 12,
  },
  bottomRow: {
    flexDirection: 'row',
    gap: 10,
  },
  infoCard: {
    flex: 1,
    minHeight: 150,
    backgroundColor: C.white,
    borderRadius: 22,
    padding: 14,
    borderWidth: 1,
    borderColor: C.border,
  },
  infoTop: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    gap: 5,
  },
  infoTitle: {
    flex: 1,
    fontSize: 13,
    fontWeight: '800',
    color: C.text,
  },
  infoIcon: {
    width: 28,
    height: 28,
  },
  infoValue: {
    color: C.greenDark,
    fontSize: 29,
    fontWeight: '900',
    marginTop: 14,
  },
  infoDescription: {
    color: C.muted,
    fontSize: 12,
    lineHeight: 19,
    marginTop: 7,
  },
  bottomDecoration: {
    minHeight: 110,
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-around',
    paddingVertical: 8,
  },
  bottomCat: {
    width: 95,
    height: 90,
  },
  bottomBookshelf: {
    width: 180,
    height: 90,
  },
});
