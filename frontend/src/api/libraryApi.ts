import apiClient from '@/api/apiClient';
import { FE1_USE_DEV_MOCK } from '@/constants/reading';
import type { BookStatus, RegisteredBook } from '@/types/book';

export type BeStatus = 'NOT_STARTED' | 'IN_PROGRESS' | 'COMPLETED';

export type BeCurrentReading = {
  recordId: number;
  round: number;
  status: BeStatus;
  currentPage: number;
} | null;

export type BeBook = {
  id: number;
  itemId: number | null;
  title: string;
  author: string | null;
  isbn: string | null;
  publisher: string | null;
  publishedDate: string | null;
  coverUrl: string | null;
  description: string | null;
  totalPages: number;
  currentReading: BeCurrentReading;
};

export type BeRecord = {
  id: number;
  bookId: number;
  round: number;
  status: BeStatus;
  currentPage: number;
  goalDate: string | null;
  goalPage: number | null;
  isPublic: boolean;
  startedAt: string | null;
  completedAt: string | null;
};

export function toStatus(status: BeStatus | undefined, currentPage: number): BookStatus {
  if (status === 'COMPLETED') return 'COMPLETED';
  if (status === 'IN_PROGRESS' || currentPage > 0) return 'READING';
  return 'NOT_STARTED';
}

export function toRegisteredBook(book: BeBook, record?: BeRecord | null): RegisteredBook {
  const current = record ?? null;
  const reading = book.currentReading;
  const currentPage = current?.currentPage ?? reading?.currentPage ?? 0;
  const status = toStatus(current?.status ?? reading?.status, currentPage);
  return {
    bookId: book.id,
    source: book.itemId == null ? 'MANUAL' : 'CATALOG',
    itemId: book.itemId == null ? undefined : String(book.itemId),
    title: book.title,
    author: book.author ?? '',
    publisher: book.publisher ?? undefined,
    publishedDate: book.publishedDate ?? undefined,
    isbn: book.isbn ?? undefined,
    coverImageUrl: book.coverUrl ?? undefined,
    totalPages: book.totalPages,
    currentPage,
    status,
    isPublic: current?.isPublic ?? false,
    goalDate: current?.goalDate ?? undefined,
    goalPage: current?.goalPage ?? undefined,
    startedAt: current?.startedAt ?? undefined,
    createdAt: current?.startedAt ?? current?.completedAt ?? '',
  };
}

export async function fetchLibraryBooks(): Promise<RegisteredBook[]> {
  const { data } = await apiClient.get<BeBook[]>('/api/books');
  return data.map(book => toRegisteredBook(book));
}

/** 개발용 Mock의 서재 목록. 앱 실행 중 메모리에만 있고 FE1 Mock API가 채운다 */
export const devMockLibrary: RegisteredBook[] = [];

export async function fetchDevMockLibraryBooks(): Promise<RegisteredBook[]> {
  await new Promise(resolve => setTimeout(resolve, 450));
  return devMockLibrary.map(b => ({ ...b }));
}

/** 내 서재 목록. 파트 밖(홈)에서 쓴다 */
export const getLibraryBooks = FE1_USE_DEV_MOCK ? fetchDevMockLibraryBooks : fetchLibraryBooks;
