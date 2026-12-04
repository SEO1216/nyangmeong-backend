package com.nyangmeong.community.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import com.nyangmeong.community.domain.LostReportDetail;

/**
 * [실종 제보 응답]
 * - 상세·등록·수정 공통
 * - 찾았어요 상태면 작성자가 아닌 회원에게 본문·연락처·사진만 null (FN-CMU-002-09, 사람 결정 2026-12-01)
 * - expryCrtrDt 는 작성자에게만 준다
 * - mbrSn : 작성자 회원 번호(댓글 「작성자」 배지)
 * - dscvAutoCmntCn : 찾았어요를 누르면 달릴 자동 댓글(운영 설정 문구에 펫 이름·조사를 맞춘 것), 작성자이고 실종일 때만
 */
public record LostReportResponse(
        Long lostTpofSn,
        Long pstSn,
        String pstTtl,
        String lostTpofSttsCd,
        LocalDateTime dscvSwtcDt,
        Long mbrSn,
        String mbrNcnm,
        Long mbrAtchFileSn,
        LocalDateTime regDt,
        String pstCn,
        String petSeCd,
        String petNm,
        Long vrtySn,
        String vrtyNm,
        String colrNm,
        String chrcCn,
        LocalDateTime lastWtnsDt,
        Long rgnSn,
        String rgnNm,
        String wtnsPlcNm,
        BigDecimal wtnsPlcLat,
        BigDecimal wtnsPlcLot,
        String cnpl,
        LocalDateTime expryCrtrDt,
        List<PostImageSummary> imgs,
        Integer inqCnt,
        Integer rcmdtnCnt,
        Boolean liked,
        Boolean owner,
        String dscvAutoCmntCn) {

    /**
     * 전체 공개 응답 (품종명은 마스터명, 없으면 직접입력명)
     */
    public static LostReportResponse of(LostReportDetail detail, String cnpl, List<PostImageSummary> imgs,
            boolean liked, boolean owner) {
        return of(detail, cnpl, imgs, liked, owner, null);
    }

    /**
     * 전체 공개 응답 + 찾았어요 자동 댓글 미리보기 문구
     */
    public static LostReportResponse of(LostReportDetail detail, String cnpl, List<PostImageSummary> imgs,
            boolean liked, boolean owner, String dscvAutoCmntCn) {
        String vrtyNm = detail.getVrtySn() != null ? detail.getVrtyNm() : detail.getVrtyDrctInptNm();
        return new LostReportResponse(detail.getLostTpofSn(), detail.getPstSn(), detail.getPstTtl(),
                detail.getLostTpofSttsCd(), detail.getDscvSwtcDt(), detail.getMbrSn(), detail.getMbrNcnm(),
                detail.getMbrAtchFileSn(), detail.getPstRegDt(),
                detail.getPstCn(), detail.getPetSeCd(), detail.getPetNm(), detail.getVrtySn(), vrtyNm,
                detail.getColrNm(), detail.getChrcCn(), detail.getLastWtnsDt(), detail.getRgnSn(),
                detail.getRgnNm(), detail.getWtnsPlcNm(), detail.getWtnsPlcLat(), detail.getWtnsPlcLot(), cnpl,
                owner ? detail.getExpryCrtrDt() : null, imgs, detail.getInqCnt(), detail.getRcmdtnCnt(), liked,
                owner, dscvAutoCmntCn);
    }

    /**
     * 찾았어요 글을 작성자가 아닌 회원이 볼 때 (본문·연락처·사진만 가림. 전단지 사진·본문에 연락처가 섞이기 쉬움)
     */
    public static LostReportResponse closed(LostReportDetail detail, boolean liked) {
        LostReportResponse full = of(detail, null, null, liked, false, null);
        return new LostReportResponse(full.lostTpofSn(), full.pstSn(), full.pstTtl(), full.lostTpofSttsCd(),
                full.dscvSwtcDt(), full.mbrSn(), full.mbrNcnm(), full.mbrAtchFileSn(), full.regDt(), null,
                full.petSeCd(), full.petNm(), full.vrtySn(), full.vrtyNm(), full.colrNm(), full.chrcCn(),
                full.lastWtnsDt(), full.rgnSn(), full.rgnNm(), full.wtnsPlcNm(), full.wtnsPlcLat(),
                full.wtnsPlcLot(), null, null, null, full.inqCnt(), full.rcmdtnCnt(), liked, false, null);
    }
}
