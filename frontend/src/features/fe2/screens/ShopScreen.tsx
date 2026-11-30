
import React, { useCallback, useEffect, useRef, useState } from 'react';
import {
  Alert,
  Image,
  Modal,
  Platform,
  ScrollView,
  StyleSheet,
  Text,
  TouchableOpacity,
  View,
  useWindowDimensions,
} from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';
import { ROUTES } from '@/constants/routes';
import { goBackOr } from '@/utils/navigation';
import { HIT_SLOP } from '@/constants/layout';
import { router } from 'expo-router';
import { Ionicons } from '@expo/vector-icons';
import { isAxiosError } from 'axios';
import {
  formatBoosterRemaining,
  getRewardStatus,
  getShopItems,
  purchaseItem,
  type ShopItemResult,
} from '../api/rewardApi';
import { Icon } from '@/components/common/Icon';
const COLORS = {
  background: '#FBF7F2',
  white: '#FFFCF9',
  green: '#365E49',
  paleGreen: '#E9EFE5',
  text: '#24211E',
  muted: '#77716D',
  border: '#EEE5DC',
};

const ART = {
  banner: require('../../../../assets/images/shop/shop-banner-cat.png'),
  coin: require('../../../../assets/images/shop/shop-coin.png'),
  categoryDeco: require('../../../../assets/images/shop/shop-category-deco.png'),
  categoryPackage: require('../../../../assets/images/shop/shop-category-package.png'),
  shield1: require('../../../../assets/images/shop/shop-shield-1.png'),
  shield5: require('../../../../assets/images/shop/shop-shield-5.png'),
  shield10: require('../../../../assets/images/shop/shop-shield-10.png'),
  exp1: require('../../../../assets/images/shop/shop-exp-1.png'),
  exp5: require('../../../../assets/images/shop/shop-exp-5.png'),
  exp10: require('../../../../assets/images/shop/shop-exp-10.png'),
  decorate: require('../../../../assets/images/shop/shop-decorate.png'),
};

type Category = 'recommend' | 'decorate' | 'package';
type ProductType = 'shield' | 'exp';

type Product = {
  id: string;
  type: ProductType;
  name: string;
  description: string;
  quantity: number;
  price: number;
  image: any;
};

function imageFor(type: ProductType, bundle: number) {
  if (type === 'shield') {
    if (bundle >= 10) return ART.shield10;
    if (bundle >= 5) return ART.shield5;
    return ART.shield1;
  }
  if (bundle >= 10) return ART.exp10;
  if (bundle >= 5) return ART.exp5;
  return ART.exp1;
}

function toProduct(item: ShopItemResult): Product {
  const type: ProductType = item.type === 'SHIELD' ? 'shield' : 'exp';
  return {
    id: String(item.id),
    type,
    name: item.name,
    description:
      type === 'shield'
        ? `D-day를 ${item.bundle}일 보호해요.`
        : `30분 동안 경험치 2배, ${item.bundle}개가 들어 있어요.`,
    quantity: item.bundle,
    price: item.price,
    image: imageFor(type, item.bundle),
  };
}

function errorMessage(error: unknown) {
  const response = isAxiosError(error) ? error.response : undefined;
  const message = response?.data?.message;

  return response &&
    response.status < 500 &&
    typeof message === 'string' &&
    message.length > 0
    ? message
    : '구매에 실패했어요.';
}

// 응답이 끊겼거나 서버 오류거나 보유 개수가 달라졌으면 이미 구매됐을 수 있다
function mayHavePurchased(error: unknown) {
  if (!isAxiosError(error)) return false;

  const status = error.response?.status;

  return (
    status === undefined ||
    status >= 500 ||
    error.response?.data?.code === 'SHOP_002'
  );
}

// 구매에 실패한 뒤 다시 조회한 개수로 실제 결과를 안내한다 (ISSUE-BUG-35)
// after: 다시 조회하지 못했으면 null
function purchaseFailureMessage(
  error: unknown,
  before: number,
  after: number | null
) {
  if (after === null) {
    return mayHavePurchased(error)
      ? '구매 결과를 확인하지 못했어요. 잠시 후 다시 확인해 주세요.'
      : errorMessage(error);
  }

  const owned = `보유 ${after.toLocaleString()}개`;

  // 요청이 자동으로 다시 보내져 오류를 받았어도 처음 요청은 처리됐을 수 있다
  if (after > before) return `이미 구매됐어요. ${owned}`;

  if (after < before && mayHavePurchased(error)) {
    return `보유 개수가 바뀌었어요. ${owned}`;
  }

  return errorMessage(error);
}

function CoinIcon({ size = 24 }: { size?: number }) {
  return (
    <Image
      source={ART.coin}
      style={{ width: size, height: size }}
      resizeMode="contain"
    />
  );
}

function ProductCard({
  product,
  onPress,
}: {
  product: Product;
  onPress: () => void;
}) {
  return (
    <View style={styles.productCard}>
      <View style={styles.quantityTag}>
        <Text style={styles.quantityText}>
          {product.quantity}개
        </Text>
      </View>

      <Image
        source={product.image}
        style={styles.productImage}
        resizeMode="contain"
      />

      <Text style={styles.productName} numberOfLines={2}>
        {product.name}
      </Text>

      <Text style={styles.productDescription} numberOfLines={2}>
        {product.description}
      </Text>

      <TouchableOpacity
        style={styles.priceButton}
        onPress={onPress}
        activeOpacity={0.8}
      >
        <CoinIcon size={21} />
        <Text style={styles.priceText}>
          {product.price.toLocaleString()}
        </Text>
      </TouchableOpacity>
    </View>
  );
}

function ProductSection({
  title,
  description,
  icon,
  products,
  onProductPress,
}: {
  title: string;
  description: string;
  icon: React.ComponentProps<typeof Ionicons>['name'];
  products: Product[];
  onProductPress: (product: Product) => void;
}) {
  return (
    <View style={styles.sectionCard}>
      <View style={styles.sectionHeading}>
        <Ionicons name={icon} size={24} color={COLORS.green} />
        <View style={styles.sectionHeadingText}>
          <Text style={styles.sectionTitle}>{title}</Text>
          <Text style={styles.sectionDescription}>
            {description}
          </Text>
        </View>
      </View>

      <View style={styles.productGrid}>
        {products.map((product) => (
          <ProductCard
            key={product.id}
            product={product}
            onPress={() => onProductPress(product)}
          />
        ))}
      </View>
    </View>
  );
}

export default function ShopScreen() {
  const { width } = useWindowDimensions();
  const isCompact = width <= 420;

  const [category, setCategory] =
    useState<Category>('recommend');
  const [coins, setCoins] = useState(0);
  const [products, setProducts] = useState<Product[]>([]);
  const [selectedProduct, setSelectedProduct] =
    useState<Product | null>(null);
  const [inventory, setInventory] =
    useState<Record<string, number>>({});
  const [message, setMessage] =
    useState<string | null>(null);
  // 남은 경험치 부스터 시간(초). 책을 읽는 동안에만 줄어든다 (스펙 009)
  const [boosterSeconds, setBoosterSeconds] = useState(0);
  // 요청 중에는 다시 구매하거나 구매 창을 닫을 수 없다
  const [purchasing, setPurchasing] = useState(false);
  const purchasingRef = useRef(false);

  // 재화·상품·보유 수량·부스터 상태를 불러온다
  const loadShop = useCallback(async (isActive: () => boolean = () => true) => {
    try {
      const [reward, items] = await Promise.all([
        getRewardStatus(),
        getShopItems(),
      ]);

      if (!isActive()) return null;

      if (typeof reward?.currency === 'number') {
        setCoins(reward.currency);
      }
      setBoosterSeconds(reward.boosterRemainingSeconds);

      setProducts(items.map(toProduct));

      const owned: Record<string, number> = {};
      for (const item of items) {
        if (item.ownedQuantity > 0) {
          owned[String(item.id)] = item.ownedQuantity;
        }
      }
      setInventory(owned);

      return owned;
    } catch (error) {
      console.warn('상점 조회 실패:', error);

      return null;
    }
  }, []);

  useEffect(() => {
    let active = true;

    const timer = setTimeout(() => {
      void loadShop(() => active);
    }, 0);

    return () => {
      active = false;
      clearTimeout(timer);
    };
  }, [loadShop]);

  const goBack = () => goBackOr(ROUTES.fe2.mypage);

  const showMessage = (text: string) => {
    if (Platform.OS === 'web') {
      setMessage(text);
    } else {
      Alert.alert('재화 상점', text);
    }
  };

  // 보유한 EXP 부스터 합계 (묶음 상품별 보유 수량을 더한다)
  const boosterCount = products
    .filter((product) => product.type === 'exp')
    .reduce((sum, product) => sum + (inventory[product.id] ?? 0), 0);
  const boosterRemaining = formatBoosterRemaining(boosterSeconds);

  const purchaseProduct = async () => {
    if (!selectedProduct || purchasingRef.current) return;

    const product = selectedProduct;
    // 사용자가 보고 누른 개수
    const before = inventory[product.id] ?? 0;

    if (coins < product.price) {
      setSelectedProduct(null);
      showMessage('보유 재화가 부족해요.');
      return;
    }

    purchasingRef.current = true;
    setPurchasing(true);

    try {
      const result = await purchaseItem(Number(product.id), 1, before);
      setCoins(result.remainingCurrency);
      setInventory((current) => ({
        ...current,
        [product.id]: result.updatedInventoryQuantity,
      }));
      setSelectedProduct(null);
      showMessage(`${product.name} 구매가 완료됐어요.`);
    } catch (error) {
      // 실제 재화와 보유 수량을 다시 확인해 안내만 한다 (자동으로 다시 구매하지 않는다)
      const owned = await loadShop();

      setSelectedProduct(null);
      showMessage(
        purchaseFailureMessage(
          error,
          before,
          owned ? owned[product.id] ?? 0 : null
        )
      );
    } finally {
      purchasingRef.current = false;
      setPurchasing(false);
    }
  };

  const closePurchase = () => {
    if (purchasingRef.current) return;
    setSelectedProduct(null);
  };

  return (
    <SafeAreaView style={styles.screen} edges={['top', 'left', 'right', 'bottom']}>
      <ScrollView
        showsVerticalScrollIndicator={false}
        contentContainerStyle={styles.content}
      >
        {/* 상단 헤더 */}
        <View style={styles.header}>
          <TouchableOpacity
            onPress={goBack}
            style={styles.backButton}
            hitSlop={HIT_SLOP}
            accessibilityRole="button"
            accessibilityLabel="뒤로 가기"
          >
            <Ionicons
              name="chevron-back"
              size={29}
              color={COLORS.text}
            />
          </TouchableOpacity>

          <Text style={styles.headerTitle}>
            재화 상점
          </Text>

          <View style={styles.coinBalance}>
            <CoinIcon size={26} />
            <Text style={styles.coinBalanceText}>
              {coins.toLocaleString()}개
            </Text>
          </View>
        </View>

        {/* 메인 배너 */}
        <View style={styles.hero}>
          <View style={styles.heroTop}>
            <View style={styles.heroText}>
              <Text style={styles.heroTitle}>
                책다듬이와 함께
              </Text>
              <Text style={styles.heroGreenTitle}>
                더 즐거운 독서를!
              </Text>
            </View>

            <Image
              source={ART.banner}
              style={[
                styles.heroImage,
                isCompact && styles.heroImageCompact,
              ]}
              resizeMode="contain"
            />
          </View>

          <Text style={styles.heroDescription}>
            필요한 아이템을 구매하고
            {'\n'}
            독서 생활을 더 풍요롭게 만들어보세요.
          </Text>

          <TouchableOpacity
            style={styles.questLink}
            onPress={() => router.push('/fe2/reward/quest')}
          >
            <Text style={styles.questLinkText}>
              재화 얻기
            </Text>
            <Icon name="chevronRight" size={15} color={COLORS.green} />
          </TouchableOpacity>
        </View>

        {/* 카테고리 */}
        <View style={styles.categoryBar}>
          <TouchableOpacity
            style={[
              styles.categoryItem,
              category === 'recommend' &&
                styles.categoryItemActive,
            ]}
            onPress={() => setCategory('recommend')}
          >
            <CoinIcon size={30} />
            <View style={styles.categoryText}>
              <Text style={styles.categoryTitle}>
                추천
              </Text>
              <Text style={styles.categorySubtitle}>
                필수 아이템
              </Text>
            </View>
          </TouchableOpacity>

          <TouchableOpacity
            style={[
              styles.categoryItem,
              category === 'decorate' &&
                styles.categoryItemActive,
            ]}
            onPress={() => setCategory('decorate')}
          >
            <Image
              source={ART.categoryDeco}
              style={styles.categoryImage}
              resizeMode="contain"
            />
            <View style={styles.categoryText}>
              <Text style={styles.categoryTitle}>
                꾸미기
              </Text>
              <Text style={styles.categorySubtitle}>
                준비중
              </Text>
            </View>
          </TouchableOpacity>

          <TouchableOpacity
            style={[
              styles.categoryItem,
              category === 'package' &&
                styles.categoryItemActive,
            ]}
            onPress={() => setCategory('package')}
          >
            <Image
              source={ART.categoryPackage}
              style={styles.categoryImage}
              resizeMode="contain"
            />
            <View style={styles.categoryText}>
              <Text style={styles.categoryTitle}>
                패키지
              </Text>
              <Text style={styles.categorySubtitle}>
                다양한 상품
              </Text>
            </View>
          </TouchableOpacity>
        </View>

        {/* 상품 목록 */}
        {category === 'recommend' ? (
          <>
            <ProductSection
              title="D-day 방어권"
              description="D-day 갱신을 하지 않아도 하루를 막아주는 아이템이에요."
              icon="shield-checkmark-outline"
              products={products.filter(
                (p) => p.type === 'shield'
              )}
              onProductPress={setSelectedProduct}
            />

            <ProductSection
              title="EXP 부스터"
              description="사용하는 동안 레벨 경험치가 2배로 증가해요!"
              icon="flask-outline"
              products={products.filter(
                (p) => p.type === 'exp'
              )}
              onProductPress={setSelectedProduct}
            />

            {/* EXP 부스터 상태 (사용은 홈의 나의 보유 아이템에서) */}
            <View style={styles.boosterCard}>
              <View style={styles.boosterText}>
                <Text style={styles.boosterTitle}>
                  보유한 EXP 부스터 {boosterCount}개
                </Text>
                <Text style={styles.boosterDescription}>
                  {boosterRemaining
                    ? `부스터 ${boosterRemaining} 남음 · 지금 쓰면 30분 더해져요.`
                    : '사용하면 책을 읽는 30분 동안 독서 경험치가 2배가 돼요.'}
                </Text>
                <Text style={styles.boosterDescription}>
                  홈의 나의 보유 아이템에서 사용할 수 있어요.
                </Text>
              </View>
            </View>

            <View style={styles.decorateCard}>
              <Image
                source={ART.decorate}
                style={styles.decorateImage}
                resizeMode="contain"
              />

              <View style={styles.decorateTextArea}>
                <View style={styles.decorateTitleRow}>
                  <Text style={styles.decorateTitle}>
                    서재 꾸미기
                  </Text>
                  <View style={styles.comingSoonBadge}>
                    <Text style={styles.comingSoonText}>
                      준비중
                    </Text>
                  </View>
                </View>

                <Text style={styles.decorateDescription}>
                  나만의 서재를 꾸밀 수 있는 다양한 아이템이
                  곧 추가될 예정이에요. 기대해주세요!
                </Text>
              </View>
            </View>
          </>
        ) : category === 'decorate' ? (
          <View style={styles.emptyCategory}>
            <Image
              source={ART.decorate}
              style={styles.emptyImage}
              resizeMode="contain"
            />
            <Text style={styles.emptyTitle}>
              서재 꾸미기 준비 중
            </Text>
            <Text style={styles.emptyDescription}>
              나만의 서재를 꾸밀 수 있는
              {'\n'}
              다양한 아이템을 준비하고 있어요.
            </Text>
          </View>
        ) : (
          <View style={styles.emptyCategory}>
            <Image
              source={ART.categoryPackage}
              style={styles.emptyImage}
              resizeMode="contain"
            />
            <Text style={styles.emptyTitle}>
              패키지 상품 준비 중
            </Text>
            <Text style={styles.emptyDescription}>
              특별한 아이템을 모은 패키지가
              {'\n'}
              곧 추가될 예정이에요.
            </Text>
          </View>
        )}

        {/* 보유 아이템 */}
        <View style={styles.inventoryCard}>
          <Text style={styles.inventoryTitle}>
            나의 보유 아이템
          </Text>
          {Object.keys(inventory).length === 0 ? (
            <Text style={styles.inventoryText}>
              아직 구매한 아이템이 없어요.
            </Text>
          ) : (
            products.filter(
              (product) => (inventory[product.id] ?? 0) > 0
            ).map((product) => (
              <Text key={product.id} style={styles.inventoryText}>
                {product.name}: {inventory[product.id]}개
              </Text>
            ))
          )}
        </View>

      </ScrollView>

      {/* 구매 확인창 */}
      <Modal
        transparent
        visible={selectedProduct !== null}
        animationType="fade"
        onRequestClose={closePurchase}
      >
        <View style={styles.modalOverlay}>
          <View style={styles.modalCard}>
            {selectedProduct && (
              <>
                <Image
                  source={selectedProduct.image}
                  style={styles.modalProductImage}
                  resizeMode="contain"
                />

                <Text style={styles.modalTitle}>
                  {selectedProduct.name}
                </Text>

                <Text style={styles.modalDescription}>
                  이 상품을 구매할까요?
                </Text>

                <View style={styles.modalPrice}>
                  <CoinIcon size={24} />
                  <Text style={styles.modalPriceText}>
                    {selectedProduct.price.toLocaleString()}
                  </Text>
                </View>

                <Text style={styles.modalBalance}>
                  보유 재화: {coins.toLocaleString()}개
                </Text>

                <View style={styles.modalActions}>
                  <TouchableOpacity
                    style={[styles.cancelButton, purchasing && styles.modalButtonDisabled]}
                    onPress={closePurchase}
                    disabled={purchasing}
                  >
                    <Text style={styles.cancelText}>
                      취소
                    </Text>
                  </TouchableOpacity>

                  <TouchableOpacity
                    style={[styles.confirmButton, purchasing && styles.modalButtonDisabled]}
                    onPress={purchaseProduct}
                    disabled={purchasing}
                  >
                    <Text style={styles.confirmText}>
                      {purchasing ? '구매 중…' : '구매하기'}
                    </Text>
                  </TouchableOpacity>
                </View>
              </>
            )}
          </View>
        </View>
      </Modal>

      {/* 구매 결과 안내 */}
      <Modal
        transparent
        visible={message !== null}
        animationType="fade"
        onRequestClose={() => setMessage(null)}
      >
        <View style={styles.modalOverlay}>
          <View style={styles.messageCard}>
            <Text style={styles.messageTitle}>
              재화 상점
            </Text>
            <Text style={styles.messageText}>
              {message}
            </Text>
            <TouchableOpacity
              style={styles.messageButton}
              onPress={() => setMessage(null)}
            >
              <Text style={styles.messageButtonText}>
                확인
              </Text>
            </TouchableOpacity>
          </View>
        </View>
      </Modal>
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  screen: {
    flex: 1,
    backgroundColor: COLORS.background,
  },
  content: {
    width: '100%',
    maxWidth: 560,
    alignSelf: 'center',
    paddingHorizontal: 14,
    paddingTop: 22,
    paddingBottom: 42,
  },
  header: {
    height: 52,
    flexDirection: 'row',
    alignItems: 'center',
    marginBottom: 22,
  },
  backButton: {
    width: 39,
    height: 44,
    justifyContent: 'center',
  },
  headerTitle: {
    flex: 1,
    fontSize: 26,
    fontWeight: '900',
    color: COLORS.text,
  },
  coinBalance: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 5,
    borderRadius: 23,
    borderWidth: 1,
    borderColor: COLORS.border,
    backgroundColor: COLORS.white,
    paddingHorizontal: 9,
    paddingVertical: 7,
  },
  coinBalanceText: {
    fontSize: 14,
    fontWeight: '900',
    color: COLORS.text,
  },
  hero: {
    minHeight: 220,
    marginBottom: 17,
    justifyContent: 'center',
  },
  heroTop: {
    flexDirection: 'row',
    alignItems: 'center',
    minHeight: 140,
  },
  heroText: {
    width: '52%',
    justifyContent: 'center',
    zIndex: 1,
  },
  heroTitle: {
    fontSize: 20,
    fontWeight: '900',
    color: COLORS.text,
  },
  heroGreenTitle: {
    fontSize: 21,
    fontWeight: '900',
    color: COLORS.green,
    marginTop: 10,
  },
  heroImage: {
    width: '48%',
    height: 158,
  },
  heroImageCompact: {
    height: 146,
  },
  heroDescription: {
    fontSize: 12,
    lineHeight: 21,
    color: '#5F5C57',
    marginTop: 6,
  },
  questLink: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 2,
    alignSelf: 'flex-start',
    marginTop: 14,
    paddingVertical: 8,
  },
  questLinkText: {
    color: COLORS.green,
    fontWeight: '800',
    fontSize: 13,
  },
  categoryBar: {
    flexDirection: 'row',
    borderRadius: 20,
    backgroundColor: COLORS.white,
    borderWidth: 1,
    borderColor: COLORS.border,
    padding: 6,
    gap: 3,
    marginBottom: 15,
  },
  categoryItem: {
    flex: 1,
    minWidth: 0,
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 4,
    paddingVertical: 15,
    borderRadius: 15,
  },
  categoryItemActive: {
    backgroundColor: COLORS.paleGreen,
  },
  categoryImage: {
    width: 28,
    height: 33,
  },
  categoryText: {
    flexShrink: 1,
  },
  categoryTitle: {
    fontSize: 12,
    fontWeight: '900',
    color: COLORS.text,
  },
  categorySubtitle: {
    fontSize: 9,
    color: COLORS.muted,
    marginTop: 4,
  },
  sectionCard: {
    borderRadius: 23,
    backgroundColor: COLORS.white,
    borderWidth: 1,
    borderColor: COLORS.border,
    paddingHorizontal: 10,
    paddingTop: 19,
    paddingBottom: 13,
    marginBottom: 15,
  },
  sectionHeading: {
    flexDirection: 'row',
    alignItems: 'flex-start',
    marginBottom: 18,
    gap: 9,
    paddingHorizontal: 3,
  },
  sectionHeadingText: {
    flex: 1,
  },
  sectionTitle: {
    fontSize: 19,
    fontWeight: '900',
    color: COLORS.text,
  },
  sectionDescription: {
    fontSize: 10,
    color: '#5F5C57',
    marginTop: 7,
    lineHeight: 16,
  },
  productGrid: {
    flexDirection: 'row',
    gap: 6,
  },
  productCard: {
    flex: 1,
    minWidth: 0,
    minHeight: 252,
    borderRadius: 17,
    borderWidth: 1,
    borderColor: '#EAE1D8',
    backgroundColor: '#FFFBF7',
    paddingHorizontal: 5,
    paddingTop: 9,
    paddingBottom: 8,
    alignItems: 'center',
  },
  quantityTag: {
    alignSelf: 'flex-start',
    backgroundColor: COLORS.green,
    borderRadius: 6,
    paddingHorizontal: 7,
    paddingVertical: 5,
  },
  quantityText: {
    color: '#FFFFFF',
    fontSize: 10,
    fontWeight: '800',
  },
  productImage: {
    width: '100%',
    height: 91,
    marginTop: 1,
    marginBottom: 7,
  },
  productName: {
    fontSize: 11,
    fontWeight: '900',
    color: COLORS.text,
    textAlign: 'center',
    lineHeight: 15,
    minHeight: 33,
  },
  productDescription: {
    fontSize: 9,
    lineHeight: 14,
    color: COLORS.muted,
    textAlign: 'center',
    minHeight: 32,
    marginTop: 4,
  },
  priceButton: {
    width: '100%',
    minHeight: 39,
    borderRadius: 13,
    backgroundColor: COLORS.paleGreen,
    borderWidth: 1,
    borderColor: '#DCE6D8',
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'center',
    gap: 5,
    marginTop: 'auto',
  },
  priceText: {
    fontSize: 16,
    fontWeight: '900',
    color: COLORS.text,
  },
  decorateCard: {
    borderRadius: 23,
    borderWidth: 1,
    borderColor: COLORS.border,
    backgroundColor: COLORS.white,
    padding: 14,
    flexDirection: 'row',
    alignItems: 'center',
    gap: 13,
    minHeight: 132,
  },
  decorateImage: {
    width: 112,
    height: 105,
  },
  decorateTextArea: {
    flex: 1,
  },
  decorateTitleRow: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 6,
    flexWrap: 'wrap',
  },
  decorateTitle: {
    fontSize: 16,
    fontWeight: '900',
    color: COLORS.text,
  },
  comingSoonBadge: {
    borderRadius: 13,
    backgroundColor: COLORS.paleGreen,
    paddingHorizontal: 8,
    paddingVertical: 4,
  },
  comingSoonText: {
    fontSize: 10,
    fontWeight: '800',
    color: COLORS.green,
  },
  decorateDescription: {
    fontSize: 11,
    lineHeight: 18,
    color: COLORS.muted,
    marginTop: 9,
  },
  emptyCategory: {
    minHeight: 310,
    backgroundColor: COLORS.white,
    borderRadius: 23,
    borderWidth: 1,
    borderColor: COLORS.border,
    alignItems: 'center',
    justifyContent: 'center',
    padding: 22,
  },
  emptyImage: {
    width: 175,
    height: 150,
  },
  emptyTitle: {
    fontSize: 19,
    fontWeight: '900',
    color: COLORS.text,
    marginTop: 12,
  },
  emptyDescription: {
    fontSize: 12,
    lineHeight: 21,
    color: COLORS.muted,
    textAlign: 'center',
    marginTop: 10,
  },
  boosterCard: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 12,
    borderRadius: 18,
    backgroundColor: COLORS.paleGreen,
    padding: 14,
    marginTop: 12,
  },
  boosterText: {
    flex: 1,
    gap: 3,
  },
  boosterTitle: {
    fontSize: 14,
    fontWeight: '800',
    color: COLORS.green,
  },
  boosterDescription: {
    fontSize: 12,
    color: COLORS.muted,
    lineHeight: 17,
  },
  inventoryCard: {
    borderRadius: 18,
    backgroundColor: COLORS.white,
    borderWidth: 1,
    borderColor: COLORS.border,
    padding: 16,
    marginTop: 16,
  },
  inventoryTitle: {
    fontSize: 15,
    fontWeight: '900',
    color: COLORS.green,
    marginBottom: 10,
  },
  inventoryText: {
    fontSize: 12,
    color: COLORS.muted,
    lineHeight: 22,
  },
  modalOverlay: {
    flex: 1,
    backgroundColor: 'rgba(0,0,0,0.42)',
    justifyContent: 'center',
    alignItems: 'center',
    paddingHorizontal: 24,
  },
  modalCard: {
    width: '100%',
    maxWidth: 360,
    borderRadius: 23,
    backgroundColor: COLORS.white,
    alignItems: 'center',
    padding: 23,
  },
  modalProductImage: {
    width: 125,
    height: 110,
  },
  modalTitle: {
    fontSize: 19,
    fontWeight: '900',
    color: COLORS.text,
    marginTop: 10,
  },
  modalDescription: {
    fontSize: 13,
    color: COLORS.muted,
    marginTop: 10,
  },
  modalPrice: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 7,
    marginTop: 18,
  },
  modalPriceText: {
    fontSize: 20,
    fontWeight: '900',
    color: COLORS.text,
  },
  modalBalance: {
    fontSize: 11,
    color: COLORS.muted,
    marginTop: 10,
  },
  modalActions: {
    width: '100%',
    flexDirection: 'row',
    gap: 10,
    marginTop: 24,
  },
  cancelButton: {
    flex: 1,
    borderRadius: 13,
    paddingVertical: 13,
    backgroundColor: '#EFEAE4',
    alignItems: 'center',
  },
  cancelText: {
    fontSize: 13,
    fontWeight: '800',
    color: COLORS.text,
  },
  modalButtonDisabled: {
    opacity: 0.4,
  },
  confirmButton: {
    flex: 1,
    borderRadius: 13,
    paddingVertical: 13,
    backgroundColor: COLORS.green,
    alignItems: 'center',
  },
  confirmText: {
    fontSize: 13,
    fontWeight: '800',
    color: '#FFFFFF',
  },
  messageCard: {
    width: '100%',
    maxWidth: 330,
    borderRadius: 20,
    backgroundColor: COLORS.white,
    padding: 23,
    alignItems: 'center',
  },
  messageTitle: {
    fontSize: 19,
    fontWeight: '900',
    color: COLORS.text,
  },
  messageText: {
    fontSize: 13,
    color: COLORS.muted,
    textAlign: 'center',
    lineHeight: 21,
    marginTop: 15,
  },
  messageButton: {
    marginTop: 22,
    backgroundColor: COLORS.green,
    borderRadius: 12,
    width: '100%',
    alignItems: 'center',
    paddingVertical: 12,
  },
  messageButtonText: {
    fontSize: 13,
    fontWeight: '800',
    color: '#FFFFFF',
  },
});
