package com.nyangmeong.seed;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/**
 * [시드가 다루는 테이블]
 * - 아이템은 전부 비우지 않고 판매 중지 아이템만 골라 지운다(배포 서버에서 만든 판매 아이템을 남긴다)
 */
class SeedTablesTest {

    @Test
    void 아이템은_전부_비우지_않고_골라_지운다() {
        assertThat(SeedTables.CLEARED).doesNotContain("ITEM");
        assertThat(SeedTables.PARTLY_KEPT).contains("ITEM");
    }

    @Test
    void 보유_아이템과_착용_시트는_전부_비운다() {
        assertThat(SeedTables.CLEARED).contains("HLD_ITEM", "CHAR_ITEM_SHEET");
    }

    @Test
    void 아이템은_시드가_넣지_않는다() {
        assertThat(SeedTables.NOT_SEEDED).contains("ITEM");
    }
}
