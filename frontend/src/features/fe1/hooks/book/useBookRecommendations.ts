import { getBookRecommendations } from '../../api/readingApi';
import type { BookRecommendation } from '../../types/reading';
import { useAsyncResource } from '../common/useAsyncResource';

/**
 * 도서 검색 화면의 추천 도서 (스펙 020).
 * 화면에 들어올 때 한 번 불러온다. 실패해도 오류를 보여주지 않고 빈 목록으로 둔다 (검색은 그대로 쓴다).
 */
export function useBookRecommendations() {
  const { data, isLoading } = useAsyncResource<BookRecommendation[]>(
    () => getBookRecommendations().catch(() => []),
    [],
  );
  return { recommendations: data ?? [], isLoading };
}
