package com.enterprise.storage;


// Prosty obiekt przenoszacy naglowki i wiersze tabeli CSV do okien dialogowych.
import java.util.List;

public class CsvTableData {
    private final List<String> columns;
    private final List<List<String>> rows;

    public CsvTableData(List<String> columns, List<List<String>> rows) {
        this.columns = columns;
        this.rows = rows;
    }

    public List<String> getColumns() {
        return columns;
    }

    public List<List<String>> getRows() {
        return rows;
    }
}

