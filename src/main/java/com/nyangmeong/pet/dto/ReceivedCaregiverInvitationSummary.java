package com.nyangmeong.pet.dto;

import java.time.LocalDateTime;
import java.util.List;

import lombok.Data;

/**
 * [받은 초대 목록 항목]
 * - GET /caregiver-invitations/received, 로그인 계정 이메일로 받은 만료 전 대기중 초대
 * - AI 도구 list_received_caregiver_invitations 가 수락·거절 카드의 초대 번호를 얻는 데 쓴다
 * - sndrMbrNcnm : 보낸 사람 닉네임 (파기된 회원은 "탈퇴한 회원")
 */
@Data
public class ReceivedCaregiverInvitationSummary {
    private Long jntBrupInvtnSn;
    private String sndrMbrNcnm;
    private List<CaregiverInvitationPetSummary> pets;
    private LocalDateTime regDt;
    private LocalDateTime invtnExpryDt;
}
