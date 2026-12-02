package com.nyangmeong.pet.mapper;

import java.time.LocalDateTime;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.nyangmeong.pet.domain.InvtnTrgtPet;
import com.nyangmeong.pet.domain.JntBrupInvtn;
import com.nyangmeong.pet.domain.JntBrupInvtnSttsHstry;
import com.nyangmeong.pet.dto.CaregiverInvitationPetSummary;
import com.nyangmeong.pet.dto.CaregiverInvitationSummary;
import com.nyangmeong.pet.dto.ReceivedCaregiverInvitationSummary;

/**
 * [공동양육 초대 Mapper]
 * - JNT_BRUP_INVTN·INVTN_TRGT_PET·JNT_BRUP_INVTN_STTS_HSTRY 조회·저장 (SCR-MYP-005)
 * - 만료는 대기중 + 만료일시 경과로 계산 : 상태 코드와 기준 시각을 서비스가 넘김
 */
@Mapper
public interface CaregiverInvitationMapper {

    /**
     * 초대 단건 조회
     */
    JntBrupInvtn selectInvitation(@Param("jntBrupInvtnSn") Long jntBrupInvtnSn);

    /**
     * 반려동물이 대상인 초대 조회 (삭제 안 된 초대·대상만)
     */
    List<JntBrupInvtn> selectInvitationsByTargetPet(@Param("petSn") Long petSn);

    /**
     * 내가 보낸 초대 목록 조회
     */
    List<CaregiverInvitationSummary> selectSentList(@Param("sndrMbrSn") Long sndrMbrSn,
            @Param("pendingCd") String pendingCd, @Param("acceptedCd") String acceptedCd,
            @Param("rejectedCd") String rejectedCd, @Param("expiredCd") String expiredCd,
            @Param("now") LocalDateTime now);

    /**
     * 내가 받은 만료 전 대기 초대 목록 조회
     */
    List<ReceivedCaregiverInvitationSummary> selectReceivedList(@Param("invtnTrgtEmlHmac") String invtnTrgtEmlHmac,
            @Param("pendingCd") String pendingCd, @Param("acceptedCd") String acceptedCd,
            @Param("rejectedCd") String rejectedCd, @Param("expiredCd") String expiredCd,
            @Param("now") LocalDateTime now);

    /**
     * 초대 대상 반려동물 조회
     */
    List<CaregiverInvitationPetSummary> selectInvitationPets(@Param("jntBrupInvtnSn") Long jntBrupInvtnSn,
            @Param("pendingCd") String pendingCd, @Param("acceptedCd") String acceptedCd,
            @Param("rejectedCd") String rejectedCd, @Param("expiredCd") String expiredCd,
            @Param("now") LocalDateTime now);

    /**
     * 초대 대상 반려동물 번호 조회
     */
    List<Long> selectTargetPetSns(@Param("jntBrupInvtnSn") Long jntBrupInvtnSn);

    /**
     * 같은 이메일·반려동물의 만료 전 대기 초대 만료일시
     */
    LocalDateTime selectPendingExpryDt(@Param("invtnTrgtEmlHmac") String invtnTrgtEmlHmac,
            @Param("petSn") Long petSn, @Param("pendingCd") String pendingCd, @Param("now") LocalDateTime now);

    /**
     * 초대 등록
     */
    int insertInvitation(JntBrupInvtn invitation);

    /**
     * 초대 대상 반려동물 등록
     */
    int insertTargetPet(InvtnTrgtPet targetPet);

    /**
     * 초대 상태 이력 등록
     */
    int insertStatusHistory(JntBrupInvtnSttsHstry history);

    /**
     * 대기 초대 응답 처리
     */
    int updateResponse(@Param("jntBrupInvtnSn") Long jntBrupInvtnSn, @Param("rcvrMbrSn") Long rcvrMbrSn,
            @Param("pendingCd") String pendingCd, @Param("aftrSttsCd") String aftrSttsCd,
            @Param("actorId") String actorId);

    /**
     * 반려동물 삭제 시 초대 대상 반려동물 삭제 처리 (없으면 0)
     */
    int updateTargetPetDeleteByPetSn(Long petSn);

    /**
     * 반려동물별 수락 여부 저장
     */
    int updateTargetPetsAcceptance(@Param("jntBrupInvtnSn") Long jntBrupInvtnSn,
            @Param("acceptedPetSns") List<Long> acceptedPetSns);

    /**
     * 대기 초대 취소 (만료 전 대기 상태일 때만, 없으면 0)
     */
    int updateCancel(@Param("jntBrupInvtnSn") Long jntBrupInvtnSn, @Param("sndrMbrSn") Long sndrMbrSn,
            @Param("pendingCd") String pendingCd, @Param("canceledCd") String canceledCd,
            @Param("now") LocalDateTime now, @Param("actorId") String actorId);

    /**
     * 취소한 초대 삭제 처리 (취소 상태일 때만, 없으면 0)
     */
    int updateDelete(@Param("jntBrupInvtnSn") Long jntBrupInvtnSn, @Param("sndrMbrSn") Long sndrMbrSn,
            @Param("canceledCd") String canceledCd, @Param("actorId") String actorId);
}
