package com.nexusgrid.notification.application;

import java.time.Instant;
import java.util.UUID;

/**
 * In-memory notification record (no DB for the notification service).
 * In production, replace with a durable outbox to email/SMS provider.
 */
public record NotificationRecord(
    UUID    id,
    String  type,       // ORDER_CONFIRMED, ORDER_CANCELLED, etc.
    String  recipient,
    String  subject,
    String  body,
    Instant receivedAt
) {}
