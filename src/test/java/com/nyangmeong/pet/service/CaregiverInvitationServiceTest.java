package com.nyangmeong.pet.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.nyangmeong.global.auth.BrupRole;
import com.nyangmeong.global.error.CustomException;
import com.nyangmeong.global.error.ErrorCode;
import com.nyangmeong.global.notification.CertificationMailEvent;
import com.nyangmeong.global.notification.EventPublisher;
import com.nyangmeong.global.notification.NotificationEvent;
import com.nyangmeong.global.notification.NotificationHideEvent;
import com.nyangmeong.global.notification.NotificationType;
import com.nyangmeong.global.security.crypto.FieldCryptoService;
import com.nyangmeong.global.security.crypto.TokenHashUtil;
import com.nyangmeong.global.setting.SystemSetting;
import com.nyangmeong.global.setting.SystemSettingService;
import com.nyangmeong.member.domain.Member;
import com.nyangmeong.member.dto.MemberResponse;
import com.nyangmeong.member.service.MemberService;
import com.nyangmeong.pet.domain.BrupLinkSttsHstry;
import com.nyangmeong.pet.domain.BrupRel;
import com.nyangmeong.pet.domain.InvtnTrgtPet;
import com.nyangmeong.pet.domain.JntBrupInvtn;
import com.nyangmeong.pet.domain.JntBrupInvtnSttsHstry;
import com.nyangmeong.pet.domain.Pet;
import com.nyangmeong.pet.dto.CaregiverInvitationAcceptRequest;
import com.nyangmeong.pet.dto.CaregiverInvitationAcceptResult;
import com.nyangmeong.pet.dto.CaregiverInvitationCreateRequest;
import com.nyangmeong.pet.dto.CaregiverInvitationCreateResult;
import com.nyangmeong.pet.dto.CaregiverInvitationLinkedPet;
import com.nyangmeong.pet.dto.CaregiverInvitationPendingPet;
import com.nyangmeong.pet.dto.CaregiverInvitationPetSummary;
import com.nyangmeong.pet.dto.CaregiverInvitationResponse;
import com.nyangmeong.pet.dto.CaregiverInvitationSummary;
import com.nyangmeong.pet.mapper.CaregiverInvitationMapper;
import com.nyangmeong.pet.mapper.PetMapper;

/**
 * [검사 - 공동양육 초대 발송·보낸 초대·받은 초대·수락·거절]
 */
class CaregiverInvitationServiceTest {

    private static final Long SENDER = 1L;
    private static final Long RECEIVER = 2L;
    private static final Long OTHER = 3L;
    private static final Long INVITATION = 50L;
    private static final Long PET_A = 100L;
    private static final Long PET_B = 101L;
    private static final String SENDER_EMAIL = "owner@example.com";
    private static final String TARGET_EMAIL = "sooyoung@example.com";
    private static final String OTHER_EMAIL = "other@example.com";
    private static final String PENDING = "PETC0020";
    private static final String ACCEPTED = "PETC0021";
    private static final String REJECTED = "PETC0022";
    private static final String EXPIRED = "PETC0023";
    private static final String CANCELED = "PETC0035";
    private static final String PRIMARY = "PETC0018";
    private static final String CO_PARENT = "PETC0019";
    private static final String LINK_ACCEPTED = "PETC0024";

    private final CaregiverInvitationMapper invitationMapper = mock(CaregiverInvitationMapper.class);
    private final PetMapper petMapper = mock(PetMapper.class);
    private final MemberService memberService = mock(MemberService.class);
    private final FieldCryptoService crypto = mock(FieldCryptoService.class);
    private final TokenHashUtil tokenHashUtil = mock(TokenHashUtil.class);
    private final EventPublisher eventPublisher = mock(EventPublisher.class);
    private final SystemSettingService settingService = mock(SystemSettingService.class);
    private final SystemSetting setting = new SystemSetting();
    private final CaregiverInvitationService service = new CaregiverInvitationService(invitationMapper, petMapper,
            memberService, crypto, tokenHashUtil, eventPublisher, settingService, "http://front.test");

    @BeforeEach
    void setUp() {
        when(settingService.get()).thenReturn(setting);
        when(crypto.normalizeEmail(anyString())).thenAnswer(inv -> inv.<String>getArgument(0).trim().toLowerCase());
        when(crypto.emailHmac(anyString())).thenAnswer(inv -> "h:" + inv.<String>getArgument(0).trim().toLowerCase());
        when(crypto.encrypt(anyString())).thenAnswer(inv -> "enc:" + inv.getArgument(0));
        when(crypto.decrypt(anyString())).thenAnswer(inv -> inv.<String>getArgument(0).substring(4));
        when(tokenHashUtil.hash(anyString())).thenReturn("token-hash");

        when(memberService.getMember(SENDER)).thenReturn(member(SENDER_EMAIL, "김주인"));
        when(memberService.getMember(RECEIVER)).thenReturn(member(TARGET_EMAIL, "수영"));
        when(memberService.getMember(OTHER)).thenReturn(member(OTHER_EMAIL, "다른사람"));

        when(petMapper.selectPet(PET_A)).thenReturn(pet(PET_A, "뭉치"));
        when(petMapper.selectPet(PET_B)).thenReturn(pet(PET_B, "나비"));
        when(petMapper.selectBrupRel(SENDER, PET_A)).thenReturn(rel(PET_A, SENDER, PRIMARY));
        when(petMapper.selectBrupRel(SENDER, PET_B)).thenReturn(rel(PET_B, SENDER, PRIMARY));
        when(petMapper.countLinkedCaregivers(anyLong(), eq(CO_PARENT))).thenReturn(2);

        doAnswer(inv -> {
            inv.<JntBrupInvtn>getArgument(0).setJntBrupInvtnSn(INVITATION);
            return 1;
        }).when(invitationMapper).insertInvitation(any());
        when(invitationMapper.updateResponse(eq(INVITATION), anyLong(), eq(PENDING), anyString(), anyString()))
                .thenReturn(1);
        when(invitationMapper.selectTargetPetSns(INVITATION)).thenReturn(List.of(PET_A, PET_B));
    }

    @Test
    void 가입_회원에게_보낸_초대는_초대와_대상_반려동물_이력을_저장하고_인앱_알림을_발행한다() {
        when(memberService.findForLogin("h:" + TARGET_EMAIL)).thenReturn(memberVo(RECEIVER));
        when(invitationMapper.selectInvitationPets(eq(INVITATION), eq(PENDING), eq(ACCEPTED), eq(REJECTED),
                eq(EXPIRED), any())).thenReturn(List.of(petSummary(PET_A, "뭉치", PENDING)));

        CaregiverInvitationCreateResult result = service.createInvitation(SENDER,
                new CaregiverInvitationCreateRequest(" Sooyoung@Example.com ", List.of(PET_A, PET_B)));

        assertThat(result.succeeded()).isTrue();
        ArgumentCaptor<JntBrupInvtn> invitation = ArgumentCaptor.forClass(JntBrupInvtn.class);
        verify(invitationMapper).insertInvitation(invitation.capture());
        JntBrupInvtn saved = invitation.getValue();
        assertThat(saved.getSndrMbrSn()).isEqualTo(SENDER);
        assertThat(saved.getRcvrMbrSn()).isEqualTo(RECEIVER);
        assertThat(saved.getInvtnSttsCd()).isEqualTo(PENDING);
        assertThat(saved.getInvtnTrgtEmlEnc()).isEqualTo("enc:" + TARGET_EMAIL);
        assertThat(saved.getInvtnTrgtEmlHmac()).isEqualTo("h:" + TARGET_EMAIL);
        assertThat(saved.getInvtnExpryDt()).isEqualTo(saved.getRegDt().plusDays(7));
        assertThat(saved.getInvtnTknHash()).isEqualTo("token-hash");

        ArgumentCaptor<InvtnTrgtPet> targets = ArgumentCaptor.forClass(InvtnTrgtPet.class);
        verify(invitationMapper, times(2)).insertTargetPet(targets.capture());
        assertThat(targets.getAllValues()).extracting(InvtnTrgtPet::getPetSn).containsExactly(PET_A, PET_B);
        assertThat(targets.getAllValues()).extracting(InvtnTrgtPet::getJntBrupInvtnSn)
                .containsOnly(INVITATION);

        ArgumentCaptor<JntBrupInvtnSttsHstry> history = ArgumentCaptor.forClass(JntBrupInvtnSttsHstry.class);
        verify(invitationMapper).insertStatusHistory(history.capture());
        assertThat(history.getValue().getBfrSttsCd()).isNull();
        assertThat(history.getValue().getAftrSttsCd()).isEqualTo(PENDING);

        ArgumentCaptor<NotificationEvent> event = ArgumentCaptor.forClass(NotificationEvent.class);
        verify(eventPublisher).publish(event.capture());
        assertThat(event.getValue().mbrSn()).isEqualTo(RECEIVER);
        assertThat(event.getValue().type()).isEqualTo(NotificationType.CO_PARENTING);
        assertThat(event.getValue().notiTtl()).isEqualTo("뭉치, 나비의 공동양육자가 되어주세요");
        assertThat(event.getValue().mvmnPath()).isEqualTo("/mypage/invitations/50");
        verify(eventPublisher, never()).publish(any(CertificationMailEvent.class));

        CaregiverInvitationResponse response = result.response();
        assertThat(response.jntBrupInvtnSn()).isEqualTo(INVITATION);
        assertThat(response.invtnTrgtEmlMask()).isEqualTo("s***@example.com");
        assertThat(response.pets()).hasSize(1);
    }

    @Test
    void 미가입_이메일에는_초대_링크가_든_메일을_발행한다() {
        service.createInvitation(SENDER, new CaregiverInvitationCreateRequest(TARGET_EMAIL, List.of(PET_A)));

        ArgumentCaptor<JntBrupInvtn> invitation = ArgumentCaptor.forClass(JntBrupInvtn.class);
        verify(invitationMapper).insertInvitation(invitation.capture());
        assertThat(invitation.getValue().getRcvrMbrSn()).isNull();

        ArgumentCaptor<CertificationMailEvent> mail = ArgumentCaptor.forClass(CertificationMailEvent.class);
        verify(eventPublisher).publish(mail.capture());
        assertThat(mail.getValue().to()).isEqualTo(TARGET_EMAIL);
        assertThat(mail.getValue().mailCn()).contains("http://front.test/mypage/invitations/50");
        verify(eventPublisher, never()).publish(any(NotificationEvent.class));
    }

    @Test
    void 같은_반려동물을_두_번_보내도_대상은_한_번만_저장한다() {
        service.createInvitation(SENDER, new CaregiverInvitationCreateRequest(TARGET_EMAIL, List.of(PET_A, PET_A)));

        verify(invitationMapper, times(1)).insertTargetPet(any());
    }

    @Test
    void 주양육자가_아닌_반려동물은_초대할_수_없다() {
        when(petMapper.selectBrupRel(SENDER, PET_B)).thenReturn(rel(PET_B, SENDER, CO_PARENT));

        assertThatThrownBy(() -> service.createInvitation(SENDER,
                new CaregiverInvitationCreateRequest(TARGET_EMAIL, List.of(PET_A, PET_B))))
                .isInstanceOf(CustomException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.PET_PRIMARY_ONLY);
        verify(invitationMapper, never()).insertInvitation(any());
    }

    @Test
    void 내_이메일로는_초대할_수_없다() {
        assertThatThrownBy(() -> service.createInvitation(SENDER,
                new CaregiverInvitationCreateRequest("OWNER@example.com", List.of(PET_A))))
                .isInstanceOf(CustomException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.CAREGIVER_INVITATION_SELF);
        verify(invitationMapper, never()).insertInvitation(any());
    }

    @Test
    void 이미_연동된_회원이면_반려동물명을_담아_실패를_돌려준다() {
        when(memberService.findForLogin("h:" + TARGET_EMAIL)).thenReturn(memberVo(RECEIVER));
        when(petMapper.selectBrupRel(RECEIVER, PET_B)).thenReturn(rel(PET_B, RECEIVER, CO_PARENT));

        CaregiverInvitationCreateResult result = service.createInvitation(SENDER,
                new CaregiverInvitationCreateRequest(TARGET_EMAIL, List.of(PET_A, PET_B)));

        assertThat(result.error()).isEqualTo(ErrorCode.CAREGIVER_ALREADY_LINKED);
        assertThat(result.conflict().linkedPets()).containsExactly(new CaregiverInvitationLinkedPet(PET_B, "나비"));
        assertThat(result.conflict().pendingPets()).isEmpty();
        verify(invitationMapper, never()).insertInvitation(any());
        verify(eventPublisher, never()).publish(any(NotificationEvent.class));
    }

    @Test
    void 같은_반려동물로_대기_중인_초대가_있으면_만료일시를_담아_실패를_돌려준다() {
        LocalDateTime expiry = LocalDateTime.of(2026, 11, 3, 10, 0);
        when(invitationMapper.selectPendingExpryDt(eq("h:" + TARGET_EMAIL), eq(PET_A), eq(PENDING), any()))
                .thenReturn(expiry);

        CaregiverInvitationCreateResult result = service.createInvitation(SENDER,
                new CaregiverInvitationCreateRequest(TARGET_EMAIL, List.of(PET_A)));

        assertThat(result.error()).isEqualTo(ErrorCode.CAREGIVER_INVITATION_DUPLICATED);
        assertThat(result.conflict().linkedPets()).isEmpty();
        assertThat(result.conflict().pendingPets())
                .containsExactly(new CaregiverInvitationPendingPet(PET_A, "뭉치", expiry));
        verify(invitationMapper, never()).insertInvitation(any());
    }

    @Test
    void 대기_중인_초대가_여러_마리면_모두_모아_돌려준다() {
        LocalDateTime expiryA = LocalDateTime.of(2026, 11, 3, 10, 0);
        LocalDateTime expiryB = LocalDateTime.of(2026, 11, 4, 9, 0);
        when(invitationMapper.selectPendingExpryDt(eq("h:" + TARGET_EMAIL), eq(PET_A), eq(PENDING), any()))
                .thenReturn(expiryA);
        when(invitationMapper.selectPendingExpryDt(eq("h:" + TARGET_EMAIL), eq(PET_B), eq(PENDING), any()))
                .thenReturn(expiryB);

        CaregiverInvitationCreateResult result = service.createInvitation(SENDER,
                new CaregiverInvitationCreateRequest(TARGET_EMAIL, List.of(PET_A, PET_B)));

        assertThat(result.error()).isEqualTo(ErrorCode.CAREGIVER_INVITATION_DUPLICATED);
        assertThat(result.conflict().pendingPets()).containsExactly(
                new CaregiverInvitationPendingPet(PET_A, "뭉치", expiryA),
                new CaregiverInvitationPendingPet(PET_B, "나비", expiryB));
        verify(invitationMapper, never()).insertInvitation(any());
    }

    @Test
    void 이미_가족과_대기_초대가_섞이면_둘_다_모으고_이미_가족_코드를_준다() {
        LocalDateTime expiry = LocalDateTime.of(2026, 11, 3, 10, 0);
        when(memberService.findForLogin("h:" + TARGET_EMAIL)).thenReturn(memberVo(RECEIVER));
        when(petMapper.selectBrupRel(RECEIVER, PET_B)).thenReturn(rel(PET_B, RECEIVER, CO_PARENT));
        when(invitationMapper.selectPendingExpryDt(eq("h:" + TARGET_EMAIL), eq(PET_A), eq(PENDING), any()))
                .thenReturn(expiry);

        CaregiverInvitationCreateResult result = service.createInvitation(SENDER,
                new CaregiverInvitationCreateRequest(TARGET_EMAIL, List.of(PET_A, PET_B)));

        assertThat(result.error()).isEqualTo(ErrorCode.CAREGIVER_ALREADY_LINKED);
        assertThat(result.conflict().linkedPets()).containsExactly(new CaregiverInvitationLinkedPet(PET_B, "나비"));
        assertThat(result.conflict().pendingPets())
                .containsExactly(new CaregiverInvitationPendingPet(PET_A, "뭉치", expiry));
        verify(invitationMapper, never()).insertInvitation(any());
        verify(invitationMapper, never()).insertTargetPet(any());
        verify(eventPublisher, never()).publish(any(NotificationEvent.class));
    }

    @Test
    void 초대_유효_일수가_설정값_3이면_만료일은_지금_더하기_3일이다() {
        setting.setInvtnVldDayCnt(3L);
        when(memberService.findForLogin("h:" + TARGET_EMAIL)).thenReturn(memberVo(RECEIVER));

        service.createInvitation(SENDER, new CaregiverInvitationCreateRequest(TARGET_EMAIL, List.of(PET_A)));

        ArgumentCaptor<JntBrupInvtn> invitation = ArgumentCaptor.forClass(JntBrupInvtn.class);
        verify(invitationMapper).insertInvitation(invitation.capture());
        assertThat(invitation.getValue().getInvtnExpryDt())
                .isEqualTo(invitation.getValue().getRegDt().plusDays(3));
    }

    @Test
    void 공동양육_최대_인원이_설정값_2이면_2명인_반려동물은_거절되고_문구에_2명이_나온다() {
        setting.setJntBrupMaxNope(2L);
        when(petMapper.countLinkedCaregivers(PET_A, CO_PARENT)).thenReturn(2);

        assertThatThrownBy(() -> service.createInvitation(SENDER,
                new CaregiverInvitationCreateRequest(TARGET_EMAIL, List.of(PET_A))))
                .isInstanceOfSatisfying(CustomException.class, e -> {
                    assertThat(e.getErrorCode()).isEqualTo(ErrorCode.CAREGIVER_LIMIT_EXCEEDED);
                    assertThat(e.getMessage()).contains("2명").doesNotContain("%");
                });
        verify(invitationMapper, never()).insertInvitation(any());
    }

    @Test
    void 공동양육_최대_인원이_설정값_2이면_1명인_반려동물은_초대된다() {
        setting.setJntBrupMaxNope(2L);
        when(petMapper.countLinkedCaregivers(PET_A, CO_PARENT)).thenReturn(1);

        CaregiverInvitationCreateResult result = service.createInvitation(SENDER,
                new CaregiverInvitationCreateRequest(TARGET_EMAIL, List.of(PET_A)));

        assertThat(result.succeeded()).isTrue();
    }

    @Test
    void 받는_사람의_반려동물_수가_한도를_넘어도_초대_보내기는_막히지_않는다() {
        when(memberService.findForLogin("h:" + TARGET_EMAIL)).thenReturn(memberVo(RECEIVER));
        when(petMapper.countLinkedPets(RECEIVER)).thenReturn(12);

        CaregiverInvitationCreateResult result = service.createInvitation(SENDER,
                new CaregiverInvitationCreateRequest(TARGET_EMAIL, List.of(PET_A)));

        assertThat(result.succeeded()).isTrue();
        verify(petMapper, never()).countLinkedPets(RECEIVER);
    }

    @Test
    void 공동양육자가_5명인_반려동물은_초대할_수_없다() {
        when(petMapper.countLinkedCaregivers(PET_A, CO_PARENT)).thenReturn(5);

        assertThatThrownBy(() -> service.createInvitation(SENDER,
                new CaregiverInvitationCreateRequest(TARGET_EMAIL, List.of(PET_A))))
                .isInstanceOf(CustomException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.CAREGIVER_LIMIT_EXCEEDED);
        verify(invitationMapper, never()).insertInvitation(any());
    }

    @Test
    void 보낸_초대_목록은_상태_코드를_넘기고_이메일을_복호화한다() {
        CaregiverInvitationSummary row = new CaregiverInvitationSummary();
        row.setJntBrupInvtnSn(INVITATION);
        row.setInvtnTrgtEml("enc:" + TARGET_EMAIL);
        when(invitationMapper.selectSentList(eq(SENDER), eq(PENDING), eq(ACCEPTED), eq(REJECTED), eq(EXPIRED),
                any())).thenReturn(List.of(row));

        List<CaregiverInvitationSummary> result = service.searchSentInvitations(SENDER);

        assertThat(result).singleElement().extracting(CaregiverInvitationSummary::getInvtnTrgtEml)
                .isEqualTo(TARGET_EMAIL);
    }

    @Test
    void 초대받은_계정은_대기_초대의_초대한_사람과_반려동물을_본다() {
        when(invitationMapper.selectInvitation(INVITATION)).thenReturn(invitation(PENDING, 3));
        when(invitationMapper.selectInvitationPets(eq(INVITATION), eq(PENDING), eq(ACCEPTED), eq(REJECTED),
                eq(EXPIRED), any())).thenReturn(List.of(petSummary(PET_A, "뭉치", PENDING),
                        petSummary(PET_B, "나비", PENDING)));

        CaregiverInvitationResponse response = service.getInvitation(RECEIVER, INVITATION);

        assertThat(response.invtnSttsCd()).isEqualTo(PENDING);
        assertThat(response.emailMatched()).isTrue();
        assertThat(response.sndrMbrNcnm()).isEqualTo("김주인");
        assertThat(response.pets()).extracting(CaregiverInvitationPetSummary::getPetNm).containsExactly("뭉치", "나비");
    }

    @Test
    void 대기_중_초대의_받는_사람은_그_반려동물의_받는_사람이다() {
        when(invitationMapper.selectInvitationsByTargetPet(PET_A)).thenReturn(List.of(invitation(PENDING, 3)));

        assertThat(service.isPendingInvitationRecipient(RECEIVER, PET_A)).isTrue();
    }

    @Test
    void 이메일이_다른_계정은_받는_사람이_아니다() {
        when(invitationMapper.selectInvitationsByTargetPet(PET_A)).thenReturn(List.of(invitation(PENDING, 3)));

        assertThat(service.isPendingInvitationRecipient(OTHER, PET_A)).isFalse();
    }

    @Test
    void 수락_거절_취소_만료된_초대는_받는_사람으로_보지_않는다() {
        when(invitationMapper.selectInvitationsByTargetPet(PET_A)).thenReturn(List.of(invitation(ACCEPTED, 3),
                invitation(REJECTED, 3), invitation(CANCELED, 3), invitation(PENDING, -1)));

        assertThat(service.isPendingInvitationRecipient(RECEIVER, PET_A)).isFalse();
    }

    @Test
    void 초대에_없는_반려동물이면_받는_사람이_아니다() {
        when(invitationMapper.selectInvitationsByTargetPet(PET_B)).thenReturn(List.of());

        assertThat(service.isPendingInvitationRecipient(RECEIVER, PET_B)).isFalse();
    }

    @Test
    void 다른_계정은_가린_이메일만_보고_반려동물과_초대한_사람은_못_본다() {
        when(invitationMapper.selectInvitation(INVITATION)).thenReturn(invitation(PENDING, 3));

        CaregiverInvitationResponse response = service.getInvitation(OTHER, INVITATION);

        assertThat(response.emailMatched()).isFalse();
        assertThat(response.invtnTrgtEmlMask()).isEqualTo("s***@example.com");
        assertThat(response.pets()).isNull();
        assertThat(response.sndrMbrNcnm()).isNull();
        verify(invitationMapper, never()).selectInvitationPets(anyLong(), any(), any(), any(), any(), any());
    }

    @Test
    void 만료일시가_지난_대기_초대는_초대받은_계정에도_만료로_보이고_반려동물이_없다() {
        when(invitationMapper.selectInvitation(INVITATION)).thenReturn(invitation(PENDING, -1));

        CaregiverInvitationResponse response = service.getInvitation(RECEIVER, INVITATION);

        assertThat(response.invtnSttsCd()).isEqualTo(EXPIRED);
        assertThat(response.pets()).isNull();
        assertThat(response.sndrMbrNcnm()).isNull();
    }

    @Test
    void 이미_처리된_초대는_상태만_보인다() {
        when(invitationMapper.selectInvitation(INVITATION)).thenReturn(invitation(REJECTED, 3));

        CaregiverInvitationResponse response = service.getInvitation(RECEIVER, INVITATION);

        assertThat(response.invtnSttsCd()).isEqualTo(REJECTED);
        assertThat(response.pets()).isNull();
    }

    @Test
    void 없는_초대는_404() {
        assertThatThrownBy(() -> service.getInvitation(RECEIVER, 999L))
                .isInstanceOf(CustomException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.CAREGIVER_INVITATION_NOT_FOUND);
    }

    @Test
    void 수락은_고른_반려동물만_연동하고_나머지는_거절로_남긴다() {
        when(invitationMapper.selectInvitation(INVITATION)).thenReturn(invitation(PENDING, 3));
        doAnswer(inv -> {
            inv.<BrupRel>getArgument(0).setBrupRelSn(700L);
            return 1;
        }).when(petMapper).insertBrupRel(any());

        service.acceptInvitation(RECEIVER, INVITATION, new CaregiverInvitationAcceptRequest(List.of(PET_A)));

        verify(invitationMapper).updateResponse(INVITATION, RECEIVER, PENDING, ACCEPTED, "2");
        verify(invitationMapper).updateTargetPetsAcceptance(INVITATION, List.of(PET_A));

        ArgumentCaptor<BrupRel> rel = ArgumentCaptor.forClass(BrupRel.class);
        verify(petMapper).insertBrupRel(rel.capture());
        assertThat(rel.getValue().getPetSn()).isEqualTo(PET_A);
        assertThat(rel.getValue().getMbrSn()).isEqualTo(RECEIVER);
        assertThat(rel.getValue().getBrupRoleCd()).isEqualTo(CO_PARENT);
        assertThat(rel.getValue().getRprsPetYn()).isEqualTo("N");

        ArgumentCaptor<BrupLinkSttsHstry> link = ArgumentCaptor.forClass(BrupLinkSttsHstry.class);
        verify(petMapper).insertLinkHistory(link.capture());
        assertThat(link.getValue().getBrupRelSn()).isEqualTo(700L);
        assertThat(link.getValue().getMbrSn()).isEqualTo(RECEIVER);
        assertThat(link.getValue().getLinkChgTypeCd()).isEqualTo(LINK_ACCEPTED);

        ArgumentCaptor<JntBrupInvtnSttsHstry> history = ArgumentCaptor.forClass(JntBrupInvtnSttsHstry.class);
        verify(invitationMapper).insertStatusHistory(history.capture());
        assertThat(history.getValue().getBfrSttsCd()).isEqualTo(PENDING);
        assertThat(history.getValue().getAftrSttsCd()).isEqualTo(ACCEPTED);
    }

    @Test
    void 반려동물_최대_수가_설정값_5이면_합계_4에_2마리를_고르면_막히고_문구에_5마리가_나온다() {
        setting.setPetMaxCnt(5L);
        when(invitationMapper.selectInvitation(INVITATION)).thenReturn(invitation(PENDING, 3));
        when(petMapper.countLinkedPets(RECEIVER)).thenReturn(4);

        CaregiverInvitationAcceptResult result = service.acceptInvitation(RECEIVER, INVITATION,
                new CaregiverInvitationAcceptRequest(List.of(PET_A, PET_B)));

        assertThat(result.error()).isEqualTo(ErrorCode.PET_LIMIT_EXCEEDED);
        assertThat(result.message()).contains("5마리").doesNotContain("%");
        assertThat(result.limit().remainingPetCount()).isEqualTo(1);
        verify(invitationMapper, never()).updateResponse(anyLong(), anyLong(), any(), any(), any());
        verify(petMapper, never()).insertBrupRel(any());
    }

    @Test
    void 반려동물_최대_수가_설정값_5이면_합계_3에_2마리를_고르면_수락된다() {
        setting.setPetMaxCnt(5L);
        when(invitationMapper.selectInvitation(INVITATION)).thenReturn(invitation(PENDING, 3));
        when(petMapper.countLinkedPets(RECEIVER)).thenReturn(3);

        CaregiverInvitationAcceptResult result = service.acceptInvitation(RECEIVER, INVITATION,
                new CaregiverInvitationAcceptRequest(List.of(PET_A, PET_B)));

        assertThat(result.succeeded()).isTrue();
        verify(petMapper, times(2)).insertBrupRel(any());
    }

    @Test
    void 합계와_고른_수가_10이면_수락된다() {
        when(invitationMapper.selectInvitation(INVITATION)).thenReturn(invitation(PENDING, 3));
        when(petMapper.countLinkedPets(RECEIVER)).thenReturn(8);

        CaregiverInvitationAcceptResult result = service.acceptInvitation(RECEIVER, INVITATION,
                new CaregiverInvitationAcceptRequest(List.of(PET_A, PET_B)));

        assertThat(result.succeeded()).isTrue();
        verify(petMapper, times(2)).insertBrupRel(any());
    }

    @Test
    void 합계와_고른_수가_10을_넘으면_아무것도_연동하지_않고_남은_자리를_돌려준다() {
        when(invitationMapper.selectInvitation(INVITATION)).thenReturn(invitation(PENDING, 3));
        when(petMapper.countLinkedPets(RECEIVER)).thenReturn(9);

        CaregiverInvitationAcceptResult result = service.acceptInvitation(RECEIVER, INVITATION,
                new CaregiverInvitationAcceptRequest(List.of(PET_A, PET_B)));

        assertThat(result.succeeded()).isFalse();
        assertThat(result.error()).isEqualTo(ErrorCode.PET_LIMIT_EXCEEDED);
        assertThat(result.limit().remainingPetCount()).isEqualTo(1);
        verify(invitationMapper, never()).updateResponse(anyLong(), anyLong(), any(), any(), any());
        verify(invitationMapper, never()).updateTargetPetsAcceptance(anyLong(), any());
        verify(invitationMapper, never()).insertStatusHistory(any());
        verify(petMapper, never()).insertBrupRel(any());
        verify(petMapper, never()).insertLinkHistory(any());
    }

    @Test
    void 이미_10마리를_넘은_회원의_수락은_남은_자리_0으로_막힌다() {
        when(invitationMapper.selectInvitation(INVITATION)).thenReturn(invitation(PENDING, 3));
        when(petMapper.countLinkedPets(RECEIVER)).thenReturn(12);

        CaregiverInvitationAcceptResult result = service.acceptInvitation(RECEIVER, INVITATION,
                new CaregiverInvitationAcceptRequest(List.of(PET_A)));

        assertThat(result.error()).isEqualTo(ErrorCode.PET_LIMIT_EXCEEDED);
        assertThat(result.message()).contains("10마리").doesNotContain("%");
        assertThat(result.limit().remainingPetCount()).isZero();
        verify(invitationMapper, never()).updateResponse(anyLong(), anyLong(), any(), any(), any());
        verify(petMapper, never()).insertBrupRel(any());
    }

    @Test
    void 같은_반려동물을_중복해서_골라도_한_마리로_센다() {
        when(invitationMapper.selectInvitation(INVITATION)).thenReturn(invitation(PENDING, 3));
        when(petMapper.countLinkedPets(RECEIVER)).thenReturn(9);

        CaregiverInvitationAcceptResult result = service.acceptInvitation(RECEIVER, INVITATION,
                new CaregiverInvitationAcceptRequest(List.of(PET_A, PET_A)));

        assertThat(result.succeeded()).isTrue();
    }

    @Test
    void 수락은_회원_행을_잠근_뒤_센다() {
        when(invitationMapper.selectInvitation(INVITATION)).thenReturn(invitation(PENDING, 3));

        service.acceptInvitation(RECEIVER, INVITATION, new CaregiverInvitationAcceptRequest(List.of(PET_A)));

        org.mockito.InOrder order = org.mockito.Mockito.inOrder(petMapper);
        order.verify(petMapper).lockMemberForPetLimit(RECEIVER);
        order.verify(petMapper).countLinkedPets(RECEIVER);
        order.verify(petMapper).insertBrupRel(any());
    }

    @Test
    void 대기_초대_상세는_남은_자리_수를_내린다() {
        when(invitationMapper.selectInvitation(INVITATION)).thenReturn(invitation(PENDING, 3));
        when(petMapper.countLinkedPets(RECEIVER)).thenReturn(7);

        assertThat(service.getInvitation(RECEIVER, INVITATION).remainingPetCount()).isEqualTo(3);
    }

    @Test
    void 반려동물_최대_수가_설정값_5이면_상세_남은_자리는_5에서_합계를_뺀_수다() {
        setting.setPetMaxCnt(5L);
        when(invitationMapper.selectInvitation(INVITATION)).thenReturn(invitation(PENDING, 3));
        when(petMapper.countLinkedPets(RECEIVER)).thenReturn(3);
        assertThat(service.getInvitation(RECEIVER, INVITATION).remainingPetCount()).isEqualTo(2);

        when(petMapper.countLinkedPets(RECEIVER)).thenReturn(7);
        assertThat(service.getInvitation(RECEIVER, INVITATION).remainingPetCount()).isZero();
    }

    @Test
    void 이미_10마리를_넘은_회원의_상세_남은_자리는_음수가_아니라_0이다() {
        when(invitationMapper.selectInvitation(INVITATION)).thenReturn(invitation(PENDING, 3));
        when(petMapper.countLinkedPets(RECEIVER)).thenReturn(12);

        assertThat(service.getInvitation(RECEIVER, INVITATION).remainingPetCount()).isZero();
    }

    @Test
    void 이메일이_다르거나_대기가_아닌_초대_상세에는_남은_자리가_없다() {
        when(invitationMapper.selectInvitation(INVITATION)).thenReturn(invitation(PENDING, 3));
        assertThat(service.getInvitation(OTHER, INVITATION).remainingPetCount()).isNull();

        when(invitationMapper.selectInvitation(INVITATION)).thenReturn(invitation(REJECTED, 3));
        assertThat(service.getInvitation(RECEIVER, INVITATION).remainingPetCount()).isNull();
    }

    @Test
    void 해제했던_반려동물을_다시_수락하면_기존_양육관계를_되살린다() {
        when(invitationMapper.selectInvitation(INVITATION)).thenReturn(invitation(PENDING, 3));
        BrupRel unlinked = rel(PET_A, RECEIVER, CO_PARENT);
        unlinked.setBrupRelSn(600L);
        unlinked.setUseYn("N");
        when(petMapper.selectBrupRelIncludingUnlinked(RECEIVER, PET_A)).thenReturn(unlinked);

        service.acceptInvitation(RECEIVER, INVITATION, new CaregiverInvitationAcceptRequest(List.of(PET_A)));

        verify(petMapper).updateBrupRelRelink(600L, CO_PARENT, "2");
        verify(petMapper, never()).insertBrupRel(any());
        ArgumentCaptor<BrupLinkSttsHstry> link = ArgumentCaptor.forClass(BrupLinkSttsHstry.class);
        verify(petMapper).insertLinkHistory(link.capture());
        assertThat(link.getValue().getBrupRelSn()).isEqualTo(600L);
    }

    @Test
    void 이미_처리된_초대는_수락할_수_없다() {
        when(invitationMapper.selectInvitation(INVITATION)).thenReturn(invitation(ACCEPTED, 3));

        assertThatThrownBy(() -> service.acceptInvitation(RECEIVER, INVITATION,
                new CaregiverInvitationAcceptRequest(List.of(PET_A))))
                .isInstanceOf(CustomException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.CAREGIVER_INVITATION_ALREADY_PROCESSED);
        verify(invitationMapper, never()).updateResponse(anyLong(), anyLong(), any(), any(), any());
    }

    @Test
    void 만료일시가_지난_초대는_수락할_수_없다() {
        when(invitationMapper.selectInvitation(INVITATION)).thenReturn(invitation(PENDING, -1));

        assertThatThrownBy(() -> service.acceptInvitation(RECEIVER, INVITATION,
                new CaregiverInvitationAcceptRequest(List.of(PET_A))))
                .isInstanceOf(CustomException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.CAREGIVER_INVITATION_EXPIRED);
        verify(petMapper, never()).insertBrupRel(any());
    }

    @Test
    void 초대_이메일과_다른_계정은_수락할_수_없다() {
        when(invitationMapper.selectInvitation(INVITATION)).thenReturn(invitation(PENDING, 3));

        assertThatThrownBy(() -> service.acceptInvitation(OTHER, INVITATION,
                new CaregiverInvitationAcceptRequest(List.of(PET_A))))
                .isInstanceOf(CustomException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.CAREGIVER_INVITATION_EMAIL_MISMATCH);
        verify(invitationMapper, never()).updateResponse(anyLong(), anyLong(), any(), any(), any());
    }

    @Test
    void 초대에_없는_반려동물은_수락할_수_없다() {
        when(invitationMapper.selectInvitation(INVITATION)).thenReturn(invitation(PENDING, 3));

        assertThatThrownBy(() -> service.acceptInvitation(RECEIVER, INVITATION,
                new CaregiverInvitationAcceptRequest(List.of(PET_A, 999L))))
                .isInstanceOf(CustomException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.INVALID_INPUT_VALUE);
        verify(invitationMapper, never()).updateResponse(anyLong(), anyLong(), any(), any(), any());
    }

    @Test
    void 수락할_때_공동양육자가_5명이면_막는다() {
        when(invitationMapper.selectInvitation(INVITATION)).thenReturn(invitation(PENDING, 3));
        when(petMapper.countLinkedCaregivers(PET_A, CO_PARENT)).thenReturn(5);

        assertThatThrownBy(() -> service.acceptInvitation(RECEIVER, INVITATION,
                new CaregiverInvitationAcceptRequest(List.of(PET_A))))
                .isInstanceOfSatisfying(CustomException.class, e -> {
                    assertThat(e.getErrorCode()).isEqualTo(ErrorCode.CAREGIVER_LIMIT_EXCEEDED);
                    assertThat(e.getMessage()).contains("5명").doesNotContain("%");
                });
        verify(petMapper, never()).insertBrupRel(any());
    }

    @Test
    void 동시에_먼저_응답한_쪽이_있으면_409() {
        when(invitationMapper.selectInvitation(INVITATION)).thenReturn(invitation(PENDING, 3));
        when(invitationMapper.updateResponse(INVITATION, RECEIVER, PENDING, ACCEPTED, "2")).thenReturn(0);

        assertThatThrownBy(() -> service.acceptInvitation(RECEIVER, INVITATION,
                new CaregiverInvitationAcceptRequest(List.of(PET_A))))
                .isInstanceOf(CustomException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.CAREGIVER_INVITATION_ALREADY_PROCESSED);
        verify(petMapper, never()).insertBrupRel(any());
    }

    @Test
    void 거절은_초대의_반려동물_전체를_거절로_남긴다() {
        when(invitationMapper.selectInvitation(INVITATION)).thenReturn(invitation(PENDING, 3));

        service.rejectInvitation(RECEIVER, INVITATION);

        verify(invitationMapper).updateResponse(INVITATION, RECEIVER, PENDING, REJECTED, "2");
        verify(invitationMapper).updateTargetPetsAcceptance(INVITATION, List.of());
        ArgumentCaptor<JntBrupInvtnSttsHstry> history = ArgumentCaptor.forClass(JntBrupInvtnSttsHstry.class);
        verify(invitationMapper).insertStatusHistory(history.capture());
        assertThat(history.getValue().getAftrSttsCd()).isEqualTo(REJECTED);
        verify(petMapper, never()).insertBrupRel(any());
    }

    @Test
    void 거절한_초대는_다시_거절하거나_수락할_수_없다() {
        when(invitationMapper.selectInvitation(INVITATION)).thenReturn(invitation(REJECTED, 3));

        assertThatThrownBy(() -> service.rejectInvitation(RECEIVER, INVITATION))
                .isInstanceOf(CustomException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.CAREGIVER_INVITATION_ALREADY_PROCESSED);
    }

    @Test
    void 미가입자에게_보낸_초대를_취소하면_상태를_바꾸고_이력을_남기고_알림은_건드리지_않는다() {
        when(invitationMapper.selectInvitation(INVITATION)).thenReturn(invitation(PENDING, 3));
        when(invitationMapper.updateCancel(eq(INVITATION), eq(SENDER), eq(PENDING), eq(CANCELED), any(), eq("1")))
                .thenReturn(1);

        service.cancelInvitation(SENDER, INVITATION);

        ArgumentCaptor<JntBrupInvtnSttsHstry> history = ArgumentCaptor.forClass(JntBrupInvtnSttsHstry.class);
        verify(invitationMapper).insertStatusHistory(history.capture());
        assertThat(history.getValue().getJntBrupInvtnSn()).isEqualTo(INVITATION);
        assertThat(history.getValue().getMbrSn()).isEqualTo(SENDER);
        assertThat(history.getValue().getBfrSttsCd()).isEqualTo(PENDING);
        assertThat(history.getValue().getAftrSttsCd()).isEqualTo(CANCELED);
        verifyNoInteractions(eventPublisher);
    }

    @Test
    void 회원에게_보낸_초대를_취소하면_받은_사람의_초대_알림을_숨긴다() {
        JntBrupInvtn sent = invitation(PENDING, 3);
        sent.setRcvrMbrSn(RECEIVER);
        when(invitationMapper.selectInvitation(INVITATION)).thenReturn(sent);
        when(invitationMapper.updateCancel(eq(INVITATION), eq(SENDER), eq(PENDING), eq(CANCELED), any(), eq("1")))
                .thenReturn(1);

        service.cancelInvitation(SENDER, INVITATION);

        ArgumentCaptor<NotificationHideEvent> hide = ArgumentCaptor.forClass(NotificationHideEvent.class);
        verify(eventPublisher).publish(hide.capture());
        assertThat(hide.getValue().mbrSn()).isEqualTo(RECEIVER);
        assertThat(hide.getValue().mvmnPath()).isEqualTo("/mypage/invitations/" + INVITATION);
        verify(eventPublisher, never()).publish(any(NotificationEvent.class));
    }

    @Test
    void 취소가_실패하면_숨김_이벤트를_발행하지_않는다() {
        for (String status : new String[] { ACCEPTED, REJECTED, CANCELED }) {
            JntBrupInvtn sent = invitation(status, 3);
            sent.setRcvrMbrSn(RECEIVER);
            when(invitationMapper.selectInvitation(INVITATION)).thenReturn(sent);
            assertThatThrownBy(() -> service.cancelInvitation(SENDER, INVITATION)).isInstanceOf(CustomException.class);
        }
        JntBrupInvtn expired = invitation(PENDING, -1);
        expired.setRcvrMbrSn(RECEIVER);
        when(invitationMapper.selectInvitation(INVITATION)).thenReturn(expired);
        assertThatThrownBy(() -> service.cancelInvitation(SENDER, INVITATION)).isInstanceOf(CustomException.class);

        JntBrupInvtn other = invitation(PENDING, 3);
        other.setRcvrMbrSn(RECEIVER);
        when(invitationMapper.selectInvitation(INVITATION)).thenReturn(other);
        assertThatThrownBy(() -> service.cancelInvitation(OTHER, INVITATION)).isInstanceOf(CustomException.class);

        when(invitationMapper.updateCancel(anyLong(), anyLong(), any(), any(), any(), any())).thenReturn(0);
        assertThatThrownBy(() -> service.cancelInvitation(SENDER, INVITATION)).isInstanceOf(CustomException.class);

        verifyNoInteractions(eventPublisher);
    }

    @Test
    void 남이_보낸_초대는_취소할_수_없다() {
        when(invitationMapper.selectInvitation(INVITATION)).thenReturn(invitation(PENDING, 3));

        assertThatThrownBy(() -> service.cancelInvitation(OTHER, INVITATION))
                .isInstanceOf(CustomException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.CAREGIVER_INVITATION_NOT_SENDER);
        verify(invitationMapper, never()).updateCancel(anyLong(), anyLong(), any(), any(), any(), any());
    }

    @Test
    void 없거나_삭제한_초대는_취소할_수_없다() {
        assertThatThrownBy(() -> service.cancelInvitation(SENDER, 999L))
                .isInstanceOf(CustomException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.CAREGIVER_INVITATION_NOT_FOUND);
    }

    @Test
    void 수락_거절_만료_취소한_초대는_다시_취소할_수_없다() {
        when(invitationMapper.selectInvitation(INVITATION)).thenReturn(invitation(ACCEPTED, 3));
        assertThatThrownBy(() -> service.cancelInvitation(SENDER, INVITATION))
                .extracting("errorCode").isEqualTo(ErrorCode.CAREGIVER_INVITATION_ALREADY_PROCESSED);

        when(invitationMapper.selectInvitation(INVITATION)).thenReturn(invitation(REJECTED, 3));
        assertThatThrownBy(() -> service.cancelInvitation(SENDER, INVITATION))
                .extracting("errorCode").isEqualTo(ErrorCode.CAREGIVER_INVITATION_ALREADY_PROCESSED);

        when(invitationMapper.selectInvitation(INVITATION)).thenReturn(invitation(PENDING, -1));
        assertThatThrownBy(() -> service.cancelInvitation(SENDER, INVITATION))
                .extracting("errorCode").isEqualTo(ErrorCode.CAREGIVER_INVITATION_EXPIRED);

        when(invitationMapper.selectInvitation(INVITATION)).thenReturn(invitation(CANCELED, 3));
        assertThatThrownBy(() -> service.cancelInvitation(SENDER, INVITATION))
                .extracting("errorCode").isEqualTo(ErrorCode.CAREGIVER_INVITATION_CANCELED);

        verify(invitationMapper, never()).updateCancel(anyLong(), anyLong(), any(), any(), any(), any());
        verify(invitationMapper, never()).insertStatusHistory(any());
    }

    @Test
    void 취소하는_사이_받는_사람이_먼저_응답했으면_409이고_이력을_남기지_않는다() {
        when(invitationMapper.selectInvitation(INVITATION)).thenReturn(invitation(PENDING, 3));
        when(invitationMapper.updateCancel(anyLong(), anyLong(), any(), any(), any(), any())).thenReturn(0);

        assertThatThrownBy(() -> service.cancelInvitation(SENDER, INVITATION))
                .isInstanceOf(CustomException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.CAREGIVER_INVITATION_ALREADY_PROCESSED);
        verify(invitationMapper, never()).insertStatusHistory(any());
    }

    @Test
    void 취소한_초대는_수락도_거절도_할_수_없다() {
        when(invitationMapper.selectInvitation(INVITATION)).thenReturn(invitation(CANCELED, 3));

        assertThatThrownBy(() -> service.acceptInvitation(RECEIVER, INVITATION,
                new CaregiverInvitationAcceptRequest(List.of(PET_A))))
                .isInstanceOf(CustomException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.CAREGIVER_INVITATION_CANCELED);
        assertThatThrownBy(() -> service.rejectInvitation(RECEIVER, INVITATION))
                .isInstanceOf(CustomException.class)
                .extracting("errorCode").isEqualTo(ErrorCode.CAREGIVER_INVITATION_CANCELED);
        verify(invitationMapper, never()).updateResponse(anyLong(), anyLong(), any(), any(), any());
        verify(petMapper, never()).insertBrupRel(any());
    }

    @Test
    void 알림을_눌러_취소한_초대를_열면_취소_상태만_보이고_반려동물은_없다() {
        when(invitationMapper.selectInvitation(INVITATION)).thenReturn(invitation(CANCELED, 3));

        CaregiverInvitationResponse response = service.getInvitation(RECEIVER, INVITATION);

        assertThat(response.invtnSttsCd()).isEqualTo(CANCELED);
        assertThat(response.pets()).isNull();
        assertThat(response.sndrMbrNcnm()).isNull();
    }

    @Test
    void 취소한_초대는_삭제할_수_있다() {
        when(invitationMapper.selectInvitation(INVITATION)).thenReturn(invitation(CANCELED, 3));
        when(invitationMapper.updateDelete(INVITATION, SENDER, CANCELED, "1")).thenReturn(1);

        service.deleteInvitation(SENDER, INVITATION);

        verify(invitationMapper).updateDelete(INVITATION, SENDER, CANCELED, "1");
        verify(invitationMapper, never()).insertStatusHistory(any());
    }

    @Test
    void 취소하지_않은_초대는_삭제할_수_없다() {
        for (String statusCd : List.of(PENDING, ACCEPTED, REJECTED, EXPIRED)) {
            when(invitationMapper.selectInvitation(INVITATION)).thenReturn(invitation(statusCd, 3));
            assertThatThrownBy(() -> service.deleteInvitation(SENDER, INVITATION))
                    .isInstanceOf(CustomException.class)
                    .extracting("errorCode").isEqualTo(ErrorCode.CAREGIVER_INVITATION_NOT_CANCELED);
        }
        verify(invitationMapper, never()).updateDelete(anyLong(), anyLong(), any(), any());
    }

    @Test
    void 남이_보낸_초대는_삭제할_수_없고_없는_초대는_404() {
        when(invitationMapper.selectInvitation(INVITATION)).thenReturn(invitation(CANCELED, 3));

        assertThatThrownBy(() -> service.deleteInvitation(OTHER, INVITATION))
                .extracting("errorCode").isEqualTo(ErrorCode.CAREGIVER_INVITATION_NOT_SENDER);
        assertThatThrownBy(() -> service.deleteInvitation(SENDER, 999L))
                .extracting("errorCode").isEqualTo(ErrorCode.CAREGIVER_INVITATION_NOT_FOUND);
        verify(invitationMapper, never()).updateDelete(anyLong(), anyLong(), any(), any());
    }

    @Test
    void 삭제하는_사이_이미_삭제됐으면_404() {
        when(invitationMapper.selectInvitation(INVITATION)).thenReturn(invitation(CANCELED, 3));
        when(invitationMapper.updateDelete(anyLong(), anyLong(), any(), any())).thenReturn(0);

        assertThatThrownBy(() -> service.deleteInvitation(SENDER, INVITATION))
                .extracting("errorCode").isEqualTo(ErrorCode.CAREGIVER_INVITATION_NOT_FOUND);
    }

    private MemberResponse member(String email, String nickname) {
        return new MemberResponse(email, nickname, "01012345678", null, "USRC0001", true, List.of(), null, null);
    }

    private Member memberVo(Long mbrSn) {
        Member member = new Member();
        member.setMbrSn(mbrSn);
        return member;
    }

    private Pet pet(Long petSn, String petNm) {
        Pet pet = new Pet();
        pet.setPetSn(petSn);
        pet.setPetNm(petNm);
        return pet;
    }

    private BrupRel rel(Long petSn, Long mbrSn, String roleCd) {
        BrupRel rel = new BrupRel();
        rel.setPetSn(petSn);
        rel.setMbrSn(mbrSn);
        rel.setBrupRoleCd(roleCd);
        rel.setUseYn("Y");
        return rel;
    }

    private CaregiverInvitationPetSummary petSummary(Long petSn, String petNm, String statusCd) {
        CaregiverInvitationPetSummary summary = new CaregiverInvitationPetSummary();
        summary.setPetSn(petSn);
        summary.setPetNm(petNm);
        summary.setInvtnSttsCd(statusCd);
        return summary;
    }

    /** 만료까지 남은 일수 : 음수면 이미 만료 */
    private JntBrupInvtn invitation(String statusCd, int daysLeft) {
        JntBrupInvtn invitation = new JntBrupInvtn();
        invitation.setJntBrupInvtnSn(INVITATION);
        invitation.setSndrMbrSn(SENDER);
        invitation.setInvtnSttsCd(statusCd);
        invitation.setInvtnTrgtEmlEnc("enc:" + TARGET_EMAIL);
        invitation.setInvtnTrgtEmlHmac("h:" + TARGET_EMAIL);
        invitation.setInvtnExpryDt(LocalDateTime.now().plusDays(daysLeft));
        return invitation;
    }
}
