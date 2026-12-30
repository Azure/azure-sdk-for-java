// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.core.amqp.implementation;

import com.azure.core.amqp.exception.AmqpErrorCondition;
import com.azure.core.amqp.exception.AmqpErrorContext;
import com.azure.core.amqp.exception.AmqpException;
import com.azure.core.amqp.exception.OperationCancelledException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import reactor.core.Exceptions;

import java.util.concurrent.TimeoutException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests for {@link RecoveryKind#classify(Throwable)}.
 */
class RecoveryKindTest {

    @ParameterizedTest
    @EnumSource(
        value = AmqpErrorCondition.class,
        names = { "LINK_DETACH_FORCED", "CONNECTION_FORCED", "NOT_FOUND", "RESOURCE_LIMIT_EXCEEDED", "TIMEOUT_ERROR" })
    void retryExhaustionPreservesRecoveryTier(AmqpErrorCondition condition) {
        final AmqpException cause = new AmqpException(true, condition, "original failure", null);
        assertEquals(RecoveryKind.classify(cause),
            RecoveryKind.classify(Exceptions.retryExhausted("inner retry", cause)));
    }

    @Test
    void nullErrorReturnsNone() {
        assertEquals(RecoveryKind.NONE, RecoveryKind.classify(null));
    }

    @Test
    void timeoutExceptionReturnsNone() {
        assertEquals(RecoveryKind.NONE, RecoveryKind.classify(new TimeoutException("timed out")));
    }

    @Test
    void serverBusyReturnsNone() {
        final AmqpException error = new AmqpException(true, AmqpErrorCondition.SERVER_BUSY_ERROR, "server busy", null);
        assertEquals(RecoveryKind.NONE, RecoveryKind.classify(error));
    }

    @Test
    void timeoutErrorConditionReturnsNone() {
        final AmqpException error = new AmqpException(true, AmqpErrorCondition.TIMEOUT_ERROR, "timeout", null);
        assertEquals(RecoveryKind.NONE, RecoveryKind.classify(error));
    }

    @Test
    void linkDetachForcedReturnsLink() {
        final AmqpException error
            = new AmqpException(true, AmqpErrorCondition.LINK_DETACH_FORCED, "detach forced", null);
        assertEquals(RecoveryKind.LINK, RecoveryKind.classify(error));
    }

    @Test
    void linkStolenReturnsLink() {
        final AmqpException error = new AmqpException(true, AmqpErrorCondition.LINK_STOLEN, "link stolen", null);
        assertEquals(RecoveryKind.LINK, RecoveryKind.classify(error));
    }

    @Test
    void transientAmqpErrorWithoutConditionReturnsLink() {
        final AmqpException error = new AmqpException(true, "transient error", null, null);
        assertEquals(RecoveryKind.LINK, RecoveryKind.classify(error));
    }

    @Test
    void connectionForcedReturnsConnection() {
        final AmqpException error
            = new AmqpException(true, AmqpErrorCondition.CONNECTION_FORCED, "connection forced", null);
        assertEquals(RecoveryKind.CONNECTION, RecoveryKind.classify(error));
    }

    @Test
    void connectionFramingErrorReturnsConnection() {
        final AmqpException error
            = new AmqpException(true, AmqpErrorCondition.CONNECTION_FRAMING_ERROR, "framing error", null);
        assertEquals(RecoveryKind.CONNECTION, RecoveryKind.classify(error));
    }

    @Test
    void internalErrorReturnsConnection() {
        final AmqpException error = new AmqpException(true, AmqpErrorCondition.INTERNAL_ERROR, "internal error", null);
        assertEquals(RecoveryKind.CONNECTION, RecoveryKind.classify(error));
    }

    @Test
    void protonIoReturnsConnection() {
        final AmqpException error = new AmqpException(true, AmqpErrorCondition.PROTON_IO, "io error", null);
        assertEquals(RecoveryKind.CONNECTION, RecoveryKind.classify(error));
    }

    @Test
    void connectionRedirectReturnsConnection() {
        final AmqpException error = new AmqpException(true, AmqpErrorCondition.CONNECTION_REDIRECT, "redirect", null);
        assertEquals(RecoveryKind.CONNECTION, RecoveryKind.classify(error));
    }

    @Test
    void linkRedirectReturnsLink() {
        final AmqpException error = new AmqpException(true, AmqpErrorCondition.LINK_REDIRECT, "redirect", null);
        assertEquals(RecoveryKind.LINK, RecoveryKind.classify(error));
    }

    @Test
    void transferLimitExceededReturnsLink() {
        final AmqpException error
            = new AmqpException(true, AmqpErrorCondition.TRANSFER_LIMIT_EXCEEDED, "transfer limit", null);
        assertEquals(RecoveryKind.LINK, RecoveryKind.classify(error));
    }

    @Test
    void argumentErrorReturnsFatal() {
        final AmqpException error = new AmqpException(false, AmqpErrorCondition.ARGUMENT_ERROR, "bad argument", null);
        assertEquals(RecoveryKind.FATAL, RecoveryKind.classify(error));
    }

    @Test
    void notFoundReturnsFatal() {
        final AmqpException error = new AmqpException(false, AmqpErrorCondition.NOT_FOUND, "not found", null);
        assertEquals(RecoveryKind.FATAL, RecoveryKind.classify(error));
    }

    @Test
    void transientNotFoundFromExceptionUtilReturnsLink() {
        final AmqpException error
            = (AmqpException) ExceptionUtil.toException(AmqpErrorCondition.NOT_FOUND.getErrorCondition(),
                "An entity was not found.", new AmqpErrorContext("test.servicebus.windows.net"));
        assertTrue(error.isTransient());
        assertEquals(RecoveryKind.LINK, RecoveryKind.classify(error));
    }

    @Test
    void messageNotFoundFromExceptionUtilReturnsFatal() {
        final AmqpException error
            = (AmqpException) ExceptionUtil.toException(AmqpErrorCondition.MESSAGE_NOT_FOUND.getErrorCondition(),
                "The message sequence number is unavailable.", new AmqpErrorContext("test.servicebus.windows.net"));
        assertFalse(error.isTransient());
        assertEquals(RecoveryKind.FATAL, RecoveryKind.classify(error));
        assertEquals(RecoveryKind.FATAL, RecoveryKind.classify(Exceptions.retryExhausted("inner retry", error)));
    }

    @Test
    void unauthorizedAccessReturnsFatal() {
        final AmqpException error
            = new AmqpException(false, AmqpErrorCondition.UNAUTHORIZED_ACCESS, "unauthorized", null);
        assertEquals(RecoveryKind.FATAL, RecoveryKind.classify(error));
    }

    @Test
    void payloadSizeExceededReturnsFatal() {
        final AmqpException error
            = new AmqpException(false, AmqpErrorCondition.LINK_PAYLOAD_SIZE_EXCEEDED, "too large", null);
        assertEquals(RecoveryKind.FATAL, RecoveryKind.classify(error));
    }

    @Test
    void notAllowedReturnsFatal() {
        final AmqpException error = new AmqpException(false, AmqpErrorCondition.NOT_ALLOWED, "not allowed", null);
        assertEquals(RecoveryKind.FATAL, RecoveryKind.classify(error));
    }

    @Test
    void nonTransientAmqpErrorReturnsFatal() {
        final AmqpException error = new AmqpException(false, "permanent error", null, null);
        assertEquals(RecoveryKind.FATAL, RecoveryKind.classify(error));
    }

    @Test
    void requestResponseChannelClosedReturnsLink() {
        final RequestResponseChannelClosedException error = new RequestResponseChannelClosedException("channel closed");
        assertEquals(RecoveryKind.LINK, RecoveryKind.classify(error));
    }

    @Test
    void unknownExceptionReturnsFatal() {
        assertEquals(RecoveryKind.FATAL, RecoveryKind.classify(new RuntimeException("unknown")));
    }

    @Test
    void sessionLockLostReturnsLink() {
        final AmqpException error
            = new AmqpException(true, AmqpErrorCondition.SESSION_LOCK_LOST, "session lock lost", null);
        assertEquals(RecoveryKind.LINK, RecoveryKind.classify(error));
    }

    @Test
    void messageLockLostReturnsFatal() {
        final AmqpException error
            = new AmqpException(false, AmqpErrorCondition.MESSAGE_LOCK_LOST, "message lock lost", null);
        assertEquals(RecoveryKind.FATAL, RecoveryKind.classify(error));
    }

    @Test
    void storeLockLostReturnsFatal() {
        final AmqpException error
            = new AmqpException(false, AmqpErrorCondition.STORE_LOCK_LOST_ERROR, "store lock lost", null);
        assertEquals(RecoveryKind.FATAL, RecoveryKind.classify(error));
    }

    @Test
    void operationCancelledReturnsLink() {
        final AmqpException error = new AmqpException(true, AmqpErrorCondition.OPERATION_CANCELLED, "cancelled", null);
        assertEquals(RecoveryKind.LINK, RecoveryKind.classify(error));
    }

    @Test
    void abortedSendWithoutErrorConditionReturnsLink() {
        assertEquals(RecoveryKind.LINK, RecoveryKind.classify(new OperationCancelledException("Released", null)));
        assertEquals(RecoveryKind.LINK, RecoveryKind.classify(
            new OperationCancelledException("Delivery advance failed", new IllegalStateException("advance"), null)));
    }

    @ParameterizedTest
    @EnumSource(value = AmqpErrorCondition.class, names = { "SESSION_CANNOT_BE_LOCKED", "SESSION_NOT_FOUND" })
    void namedSessionAcquisitionFailureReturnsFatal(AmqpErrorCondition condition) {
        final AmqpException error = new AmqpException(false, condition, "The requested session is unavailable.", null);
        assertEquals(RecoveryKind.FATAL, RecoveryKind.classify(error));
    }

    @Test
    void resourceLimitExceededReturnsNone() {
        final AmqpException error
            = new AmqpException(true, AmqpErrorCondition.RESOURCE_LIMIT_EXCEEDED, "resource limit", null);
        assertEquals(RecoveryKind.NONE, RecoveryKind.classify(error));
    }

    @Test
    void illegalStateExceptionDisposedMessageReturnsLink() {
        // Matches ReactorSender.send() message: "connectionId[%s] linkName[%s] Cannot publish message when disposed."
        assertEquals(RecoveryKind.LINK, RecoveryKind.classify(
            new IllegalStateException("connectionId[abc] linkName[xyz] Cannot publish message when disposed.")));
    }

    @Test
    void illegalStateExceptionDisposedDataBatchReturnsLink() {
        // Matches ReactorSender.send(List) message:
        // "connectionId[%s] linkName[%s] Cannot publish data batch when disposed."
        assertEquals(RecoveryKind.LINK, RecoveryKind.classify(
            new IllegalStateException("connectionId[abc] linkName[xyz] Cannot publish data batch when disposed.")));
    }

    @Test
    void illegalStateExceptionUnrelatedToDisposedReturnsFatal() {
        // Non-disposed IllegalStateException must remain FATAL (genuine application or SDK bug).
        assertEquals(RecoveryKind.FATAL, RecoveryKind.classify(new IllegalStateException("some unexpected state")));
    }

    @Test
    void illegalStateExceptionConnectionDisposedReturnsFatal() {
        // "Connection is disposed. Cannot get management instance." contains "disposed" but NOT
        // "Cannot publish" — must remain FATAL to avoid misclassifying connection-level disposal.
        assertEquals(RecoveryKind.FATAL, RecoveryKind
            .classify(new IllegalStateException("Connection is disposed. Cannot get management instance.")));
    }
}
