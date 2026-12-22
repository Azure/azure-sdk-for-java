// Copyright (c) Microsoft Corporation. All rights reserved.
// Licensed under the MIT License.

package com.azure.monitor.query.implementation.logs.models;

import com.azure.monitor.query.models.LogsQueryResult;
import com.azure.monitor.query.models.LogsTable;
import com.azure.monitor.query.models.LogsTableCell;
import com.azure.monitor.query.models.LogsTableRow;
import org.junit.jupiter.api.Test;

import java.util.AbstractSequentialList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.ListIterator;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class LogsQueryHelperTest {
    @Test
    public void convertsRowsWithoutRandomAccess() {
        List<Column> columns
            = new SequentialOnlyList<>(Arrays.asList(new Column().setName("id").setType(LogsColumnType.LONG),
                new Column().setName("name").setType(LogsColumnType.STRING)));
        List<List<Object>> rows = new SequentialOnlyList<>(Arrays
            .asList(new SequentialOnlyList<>(Arrays.asList(1, "a")), new SequentialOnlyList<>(Arrays.asList(2, "b"))));

        LogsQueryResult result = LogsQueryHelper
            .getLogsQueryResult(Collections.singletonList(new Table("PrimaryResult", columns, rows)), null, null, null);

        LogsTable table = result.getTable();
        assertEquals(4, table.getAllTableCells().size());
        assertEquals(2, table.getRows().size());
        for (int rowIndex = 0; rowIndex < 2; rowIndex++) {
            LogsTableRow row = table.getRows().get(rowIndex);
            assertEquals(rowIndex, row.getRowIndex());
            assertEquals(2, row.getRow().size());
            assertCell(row.getRow().get(0), "id", com.azure.monitor.query.models.LogsColumnType.LONG, 0, rowIndex,
                String.valueOf(rowIndex + 1));
            assertCell(row.getRow().get(1), "name", com.azure.monitor.query.models.LogsColumnType.STRING, 1, rowIndex,
                rowIndex == 0 ? "a" : "b");
        }
    }

    private static void assertCell(LogsTableCell cell, String columnName,
        com.azure.monitor.query.models.LogsColumnType columnType, int columnIndex, int rowIndex, String value) {
        assertEquals(columnName, cell.getColumnName());
        assertEquals(columnType, cell.getColumnType());
        assertEquals(columnIndex, cell.getColumnIndex());
        assertEquals(rowIndex, cell.getRowIndex());
        assertEquals(value, cell.getValueAsString());
    }

    /**
     * Mirrors the sequential LinkedLists produced by deserialization, failing if converted by index.
     */
    private static final class SequentialOnlyList<T> extends AbstractSequentialList<T> {
        private final List<T> values;

        private SequentialOnlyList(List<T> values) {
            this.values = values;
        }

        @Override
        public T get(int index) {
            throw new AssertionError("Rows, cells, and columns must not be accessed by index.");
        }

        @Override
        public ListIterator<T> listIterator(int index) {
            return values.listIterator(index);
        }

        @Override
        public int size() {
            return values.size();
        }
    }
}
