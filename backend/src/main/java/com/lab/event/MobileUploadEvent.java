package com.lab.event;

import com.lab.dto.MobileUploadImage;
import org.springframework.context.ApplicationEvent;

/**
 * 移动端上传事件
 *
 * @author lab
 */
public class MobileUploadEvent extends ApplicationEvent {

    private final String eventType;
    private final String sessionId;
    private final MobileUploadImage image;
    private final String imageId;

    public MobileUploadEvent(Object source, String eventType, String sessionId) {
        super(source);
        this.eventType = eventType;
        this.sessionId = sessionId;
        this.image = null;
        this.imageId = null;
    }

    public MobileUploadEvent(Object source, String eventType, String sessionId, MobileUploadImage image) {
        super(source);
        this.eventType = eventType;
        this.sessionId = sessionId;
        this.image = image;
        this.imageId = null;
    }

    public MobileUploadEvent(Object source, String eventType, String sessionId, String imageId) {
        super(source);
        this.eventType = eventType;
        this.sessionId = sessionId;
        this.image = null;
        this.imageId = imageId;
    }

    public String getEventType() {
        return eventType;
    }

    public String getSessionId() {
        return sessionId;
    }

    public MobileUploadImage getImage() {
        return image;
    }

    public String getImageId() {
        return imageId;
    }
}
