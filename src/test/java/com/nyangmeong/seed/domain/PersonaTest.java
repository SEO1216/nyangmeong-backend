package com.nyangmeong.seed.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Objects;

import org.junit.jupiter.api.Test;

/**
 * [주인공 계획]
 * - 주인공은 랜딩 데모 회원(213)이고, 가입일을 당겨 반려동물·기록이 잘리지 않는다
 */
class PersonaTest {

    @Test
    void 주인공은_데모_회원이고_가입일을_당긴다() {
        assertThat(People.PERSONA.keptSn()).isEqualTo(213L);
        assertThat(People.PERSONA.joinedDays()).isPositive();
    }

    @Test
    void 주인공_반려동물_등록일이_주인공_가입일보다_앞서지_않는다() {
        for (People.PetPlan pet : People.PERSONA.pets()) {
            assertThat(pet.registeredDays()).as(pet.key()).isLessThanOrEqualTo(People.PERSONA.joinedDays());
        }
    }

    @Test
    void 주인공_회원번호를_쓰는_엑스트라가_없다() {
        assertThat(People.everyExtra()).noneMatch(p -> Objects.equals(p.keptSn(), People.PERSONA.keptSn()));
    }

    @Test
    void 남긴_엑스트라끼리_회원번호가_겹치지_않는다() {
        List<Long> kept = People.everyExtra().stream().map(People.PersonPlan::keptSn).filter(Objects::nonNull).toList();
        assertThat(kept).doesNotHaveDuplicates();
    }
}
