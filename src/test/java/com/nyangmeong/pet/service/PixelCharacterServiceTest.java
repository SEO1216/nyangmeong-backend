package com.nyangmeong.pet.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.awt.image.BufferedImage;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.mock.web.MockMultipartFile;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.nyangmeong.global.auth.PetAuthorizer;
import com.nyangmeong.global.error.CustomException;
import com.nyangmeong.global.error.ErrorCode;
import com.nyangmeong.global.external.CharacterSpec;
import com.nyangmeong.global.file.FileCategory;
import com.nyangmeong.global.file.FileStore;
import com.nyangmeong.global.file.StoredFile;
import com.nyangmeong.global.notification.EventPublisher;
import com.nyangmeong.global.notification.NotificationEvent;
import com.nyangmeong.pet.domain.CharacterCreationJob;
import com.nyangmeong.pet.domain.CharacterImagePart;
import com.nyangmeong.pet.domain.CharacterJobStatus;
import com.nyangmeong.pet.domain.CharacterPhoto;
import com.nyangmeong.pet.domain.PhotoRole;
import com.nyangmeong.pet.domain.PixelCharacter;
import com.nyangmeong.pet.dto.EquippedImageSaveRequest;
import com.nyangmeong.pet.dto.EquippedItemSaveRequest;
import com.nyangmeong.pet.dto.CharacterJobResponse;
import com.nyangmeong.pet.dto.CharacterRegenJobSummary;
import com.nyangmeong.pet.dto.HeldItemSummary;
import com.nyangmeong.pet.dto.PetProfileSummary;
import com.nyangmeong.pet.dto.PixelCharacterResponse;
import com.nyangmeong.pet.dto.PixelCharacterSummary;
import com.nyangmeong.pet.mapper.PixelCharacterMapper;

/**
 * [검사 - 픽셀 캐릭터 목록·생성 요청·착용·이미지·오류 문의]
 */
class PixelCharacterServiceTest {

    private static final Long MBR = 1L;
    private static final Long PET = 10L;
    private static final Long CHAR = 3L;

    private final PixelCharacterMapper mapper = mock(PixelCharacterMapper.class);
    private final PetAuthorizer petAuthorizer = mock(PetAuthorizer.class);
    private final FileStore fileStore = mock(FileStore.class);
    private final EventPublisher eventPublisher = mock(EventPublisher.class);
    private final CaregiverInvitationService invitationService = mock(CaregiverInvitationService.class);
    private final PixelCharacterService service = new PixelCharacterService(mapper, petAuthorizer, fileStore,
            eventPublisher, invitationService);

    @BeforeEach
    void initSynchronization() {
        TransactionSynchronizationManager.initSynchronization();
    }

    @AfterEach
    void clearSynchronization() {
        TransactionSynchronizationManager.clearSynchronization();
    }

    private void commit() {
        TransactionSynchronizationManager.getSynchronizations().forEach(TransactionSynchronization::afterCommit);
    }

    private PixelCharacter character(String bscCharSbstYn) {
        PixelCharacter character = new PixelCharacter();
        character.setPixelCharSn(CHAR);
        character.setPetSn(PET);
        character.setMbrSn(MBR);
        character.setBscCharSbstYn(bscCharSbstYn);
        return character;
    }

    private CharacterCreationJob job(CharacterJobStatus status) {
        CharacterCreationJob job = new CharacterCreationJob();
        job.setCharCrtJobSn(5L);
        job.setPetSn(PET);
        job.setMbrSn(MBR);
        job.setCrtJobSttsCd(status.getCode());
        return job;
    }

    private HeldItemSummary held(Long hldItemSn, String itemRegnCd) {
        HeldItemSummary item = new HeldItemSummary();
        item.setHldItemSn(hldItemSn);
        item.setItemRegnCd(itemRegnCd);
        item.setEquipYn(false);
        return item;
    }

    private CharacterPhoto photo(Long atchFileSn) {
        CharacterPhoto photo = new CharacterPhoto();
        photo.setAtchFileSn(atchFileSn);
        return photo;
    }

    private PetProfileSummary pet(String petSeCd) {
        PetProfileSummary pet = new PetProfileSummary();
        pet.setPetSn(PET);
        pet.setPetNm("콩이");
        pet.setPetSeCd(petSeCd);
        return pet;
    }

    @Test
    void 목록은_주양육과_공동양육을_함께_돌려준다() {
        PixelCharacterSummary mine = new PixelCharacterSummary();
        mine.setPetSn(10L);
        mine.setPixelCharSn(3L);
        PixelCharacterSummary coParent = new PixelCharacterSummary();
        coParent.setPetSn(11L);
        PixelCharacterSummary noCharacter = new PixelCharacterSummary();
        noCharacter.setPetSn(12L);
        when(mapper.selectList(MBR)).thenReturn(List.of(mine, coParent, noCharacter));

        List<PixelCharacterSummary> rows = service.search(MBR);

        assertThat(rows).hasSize(3);
        assertThat(rows.get(2).getPixelCharSn()).isNull();
    }

    @Test
    void 작업_생성은_캐릭터와_생성_중_작업을_만들고_반려동물_정보를_준다() {
        when(mapper.selectPetProfile(PET)).thenReturn(pet("PETC0002"));
        doAnswer(inv -> {
            inv.<CharacterCreationJob>getArgument(0).setCharCrtJobSn(5L);
            return null;
        }).when(mapper).insertJob(any());

        CharacterJobResponse res = service.createJob(MBR, PET);

        assertThat(res.charCrtJobSn()).isEqualTo(5L);
        assertThat(res.petSeCd()).isEqualTo("PETC0002");
        verify(mapper).insertPixelCharacter(any());
        verify(mapper).updateJobStarted(5L, CharacterJobStatus.REQUESTED.getCode(),
                CharacterJobStatus.CREATING.getCode());
    }

    @Test
    void 주양육자가_아니면_작업을_만들_수_없다() {
        doThrow(new CustomException(ErrorCode.PET_PRIMARY_ONLY)).when(petAuthorizer).checkPrimary(2L, PET);

        assertThatThrownBy(() -> service.createJob(2L, PET))
                .extracting("errorCode").isEqualTo(ErrorCode.PET_PRIMARY_ONLY);
        verify(mapper, never()).insertJob(any());
    }

    @Test
    void 결과가_있으면_PIXEL_CHARACTER_ALREADY_EXISTS() {
        when(mapper.selectPetProfile(PET)).thenReturn(pet("PETC0002"));
        when(mapper.selectByPetSn(PET)).thenReturn(character("N"));
        when(mapper.selectLatestJob(PET)).thenReturn(job(CharacterJobStatus.COMPLETED));
        when(mapper.selectCurrentPhoto(CHAR)).thenReturn(photo(20L));

        assertThatThrownBy(() -> service.createJob(MBR, PET))
                .extracting("errorCode").isEqualTo(ErrorCode.PIXEL_CHARACTER_ALREADY_EXISTS);
    }

    @Test
    void 생성_중이면_PIXEL_CHARACTER_CREATING() {
        when(mapper.selectPetProfile(PET)).thenReturn(pet("PETC0002"));
        when(mapper.selectByPetSn(PET)).thenReturn(character("N"));
        when(mapper.selectLatestJob(PET)).thenReturn(job(CharacterJobStatus.CREATING));

        assertThatThrownBy(() -> service.createJob(MBR, PET))
                .extracting("errorCode").isEqualTo(ErrorCode.PIXEL_CHARACTER_CREATING);
    }

    @Test
    void 실패로_끝나_결과가_없으면_같은_캐릭터로_다시_요청한다() {
        when(mapper.selectPetProfile(PET)).thenReturn(pet("PETC0002"));
        when(mapper.selectByPetSn(PET)).thenReturn(character("N"));
        when(mapper.selectLatestJob(PET)).thenReturn(job(CharacterJobStatus.FAILED));
        doAnswer(inv -> {
            inv.<CharacterCreationJob>getArgument(0).setCharCrtJobSn(6L);
            return null;
        }).when(mapper).insertJob(any());

        CharacterJobResponse res = service.createJob(MBR, PET);

        assertThat(res.charCrtJobSn()).isEqualTo(6L);
        verify(mapper, never()).insertPixelCharacter(any());
        ArgumentCaptor<CharacterCreationJob> created = ArgumentCaptor.forClass(CharacterCreationJob.class);
        verify(mapper).insertJob(created.capture());
        assertThat(created.getValue().getIdmptDmndId()).isEqualTo("PET-" + PET + "-5");
    }

    @Test
    void 동시_요청이_유일_키에_걸리면_PIXEL_CHARACTER_CREATING() {
        when(mapper.selectPetProfile(PET)).thenReturn(pet("PETC0002"));
        doThrow(new DuplicateKeyException("uk")).when(mapper).insertPixelCharacter(any());

        assertThatThrownBy(() -> service.createJob(MBR, PET))
                .extracting("errorCode").isEqualTo(ErrorCode.PIXEL_CHARACTER_CREATING);
    }

    @Test
    void 상세는_양육자_권한을_검사하고_보관함과_문의_접수_여부를_준다() {
        CharacterCreationJob job = job(CharacterJobStatus.COMPLETED);
        job.setOtoInqrySn(77L);
        when(mapper.selectPixelCharacter(CHAR)).thenReturn(character("Y"));
        when(mapper.selectLatestJob(PET)).thenReturn(job);
        when(mapper.selectHeldItems(CHAR)).thenReturn(List.of(held(100L, "MYPC0001")));

        PixelCharacterResponse res = service.getPixelCharacter(2L, CHAR);

        verify(petAuthorizer).checkCaregiver(2L, PET);
        assertThat(res.bscCharSbstYn()).isTrue();
        assertThat(res.inqryRcptYn()).isTrue();
        assertThat(res.heldItems()).extracting(HeldItemSummary::getHldItemSn).containsExactly(100L);
    }

    @Test
    void 없는_캐릭터는_PIXEL_CHARACTER_NOT_FOUND() {
        assertThatThrownBy(() -> service.getPixelCharacter(MBR, 99L))
                .extracting("errorCode").isEqualTo(ErrorCode.PIXEL_CHARACTER_NOT_FOUND);
    }

    @Test
    void 착용은_전부_해제한_뒤_요청한_아이템만_착용한다() {
        when(mapper.selectPixelCharacter(CHAR)).thenReturn(character("N"));
        when(mapper.selectHeldItems(CHAR)).thenReturn(List.of(held(100L, "MYPC0001"), held(101L, "MYPC0004")));

        service.saveEquippedItems(MBR, CHAR, new EquippedItemSaveRequest(List.of(100L, 101L)));

        verify(petAuthorizer).checkPrimary(MBR, PET);
        InOrder order = inOrder(mapper);
        order.verify(mapper).updateUnequipAll(CHAR);
        order.verify(mapper).updateEquip(CHAR, List.of(100L, 101L));
    }

    @Test
    void 빈_목록이면_전부_해제만_한다() {
        when(mapper.selectPixelCharacter(CHAR)).thenReturn(character("N"));
        when(mapper.selectHeldItems(CHAR)).thenReturn(List.of(held(100L, "MYPC0001")));

        service.saveEquippedItems(MBR, CHAR, new EquippedItemSaveRequest(List.of()));

        verify(mapper).updateUnequipAll(CHAR);
        verify(mapper, never()).updateEquip(anyLong(), any());
    }

    @Test
    void 보유하지_않은_아이템은_ITEM_NOT_HELD() {
        when(mapper.selectPixelCharacter(CHAR)).thenReturn(character("N"));
        when(mapper.selectHeldItems(CHAR)).thenReturn(List.of(held(100L, "MYPC0001")));

        assertThatThrownBy(() -> service.saveEquippedItems(MBR, CHAR, new EquippedItemSaveRequest(List.of(999L))))
                .extracting("errorCode").isEqualTo(ErrorCode.ITEM_NOT_HELD);
        verify(mapper, never()).updateUnequipAll(anyLong());
    }

    @Test
    void 같은_부위_두_개는_ITEM_SLOT_DUPLICATED() {
        when(mapper.selectPixelCharacter(CHAR)).thenReturn(character("N"));
        when(mapper.selectHeldItems(CHAR)).thenReturn(List.of(held(100L, "MYPC0001"), held(101L, "MYPC0001")));

        assertThatThrownBy(() -> service.saveEquippedItems(MBR, CHAR, new EquippedItemSaveRequest(List.of(100L, 101L))))
                .extracting("errorCode").isEqualTo(ErrorCode.ITEM_SLOT_DUPLICATED);
        verify(mapper, never()).updateUnequipAll(anyLong());
    }

    @Test
    void 오류_확인_중이면_꾸밀_수_없다() {
        when(mapper.selectPixelCharacter(CHAR)).thenReturn(character("Y"));

        assertThatThrownBy(() -> service.saveEquippedItems(MBR, CHAR, new EquippedItemSaveRequest(List.of())))
                .extracting("errorCode").isEqualTo(ErrorCode.PIXEL_CHARACTER_UNDER_REVIEW);
    }

    @Test
    void 공동양육자는_착용을_저장할_수_없다() {
        when(mapper.selectPixelCharacter(CHAR)).thenReturn(character("N"));
        doThrow(new CustomException(ErrorCode.PET_PRIMARY_ONLY)).when(petAuthorizer).checkPrimary(2L, PET);

        assertThatThrownBy(() -> service.saveEquippedItems(2L, CHAR, new EquippedItemSaveRequest(List.of())))
                .extracting("errorCode").isEqualTo(ErrorCode.PET_PRIMARY_ONLY);
    }

    @Test
    void 결과가_있으면_결과_이미지를_준다() {
        when(mapper.selectByPetSn(PET)).thenReturn(character("N"));
        when(mapper.selectCurrentPhoto(CHAR)).thenReturn(photo(30L));
        StoredFile result = new StoredFile(new byte[] {5}, "image/png", "character-3.png");
        when(fileStore.load(30L)).thenReturn(result);

        assertThat(service.getCharacterImage(MBR, PET, CharacterImagePart.FULL)).isSameAs(result);
        verify(petAuthorizer).checkCaregiver(MBR, PET);
    }

    @Test
    void 캐릭터가_없으면_종별_기본_이미지를_준다() {
        when(mapper.selectPetProfile(PET)).thenReturn(pet("PETC0001"));

        StoredFile image = service.getCharacterImage(MBR, PET, CharacterImagePart.FULL);

        assertThat(image.contentType()).isEqualTo("image/png");
        assertThat(image.orgnlFileNm()).isEqualTo("character/default-dog.png");
        assertThat(CharacterSpec.matches(image.content())).isTrue();
        verify(fileStore, never()).load(anyLong());
    }

    @Test
    void 오류_확인_중이면_결과가_있어도_기본_이미지를_준다() {
        when(mapper.selectByPetSn(PET)).thenReturn(character("Y"));
        when(mapper.selectPetProfile(PET)).thenReturn(pet("PETC0002"));

        StoredFile image = service.getCharacterImage(MBR, PET, CharacterImagePart.FULL);

        assertThat(image.orgnlFileNm()).isEqualTo("character/default-cat.png");
        verify(mapper, never()).selectCurrentPhoto(anyLong());
    }

    @Test
    void 얼굴만_요청하면_얼굴_영역을_잘라_준다() {
        when(mapper.selectPetProfile(PET)).thenReturn(pet("PETC0002"));

        StoredFile face = service.getCharacterImage(MBR, PET, CharacterImagePart.FACE);

        assertThat(CharacterSpec.matches(face.content())).isFalse();
        assertThat(face.contentType()).isEqualTo("image/png");
    }

    private byte[] defaultDogPng() throws Exception {
        try (java.io.InputStream in = new org.springframework.core.io.ClassPathResource("character/default-dog.png")
                .getInputStream()) {
            return in.readAllBytes();
        }
    }

    @Test
    void 초대_받는_사람은_착용_이미지가_아닌_결과_사진에서_자른_얼굴을_받는다() throws Exception {
        PixelCharacter character = character("N");
        character.setWearImgFileSn(77L);
        when(invitationService.isPendingInvitationRecipient(MBR, PET)).thenReturn(true);
        when(mapper.selectByPetSn(PET)).thenReturn(character);
        when(mapper.selectCurrentPhoto(CHAR)).thenReturn(photo(30L));
        when(fileStore.load(30L)).thenReturn(new StoredFile(defaultDogPng(), "image/png", "character-3.png"));

        StoredFile face = service.getCharacterImage(MBR, PET, CharacterImagePart.FACE);

        assertThat(CharacterSpec.matches(face.content())).isFalse();
        verify(fileStore, never()).load(77L);
        verify(petAuthorizer, never()).checkCaregiver(anyLong(), anyLong());
    }

    @Test
    void 초대_받는_사람이_캐릭터를_만들지_않은_반려동물은_종별_기본_얼굴을_받는다() {
        when(invitationService.isPendingInvitationRecipient(MBR, PET)).thenReturn(true);
        when(mapper.selectPetProfile(PET)).thenReturn(pet("PETC0002"));

        StoredFile face = service.getCharacterImage(MBR, PET, CharacterImagePart.FACE);

        assertThat(face.orgnlFileNm()).isEqualTo("character/default-cat.png");
        assertThat(CharacterSpec.matches(face.content())).isFalse();
    }

    @Test
    void 초대_받는_사람이_오류_확인_중_캐릭터는_기본_얼굴을_받는다() {
        when(invitationService.isPendingInvitationRecipient(MBR, PET)).thenReturn(true);
        when(mapper.selectByPetSn(PET)).thenReturn(character("Y"));
        when(mapper.selectPetProfile(PET)).thenReturn(pet("PETC0001"));

        StoredFile face = service.getCharacterImage(MBR, PET, CharacterImagePart.FACE);

        assertThat(face.orgnlFileNm()).isEqualTo("character/default-dog.png");
        verify(mapper, never()).selectCurrentPhoto(anyLong());
    }

    @Test
    void 초대_받는_사람에게_전체_이미지는_거절한다() {
        doThrow(new CustomException(ErrorCode.PET_ACCESS_DENIED)).when(petAuthorizer).checkCaregiver(MBR, PET);
        when(invitationService.isPendingInvitationRecipient(MBR, PET)).thenReturn(true);

        assertThatThrownBy(() -> service.getCharacterImage(MBR, PET, CharacterImagePart.FULL))
                .extracting("errorCode").isEqualTo(ErrorCode.PET_ACCESS_DENIED);
        verify(invitationService, never()).isPendingInvitationRecipient(anyLong(), anyLong());
    }

    @Test
    void 받는_사람이_아니고_양육자도_아니면_얼굴도_거절한다() {
        doThrow(new CustomException(ErrorCode.PET_ACCESS_DENIED)).when(petAuthorizer).checkCaregiver(MBR, PET);
        when(invitationService.isPendingInvitationRecipient(MBR, PET)).thenReturn(false);

        assertThatThrownBy(() -> service.getCharacterImage(MBR, PET, CharacterImagePart.FACE))
                .extracting("errorCode").isEqualTo(ErrorCode.PET_ACCESS_DENIED);
    }

    @Test
    void 양육자의_얼굴_조회는_받는_사람_판정을_거치지_않고_착용_이미지를_쓴다() throws Exception {
        PixelCharacter character = character("N");
        character.setWearImgFileSn(77L);
        when(petAuthorizer.searchCaregiverPetSns(MBR, List.of(PET))).thenReturn(List.of(PET));
        when(mapper.selectByPetSn(PET)).thenReturn(character);
        when(fileStore.load(77L)).thenReturn(new StoredFile(defaultDogPng(), "image/png", "wear-3.png"));

        service.getCharacterImage(MBR, PET, CharacterImagePart.FACE);

        verify(invitationService, never()).isPendingInvitationRecipient(anyLong(), anyLong());
        verify(petAuthorizer).checkCaregiver(MBR, PET);
        verify(mapper, never()).selectCurrentPhoto(anyLong());
    }

    @Test
    void 오류_문의를_접수하면_기본_캐릭터로_전환하고_현재_결과_파일을_준다() {
        when(mapper.selectPixelCharacter(CHAR)).thenReturn(character("N"));
        when(mapper.selectLatestJob(PET)).thenReturn(job(CharacterJobStatus.COMPLETED));
        when(mapper.selectCurrentPhoto(CHAR)).thenReturn(photo(30L));
        when(mapper.updateJobInquiry(5L, 77L)).thenReturn(1);

        Long atchFileSn = service.receiveErrorInquiry(MBR, CHAR, 77L);

        assertThat(atchFileSn).isEqualTo(30L);
        verify(petAuthorizer).checkPrimary(MBR, PET);
        verify(mapper).updateBscCharSbstYn(CHAR, "Y", "1");
    }

    @Test
    void 캐릭터_사진의_첨부_파일_번호를_준다() {
        CharacterPhoto photo = photo(2499L);
        photo.setPixelCharSn(CHAR);
        when(mapper.selectPhoto(1018L)).thenReturn(photo);

        assertThat(service.getPhotoAtchFileSn(CHAR, 1018L)).isEqualTo(2499L);
    }

    @Test
    void 다른_캐릭터의_사진이거나_없는_사진이면_첨부_파일_번호는_null() {
        CharacterPhoto other = photo(2499L);
        other.setPixelCharSn(99L);
        when(mapper.selectPhoto(1018L)).thenReturn(other);

        assertThat(service.getPhotoAtchFileSn(CHAR, 1018L)).isNull();
        assertThat(service.getPhotoAtchFileSn(CHAR, 1019L)).isNull();
        assertThat(service.getPhotoAtchFileSn(CHAR, null)).isNull();
    }

    @Test
    void 같은_결과에_두_번_접수하면_PIXEL_CHARACTER_INQUIRY_ALREADY_RECEIVED() {
        CharacterCreationJob job = job(CharacterJobStatus.COMPLETED);
        job.setOtoInqrySn(77L);
        when(mapper.selectPixelCharacter(CHAR)).thenReturn(character("Y"));
        when(mapper.selectLatestJob(PET)).thenReturn(job);
        when(mapper.selectCurrentPhoto(CHAR)).thenReturn(photo(30L));

        assertThatThrownBy(() -> service.receiveErrorInquiry(MBR, CHAR, 78L))
                .extracting("errorCode").isEqualTo(ErrorCode.PIXEL_CHARACTER_INQUIRY_ALREADY_RECEIVED);
        verify(mapper, never()).updateBscCharSbstYn(anyLong(), anyString(), anyString());
    }

    @Test
    void 오류가_아니면_원래_캐릭터로_복원하고_알림을_발행한다() {
        when(mapper.selectPixelCharacter(CHAR)).thenReturn(character("Y"));
        when(mapper.selectLatestJob(PET)).thenReturn(job(CharacterJobStatus.COMPLETED));
        when(mapper.selectPetProfile(PET)).thenReturn(pet("PETC0002"));

        service.finishErrorCheck(CHAR, false);

        verify(mapper).updateBscCharSbstYn(CHAR, "N", "SYSTEM");
        ArgumentCaptor<NotificationEvent> event = ArgumentCaptor.forClass(NotificationEvent.class);
        verify(eventPublisher).publish(event.capture());
        assertThat(event.getValue().mbrSn()).isEqualTo(MBR);
        verify(mapper, never()).insertJob(any());
    }

    @Test
    void 무료_재생성은_같은_원본으로_새_작업을_만들고_표시는_유지한다() {
        when(mapper.selectPixelCharacter(CHAR)).thenReturn(character("Y"));
        when(mapper.selectLatestJob(PET)).thenReturn(job(CharacterJobStatus.COMPLETED));
        when(mapper.selectJobPhoto(5L, PhotoRole.ORIGINAL.getCode())).thenReturn(photo(20L));
        doAnswer(inv -> {
            inv.<CharacterCreationJob>getArgument(0).setCharCrtJobSn(6L);
            return null;
        }).when(mapper).insertJob(any());

        Long regenJobSn = service.finishErrorCheck(CHAR, true);

        assertThat(regenJobSn).isEqualTo(6L);
        ArgumentCaptor<CharacterCreationJob> jobCaptor = ArgumentCaptor.forClass(CharacterCreationJob.class);
        verify(mapper).insertJob(jobCaptor.capture());
        assertThat(jobCaptor.getValue().isRegeneration()).isTrue();
        assertThat(jobCaptor.getValue().getIdmptDmndId()).isEqualTo(CharacterCreationJob.REGEN_ID_PREFIX + 5L);
        assertThat(jobCaptor.getValue().getCrtJobSttsCd()).isEqualTo(CharacterJobStatus.REQUESTED.getCode());
        assertThat(jobCaptor.getValue().getMbrSn()).isEqualTo(MBR);
        ArgumentCaptor<CharacterPhoto> photoCaptor = ArgumentCaptor.forClass(CharacterPhoto.class);
        verify(mapper).insertPhoto(photoCaptor.capture());
        assertThat(photoCaptor.getValue().getCharCrtJobSn()).isEqualTo(6L);
        assertThat(photoCaptor.getValue().getAtchFileSn()).isEqualTo(20L);
        verify(mapper, never()).updateBscCharSbstYn(anyLong(), anyString(), anyString());
        verify(mapper, never()).updateJobStarted(anyLong(), anyString(), anyString());
    }

    @Test
    void 재생성이_실패로_끝난_뒤에도_같은_원본으로_다시_재생성한다() {
        CharacterCreationJob failed = regenJob(CharacterJobStatus.FAILED);
        when(mapper.selectPixelCharacter(CHAR)).thenReturn(character("Y"));
        when(mapper.selectLatestJob(PET)).thenReturn(failed);
        when(mapper.selectJobPhoto(5L, PhotoRole.ORIGINAL.getCode())).thenReturn(photo(20L));
        doAnswer(inv -> {
            inv.<CharacterCreationJob>getArgument(0).setCharCrtJobSn(7L);
            return null;
        }).when(mapper).insertJob(any());

        assertThat(service.finishErrorCheck(CHAR, true)).isEqualTo(7L);

        ArgumentCaptor<CharacterPhoto> photoCaptor = ArgumentCaptor.forClass(CharacterPhoto.class);
        verify(mapper).insertPhoto(photoCaptor.capture());
        assertThat(photoCaptor.getValue().getAtchFileSn()).isEqualTo(20L);
    }

    @Test
    void 같은_실패로_동시에_다시_재생성하면_두_번째는_PIXEL_CHARACTER_CREATING() {
        when(mapper.selectPixelCharacter(CHAR)).thenReturn(character("Y"));
        when(mapper.selectLatestJob(PET)).thenReturn(regenJob(CharacterJobStatus.FAILED));
        when(mapper.selectJobPhoto(5L, PhotoRole.ORIGINAL.getCode())).thenReturn(photo(20L));
        doThrow(new DuplicateKeyException("UK_CHAR_CRT_JOB_1")).when(mapper).insertJob(any());

        assertThatThrownBy(() -> service.finishErrorCheck(CHAR, true))
                .extracting("errorCode").isEqualTo(ErrorCode.PIXEL_CHARACTER_CREATING);
        verify(mapper, never()).insertPhoto(any());
    }

    @Test
    void 원래_캐릭터_복원은_작업을_만들지_않고_null() {
        when(mapper.selectPixelCharacter(CHAR)).thenReturn(character("Y"));
        when(mapper.selectLatestJob(PET)).thenReturn(job(CharacterJobStatus.COMPLETED));

        assertThat(service.finishErrorCheck(CHAR, false)).isNull();
        verify(mapper, never()).insertJob(any());
    }

    @Test
    void 최근_작업이_재생성이면_그_상태를_준다() {
        when(mapper.selectPixelCharacter(CHAR)).thenReturn(character("Y"));
        when(mapper.selectLatestJob(PET)).thenReturn(regenJob(CharacterJobStatus.FAILED));

        CharacterRegenJobSummary regen = service.getRegenJob(CHAR);

        assertThat(regen.charCrtJobSn()).isEqualTo(5L);
        assertThat(regen.crtJobSttsCd()).isEqualTo(CharacterJobStatus.FAILED.getCode());
        assertThat(regen.failed()).isTrue();
        assertThat(regen.inProgress()).isFalse();
    }

    @Test
    void 최근_작업이_재생성이_아니거나_캐릭터가_없으면_null() {
        when(mapper.selectPixelCharacter(CHAR)).thenReturn(character("Y"));
        when(mapper.selectLatestJob(PET)).thenReturn(job(CharacterJobStatus.COMPLETED));

        assertThat(service.getRegenJob(CHAR)).isNull();
        assertThat(service.getRegenJob(999L)).isNull();
    }

    private CharacterCreationJob regenJob(CharacterJobStatus status) {
        CharacterCreationJob job = job(status);
        job.setIdmptDmndId(CharacterCreationJob.REGEN_ID_PREFIX + "x");
        return job;
    }

    @Test
    void 오류_확인_중이_아니면_ALREADY_PROCESSED() {
        when(mapper.selectPixelCharacter(CHAR)).thenReturn(character("N"));

        assertThatThrownBy(() -> service.finishErrorCheck(CHAR, false))
                .extracting("errorCode").isEqualTo(ErrorCode.ALREADY_PROCESSED);
    }

    private HeldItemSummary equipped(Long hldItemSn, Long itemSn, boolean equipYn) {
        HeldItemSummary item = held(hldItemSn, "MYPC000" + hldItemSn);
        item.setItemSn(itemSn);
        item.setEquipYn(equipYn);
        return item;
    }

    private MockMultipartFile png(int size) {
        return new MockMultipartFile("image", CharacterSpec
                .toPng(new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB)));
    }

    @Test
    void 착용을_저장하면_대표_이미지를_지운다() {
        when(mapper.selectPixelCharacter(CHAR)).thenReturn(character("N"));
        when(mapper.selectHeldItems(CHAR)).thenReturn(List.of(held(100L, "MYPC0001")));

        service.saveEquippedItems(MBR, CHAR, new EquippedItemSaveRequest(List.of(100L)));

        verify(mapper).updateWearImage(CHAR, null, String.valueOf(MBR));
    }

    @Test
    void 지금_착용과_같은_아이템이면_대표_이미지를_저장한다() {
        when(mapper.selectPixelCharacter(CHAR)).thenReturn(character("N"));
        when(mapper.selectHeldItems(CHAR))
                .thenReturn(List.of(equipped(1L, 7L, true), equipped(2L, 8L, true), equipped(3L, 9L, false)));
        when(fileStore.store(any(byte[].class), any(), anyString(), eq(FileCategory.PET_WEAR), any(), anyString())).thenReturn(70L);

        service.saveEquippedImage(MBR, false, CHAR,
                new EquippedImageSaveRequest(png(512), List.of(8L, 7L)));

        verify(petAuthorizer).checkPrimary(MBR, PET);
        verify(mapper).updateWearImage(CHAR, 70L, String.valueOf(MBR));
    }

    @Test
    void 맨몸이면_itemSns_없이_저장한다() {
        when(mapper.selectPixelCharacter(CHAR)).thenReturn(character("N"));
        when(mapper.selectHeldItems(CHAR)).thenReturn(List.of(equipped(1L, 7L, false)));
        when(fileStore.store(any(byte[].class), any(), anyString(), eq(FileCategory.PET_WEAR), any(), anyString())).thenReturn(70L);

        service.saveEquippedImage(MBR, false, CHAR, new EquippedImageSaveRequest(png(512), null));

        verify(mapper).updateWearImage(CHAR, 70L, String.valueOf(MBR));
    }

    @Test
    void 착용이_바뀌었으면_EQUIPPED_ITEMS_CHANGED이고_저장하지_않는다() {
        when(mapper.selectPixelCharacter(CHAR)).thenReturn(character("N"));
        when(mapper.selectHeldItems(CHAR)).thenReturn(List.of(equipped(1L, 7L, true), equipped(2L, 8L, true)));

        assertThatThrownBy(() -> service.saveEquippedImage(MBR, false, CHAR,
                new EquippedImageSaveRequest(png(512), List.of(7L))))
                .extracting("errorCode").isEqualTo(ErrorCode.EQUIPPED_ITEMS_CHANGED);
        verify(mapper, never()).updateWearImage(anyLong(), any(), anyString());
    }

    @Test
    void 대표_이미지가_512_PNG가_아니면_FILE_TYPE_NOT_ALLOWED() {
        when(mapper.selectPixelCharacter(CHAR)).thenReturn(character("N"));

        assertThatThrownBy(() -> service.saveEquippedImage(MBR, false, CHAR,
                new EquippedImageSaveRequest(png(256), null)))
                .extracting("errorCode").isEqualTo(ErrorCode.FILE_TYPE_NOT_ALLOWED);
    }

    @Test
    void 공동양육자는_대표_이미지를_저장할_수_없다() {
        when(mapper.selectPixelCharacter(CHAR)).thenReturn(character("N"));
        doThrow(new CustomException(ErrorCode.PET_PRIMARY_ONLY)).when(petAuthorizer).checkPrimary(2L, PET);

        assertThatThrownBy(() -> service.saveEquippedImage(2L, false, CHAR,
                new EquippedImageSaveRequest(png(512), null)))
                .extracting("errorCode").isEqualTo(ErrorCode.PET_PRIMARY_ONLY);
    }

    @Test
    void 관리자는_남의_캐릭터_대표_이미지도_저장한다() {
        when(mapper.selectPixelCharacter(CHAR)).thenReturn(character("N"));
        when(mapper.selectHeldItems(CHAR)).thenReturn(List.of());
        when(fileStore.store(any(byte[].class), any(), anyString(), eq(FileCategory.PET_WEAR), any(), anyString())).thenReturn(70L);

        service.saveEquippedImage(99L, true, CHAR, new EquippedImageSaveRequest(png(512), null));

        verify(petAuthorizer, never()).checkPrimary(anyLong(), anyLong());
        verify(mapper).updateWearImage(CHAR, 70L, "99");
    }

    @Test
    void 대표_이미지가_있으면_결과_사진보다_먼저_준다() {
        PixelCharacter character = character("N");
        character.setWearImgFileSn(70L);
        when(mapper.selectByPetSn(PET)).thenReturn(character);
        StoredFile wear = new StoredFile(new byte[] {7}, "image/png", "wear-3.png");
        when(fileStore.load(70L)).thenReturn(wear);

        assertThat(service.getCharacterImage(MBR, PET, CharacterImagePart.FULL)).isSameAs(wear);
        verify(mapper, never()).selectCurrentPhoto(anyLong());
    }

    @Test
    void 오류_확인_중이면_대표_이미지가_있어도_기본_이미지를_준다() {
        PixelCharacter character = character("Y");
        character.setWearImgFileSn(70L);
        when(mapper.selectByPetSn(PET)).thenReturn(character);
        when(mapper.selectPetProfile(PET)).thenReturn(pet("PETC0001"));

        assertThat(service.getCharacterImage(MBR, PET, CharacterImagePart.FULL).orgnlFileNm())
                .isEqualTo("character/default-dog.png");
        verify(fileStore, never()).load(anyLong());
    }
}
