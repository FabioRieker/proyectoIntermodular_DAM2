package com.vulnfollowup.dto;

import java.time.Instant;

import com.vulnfollowup.model.RemediationEvent;

public record RemediationEventResponse(
        Instant occurredAt,
        String actorEmail,
        String previousStatus,
        String newStatus,
        String comment,
        String evidence) {

    public static RemediationEventResponse of(RemediationEvent event) {
        return new RemediationEventResponse(event.getOccurredAt(), event.getActor().getEmail(),
            event.getPreviousStatus(), event.getNewStatus(), event.getComment(), event.getEvidence());
    }

}
