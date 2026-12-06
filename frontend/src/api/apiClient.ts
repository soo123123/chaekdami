import axios, {
  CanceledError,
  create,
  isAxiosError,
  type InternalAxiosRequestConfig,
} from 'axios';
import { resetRootTo } from '../utils/rootNavigation';

import { showToast } from '../components/Toast';
import { notifySessionEnding } from '../utils/sessionEvents';

import {
  clearTokensOf,
  getAccessToken,
  getRefreshToken,
  getSessionId,
  replaceTokens,
} from '../utils/tokenStorage';

// .env 파일에서 백엔드 서버 주소 가져오기
const RAW_API_BASE_URL =
  process.env.EXPO_PUBLIC_API_BASE_URL ??
  'http://localhost:8080';

// API 주소 끝의 /api 및 / 제거
const API_BASE_URL = RAW_API_BASE_URL
  .trim()
  .replace(/\/+$/, '')
  .replace(/\/api$/i, '');

// 공통 Axios 인스턴스
const apiClient = create({
  baseURL: API_BASE_URL,
  timeout: 10000,
  headers: {
    'Content-Type': 'application/json',
  },
});

// 요청을 보낸 세션과 재시도 여부
type RetryConfig = InternalAxiosRequestConfig & {
  _retry?: boolean;
  _session?: number;
};

// 모든 API 요청에 로그인 토큰 자동 첨부
apiClient.interceptors.request.use(
  async (config: RetryConfig) => {
    try {
      config._session ??= getSessionId();

      const token = await getAccessToken();

      // 이전 세션의 요청을 새로 로그인한 사용자의 토큰으로 다시 보내지 않는다
      if (config._retry && config._session !== getSessionId()) {
        throw new CanceledError('로그인 세션이 바뀌었습니다.');
      }

      if (token) {
        config.headers.set(
          'Authorization',
          `Bearer ${token}`
        );
      }

      return config;
    } catch (error) {
      console.error(
        '[API] 토큰 조회 실패:',
        error
      );

      return Promise.reject(error);
    }
  },
  (error) => Promise.reject(error)
);

// 중복 토큰 갱신 방지 (세션마다 따로)
let refreshRequest: {
  session: number;
  promise: Promise<string | null>;
} | null = null;

// 비밀번호 변경·모든 기기 로그아웃은 로그인이 필요한 API라 /api/auth/ 중에서도 갱신 대상이다
const PASSWORD_CHANGE_PATH = '/api/auth/password';
const LOGOUT_ALL_PATH = '/api/auth/logout-all';

// 세션 종료: 토큰을 지우고 로그인 화면으로 보낸다
// 이미 로그아웃했거나 새로 로그인했으면 아무것도 하지 않는다
async function endSession(session: number): Promise<void> {
  // 이미 로그아웃했거나 새로 로그인한 세션이면 알리지 않는다
  if (session !== getSessionId()) return;

  // 토큰을 지우기 전에 알려, 독서 화면이 입력 중인 기록을 이 계정으로 저장하게 한다 (TODO-50)
  await notifySessionEnding();

  if (!(await clearTokensOf(session))) return;

  showToast('로그인이 만료되었어요. 다시 로그인해 주세요.', 'error');
  resetRootTo('auth/login');
}

// 액세스 토큰 갱신. 다시 로그인해야 하거나 세션이 바뀌었으면 null (서버 장애·네트워크 오류는 예외)
async function refreshAccessToken(
  session: number
): Promise<string | null> {
  const refreshToken = await getRefreshToken();

  if (!refreshToken || session !== getSessionId()) {
    return null;
  }

  let data;

  try {
    ({ data } = await axios.post(
      `${API_BASE_URL}/api/auth/refresh`,
      {
        refreshToken,
      },
      {
        timeout: 10000,
      }
    ));
  } catch (error) {
    const status = isAxiosError(error)
      ? error.response?.status
      : undefined;

    // 서버가 재발급을 거절한 경우에만 세션을 끝낸다
    if (status === 401 || status === 403) {
      return null;
    }

    throw error;
  }

  if (
    typeof data?.accessToken !== 'string' ||
    typeof data?.refreshToken !== 'string'
  ) {
    throw new Error('토큰 재발급 응답이 올바르지 않습니다.');
  }

  const saved = await replaceTokens(
    session,
    data.accessToken,
    data.refreshToken
  );

  return saved ? data.accessToken : null;
}

// 공통 API 응답 오류 처리
// 만료된 액세스 토큰은 한 번 갱신 후 기존 요청 재시도
apiClient.interceptors.response.use(
  (response) => response,

  async (error) => {
    const original = error.config as
      | RetryConfig
      | undefined;

    const url = original?.url ?? '';

    const canRefresh =
      isAxiosError(error) &&
      error.response?.status === 401 &&
      original &&
      !original._retry &&
      // 그사이 로그아웃했거나 새로 로그인했으면 갱신하지 않는다
      original._session === getSessionId() &&
      // 로그인하지 않은 요청이거나 비밀번호가 틀린 응답이면 갱신하지 않는다
      original.headers.has('Authorization') &&
      error.response.data?.code !== 'INVALID_CREDENTIALS' &&
      (!url.includes('/api/auth/') || url === PASSWORD_CHANGE_PATH || url === LOGOUT_ALL_PATH);

    if (canRefresh && original) {
      const session = getSessionId();

      original._retry = true;

      try {
        if (refreshRequest?.session !== session) {
          const promise = refreshAccessToken(session)
            .then(async (token) => {
              if (!token) {
                await endSession(session);
              }

              return token;
            })
            .finally(() => {
              if (refreshRequest?.promise === promise) {
                refreshRequest = null;
              }
            });

          refreshRequest = { session, promise };
        }

        const accessToken = await refreshRequest.promise;

        if (!accessToken || session !== getSessionId()) {
          return Promise.reject(error);
        }

        original.headers.set(
          'Authorization',
          `Bearer ${accessToken}`
        );

        return apiClient(original);
      } catch (refreshError) {
        // 네트워크 오류나 서버 장애: 토큰을 유지해 다음 요청에서 다시 시도한다
        return Promise.reject(refreshError);
      }
    }

    if (isAxiosError(error)) {
      console.error('[API] 요청 실패:', {
        url: error.config?.url,
        status: error.response?.status,
        message: error.message,
      });
    }

    return Promise.reject(error);
  }
);

export default apiClient;