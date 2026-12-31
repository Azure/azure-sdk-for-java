// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.core.amqp.implementation;

import com.azure.core.amqp.exception.AmqpErrorCondition;
import com.azure.core.amqp.exception.AmqpException;
import com.azure.core.amqp.exception.OperationCancelledException;
import reactor.core.Exceptions;

import java.util.Locale;
import java.util.concurrent.TimeoutException;

/**
 * Classifies errors into recovery tiers, determining what resources should be closed
 * between retry attempts. This follows the tiered recovery pattern used by the Go, .NET,
 * Python, and JS Azure SDKs.
 *
 * <ul>
 *   <li>{@link #NONE} — Retry on the same link (server-busy, timeouts).</li>
 *   <li>{@link #LINK} — Close the send/receive link; next retry creates a fresh link on the same connection.</li>
 *   <li>{@link #CONNECTION} — Close the entire connection; next retry creates a fresh connection and link.</li>
 *   <li>{@link #FATAL} — Do not retry (unauthorized, not-found, message too large).</li>
 * </ul>
 */
public enum RecoveryKind {
    /**
     * No recovery needed — retry on the same link and connection.
     * Applies to: server-busy, timeouts, resource-limit-exceeded.
     */
    NONE,

    /**
     * Close the link before retrying, preserving a healthy shared session. The next retry creates
     * a fresh link on the same connection.
     * Applies to: link:detach-forced, link:stolen, transient AMQP errors on the link.
     */
    LINK,

    /**
     * Close the entire connection before retrying. The next retry creates a fresh connection,
     * session, and link.
     * Applies to: connection:forced, connection:framing-error, proton:io, internal-error.
     */
    CONNECTION,

    /**
     * Do not retry — the error is permanent.
     * Applies to: unauthorized-access, not-found, message-size-exceeded.
     */
    FATAL;

    /**
     * Classifies the given error into a {@link RecoveryKind} that determines what resources
     * should be invalidated between retry attempts.
     *
     * @param error The error to classify.
     * @return The recovery kind for the given error.
     */
    public static RecoveryKind classify(Throwable error) {
        while (Exceptions.isRetryExhausted(error) && error.getCause() != null) {
            error = error.getCause();
        }
        if (error == null) {
            return NONE;
        }

        // Timeouts — retry on same link, the link may still be healthy.
        if (error instanceof TimeoutException) {
            return NONE;
        }

        if (error instanceof OperationCancelledException) {
            return LINK;
        }

        if (error instanceof AmqpException) {
            final AmqpException amqpError = (AmqpException) error;
            final AmqpErrorCondition condition = amqpError.getErrorCondition();

            if (condition != null) {
                switch (condition) {
                    // Connection-level errors — close the entire connection.
                    case CONNECTION_FORCED:
                    case CONNECTION_FRAMING_ERROR:
                    case CONNECTION_REDIRECT:
                    case PROTON_IO:
                    case INTERNAL_ERROR:
                        return CONNECTION;

                    // Link-level errors — close the link, keep the connection.
                    case LINK_DETACH_FORCED:
                    case LINK_STOLEN:
                    case LINK_REDIRECT:
                    case PARTITION_NOT_OWNED_ERROR:
                    case TRANSFER_LIMIT_EXCEEDED:
                        // operation-cancelled can signal "AMQP layer unexpectedly aborted or disconnected"
                        // (e.g. ReceiverUnsettledDeliveries remote Released outcome), requiring link recovery.
                    case OPERATION_CANCELLED:
                        return LINK;

                    case NOT_FOUND:
                        return amqpError.isTransient() ? LINK : FATAL;

                    // Fatal errors — do not retry.
                    case UNAUTHORIZED_ACCESS:
                    case LINK_PAYLOAD_SIZE_EXCEEDED:
                    case NOT_ALLOWED:
                    case NOT_IMPLEMENTED:
                    case ENTITY_DISABLED_ERROR:
                    case ENTITY_ALREADY_EXISTS:
                    case PUBLISHER_REVOKED_ERROR:
                    case ARGUMENT_ERROR:
                    case ARGUMENT_OUT_OF_RANGE_ERROR:
                    case ILLEGAL_STATE:
                    case MESSAGE_NOT_FOUND:
                    case MESSAGE_LOCK_LOST:
                    case STORE_LOCK_LOST_ERROR:
                    case SESSION_CANNOT_BE_LOCKED:
                    case SESSION_NOT_FOUND:
                        return FATAL;

                    // Server-busy, timeouts, and resource-limit errors — retry on same link.
                    // RESOURCE_LIMIT_EXCEEDED is treated as transient here because ReactorSender
                    // groups it alongside SERVER_BUSY and TIMEOUT in its send-error retry logic.
                    case SERVER_BUSY_ERROR:
                    case TIMEOUT_ERROR:
                    case RESOURCE_LIMIT_EXCEEDED:
                        return NONE;

                    // Session/lock errors — link-level recovery.
                    // Session lock loss means the session link is invalid and
                    // a fresh link must be acquired for a new session.
                    case SESSION_LOCK_LOST:
                        return LINK;

                    default:
                        break;
                }
            }

            // Transient AMQP errors without a specific condition — link recovery.
            if (amqpError.isTransient()) {
                return LINK;
            }

            // Non-transient AMQP errors without a recognized condition — fatal.
            return FATAL;
        }

        // RequestResponseChannelClosedException — link-level (parent connection disposing).
        if (error instanceof RequestResponseChannelClosedException) {
            return LINK;
        }

        // IllegalStateException thrown by a disposed ReactorSender (e.g., "Cannot publish
        // message when disposed." or "Cannot publish data batch when disposed."). This is
        // a link-staleness signal: the link was closed (possibly by a concurrent recovery
        // path) before the in-flight send could complete. LINK recovery creates a fresh
        // link on the next retry.
        // Match both "Cannot publish" and "disposed" to avoid misclassifying unrelated
        // disposal signals (e.g., "Connection is disposed. Cannot get management instance.").
        if (error instanceof IllegalStateException) {
            final String msg = error.getMessage();
            if (msg != null) {
                final String normalizedMsg = msg.toLowerCase(Locale.ROOT);
                if (normalizedMsg.contains("cannot publish") && normalizedMsg.contains("disposed")) {
                    return LINK;
                }
            }
        }

        // Unknown non-AMQP errors — treat as fatal (don't retry application or SDK bugs).
        // The Go SDK defaults to CONNECTION for unknown errors, but those are AMQP-layer
        // errors (io.EOF, net.Error). Java's non-AMQP exceptions (e.g., AzureException,
        // RuntimeException) should fail fast rather than trigger connection recovery.
        return FATAL;
    }
}
