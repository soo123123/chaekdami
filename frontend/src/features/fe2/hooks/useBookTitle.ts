import { useEffect, useState } from 'react';

import apiClient from '@/api/apiClient';

export type BookTitle = {
  title: string;
  author: string;
};

/**
 * 독후감 화면 위에 보여줄 책 제목·저자 (TODO-31)
 * 독후감 응답에는 bookId만 있어 내 서재 책 상세(GET /api/books/{bookId})로 제목을 찾는다.
 * 찾지 못하면 null — 제목 없이 화면을 그대로 보여준다.
 */
export function useBookTitle(bookId: number | null): BookTitle | null {
  const [book, setBook] = useState<BookTitle | null>(null);

  useEffect(() => {
    if (bookId === null) return;

    let active = true;

    apiClient
      .get<{ title: string; author: string | null }>(`/api/books/${bookId}`)
      .then(({ data }) => {
        if (active) setBook({ title: data.title, author: data.author ?? '' });
      })
      .catch((error) => {
        console.warn('책 제목 불러오기 실패:', error);
      });

    return () => {
      active = false;
    };
  }, [bookId]);

  return book;
}
