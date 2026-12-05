import apiClient from '@/api/apiClient';

/** 문장 모음집 (TODO-13). 문장 작성·수정은 reviewApi, 공개 여부는 독서 API(PATCH 회차)에서 다룬다 */

export type ReadingRoundStatus = 'NOT_STARTED' | 'IN_PROGRESS' | 'COMPLETED';

export interface SentenceCollectionSummary {
  readingRecordId: number;
  round: number;
  status: ReadingRoundStatus;
  book: {
    bookId: number;
    title: string;
    author: string | null;
    coverUrl: string | null;
  };
  completedAt: string | null;
  sentenceCount: number;
  lastReadDate: string | null;
  previewSentence: string | null;
}

export interface SentenceCollectionPage {
  items: SentenceCollectionSummary[];
  page: number;
  size: number;
  totalElements: number;
  hasNext: boolean;
}

export interface CollectionSentence {
  sentenceId: number;
  content: string;
  pageNumber: number | null;
  createdAt: string;
  updatedAt: string;
}

export interface SentenceCollection {
  readingRecordId: number;
  round: number;
  status: ReadingRoundStatus;
  book: {
    bookId: number;
    title: string;
    author: string | null;
    coverUrl: string | null;
    totalPages: number | null;
  };
  startedAt: string | null;
  completedAt: string | null;
  isPublic: boolean;
  readingPeriodDays: number;
  recordedDayCount: number;
  sentenceCount: number;
  days: {
    readDate: string;
    dayNumber: number;
    sentences: CollectionSentence[];
  }[];
}

/** 내 모음집 목록: 문장이 있는 회차, 마지막 기록일 최신순 (GET /api/me/sentence-collections) */
export const getMySentenceCollections = async (
  page: number,
  size = 20
): Promise<SentenceCollectionPage> => {
  const { data } = await apiClient.get<SentenceCollectionPage>(
    '/api/me/sentence-collections',
    { params: { page, size } }
  );
  return data;
};

/** 회차 문장 모음집: 날짜별로 묶은 문장 (GET /api/reading-records/{id}/sentence-collection) */
export const getSentenceCollection = async (
  readingRecordId: number
): Promise<SentenceCollection> => {
  const { data } = await apiClient.get<SentenceCollection>(
    `/api/reading-records/${readingRecordId}/sentence-collection`
  );
  return data;
};
