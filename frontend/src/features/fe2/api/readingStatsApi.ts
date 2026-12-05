
import apiClient from '@/api/apiClient';

export interface ReadingStatItem {
  label: string;
  minutes: number;
}

export interface ReadingStats {
  totalMinutes: number;
  averageMinutes: number;
  completedBooks: number;
  totalPages: number;
  readingDays: number;

  goalBooks: number;
  goalTarget: number;

  weekly: ReadingStatItem[];
  monthly: ReadingStatItem[];
  daily: ReadingStatItem[];
}

// 독서 통계 조회
// date(YYYY-MM-DD)를 주면 그 날짜가 속한 주·달·하루를 받는다 (스펙 024). 없으면 오늘 기준.
// 위쪽 합계(totalMinutes 등)는 date와 상관없이 전체 누적 값이다.
export const getReadingStats = async (date?: string): Promise<ReadingStats> => {
  try {
    const response = await apiClient.get<ReadingStats>(
      '/api/me/reading-stats',
      date ? { params: { date } } : undefined
    );

    return response.data;
  } catch (error) {
    console.error(
      '[ReadingStats API] 독서 통계 요청 실패',
      error
    );

    // 화면에서 API 실패를 감지해 처리하도록 전달
    throw error;
  }
};
