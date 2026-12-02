package com.nyangmeong.notification.service;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;

import com.nyangmeong.global.notification.NotificationHideEvent;

/**
 * [검사 - 알림 이벤트 리스너: 숨김]
 */
class NotificationEventListenerTest {

    private final NotificationService notificationService = mock(NotificationService.class);
    private final CareScheduleAlarmService careScheduleAlarmService = mock(CareScheduleAlarmService.class);
    private final NotificationEventListener listener = new NotificationEventListener(notificationService,
            careScheduleAlarmService);

    private final NotificationHideEvent event = new NotificationHideEvent(7L, "/mypage/invitations/9");

    @Test
    void 숨김_이벤트를_받으면_회원과_경로를_그대로_숨김_처리에_넘긴다() {
        listener.handle(event);

        verify(notificationService).hideByPath(7L, "/mypage/invitations/9");
    }

    @Test
    void 숨김_처리에서_예외가_나도_밖으로_던지지_않는다() {
        doThrow(new IllegalStateException("db down")).when(notificationService).hideByPath(7L, "/mypage/invitations/9");

        assertThatCode(() -> listener.handle(event)).doesNotThrowAnyException();
    }
}
