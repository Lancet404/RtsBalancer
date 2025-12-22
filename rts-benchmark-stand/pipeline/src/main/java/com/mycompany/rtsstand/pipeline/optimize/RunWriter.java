package com.mycompany.rtsstand.pipeline.optimize;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.mycompany.rtsstand.dashboard.MatchRecord;
import com.mycompany.rtsstand.dashboard.RunSummary;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

final class RunWriter {

    private static final ObjectMapper JSON = JsonMapper.builder()
            .findAndAddModules()
            .configure(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS, true)
            .build();

    private RunWriter() {
    }

    static void writeJson(Path file, Object obj) throws IOException {
        Files.createDirectories(file.getParent());
        JSON.writerWithDefaultPrettyPrinter().writeValue(file.toFile(), obj);
    }

    static void writeSummary(Path runDir, RunSummary summary) throws IOException {
        writeJson(runDir.resolve("summary.json"), summary);
    }

    static void writeVerifierReport(Path runDir, com.mycompany.rtsstand.dashboard.VerifierReport report) throws IOException {
        writeJson(runDir.resolve("verifier_report.json"), report);
    }

    static void writeRunJson(Path runDir, Map<String, Object> runJson) throws IOException {
        writeJson(runDir.resolve("run.json"), runJson);
    }

    /**
     * matches.csv для dashboard: botA,botB,winner,duration,apmA,apmB
     */
    static void writeMatchesCsv(Path runDir, List<MatchRecord> matches) throws IOException {
        Path file = runDir.resolve("matches.csv");
        try (BufferedWriter w = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            w.write("botA,botB,winner,duration,apmA,apmB\n");
            for (MatchRecord m : matches) {
                w.write(escape(m.botA()));
                w.write(",");
                w.write(escape(m.botB()));
                w.write(",");
                w.write(escape(m.winner()));
                w.write(",");
                w.write(Double.toString(m.duration()));
                w.write(",");
                w.write(Double.toString(m.apmA()));
                w.write(",");
                w.write(Double.toString(m.apmB()));
                w.write("\n");
            }
        }
    }

    private static String escape(String s) {
        if (s == null) return "";
        if (!s.contains(",") && !s.contains("\"") && !s.contains("\n") && !s.contains("\r")) return s;
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }
}


