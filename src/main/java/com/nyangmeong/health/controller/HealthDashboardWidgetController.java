package com.nyangmeong.health.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.nyangmeong.global.aitool.AiTool;
import com.nyangmeong.global.aitool.AiToolKind;
import com.nyangmeong.global.response.ApiResponse;
import com.nyangmeong.global.security.domain.LoginMember;
import com.nyangmeong.health.dto.HealthDashboardWidgetResponse;
import com.nyangmeong.health.dto.HealthDashboardWidgetSaveRequest;
import com.nyangmeong.health.service.HealthDashboardWidgetService;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/**
 * [건강기록 대시보드 고른 항목 컨트롤러]
 * - 반려동물별 고른 항목·순서 조회·저장, 튜토리얼 저장은 회원의 모든 반려동물에 한꺼번에 (docs/api/health.md)
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/api")
public class HealthDashboardWidgetController {

    private final HealthDashboardWidgetService healthDashboardWidgetService;

    @Operation(summary = "건강기록 대시보드 고른 항목 조회")
    @AiTool(name = "get_health_dashboard_widgets", domain = "health", kind = AiToolKind.READ)
    @GetMapping("/pets/{petSn}/dashboard-widgets")
    public ResponseEntity<ApiResponse<HealthDashboardWidgetResponse>> get(@AuthenticationPrincipal LoginMember me,
            @PathVariable Long petSn) {
        return ResponseEntity.ok(ApiResponse.success(healthDashboardWidgetService.get(me.id(), petSn)));
    }

    @Operation(summary = "건강기록 대시보드 고른 항목 저장")
    @PutMapping("/pets/{petSn}/dashboard-widgets")
    public ResponseEntity<ApiResponse<HealthDashboardWidgetResponse>> save(@AuthenticationPrincipal LoginMember me,
            @PathVariable Long petSn, @Valid @RequestBody HealthDashboardWidgetSaveRequest req) {
        return ResponseEntity.ok(ApiResponse.success(healthDashboardWidgetService.save(me.id(), petSn, req)));
    }

    @Operation(summary = "건강기록 대시보드 튜토리얼 저장(회원의 모든 반려동물)")
    @PutMapping("/members/me/dashboard-widgets")
    public ResponseEntity<ApiResponse<HealthDashboardWidgetResponse>> saveTutorial(
            @AuthenticationPrincipal LoginMember me, @Valid @RequestBody HealthDashboardWidgetSaveRequest req) {
        return ResponseEntity.ok(ApiResponse.success(healthDashboardWidgetService.saveTutorial(me.id(), req)));
    }
}
