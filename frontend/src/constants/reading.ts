/**
 * 개발용 Mock API 사용 여부.
 * false면 서재·검색·한줄평이 실행 중인 백엔드를 호출한다.
 */
export const FE1_USE_DEV_MOCK = false;

/**
 * 한 번에 기록할 수 있는 최대 독서 시간(초). 2시간. 백엔드 ReadingSession.MAX_SECONDS 와 같은 값으로 유지 (ISSUE-LIMIT-5, 상한 유지 여부는 ASK-2)
 * 타이머는 이 시간에 닿으면 멈추고, 종료 화면에서도 이보다 길게 입력할 수 없다.
 */
export const MAX_READING_SECONDS = 2 * 60 * 60;
