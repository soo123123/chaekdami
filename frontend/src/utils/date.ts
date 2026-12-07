export const pad = (n: number) => String(n).padStart(2, '0');

/** Date → yyyy-MM-dd (로컬 기준) */
export function toIsoDate(date: Date): string {
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`;
}

/** yyyy-MM-dd → 로컬 자정의 Date. 형식은 확인하지 않는다. */
export function parseDate(value: string): Date {
  const [year, month, day] = value.split('-').map(Number);
  return new Date(year, month - 1, day);
}

/** 서버 날짜·시각 문자열 → yyyy.MM.dd. 값이 없으면 빈 문자열. */
export function formatDotDate(value: string | null): string {
  return value ? value.slice(0, 10).replace(/-/g, '.') : '';
}

/** 분 → "1시간 5분". 분 아래는 버린다. */
export function formatMinutes(minutes: number): string {
  const total = Math.max(0, Math.floor(minutes));
  const hours = Math.floor(total / 60);
  const rest = total % 60;
  if (hours === 0) return `${rest}분`;
  return rest === 0 ? `${hours}시간` : `${hours}시간 ${rest}분`;
}
