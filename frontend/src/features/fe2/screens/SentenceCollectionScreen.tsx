import { Ionicons } from '@expo/vector-icons';
import { useLocalSearchParams } from 'expo-router';
import React, { useCallback, useEffect, useState } from 'react';
import {
  ActivityIndicator,
  ScrollView,
  StyleSheet,
  Text,
  TouchableOpacity,
  View,
} from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';

import { HIT_SLOP } from '@/constants/layout';
import { ROUTES } from '@/constants/routes';
import { goBackOr } from '@/utils/navigation';

import {
  getSentenceCollection,
  type SentenceCollection,
} from '../api/sentenceCollectionApi';
import { LoadFailedView } from '../components/LoadFailedView';

const COLORS = {
  background: '#FAF7F1',
  card: '#FFFDF9',
  green: '#365F49',
  paleGreen: '#E9F0E8',
  text: '#29231F',
  muted: '#77736C',
  line: '#EBE5DB',
};

/** "2026-11-09" → "2026.11.09" */
function formatDate(value: string | null) {
  return value ? value.slice(0, 10).replace(/-/g, '.') : '';
}

function readNumber(value: string | string[] | undefined): number | null {
  const raw = Array.isArray(value) ? value[0] : value;
  const parsed = Number(raw);
  return raw && Number.isInteger(parsed) && parsed > 0 ? parsed : null;
}

/**
 * 회차 문장 모음집 (TODO-13)
 * 한 회차에 남긴 문장을 날짜별(N일차)로 보여준다. 읽기 전용이다.
 */
export default function SentenceCollectionScreen() {
  const params = useLocalSearchParams<{ readingRecordId?: string | string[] }>();
  const readingRecordId = readNumber(params.readingRecordId);
  const [collection, setCollection] = useState<SentenceCollection | null>(null);
  const [failed, setFailed] = useState(false);
  const [retryKey, setRetryKey] = useState(0);

  useEffect(() => {
    if (readingRecordId === null) return;
    let active = true;
    getSentenceCollection(readingRecordId)
      .then((result) => {
        if (active) setCollection(result);
      })
      .catch((error) => {
        console.log('문장 모음집 조회 실패:', error);
        if (active) setFailed(true);
      });
    return () => {
      active = false;
    };
  }, [readingRecordId, retryKey]);

  const goBack = () => goBackOr(ROUTES.fe2.sentenceCollections);

  const retry = useCallback(() => {
    setFailed(false);
    setRetryKey((key) => key + 1);
  }, []);

  if (readingRecordId === null || failed) {
    return (
      <LoadFailedView
        title="문장 모음집"
        message={readingRecordId === null ? '모음집 정보를 찾을 수 없어요.' : '문장 모음집을 불러오지 못했어요.'}
        onRetry={retry}
        onBack={goBack}
      />
    );
  }

  return (
    <SafeAreaView style={styles.screen} edges={['top', 'left', 'right', 'bottom']}>
      <View style={styles.header}>
        <TouchableOpacity
          onPress={goBack}
          hitSlop={HIT_SLOP}
          accessibilityRole="button"
          accessibilityLabel="뒤로 가기"
        >
          <Ionicons name="chevron-back" size={27} color={COLORS.text} />
        </TouchableOpacity>
        <Text style={styles.headerTitle}>문장 모음집</Text>
      </View>

      {collection === null ? (
        <View style={styles.center}>
          <ActivityIndicator size="large" color={COLORS.green} />
        </View>
      ) : (
        <ScrollView contentContainerStyle={styles.content}>
          <View style={styles.bookCard}>
            <Text style={styles.bookTitle}>{collection.book.title}</Text>
            {collection.book.author ? <Text style={styles.author}>{collection.book.author}</Text> : null}
            <View style={styles.badges}>
              <Text style={styles.badge}>{collection.round}회독</Text>
              <Text style={styles.badge}>{collection.status === 'COMPLETED' ? '완독' : '읽는 중'}</Text>
              <Text style={styles.badge}>{collection.isPublic ? '커뮤니티 공개' : '비공개'}</Text>
            </View>
            <Text style={styles.period}>
              {formatDate(collection.startedAt)}
              {collection.completedAt ? ` ~ ${formatDate(collection.completedAt)}` : ' ~ 읽는 중'}
            </Text>
            <View style={styles.stats}>
              <Stat label="읽은 기간" value={`${collection.readingPeriodDays}일`} />
              <Stat label="기록한 날" value={`${collection.recordedDayCount}일`} />
              <Stat label="모은 문장" value={`${collection.sentenceCount}개`} />
            </View>
          </View>

          {collection.days.length === 0 ? (
            <Text style={styles.empty}>이 회차에 남긴 문장이 없어요.</Text>
          ) : (
            collection.days.map((day) => (
              <View key={day.readDate} style={styles.day}>
                <View style={styles.dayHeader}>
                  <Text style={styles.dayNumber}>{day.dayNumber}일차</Text>
                  <Text style={styles.dayDate}>{formatDate(day.readDate)}</Text>
                </View>
                {day.sentences.map((sentence) => (
                  <View key={sentence.sentenceId} style={styles.sentence}>
                    <Text style={styles.sentenceText}>“{sentence.content}”</Text>
                    {sentence.pageNumber !== null ? (
                      <Text style={styles.page}>p.{sentence.pageNumber}</Text>
                    ) : null}
                  </View>
                ))}
              </View>
            ))
          )}
        </ScrollView>
      )}
    </SafeAreaView>
  );
}

function Stat({ label, value }: { label: string; value: string }) {
  return (
    <View style={styles.stat}>
      <Text style={styles.statValue}>{value}</Text>
      <Text style={styles.statLabel}>{label}</Text>
    </View>
  );
}

const styles = StyleSheet.create({
  screen: { flex: 1, backgroundColor: COLORS.background },
  header: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 8,
    paddingHorizontal: 16,
    paddingVertical: 12,
  },
  headerTitle: { fontSize: 21, fontWeight: '800', color: COLORS.text },
  center: { flex: 1, alignItems: 'center', justifyContent: 'center' },
  content: { paddingHorizontal: 16, paddingBottom: 32, gap: 14 },
  bookCard: {
    backgroundColor: COLORS.card,
    borderRadius: 20,
    borderWidth: 1,
    borderColor: COLORS.line,
    padding: 18,
    gap: 6,
  },
  bookTitle: { fontSize: 19, fontWeight: '800', color: COLORS.text },
  author: { fontSize: 13, color: COLORS.muted },
  badges: { flexDirection: 'row', flexWrap: 'wrap', gap: 6, marginTop: 4 },
  badge: {
    fontSize: 12,
    fontWeight: '700',
    color: COLORS.green,
    backgroundColor: COLORS.paleGreen,
    paddingHorizontal: 8,
    paddingVertical: 3,
    borderRadius: 10,
    overflow: 'hidden',
  },
  period: { fontSize: 12, color: COLORS.muted, marginTop: 2 },
  stats: {
    flexDirection: 'row',
    marginTop: 10,
    paddingTop: 12,
    borderTopWidth: 1,
    borderTopColor: COLORS.line,
  },
  stat: { flex: 1, alignItems: 'center', gap: 2 },
  statValue: { fontSize: 17, fontWeight: '800', color: COLORS.text },
  statLabel: { fontSize: 11, color: COLORS.muted },
  empty: { textAlign: 'center', color: COLORS.muted, marginTop: 24 },
  day: {
    backgroundColor: COLORS.card,
    borderRadius: 18,
    borderWidth: 1,
    borderColor: COLORS.line,
    padding: 16,
    gap: 10,
  },
  dayHeader: { flexDirection: 'row', alignItems: 'baseline', gap: 8 },
  dayNumber: { fontSize: 15, fontWeight: '800', color: COLORS.green },
  dayDate: { fontSize: 12, color: COLORS.muted },
  sentence: {
    borderLeftWidth: 3,
    borderLeftColor: COLORS.paleGreen,
    paddingLeft: 10,
    gap: 2,
  },
  sentenceText: { fontSize: 14, color: COLORS.text, lineHeight: 21 },
  page: { fontSize: 11, color: COLORS.muted },
});
