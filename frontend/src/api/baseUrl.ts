// .env 파일에서 백엔드 서버 주소 가져오기
const RAW_API_BASE_URL =
  process.env.EXPO_PUBLIC_API_BASE_URL ??
  'http://localhost:8080';

// API 주소 끝의 /api 및 / 제거
// 예: http://localhost:8080/api → http://localhost:8080
export const API_BASE_URL = RAW_API_BASE_URL
  .trim()
  .replace(/\/+$/, '')
  .replace(/\/api$/i, '');
