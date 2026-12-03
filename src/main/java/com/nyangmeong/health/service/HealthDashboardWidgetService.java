package com.nyangmeong.health.service;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.nyangmeong.global.auth.PetAuthorizer;
import com.nyangmeong.global.error.CustomException;
import com.nyangmeong.global.error.ErrorCode;
import com.nyangmeong.health.domain.HealthCodeGroup;
import com.nyangmeong.health.domain.HealthDashboardItem;
import com.nyangmeong.health.dto.HealthDashboardWidgetResponse;
import com.nyangmeong.health.dto.HealthDashboardWidgetSaveRequest;
import com.nyangmeong.health.dto.HealthDashboardWidgetSaveRequest.Widget;
import com.nyangmeong.health.dto.HealthDashboardWidgetSummary;
import com.nyangmeong.health.mapper.HealthDashboardWidgetMapper;
import com.nyangmeong.pet.dto.PetSummary;
import com.nyangmeong.pet.service.PetService;

import lombok.RequiredArgsConstructor;

/**
 * [건강기록 대시보드 고른 항목 서비스]
 * - 고른 항목·순서는 반려동물 단위(회원 × 반려동물), 튜토리얼 저장만 회원의 모든 양육 반려동물에 같은 항목으로
 * - savedYn(튜토리얼 자동 열림 기준)은 회원 단위 : 회원의 행이 하나라도 있으면 true
 */
@Service
@RequiredArgsConstructor
public class HealthDashboardWidgetService {

    private static final int SORT_STEP = 10;

    private final HealthDashboardWidgetMapper healthDashboardWidgetMapper;
    private final PetAuthorizer petAuthorizer;
    private final PetService petService;

    /**
     * 반려동물의 고른 항목 조회
     */
    @Transactional(readOnly = true)
    public HealthDashboardWidgetResponse get(Long mbrSn, Long petSn) {
        petAuthorizer.checkCaregiver(mbrSn, petSn);
        return read(mbrSn, petSn);
    }

    /**
     * 반려동물의 고른 항목 전체 저장
     */
    @Transactional
    public HealthDashboardWidgetResponse save(Long mbrSn, Long petSn, HealthDashboardWidgetSaveRequest req) {
        petAuthorizer.checkCaregiver(mbrSn, petSn);
        checkAllItems(req.widgets());
        upsertAll(mbrSn, petSn, req.widgets());
        return read(mbrSn, petSn);
    }

    /**
     * 튜토리얼 저장(추천 저장 포함) : 회원이 양육 중인 모든 반려동물에 같은 항목으로
     * - 반려동물이 없으면 아무것도 저장하지 않는다(savedYn 은 false 로 남아 다음에 튜토리얼이 다시 열림)
     */
    @Transactional
    public HealthDashboardWidgetResponse saveTutorial(Long mbrSn, HealthDashboardWidgetSaveRequest req) {
        checkAllItems(req.widgets());
        List<Long> petSns = petService.searchMyPets(mbrSn).stream().map(PetSummary::getPetSn).toList();
        for (Long petSn : petSns) {
            upsertAll(mbrSn, petSn, req.widgets());
        }
        return read(mbrSn, petSns.isEmpty() ? null : petSns.get(0));
    }

    private void upsertAll(Long mbrSn, Long petSn, List<Widget> widgets) {
        for (int i = 0; i < widgets.size(); i++) {
            Widget widget = widgets.get(i);
            healthDashboardWidgetMapper.upsertWidget(mbrSn, petSn, widget.dshbdWdgtCd(),
                    Boolean.TRUE.equals(widget.indctYn()) ? "Y" : "N", (i + 1) * SORT_STEP);
        }
    }

    /**
     * 조회 응답 : 반려동물에 저장된 행이 없으면, 튜토리얼을 마친 회원은 추천 항목 기준으로 보여 준다(행은 만들지 않음)
     */
    private HealthDashboardWidgetResponse read(Long mbrSn, Long petSn) {
        List<HealthDashboardWidgetSummary> widgets = healthDashboardWidgetMapper.selectWidgetList(mbrSn, petSn,
                HealthCodeGroup.DASHBOARD_ITEM.getCode());
        boolean savedYn = healthDashboardWidgetMapper.existsByMember(mbrSn);
        boolean petSavedYn = widgets.stream().anyMatch(HealthDashboardWidgetSummary::isSavedYn);
        if (savedYn && !petSavedYn) {
            widgets = toRecommended(widgets);
        }
        return new HealthDashboardWidgetResponse(savedYn, widgets);
    }

    /**
     * 기본 순서 목록을 추천 항목 기준으로 : 추천 항목만 표시, 추천 항목이 먼저(각 묶음은 기본 순서), 순서는 10 단위
     * - 튜토리얼 추천 저장(프론트 RECOMMENDED_IDS)과 같은 결과
     */
    private List<HealthDashboardWidgetSummary> toRecommended(List<HealthDashboardWidgetSummary> widgets) {
        List<HealthDashboardWidgetSummary> sorted = widgets.stream()
                .sorted(Comparator.comparing(widget -> !HealthDashboardItem.isRecommended(widget.getDshbdWdgtCd())))
                .toList();
        for (int i = 0; i < sorted.size(); i++) {
            HealthDashboardWidgetSummary widget = sorted.get(i);
            widget.setIndctYn(HealthDashboardItem.isRecommended(widget.getDshbdWdgtCd()));
            widget.setSortSeq((i + 1) * SORT_STEP);
        }
        return sorted;
    }

    /**
     * 13개 코드를 한 번씩 담았는지 검사(모르는·중복·빠진 코드)
     */
    private void checkAllItems(List<Widget> widgets) {
        Set<String> codes = new HashSet<>();
        for (Widget widget : widgets) {
            boolean known = HealthDashboardItem.of(widget.dshbdWdgtCd()).isPresent();
            if (!known || !codes.add(widget.dshbdWdgtCd())) {
                throw new CustomException(ErrorCode.INVALID_INPUT_VALUE);
            }
        }
        if (codes.size() != HealthDashboardItem.values().length) {
            throw new CustomException(ErrorCode.INVALID_INPUT_VALUE);
        }
    }
}
