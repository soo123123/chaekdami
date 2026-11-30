import { router } from 'expo-router';
import { StyleSheet, Text, View } from 'react-native';
import { BookInfo } from '../components/book/BookInfo';
import { RegisterButton } from '../components/book/RegisterButton';
import { Card } from '../components/common/Card';
import { CatBooksDecor } from '../components/common/Decor';
import { ScreenContainer } from '../components/common/ScreenContainer';
import { ScreenHeader } from '../components/common/ScreenHeader';
import { ErrorView, InlineError, LoadingView } from '../components/common/StateView';
import { PublicSetting } from '../components/reading/PublicSetting';
import { ReadingGoalSetting } from '../components/reading/ReadingGoalSetting';
import { ReadingStatusInput } from '../components/reading/ReadingStatusInput';
import { AppButton } from '../components/common/AppButton';
import { FE1_ROUTES } from '../constants/routes';
import { colors, spacing } from '../constants/theme';
import { useBookInfo } from '../hooks/book/useBookInfo';
import { useBookRegistration } from '../hooks/book/useBookRegistration';
import { useItemIdParam } from '../hooks/common/useRouteParams';

export function BookRegisterScreen() {
  const itemId = useItemIdParam();
  const { book, isLoading: isBookLoading, error, reload } = useBookInfo(itemId);
  const form = useBookRegistration({ kind: 'catalog', itemId });

  // 외부 정보에 페이지 수가 없으면 사용자가 직접 입력한다.
  const catalogTotal = book?.totalPages;
  const totalPages = catalogTotal ?? form.totalPages;

  const header = <ScreenHeader title="책 등록하기" onBack={() => router.back()} />;

  const handleRegister = async () => {
    const registered = await form.registerBook(catalogTotal);
    // 등록 성공 응답 확인 후에만 서재로 이동한다.
    if (!registered) return;
    router.dismissTo(FE1_ROUTES.library);
    // 설정 저장만 실패했으면 책 상세에서 다시 저장하도록 바로 연다 (ISSUE-BUG-20)
    if (registered.settingsSaveFailed) router.push({ pathname: FE1_ROUTES.detail, params: { bookId: String(registered.bookId) } });
  };

  if (!itemId) {
    return (
      <ScreenContainer header={header}>
        <ErrorView error={{ kind: 'client', message: '등록할 책 정보가 없어요. 다시 검색해주세요.' }} onBack={() => router.back()} />
      </ScreenContainer>
    );
  }

  return (
    <ScreenContainer
      header={header}
      footer={book ? (
        <RegisterButton onPress={handleRegister} isLoading={form.isLoading} />
      ) : undefined}
    >
      {isBookLoading ? <LoadingView /> : null}
      {!isBookLoading && error ? <ErrorView error={error} onRetry={reload} onBack={() => router.back()} /> : null}
      {!isBookLoading && !error && book ? (
        <>
          <View style={styles.bookCardWrap}>
            <Card style={styles.bookCard}>
              <BookInfo book={book} coverWidth={104} titleSize={22}>
                <Text style={styles.meta}>
                  {[catalogTotal ? `총 ${catalogTotal}쪽` : null, book.format].filter(Boolean).join(' · ')}
                </Text>
              </BookInfo>
            </Card>
            <CatBooksDecor width={116} style={styles.decor} />
          </View>

          <Card title="읽기 현황 설정">
            <ReadingStatusInput
              currentPage={form.currentPage}
              totalPages={totalPages}
              onChange={form.setCurrentPage}
              isTotalEditable={!catalogTotal}
              onTotalChange={form.setTotalPages}
              error={form.pageError}
            />
            <ReadingGoalSetting
              goalDate={form.goalDate}
              goalPage={form.goalPage}
              currentPage={form.currentPage}
              totalPages={totalPages}
              onDateChange={form.setGoalDate}
              onPageChange={form.setGoalPage}
            />
          </Card>

          <PublicSetting isPublic={form.isPublic} onChange={form.setIsPublic} />
          <InlineError message={form.submitError} />
          {form.existingBookId !== null ? (
            <AppButton variant="secondary" size="md" onPress={() => router.replace({ pathname: FE1_ROUTES.detail, params: { bookId: String(form.existingBookId) } })}>
              서재에 있는 책 보기
            </AppButton>
          ) : null}
        </>
      ) : null}
    </ScreenContainer>
  );
}

const styles = StyleSheet.create({
  // 장식이 카드 위로 97 올라가므로 그보다 크게 띄워 스크롤 영역 맨 위에서 잘리지 않게 한다
  bookCardWrap: { marginTop: 104 },
  bookCard: { paddingTop: spacing.lg },
  decor: { right: -spacing.xs, top: -97 },
  meta: { fontSize: 15, color: colors.secondaryText },
});
