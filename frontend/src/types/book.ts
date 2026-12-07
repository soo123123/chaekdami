export type BookId = number;

export type ItemId = string;

/** 등록 도서의 출처 */
export type BookSource = 'CATALOG' | 'MANUAL';

/** 서재 내 독서 상태 */
export type BookStatus = 'READING' | 'COMPLETED' | 'NOT_STARTED';

export type RegisteredBook = {
  bookId: BookId;
  /** 등록은 됐지만 독서 설정(공개·목표·현재 쪽) 저장이 실패함. 책 상세에서 다시 저장하게 안내한다 (ISSUE-BUG-20) */
  settingsSaveFailed?: boolean;
  source: BookSource;
  itemId?: ItemId;
  title: string;
  author: string;
  publisher?: string;
  publishedDate?: string;
  isbn?: string;
  coverImageUrl?: string;
  categories?: string[];
  format?: string;
  totalPages?: number;
  currentPage: number;
  status: BookStatus;
  isPublic: boolean;
  goalDate?: string;
  goalPage?: number;
  startedAt?: string;
  createdAt: string;
};
