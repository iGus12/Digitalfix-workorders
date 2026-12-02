package com.digitalfix.workorders.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public record WorkOrderEvent(

        UUID eventId,
        String eventType,
        Long orderId,
        String serviceName,
        String status,
        LocalDateTime createdAt,
        LocalDateTime closedAt,
        LocalDateTime timestamp,
        String usuario,
        String rol

) {
}