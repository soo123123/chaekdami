import { ActivityIndicator, Pressable, StyleSheet, Text, View } from 'react-native';
import { colors, spacing } from '../../constants/theme';
import type { BookRecommendation } from '../../types/reading';
import { BookCover } from '../common/BookCover';

type RecommendedBookListProps = {
  books: BookRecommendation[];
  isLoading: boolean;
  /** 책 클릭 → BookInfoScreen (검색 결과와 같음) */
  onPress: (itemId: string) => void;
};

/** 내 서재를 바탕으로 한 추천 도서 (스펙 020). 불러온 뒤 빈 목록이면 영역 전체를 숨긴다 */
export function RecommendedBookList({ books, isLoading, onPress }: RecommendedBookListProps) {
  if (!isLoading && books.length === 0) return null;
  return (
    <View style={styles.container}>
      <Text style={styles.title}>추천 도서</Text>
      {isLoading ? (
        <View style={styles.loading}>
          <ActivityIndicator color={colors.primary} />
          <Text style={styles.loadingText}>내 서재를 보고 고르는 중이에요…</Text>
        </View>
      ) : (
        books.map(book => (
          <Pressable
            key={book.itemId}
            accessibilityRole="button"
            accessibilityLabel={`추천 도서 ${book.title} 책 정보 보기`}
            onPress={() => onPress(book.itemId)}
            style={({ pressed }) => [styles.row, pressed && styles.pressed]}
          >
            <BookCover uri={book.coverImageUrl} title={book.title} width={52} height={68} />
            <View style={styles.info}>
              <Text style={styles.bookTitle} numberOfLines={2}>{book.title}</Text>
              <Text style={styles.sub} numberOfLines={1}>{book.author}</Text>
              {book.reason ? <Text style={styles.reason} numberOfLines={2}>{book.reason}</Text> : null}
            </View>
          </Pressable>
        ))
      )}
    </View>
  );
}

const styles = StyleSheet.create({
  container: { gap: spacing.sm + 4 },
  title: { fontSize: 19, fontWeight: '800', color: colors.text },
  loading: { flexDirection: 'row', alignItems: 'center', gap: spacing.sm, paddingVertical: spacing.sm },
  loadingText: { fontSize: 14, color: colors.secondaryText },
  row: { flexDirection: 'row', alignItems: 'center', gap: spacing.md },
  pressed: { opacity: 0.6 },
  info: { flex: 1, gap: 2 },
  bookTitle: { fontSize: 16, fontWeight: '700', color: colors.text },
  sub: { fontSize: 13, color: colors.secondaryText },
  reason: { fontSize: 13, color: colors.primary },
});
