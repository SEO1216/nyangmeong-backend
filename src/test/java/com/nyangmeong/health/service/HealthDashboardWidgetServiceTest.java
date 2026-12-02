package com.nyangmeong.health.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.nyangmeong.global.auth.PetAuthorizer;
import com.nyangmeong.global.error.CustomException;
import com.nyangmeong.global.error.ErrorCode;
import com.nyangmeong.health.domain.HealthDashboardItem;
import com.nyangmeong.health.dto.HealthDashboardWidgetResponse;
import com.nyangmeong.health.dto.HealthDashboardWidgetSaveRequest;
import com.nyangmeong.health.dto.HealthDashboardWidgetSaveRequest.Widget;
import com.nyangmeong.health.dto.HealthDashboardWidgetSummary;
import com.nyangmeong.health.mapper.HealthDashboardWidgetMapper;
import com.nyangmeong.pet.dto.PetSummary;
import com.nyangmeong.pet.service.PetService;

/**
 * [검사 - 건강기록 대시보드 고른 항목]
 * - 반려동물 단위 조회·저장(양육자 검사), 회원 단위 savedYn, 행 없는 반려동물은 추천 항목 기준
 * - 튜토리얼 저장은 양육 중인 모든 반려동물에, 모르는·중복·빠진 코드 400
 */
class HealthDashboardWidgetServiceTest {

    private static final Long MBR = 1L;

    private static final Long PET = 7L;
    private static final Long PET2 = 8L;

    private final HealthDashboardWidgetMapper widgetMapper = mock(HealthDashboardWidgetMapper.class);
    private final PetAuthorizer petAuthorizer = mock(PetAuthorizer.class);
    private final PetService petService = mock(PetService.class);
    private final HealthDashboardWidgetService service = new HealthDashboardWidgetService(widgetMapper,
            petAuthorizer, petService);

    private PetSummary pet(Long petSn) {
        PetSummary p = new PetSummary();
        p.setPetSn(petSn);
        return p;
    }

    private HealthDashboardWidgetSummary summary(HealthDashboardItem item, int sortSeq, boolean savedYn) {
        HealthDashboardWidgetSummary s = new HealthDashboardWidgetSummary();
        s.setDshbdWdgtCd(item.getCode());
        s.setDshbdWdgtCdNm(item.name());
        s.setIndctYn(true);
        s.setSortSeq(sortSeq);
        s.setSavedYn(savedYn);
        return s;
    }

    private List<HealthDashboardWidgetSummary> allSummaries(boolean savedYn) {
        List<HealthDashboardWidgetSummary> list = new ArrayList<>();
        int seq = 10;
        for (HealthDashboardItem item : HealthDashboardItem.values()) {
            list.add(summary(item, seq, savedYn));
            seq += 10;
        }
        return list;
    }

    private List<Widget> allWidgets() {
        return Arrays.stream(HealthDashboardItem.values()).map(item -> new Widget(item.getCode(), true)).toList();
    }

    @Test
    void 회원이_저장한_적이_없으면_savedYn이_false이고_13개를_기본_순서로_전부_표시한다() {
        when(widgetMapper.selectWidgetList(eq(MBR), eq(PET), eq("HLTG25"))).thenReturn(allSummaries(false));
        when(widgetMapper.existsByMember(MBR)).thenReturn(false);

        HealthDashboardWidgetResponse res = service.get(MBR, PET);

        verify(petAuthorizer).checkCaregiver(MBR, PET);
        assertThat(res.savedYn()).isFalse();
        assertThat(res.widgets()).hasSize(13).allMatch(HealthDashboardWidgetSummary::isIndctYn);
        assertThat(res.widgets().get(0).getDshbdWdgtCd()).isEqualTo(HealthDashboardItem.WEIGHT.getCode());
    }

    @Test
    void 그_반려동물에_저장한_행이_있으면_저장한_그대로_준다() {
        when(widgetMapper.selectWidgetList(eq(MBR), eq(PET), eq("HLTG25"))).thenReturn(allSummaries(true));
        when(widgetMapper.existsByMember(MBR)).thenReturn(true);

        HealthDashboardWidgetResponse res = service.get(MBR, PET);

        assertThat(res.savedYn()).isTrue();
        assertThat(res.widgets()).allMatch(HealthDashboardWidgetSummary::isIndctYn);
    }

    @Test
    void 튜토리얼을_마친_회원의_행_없는_반려동물은_추천_항목_기준으로_주고_행은_만들지_않는다() {
        when(widgetMapper.selectWidgetList(eq(MBR), eq(PET), eq("HLTG25"))).thenReturn(allSummaries(false));
        when(widgetMapper.existsByMember(MBR)).thenReturn(true);

        HealthDashboardWidgetResponse res = service.get(MBR, PET);

        assertThat(res.savedYn()).isTrue();
        assertThat(res.widgets()).hasSize(13);
        assertThat(res.widgets().stream().filter(HealthDashboardWidgetSummary::isIndctYn)
                .map(HealthDashboardWidgetSummary::getDshbdWdgtCd))
                .containsExactly(HealthDashboardItem.WEIGHT.getCode(), HealthDashboardItem.MEAL.getCode(),
                        HealthDashboardItem.WATER.getCode());
        assertThat(res.widgets().subList(0, 3)).allMatch(HealthDashboardWidgetSummary::isIndctYn);
        assertThat(res.widgets().stream().map(HealthDashboardWidgetSummary::getSortSeq))
                .containsExactly(10, 20, 30, 40, 50, 60, 70, 80, 90, 100, 110, 120, 130);
        verify(widgetMapper, never()).upsertWidget(anyLong(), anyLong(), anyString(), anyString(), anyInt());
    }

    @Test
    void 양육자가_아니면_조회도_저장도_하지_않는다() {
        doThrow(new CustomException(ErrorCode.PET_ACCESS_DENIED)).when(petAuthorizer).checkCaregiver(MBR, PET);

        assertThatThrownBy(() -> service.get(MBR, PET)).isInstanceOfSatisfying(CustomException.class,
                e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.PET_ACCESS_DENIED));
        assertThatThrownBy(() -> service.save(MBR, PET, new HealthDashboardWidgetSaveRequest(allWidgets())))
                .isInstanceOfSatisfying(CustomException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.PET_ACCESS_DENIED));
        verify(widgetMapper, never()).selectWidgetList(anyLong(), anyLong(), anyString());
        verify(widgetMapper, never()).upsertWidget(anyLong(), anyLong(), anyString(), anyString(), anyInt());
    }

    @Test
    void 저장은_그_반려동물에만_보낸_순서대로_10씩_순서를_주고_표시여부를_함께_저장한다() {
        when(widgetMapper.selectWidgetList(eq(MBR), eq(PET), anyString())).thenReturn(allSummaries(true));
        when(widgetMapper.existsByMember(MBR)).thenReturn(true);
        List<Widget> widgets = new ArrayList<>(allWidgets());
        Collections.reverse(widgets);
        widgets.set(0, new Widget(HealthDashboardItem.CARE.getCode(), false));

        HealthDashboardWidgetResponse res = service.save(MBR, PET, new HealthDashboardWidgetSaveRequest(widgets));

        verify(petAuthorizer).checkCaregiver(MBR, PET);
        verify(widgetMapper).upsertWidget(MBR, PET, HealthDashboardItem.CARE.getCode(), "N", 10);
        verify(widgetMapper).upsertWidget(MBR, PET, HealthDashboardItem.VACC.getCode(), "Y", 20);
        verify(widgetMapper).upsertWidget(MBR, PET, HealthDashboardItem.WEIGHT.getCode(), "Y", 130);
        verify(widgetMapper, never()).upsertWidget(anyLong(), eq(PET2), anyString(), anyString(), anyInt());
        assertThat(res.savedYn()).isTrue();
    }

    @Test
    void 튜토리얼_저장은_양육_중인_모든_반려동물에_같은_항목으로_저장한다() {
        when(petService.searchMyPets(MBR)).thenReturn(List.of(pet(PET), pet(PET2)));
        when(widgetMapper.selectWidgetList(eq(MBR), eq(PET), anyString())).thenReturn(allSummaries(true));
        when(widgetMapper.existsByMember(MBR)).thenReturn(true);

        HealthDashboardWidgetResponse res = service.saveTutorial(MBR,
                new HealthDashboardWidgetSaveRequest(allWidgets()));

        for (Long petSn : List.of(PET, PET2)) {
            verify(widgetMapper).upsertWidget(MBR, petSn, HealthDashboardItem.WEIGHT.getCode(), "Y", 10);
            verify(widgetMapper).upsertWidget(MBR, petSn, HealthDashboardItem.CARE.getCode(), "Y", 130);
        }
        assertThat(res.savedYn()).isTrue();
    }

    @Test
    void 반려동물이_없으면_튜토리얼_저장은_아무것도_저장하지_않고_savedYn_false() {
        when(petService.searchMyPets(MBR)).thenReturn(List.of());
        when(widgetMapper.selectWidgetList(eq(MBR), eq(null), anyString())).thenReturn(allSummaries(false));
        when(widgetMapper.existsByMember(MBR)).thenReturn(false);

        HealthDashboardWidgetResponse res = service.saveTutorial(MBR,
                new HealthDashboardWidgetSaveRequest(allWidgets()));

        verify(widgetMapper, never()).upsertWidget(anyLong(), anyLong(), anyString(), anyString(), anyInt());
        assertThat(res.savedYn()).isFalse();
        assertThat(res.widgets()).hasSize(13);
    }

    @Test
    void 튜토리얼_저장도_빠진_코드는_400이고_아무것도_저장하지_않는다() {
        when(petService.searchMyPets(MBR)).thenReturn(List.of(pet(PET)));
        List<Widget> widgets = new ArrayList<>(allWidgets());
        widgets.remove(0);

        assertThatThrownBy(() -> service.saveTutorial(MBR, new HealthDashboardWidgetSaveRequest(widgets)))
                .isInstanceOfSatisfying(CustomException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.INVALID_INPUT_VALUE));
        verify(widgetMapper, never()).upsertWidget(anyLong(), anyLong(), anyString(), anyString(), anyInt());
    }

    @Test
    void 모르는_코드는_400이고_아무것도_저장하지_않는다() {
        List<Widget> widgets = new ArrayList<>(allWidgets());
        widgets.set(3, new Widget("HLTC9999", true));

        assertThatThrownBy(() -> service.save(MBR, PET, new HealthDashboardWidgetSaveRequest(widgets)))
                .isInstanceOfSatisfying(CustomException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.INVALID_INPUT_VALUE));
        verify(widgetMapper, never()).upsertWidget(anyLong(), anyLong(), anyString(), anyString(), anyInt());
    }

    @Test
    void 중복_코드는_400이고_아무것도_저장하지_않는다() {
        List<Widget> widgets = new ArrayList<>(allWidgets());
        widgets.set(3, new Widget(HealthDashboardItem.WEIGHT.getCode(), true));

        assertThatThrownBy(() -> service.save(MBR, PET, new HealthDashboardWidgetSaveRequest(widgets)))
                .isInstanceOfSatisfying(CustomException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.INVALID_INPUT_VALUE));
        verify(widgetMapper, never()).upsertWidget(anyLong(), anyLong(), anyString(), anyString(), anyInt());
    }

    @Test
    void 빠진_코드는_400이고_아무것도_저장하지_않는다() {
        List<Widget> widgets = new ArrayList<>(allWidgets());
        widgets.remove(12);

        assertThatThrownBy(() -> service.save(MBR, PET, new HealthDashboardWidgetSaveRequest(widgets)))
                .isInstanceOfSatisfying(CustomException.class,
                        e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.INVALID_INPUT_VALUE));
        verify(widgetMapper, never()).upsertWidget(anyLong(), anyLong(), anyString(), anyString(), anyInt());
    }
}
