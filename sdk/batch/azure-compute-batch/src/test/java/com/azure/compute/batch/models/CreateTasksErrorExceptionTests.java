// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.
package com.azure.compute.batch.models;

import com.azure.core.util.BinaryData;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class CreateTasksErrorExceptionTests {
    @Test
    public void taskAccessorsPreserveFailureAndPendingDetails() {
        BatchTaskCreateResult failure = BinaryData.fromString("{\"status\":\"clienterror\",\"taskId\":\"failed-task\"}")
            .toObject(BatchTaskCreateResult.class);
        BatchTaskCreateParameters pending = new BatchTaskCreateParameters("pending-task", "echo pending");
        CreateTasksErrorException exception = new CreateTasksErrorException("Task creation failed",
            new ArrayList<>(Collections.singletonList(failure)), new ArrayList<>(Collections.singletonList(pending)));

        assertEquals("Task creation failed", exception.getMessage());
        assertEquals(1, exception.getFailureTasks().size());
        assertSame(failure, exception.getFailureTasks().get(0));
        assertEquals("failed-task", exception.getFailureTasks().get(0).getTaskId());
        assertEquals(1, exception.getPendingTasks().size());
        assertSame(pending, exception.getPendingTasks().get(0));
        assertThrows(UnsupportedOperationException.class, () -> exception.getFailureTasks().clear());
        assertThrows(UnsupportedOperationException.class, () -> exception.getPendingTasks().clear());
    }

    @Test
    public void taskAccessorsPreserveEmptyLists() {
        CreateTasksErrorException exception
            = new CreateTasksErrorException("No tasks created", Collections.emptyList(), Collections.emptyList());

        assertTrue(exception.getFailureTasks().isEmpty());
        assertTrue(exception.getPendingTasks().isEmpty());
    }
}
