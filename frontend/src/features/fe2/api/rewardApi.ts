
import apiClient from '@/api/apiClient';

type QuestType = 'DAILY' | 'WEEKLY';
type QuestStatus = 'IN_PROGRESS' | 'COMPLETED' | 'REWARDED';

interface QuestResult {
  userQuestId: number;
  questId: number;
  title: string;
  type: QuestType;
  targetValue: number;
  currentProgress: number;
  status: QuestStatus;
  rewardCurrency: number;
  rewardExperience: number;
}

interface RewardStatusResult {
  level: number;
  currentExperience: number;
  nextLevelExperience: number;
  experiencePercentage: number;
  currency: number;
  currentStreak: number;
  ownedShieldCount?: number;
  expBuffActive?: boolean;
  // 남은 부스터 시간(초). 책을 읽는 동안에만 줄고, 독서 완료 보상 때 서버가 다시 계산한다 (스펙 009)
  boosterRemainingSeconds?: number;
  // 다음 레벨에 오르면 받는 승급 보상 재화. 레벨업 때 실제로 주는 값과 같다 (스펙 022)
  nextPromotionReward?: number;
  // 레벨 구간 이름. 다음 이름·시작 레벨은 마지막 구간이면 null (스펙 025)
  levelName?: string | null;
  nextLevelName?: string | null;
  nextLevelNameAt?: number | null;
}

export interface QuestView {
  id: number;
  title: string;
  progress: number;
  target: number;
  rewardXp: number;
  rewardCurrency: number;
  completed: boolean;
  type: 'DDAY' | 'EXP';
}

export interface RewardStatusView {
  level: number;
  xp: number;
  requiredXp: number;
  currency: number;
  dday: number;
  ownedShieldCount: number;
  expBuffActive: boolean;
  boosterRemainingSeconds: number;
  /** 다음 레벨 승급 보상 재화. 서버가 주지 않으면 null (앱은 규칙을 계산하지 않는다) */
  nextPromotionReward: number | null;
  /** 지금 레벨 구간 이름. 서버가 주지 않으면 null (앱은 레벨표를 들고 있지 않는다, 스펙 025) */
  levelName: string | null;
  /** 다음 구간 이름과 시작 레벨. 마지막 구간이거나 서버가 주지 않으면 둘 다 null */
  nextLevelName: string | null;
  nextLevelNameAt: number | null;
}

function toText(value: unknown): string | null {
  return typeof value === 'string' && value.trim() !== '' ? value.trim() : null;
}

function toQuestView(quest: QuestResult): QuestView {
  return {
    id: quest.userQuestId,
    title: quest.title,
    progress: quest.currentProgress,
    target: quest.targetValue,
    rewardXp: quest.rewardExperience,
    rewardCurrency: quest.rewardCurrency,
    completed:
      quest.status === 'COMPLETED' ||
      quest.status === 'REWARDED',
    type: quest.type === 'DAILY' ? 'DDAY' : 'EXP',
  };
}

export const getRewardStatus =
  async (): Promise<RewardStatusView> => {
    const response =
      await apiClient.get<RewardStatusResult>('/api/rewards');

    const data = response.data;

    return {
      level: data.level,
      xp: data.currentExperience,
      requiredXp: Math.max(1, data.nextLevelExperience),
      currency: data.currency,
      dday: data.currentStreak,
      ownedShieldCount: data.ownedShieldCount ?? 0,
      expBuffActive: data.expBuffActive ?? false,
      boosterRemainingSeconds: Math.max(
        0,
        Math.floor(data.boosterRemainingSeconds ?? 0)
      ),
      nextPromotionReward:
        typeof data.nextPromotionReward === 'number' &&
        Number.isFinite(data.nextPromotionReward) &&
        data.nextPromotionReward > 0
          ? Math.floor(data.nextPromotionReward)
          : null,
      levelName: toText(data.levelName),
      ...toNextLevelName(data.nextLevelName, data.nextLevelNameAt),
    };
  };

/** 다음 이름과 시작 레벨은 둘 다 있을 때만 쓴다 */
function toNextLevelName(name: unknown, at: unknown) {
  const nextLevelName = toText(name);
  const nextLevelNameAt =
    typeof at === 'number' && Number.isInteger(at) && at > 0 ? at : null;
  return nextLevelName !== null && nextLevelNameAt !== null
    ? { nextLevelName, nextLevelNameAt }
    : { nextLevelName: null, nextLevelNameAt: null };
}

export const getQuests = async (): Promise<QuestView[]> => {
  const response =
    await apiClient.get<QuestResult[]>('/api/quests');

  return response.data.map(toQuestView);
};

export interface ShopItemResult {
  id: number;
  name: string;
  price: number;
  type: 'SHIELD' | 'EXPERIENCE_BOOSTER';
  effectValue: number | null;
  bundle: number;
  ownedQuantity: number;
}

export interface PurchaseResult {
  remainingCurrency: number;
  updatedInventoryQuantity: number;
}

export const getShopItems =
  async (): Promise<ShopItemResult[]> => {
    const response =
      await apiClient.get<ShopItemResult[]>('/api/shop/items');

    return response.data;
  };

// ownedQuantity: 화면이 아는 그 상품의 보유 개수. 서버의 개수와 다르면 사지 않고 409 SHOP_002 (스펙 016)
export const purchaseItem = async (
  itemId: number,
  purchaseQuantity: number,
  ownedQuantity: number
): Promise<PurchaseResult> => {
  const response = await apiClient.post<PurchaseResult>(
    `/api/shop/items/${itemId}/purchase`,
    { purchaseQuantity, ownedQuantity }
  );

  return response.data;
};

export interface BoosterUseResult {
  boosterRemainingSeconds: number;
  remainingBoosters: number;
}

// 부스터 사용을 다른 화면 요소(부스터 위젯)에 알린다
const boosterUsedListeners = new Set<() => void>();

export function subscribeBoosterUsed(
  listener: () => void
): () => void {
  boosterUsedListeners.add(listener);

  return () => {
    boosterUsedListeners.delete(listener);
  };
}

// 부스터가 쓰였을 수 있을 때 위젯에 알려 다시 조회하게 한다
export function notifyBoosterUsed(): void {
  boosterUsedListeners.forEach((listener) => listener());
}

// ownedBoosters: 화면에 보이는 부스터 개수. 서버의 개수와 다르면 쓰지 않고 409 REWARD_008 (스펙 015)
export const activateExpBooster =
  async (ownedBoosters: number): Promise<BoosterUseResult> => {
    const response =
      await apiClient.post<BoosterUseResult>(
        '/api/rewards/boosters/use',
        { ownedBoosters }
      );

    notifyBoosterUsed();

    return response.data;
  };

// 남은 부스터 시간을 분 단위로 보여준다 (예: 1200 → "20분", 3900 → "1시간 5분")
// 0 이하이면 null, 1분이 안 되면 "1분 미만"
export function formatBoosterRemaining(
  seconds: number | null | undefined
): string | null {
  if (!seconds || seconds <= 0) {
    return null;
  }

  const minutes = Math.floor(seconds / 60);

  if (minutes < 1) {
    return '1분 미만';
  }

  const hours = Math.floor(minutes / 60);
  const rest = minutes % 60;

  if (hours === 0) {
    return `${minutes}분`;
  }

  return rest === 0 ? `${hours}시간` : `${hours}시간 ${rest}분`;
}

export interface ReadingSessionRewardResult {
  readingSessionId: number;
  baseGranted: boolean;

  reading: {
    experience: number;
    boosted: boolean;
  };

  photoBonus: {
    granted: boolean;
    experience: number;
    currency: number;
  };

  completedQuests: {
    userQuestId: number;
    title: string | null;
    rewardCurrency: number;
    rewardExperience: number;
  }[];

  streak: {
    currentStreak: number;
    longestStreak: number;
    shieldsUsed: number;
    shieldRefunded: boolean;
  };

  promotionReward: number;
  levelBefore: number;
  level: number;
  leveledUp: boolean;
  currentExperience: number;
  nextLevelExperience: number;
  experiencePercentage: number;
  currency: number;
}

export const claimReadingSessionReward = async (
  readingSessionId: number
): Promise<ReadingSessionRewardResult> => {
  const response =
    await apiClient.post<ReadingSessionRewardResult>(
      `/api/rewards/reading-sessions/${readingSessionId}`
    );

  return response.data;
};
