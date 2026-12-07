import { isAxiosError } from 'axios';

/** 서버 오류 응답의 message. 없으면 fallback. */
export function serverMessage(error: unknown, fallback: string) {
  if (isAxiosError(error)) {
    const message = error.response?.data?.message;
    if (typeof message === 'string' && message.length > 0) {
      return message;
    }
  }

  return fallback;
}
