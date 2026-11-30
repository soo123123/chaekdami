package com.chaekdami.reward.infrastructure;

import com.chaekdami.reward.domain.ShopItem;
import com.chaekdami.reward.domain.ShopItemType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ShopItemSeederTest {

    @Mock
    private ShopItemRepository shopItemRepository;
    @InjectMocks
    private ShopItemSeeder shopItemSeeder;

    @Test
    void 상품이_없으면_방어권과_부스터_묶음_6개를_넣는다() {
        when(shopItemRepository.findFirstByName(anyString())).thenReturn(Optional.empty());

        shopItemSeeder.run(null);

        ArgumentCaptor<ShopItem> saved = ArgumentCaptor.forClass(ShopItem.class);
        verify(shopItemRepository, times(6)).save(saved.capture());
        assertThat(saved.getAllValues())
                .extracting(ShopItem::getName, ShopItem::getPrice, ShopItem::getType,
                        ShopItem::getEffectValue, ShopItem::getBundle, ShopItem::getActive)
                .containsExactly(
                        tuple("D-day 방어권 1개", 200, ShopItemType.SHIELD, 1.0, 1, true),
                        tuple("D-day 방어권 5개", 900, ShopItemType.SHIELD, 1.0, 5, true),
                        tuple("D-day 방어권 10개", 1600, ShopItemType.SHIELD, 1.0, 10, true),
                        tuple("EXP 부스터 1개", 200, ShopItemType.EXPERIENCE_BOOSTER, 30.0, 1, true),
                        tuple("EXP 부스터 5개", 900, ShopItemType.EXPERIENCE_BOOSTER, 30.0, 5, true),
                        tuple("EXP 부스터 10개", 1600, ShopItemType.EXPERIENCE_BOOSTER, 30.0, 10, true));
    }

    @Test
    void 같은_이름의_상품이_있으면_그_상품은_넣지도_바꾸지도_않는다() {
        ShopItem existing = mock(ShopItem.class);
        when(shopItemRepository.findFirstByName(anyString())).thenReturn(Optional.empty());
        when(shopItemRepository.findFirstByName("EXP 부스터 1개")).thenReturn(Optional.of(existing));

        shopItemSeeder.run(null);

        ArgumentCaptor<ShopItem> saved = ArgumentCaptor.forClass(ShopItem.class);
        verify(shopItemRepository, times(5)).save(saved.capture());
        assertThat(saved.getAllValues()).extracting(ShopItem::getName).doesNotContain("EXP 부스터 1개");
        verify(shopItemRepository, never()).save(existing);
    }

    @Test
    void 모두_있으면_아무것도_저장하지_않는다() {
        when(shopItemRepository.findFirstByName(anyString())).thenReturn(Optional.of(mock(ShopItem.class)));

        shopItemSeeder.run(null);

        verify(shopItemRepository, never()).save(any());
    }
}
