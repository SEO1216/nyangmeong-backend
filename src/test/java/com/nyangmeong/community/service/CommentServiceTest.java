package com.nyangmeong.community.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.nyangmeong.community.domain.Comment;
import com.nyangmeong.community.domain.LostReport;
import com.nyangmeong.community.domain.Post;
import com.nyangmeong.community.dto.CommentCreateRequest;
import com.nyangmeong.community.dto.CommentResponse;
import com.nyangmeong.community.dto.CommentSummary;
import com.nyangmeong.community.dto.PostAuthor;
import com.nyangmeong.community.mapper.CommentMapper;
import com.nyangmeong.community.mapper.LostReportMapper;
import com.nyangmeong.community.mapper.PostMapper;
import com.nyangmeong.global.auth.OwnerAuthorizer;
import com.nyangmeong.global.error.CustomException;
import com.nyangmeong.global.error.ErrorCode;
import com.nyangmeong.global.notification.EventPublisher;
import com.nyangmeong.global.notification.NotificationEvent;
import com.nyangmeong.global.notification.NotificationType;
import com.nyangmeong.global.validation.ProfanityFilter;
import com.nyangmeong.pet.domain.CareMission;

/**
 * [검사 - 댓글·대댓글 목록·등록·삭제]
 */
class CommentServiceTest {

    private static final Long MBR = 1L;
    private static final Long OTHER = 2L;
    private static final Long PST = 7L;
    private static final Long NEW_CMNT = 99L;
    private static final String NORMAL = "CMUC0003";

    private final CommentMapper commentMapper = mock(CommentMapper.class);
    private final PostMapper postMapper = mock(PostMapper.class);
    private final LostReportMapper lostReportMapper = mock(LostReportMapper.class);
    private final PetStoryMissionReflector missionReflector = mock(PetStoryMissionReflector.class);
    private final EventPublisher eventPublisher = mock(EventPublisher.class);
    private final CommentService service = new CommentService(commentMapper, postMapper, lostReportMapper,
            new OwnerAuthorizer(), missionReflector, mock(ProfanityFilter.class), eventPublisher);

    private Comment comment(Long cmntSn, Long prntCmntSn, Long pstSn, Long mbrSn) {
        Comment comment = new Comment();
        comment.setCmntSn(cmntSn);
        comment.setPrntCmntSn(prntCmntSn);
        comment.setPstSn(pstSn);
        comment.setMbrSn(mbrSn);
        comment.setCmntCn("댓글");
        comment.setRegDt(LocalDateTime.of(2026, 10, 26, 9, 0));
        return comment;
    }

    /** 등록한 댓글을 다시 조회하면 돌려주도록 준비 */
    private void stubInsert() {
        when(postMapper.selectPost(PST, NORMAL)).thenReturn(new Post());
        PostAuthor author = new PostAuthor();
        author.setMbrNcnm("닉네임");
        author.setMbrAtchFileSn(25L);
        when(postMapper.selectAuthor(MBR)).thenReturn(author);
        doAnswer(invocation -> {
            Comment arg = invocation.getArgument(0);
            arg.setCmntSn(NEW_CMNT);
            when(commentMapper.selectComment(NEW_CMNT))
                    .thenReturn(comment(NEW_CMNT, arg.getPrntCmntSn(), PST, MBR));
            return 1;
        }).when(commentMapper).insertComment(any(Comment.class));
    }

    private Long savedParent() {
        ArgumentCaptor<Comment> saved = ArgumentCaptor.forClass(Comment.class);
        verify(commentMapper).insertComment(saved.capture());
        return saved.getValue().getPrntCmntSn();
    }

    private void assertError(Runnable call, ErrorCode expected) {
        assertThatThrownBy(call::run).isInstanceOfSatisfying(CustomException.class,
                e -> assertThat(e.getErrorCode()).isEqualTo(expected));
    }

    @Test
    void 최상위_댓글을_등록하면_부모_없이_저장하고_닉네임을_돌려준다() {
        stubInsert();

        CommentResponse res = service.create(MBR, PST, new CommentCreateRequest("댓글", null));

        assertThat(savedParent()).isNull();
        assertThat(res.cmntSn()).isEqualTo(NEW_CMNT);
        assertThat(res.mbrNcnm()).isEqualTo("닉네임");
        assertThat(res.mbrAtchFileSn()).isEqualTo(25L);
    }

    @Test
    void 펫이야기_글의_댓글과_대댓글은_케어미션에_반영한다() {
        stubInsert();
        Post story = new Post();
        story.setBbsCd("CMUC0001");
        when(postMapper.selectPost(PST, NORMAL)).thenReturn(story);
        when(commentMapper.selectComment(10L)).thenReturn(comment(10L, null, PST, OTHER));

        service.create(MBR, PST, new CommentCreateRequest("댓글", null));
        service.create(MBR, PST, new CommentCreateRequest("답글", 10L));

        verify(missionReflector, times(2)).reflectAfterCommit(MBR, CareMission.PET_STORY_COMMENT);
    }

    @Test
    void 펫이야기가_아닌_글의_댓글은_케어미션에_반영하지_않는다() {
        stubInsert();
        for (String bbsCd : new String[] { "CMUC0024", "CMUC0028" }) {
            Post other = new Post();
            other.setBbsCd(bbsCd);
            when(postMapper.selectPost(PST, NORMAL)).thenReturn(other);

            service.create(MBR, PST, new CommentCreateRequest("댓글", null));
        }

        verify(missionReflector, never()).reflectAfterCommit(any(), any());
    }

    @Test
    void 최상위_댓글에_답글을_달면_그_댓글이_부모() {
        stubInsert();
        when(commentMapper.selectComment(10L)).thenReturn(comment(10L, null, PST, OTHER));

        service.create(MBR, PST, new CommentCreateRequest("답글", 10L));

        assertThat(savedParent()).isEqualTo(10L);
    }

    @Test
    void 대댓글에_답글을_달면_원_댓글_스레드에_이어서_붙는다() {
        stubInsert();
        when(commentMapper.selectComment(20L)).thenReturn(comment(20L, 10L, PST, OTHER));

        service.create(MBR, PST, new CommentCreateRequest("답글의 답글", 20L));

        assertThat(savedParent()).isEqualTo(10L);
    }

    @Test
    void 다른_글이나_삭제된_댓글을_부모로_하면_404() {
        when(postMapper.selectPost(PST, NORMAL)).thenReturn(new Post());
        when(commentMapper.selectComment(10L)).thenReturn(comment(10L, null, 8L, OTHER));

        assertError(() -> service.create(MBR, PST, new CommentCreateRequest("답글", 10L)),
                ErrorCode.COMMENT_NOT_FOUND);
        assertError(() -> service.create(MBR, PST, new CommentCreateRequest("답글", 11L)),
                ErrorCode.COMMENT_NOT_FOUND);
        verify(commentMapper, never()).insertComment(any(Comment.class));
    }

    private static final Long POST_OWNER = 3L;

    private void stubPost(String bbsCd) {
        stubInsert();
        Post post = new Post();
        post.setPstSn(PST);
        post.setMbrSn(POST_OWNER);
        post.setBbsCd(bbsCd);
        when(postMapper.selectPost(PST, NORMAL)).thenReturn(post);
    }

    private List<NotificationEvent> published() {
        ArgumentCaptor<NotificationEvent> captor = ArgumentCaptor.forClass(NotificationEvent.class);
        verify(eventPublisher, atLeast(0)).publish(captor.capture());
        return captor.getAllValues();
    }

    @Test
    void 남의_글에_댓글을_달면_글_작성자에게_알림_1건() {
        stubPost("CMUC0001");

        service.create(MBR, PST, new CommentCreateRequest("댓글", null));

        List<NotificationEvent> events = published();
        assertThat(events).hasSize(1);
        assertThat(events.get(0).mbrSn()).isEqualTo(POST_OWNER);
        assertThat(events.get(0).type()).isEqualTo(NotificationType.COMMUNITY);
        assertThat(events.get(0).notiTtl()).isEqualTo("내 글에 댓글이 달렸어요");
        assertThat(events.get(0).notiCn()).isEqualTo("닉네임: 댓글");
        assertThat(events.get(0).mvmnPath()).isEqualTo("/community/posts/" + PST);
    }

    @Test
    void 내_글에_내가_댓글을_달면_알림이_없다() {
        stubPost("CMUC0001");
        when(postMapper.selectAuthor(POST_OWNER)).thenReturn(new PostAuthor());

        service.create(POST_OWNER, PST, new CommentCreateRequest("댓글", null));

        assertThat(published()).isEmpty();
    }

    @Test
    void 남의_댓글에_답글을_달면_댓글_작성자와_글_작성자에게_알림() {
        stubPost("CMUC0001");
        when(commentMapper.selectComment(10L)).thenReturn(comment(10L, null, PST, OTHER));

        service.create(MBR, PST, new CommentCreateRequest("답글", 10L));

        List<NotificationEvent> events = published();
        assertThat(events).extracting(NotificationEvent::mbrSn).containsExactly(OTHER, POST_OWNER);
        assertThat(events.get(0).notiTtl()).isEqualTo("내 댓글에 답글이 달렸어요");
        assertThat(events.get(1).notiTtl()).isEqualTo("내 글에 댓글이 달렸어요");
    }

    @Test
    void 글_작성자의_댓글에_답글을_달면_답글_알림_1건() {
        stubPost("CMUC0001");
        when(commentMapper.selectComment(10L)).thenReturn(comment(10L, null, PST, POST_OWNER));

        service.create(MBR, PST, new CommentCreateRequest("답글", 10L));

        List<NotificationEvent> events = published();
        assertThat(events).hasSize(1);
        assertThat(events.get(0).mbrSn()).isEqualTo(POST_OWNER);
        assertThat(events.get(0).notiTtl()).isEqualTo("내 댓글에 답글이 달렸어요");
    }

    @Test
    void 내_댓글에_내가_답글을_달면_글_작성자에게만_알림() {
        stubPost("CMUC0001");
        when(commentMapper.selectComment(10L)).thenReturn(comment(10L, null, PST, MBR));

        service.create(MBR, PST, new CommentCreateRequest("답글", 10L));

        assertThat(published()).extracting(NotificationEvent::mbrSn).containsExactly(POST_OWNER);
    }

    @Test
    void 대댓글에_단_답글은_그_대댓글_작성자에게_알림() {
        stubPost("CMUC0001");
        when(commentMapper.selectComment(20L)).thenReturn(comment(20L, 10L, PST, OTHER));
        when(postMapper.selectAuthor(OTHER)).thenReturn(new PostAuthor());

        service.create(MBR, PST, new CommentCreateRequest("답글의 답글", 20L));

        List<NotificationEvent> events = published();
        assertThat(events).extracting(NotificationEvent::mbrSn).containsExactly(OTHER, POST_OWNER);
        assertThat(events.get(0).notiTtl()).isEqualTo("내 댓글에 답글이 달렸어요");
    }

    @Test
    void 실종_글의_댓글_알림은_실종센터_상세_경로() {
        stubPost("CMUC0024");
        LostReport lostReport = new LostReport();
        lostReport.setLostTpofSn(55L);
        lostReport.setLostTpofSttsCd("CMUC0006");
        when(lostReportMapper.selectByPstSn(PST)).thenReturn(lostReport);

        service.create(MBR, PST, new CommentCreateRequest("제보", null));

        assertThat(published()).extracting(NotificationEvent::mvmnPath).containsExactly("/community/missing/55");
    }

    private void stubFoundLostReport() {
        Post post = new Post();
        post.setMbrSn(MBR);
        when(postMapper.selectPost(PST, NORMAL)).thenReturn(post);
        com.nyangmeong.community.domain.LostReport lostReport = new com.nyangmeong.community.domain.LostReport();
        lostReport.setLostTpofSttsCd("CMUC0007");
        when(lostReportMapper.selectByPstSn(PST)).thenReturn(lostReport);
    }

    private CommentSummary summary(String cmntCn) {
        CommentSummary summary = new CommentSummary();
        summary.setCmntCn(cmntCn);
        return summary;
    }

    private static final String WITH_PHONE = "010-1234-5678로 연락드렸어요";

    @Test
    void 찾았어요_글의_댓글은_다른_회원에게_전화번호를_가려_보인다() {
        stubFoundLostReport();
        when(commentMapper.selectList(PST, OTHER))
                .thenReturn(new ArrayList<>(List.of(summary(WITH_PHONE), summary("제보 고마워요, 보리를 찾았어요"))));

        List<CommentSummary> res = service.search(OTHER, PST);

        assertThat(res).extracting(CommentSummary::getCmntCn)
                .containsExactly("010-****-5678로 연락드렸어요", "제보 고마워요, 보리를 찾았어요");
    }

    @Test
    void 찾았어요_글의_댓글은_작성자에게는_원문_그대로_보인다() {
        stubFoundLostReport();
        when(commentMapper.selectList(PST, MBR)).thenReturn(new ArrayList<>(List.of(summary(WITH_PHONE))));

        List<CommentSummary> res = service.search(MBR, PST);

        assertThat(res).extracting(CommentSummary::getCmntCn).containsExactly(WITH_PHONE);
    }

    @Test
    void 실종_중인_글의_댓글은_다른_회원에게도_원문_그대로_보인다() {
        Post post = new Post();
        post.setMbrSn(MBR);
        when(postMapper.selectPost(PST, NORMAL)).thenReturn(post);
        LostReport lostReport = new LostReport();
        lostReport.setLostTpofSttsCd("CMUC0006");
        when(lostReportMapper.selectByPstSn(PST)).thenReturn(lostReport);
        when(commentMapper.selectList(PST, OTHER)).thenReturn(new ArrayList<>(List.of(summary(WITH_PHONE))));

        List<CommentSummary> res = service.search(OTHER, PST);

        assertThat(res).extracting(CommentSummary::getCmntCn).containsExactly(WITH_PHONE);
    }

    @Test
    void 찾았어요_글에는_댓글을_달_수_없다() {
        stubFoundLostReport();

        assertError(() -> service.create(OTHER, PST, new CommentCreateRequest("제보", null)),
                ErrorCode.LOST_REPORT_CLOSED);
        verify(commentMapper, never()).insertComment(any(Comment.class));
    }

    @Test
    void 없는_글에는_댓글을_달_수_없다() {
        assertError(() -> service.create(MBR, PST, new CommentCreateRequest("댓글", null)),
                ErrorCode.POST_NOT_FOUND);
        assertError(() -> service.search(MBR, PST), ErrorCode.POST_NOT_FOUND);
    }

    @Test
    void 목록은_로그인_회원_번호로_본인_댓글을_표시한다() {
        when(postMapper.selectPost(PST, NORMAL)).thenReturn(new Post());

        service.search(MBR, PST);

        verify(commentMapper).selectList(PST, MBR);
    }

    @Test
    void 본인_댓글은_삭제_처리한다() {
        when(commentMapper.selectComment(10L)).thenReturn(comment(10L, null, PST, MBR));

        service.delete(MBR, PST, 10L);

        verify(commentMapper).updateDeleted(10L);
    }

    @Test
    void 남의_댓글은_삭제할_수_없다() {
        when(commentMapper.selectComment(10L)).thenReturn(comment(10L, null, PST, OTHER));

        assertError(() -> service.delete(MBR, PST, 10L), ErrorCode.NOT_OWNER);
        verify(commentMapper, never()).updateDeleted(anyLong());
    }

    @Test
    void 다른_글의_댓글이거나_이미_삭제된_댓글이면_404() {
        when(commentMapper.selectComment(10L)).thenReturn(comment(10L, null, 8L, MBR));

        assertError(() -> service.delete(MBR, PST, 10L), ErrorCode.COMMENT_NOT_FOUND);
        assertError(() -> service.delete(MBR, PST, 11L), ErrorCode.COMMENT_NOT_FOUND);
    }
}
