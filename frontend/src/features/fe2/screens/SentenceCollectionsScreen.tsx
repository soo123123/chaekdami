import { Ionicons } from '@expo/vector-icons';
import { router, useFocusEffect } from 'expo-router';
import React, { useCallback, useRef, useState } from 'react';
import {
  ActivityIndicator,
  FlatList,
  StyleSheet,
  Text,
  TouchableOpacity,
  View,
} from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';

import { HIT_SLOP } from '@/constants/layout';
import { ROUTES, toSentenceCollection } from '@/constants/routes';
import { goBackOr } from '@/utils/navigation';

import {
  getMySentenceCollections,
  type SentenceCollectionSummary,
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

const PAGE_SIZE = 20;

/** "2026-11-09" → "2026.11.09" */
function formatDate(value: string | null) {
  return value ? value.slice(0, 10).replace(/-/g, '.') : '';
}

/**
 * 내 문장 모음집 목록 (TODO-13)
 * 문장을 하나 이상 남긴 회차를 마지막 기록일 최신순으로 보여주고, 누르면 회차 모음집으로 간다.
 */
export default function SentenceCollectionsScreen() {
  const [items, setItems] = useState<SentenceCollectionSummary[] | null>(null);
  const [failed, setFailed] = useState(false);
  const [nextPage, setNextPage] = useState<number | null>(null);
  const [loadingMore, setLoadingMore] = useState(false);
  const requestRef = useRef(0);

  const loadFirst = useCallback(async () => {
    const request = ++requestRef.current;
    try {
      const result = await getMySentenceCollections(0, PAGE_SIZE);
      if (request !== requestRef.current) return;
      setItems(result.items);
      setNextPage(result.hasNext ? 1 : null);
      setFailed(false);
    } catch (error) {
      console.log('문장 모음집 목록 조회 실패:', error);
      if (request === requestRef.current) setFailed(true);
    }
  }, []);

  // 문장을 남기고 돌아오면 목록이 바뀌므로 화면에 올 때마다 첫 페이지를 다시 받는다
  useFocusEffect(
    useCallback(() => {
      void loadFirst();
    }, [loadFirst])
  );

  const loadMore = async () => {
    if (nextPage === null || loadingMore) return;
    const request = requestRef.current;
    setLoadingMore(true);
    try {
      const result = await getMySentenceCollections(nextPage, PAGE_SIZE);
      if (request !== requestRef.current) return;
      setItems((current) => {
        const known = new Set((current ?? []).map((item) => item.readingRecordId));
        return [...(current ?? []), ...result.items.filter((item) => !known.has(item.readingRecordId))];
      });
      setNextPage(result.hasNext ? nextPage + 1 : null);
    } catch (error) {
      // 다음 페이지 실패는 목록을 지우지 않는다. 끝까지 다시 내리면 다시 시도한다
      console.log('문장 모음집 다음 페이지 조회 실패:', error);
    } finally {
      setLoadingMore(false);
    }
  };

  const goBack = () => goBackOr(ROUTES.fe2.mypage);

  if (failed && items === null) {
    return (
      <LoadFailedView
        title="내 문장 모음집"
        message="문장 모음집을 불러오지 못했어요."
        onRetry={() => void loadFirst()}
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
        <Text style={styles.title}>내 문장 모음집</Text>
      </View>

      {items === null ? (
        <View style={styles.center}>
          <ActivityIndicator size="large" color={COLORS.green} />
        </View>
      ) : (
        <FlatList
          data={items}
          keyExtractor={(item) => String(item.readingRecordId)}
          contentContainerStyle={items.length === 0 ? styles.emptyContainer : styles.list}
          onEndReached={() => void loadMore()}
          onEndReachedThreshold={0.4}
          ListEmptyComponent={
            <View style={styles.empty}>
              <Ionicons name="bookmark-outline" size={36} color={COLORS.muted} />
              <Text style={styles.emptyTitle}>아직 모은 문장이 없어요</Text>
              <Text style={styles.emptyText}>
                책을 읽고 마음에 남은 문장을 기록하면{'\n'}여기에 책과 회차별로 모여요.
              </Text>
            </View>
          }
          ListFooterComponent={
            loadingMore ? <ActivityIndicator style={styles.footer} color={COLORS.green} /> : null
          }
          renderItem={({ item }) => (
            <TouchableOpacity
              style={styles.card}
              onPress={() => router.push(toSentenceCollection(item.readingRecordId))}
              accessibilityRole="button"
              accessibilityLabel={`${item.book.title} ${item.round}회독 문장 모음집`}
            >
              <View style={styles.cardTop}>
                <Text style={styles.bookTitle} numberOfLines={1}>
                  {item.book.title}
                </Text>
                <Text style={styles.round}>
                  {item.round}회독{item.status === 'COMPLETED' ? '' : ' · 읽는 중'}
                </Text>
              </View>
              {item.book.author ? (
                <Text style={styles.author} numberOfLines={1}>
                  {item.book.author}
                </Text>
              ) : null}
              {item.previewSentence ? (
                <Text style={styles.preview} numberOfLines={2}>
                  “{item.previewSentence}”
                </Text>
              ) : null}
              <View style={styles.cardBottom}>
                <Text style={styles.meta}>문장 {item.sentenceCount}개</Text>
                {item.lastReadDate ? (
                  <Text style={styles.meta}>마지막 기록 {formatDate(item.lastReadDate)}</Text>
                ) : null}
              </View>
            </TouchableOpacity>
          )}
        />
      )}
    </SafeAreaView>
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
  title: { fontSize: 21, fontWeight: '800', color: COLORS.text },
  center: { flex: 1, alignItems: 'center', justifyContent: 'center' },
  list: { paddingHorizontal: 16, paddingBottom: 24, gap: 12 },
  emptyContainer: { flexGrow: 1, justifyContent: 'center', paddingHorizontal: 24 },
  empty: { alignItems: 'center', gap: 8 },
  emptyTitle: { fontSize: 16, fontWeight: '700', color: COLORS.text, marginTop: 4 },
  emptyText: { fontSize: 13, color: COLORS.muted, textAlign: 'center', lineHeight: 19 },
  footer: { marginVertical: 16 },
  card: {
    backgroundColor: COLORS.card,
    borderRadius: 18,
    borderWidth: 1,
    borderColor: COLORS.line,
    padding: 16,
    gap: 6,
  },
  cardTop: { flexDirection: 'row', alignItems: 'center', gap: 8 },
  bookTitle: { flex: 1, fontSize: 16, fontWeight: '800', color: COLORS.text },
  round: {
    fontSize: 12,
    fontWeight: '700',
    color: COLORS.green,
    backgroundColor: COLORS.paleGreen,
    paddingHorizontal: 8,
    paddingVertical: 3,
    borderRadius: 10,
    overflow: 'hidden',
  },
  author: { fontSize: 12, color: COLORS.muted },
  preview: { fontSize: 14, color: COLORS.text, lineHeight: 21, marginTop: 4 },
  cardBottom: { flexDirection: 'row', justifyContent: 'space-between', marginTop: 4 },
  meta: { fontSize: 12, color: COLORS.muted },
});
