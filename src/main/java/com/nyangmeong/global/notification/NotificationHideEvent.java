package com.nyangmeong.global.notification;

import java.util.Objects;

/**
 * [인앱 알림 숨김 이벤트]
 * - EventPublisher.publish() 로만 발행 -> notification 도메인이 커밋 뒤 같은 회원·이동 경로의 알림을 숨긴다
 * - 읽음 여부와 상관없이 숨김 시각(AUTO_HIDE_DT)을 지금으로 바꾼다 (기간이 지나 숨겨진 알림과 같은 처리)
 */
public record NotificationHideEvent(Long mbrSn, String mvmnPath) {

    public NotificationHideEvent {
        Objects.requireNonNull(mbrSn, "mbrSn");
        Objects.requireNonNull(mvmnPath, "mvmnPath");
    }
}
