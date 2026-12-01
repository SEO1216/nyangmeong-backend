package com.nyangmeong.pet.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.nyangmeong.global.notification.EventPublisher;
import com.nyangmeong.global.security.crypto.FieldCryptoService;
import com.nyangmeong.global.security.crypto.TokenHashUtil;
import com.nyangmeong.global.setting.SystemSettingService;
import com.nyangmeong.member.dto.MemberResponse;
import com.nyangmeong.member.service.MemberService;
import com.nyangmeong.pet.dto.CaregiverInvitationPetSummary;
import com.nyangmeong.pet.dto.ReceivedCaregiverInvitationSummary;
import com.nyangmeong.pet.mapper.CaregiverInvitationMapper;
import com.nyangmeong.pet.mapper.PetMapper;

/**
 * [검사 - 받은 공동양육 초대 목록]
 * - 로그인 계정 이메일 HMAC으로 만료 전 대기중 초대만 고른다 (상태·만료·삭제 조건은 매퍼 SQL)
 */
class CaregiverInvitationReceivedServiceTest {

    private static final Long RECEIVER = 2L;
    private static final String TARGET_EMAIL = "sooyoung@example.com";
    private static final String PENDING = "PETC0020";
    private static final String ACCEPTED = "PETC0021";
    private static final String REJECTED = "PETC0022";
    private static final String EXPIRED = "PETC0023";

    private final CaregiverInvitationMapper invitationMapper = mock(CaregiverInvitationMapper.class);
    private final MemberService memberService = mock(MemberService.class);
    private final FieldCryptoService crypto = mock(FieldCryptoService.class);
    private final CaregiverInvitationService service = new CaregiverInvitationService(invitationMapper,
            mock(PetMapper.class), memberService, crypto, mock(TokenHashUtil.class), mock(EventPublisher.class),
            mock(SystemSettingService.class), "http://front.test");

    @BeforeEach
    void setUp() {
        when(crypto.emailHmac(anyString())).thenAnswer(inv -> "h:" + inv.<String>getArgument(0).trim().toLowerCase());
        MemberResponse me = mock(MemberResponse.class);
        when(me.acntEml()).thenReturn(TARGET_EMAIL);
        when(memberService.getMember(RECEIVER)).thenReturn(me);
    }

    @Test
    void 로그인_이메일_HMAC과_대기중_코드로_만료_전_받은_초대를_조회해_그대로_돌려준다() {
        ReceivedCaregiverInvitationSummary row = new ReceivedCaregiverInvitationSummary();
        row.setJntBrupInvtnSn(50L);
        row.setSndrMbrNcnm("김주인");
        CaregiverInvitationPetSummary pet = new CaregiverInvitationPetSummary();
        pet.setPetSn(100L);
        pet.setPetNm("뭉치");
        pet.setInvtnSttsCd(PENDING);
        row.setPets(List.of(pet));
        when(invitationMapper.selectReceivedList(eq("h:" + TARGET_EMAIL), eq(PENDING), eq(ACCEPTED), eq(REJECTED),
                eq(EXPIRED), any())).thenReturn(List.of(row));

        LocalDateTime before = LocalDateTime.now();
        List<ReceivedCaregiverInvitationSummary> result = service.searchReceivedInvitations(RECEIVER);

        assertThat(result).containsExactly(row);
        assertThat(result.get(0).getSndrMbrNcnm()).isEqualTo("김주인");
        assertThat(result.get(0).getPets()).extracting(CaregiverInvitationPetSummary::getPetNm).containsExactly("뭉치");
        ArgumentCaptor<LocalDateTime> now = ArgumentCaptor.forClass(LocalDateTime.class);
        verify(invitationMapper).selectReceivedList(eq("h:" + TARGET_EMAIL), eq(PENDING), eq(ACCEPTED), eq(REJECTED),
                eq(EXPIRED), now.capture());
        assertThat(now.getValue()).isAfterOrEqualTo(before);
    }

    @Test
    void 받은_초대가_없으면_빈_목록이다() {
        when(invitationMapper.selectReceivedList(anyString(), anyString(), anyString(), anyString(), anyString(),
                any())).thenReturn(List.of());

        assertThat(service.searchReceivedInvitations(RECEIVER)).isEmpty();
    }
}
