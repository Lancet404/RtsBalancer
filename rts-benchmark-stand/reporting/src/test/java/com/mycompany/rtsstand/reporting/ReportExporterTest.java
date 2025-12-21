package com.mycompany.rtsstand.reporting;

import org.junit.jupiter.api.Test;

import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Тесты для ReportExporter.
 */
class ReportExporterTest {

    @Test
    void testReportExporterCreation() {
        ReportExporter exporter = new ReportExporter();
        assertNotNull(exporter);
    }

    @Test
    void testExportCsv() {
        ReportExporter exporter = new ReportExporter();
        // Проверяем, что метод не выбрасывает исключений
        assertDoesNotThrow(() -> exporter.exportCsv(Paths.get("test.csv")));
    }

    @Test
    void testExportJson() {
        ReportExporter exporter = new ReportExporter();
        assertDoesNotThrow(() -> exporter.exportJson(Paths.get("test.json")));
    }

    @Test
    void testExportHtml() {
        ReportExporter exporter = new ReportExporter();
        assertDoesNotThrow(() -> exporter.exportHtml(Paths.get("test.html")));
    }
}

