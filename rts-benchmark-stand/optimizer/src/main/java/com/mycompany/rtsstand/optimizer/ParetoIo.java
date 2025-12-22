package com.mycompany.rtsstand.optimizer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.mycompany.rtsstand.balance.ir.ObjectiveVector;
import com.mycompany.rtsstand.balance.ir.ParetoEntry;
import com.mycompany.rtsstand.balance.ir.ParameterDef;
import com.mycompany.rtsstand.balance.ir.ParameterSchema;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

final class ParetoIo {

    private static final ObjectMapper MAPPER = JsonMapper.builder()
            .findAndAddModules()
            .build();

    private ParetoIo() {
    }

    static void writePareto(Path outDir, ParameterSchema schema, List<ParetoEntry> pareto) throws IOException {
        Files.createDirectories(outDir);
        writeJson(outDir.resolve("pareto.json"), pareto);
        writeCsv(outDir.resolve("pareto.csv"), schema, pareto);
    }

    private static void writeJson(Path file, Object value) throws IOException {
        Files.createDirectories(file.getParent());
        MAPPER.writerWithDefaultPrettyPrinter().writeValue(file.toFile(), value);
    }

    private static void writeCsv(Path file, ParameterSchema schema, List<ParetoEntry> pareto) throws IOException {
        Files.createDirectories(file.getParent());

        List<String> paramNames = schema != null && schema.parameters() != null
                ? schema.parameters().stream().map(ParameterDef::name).toList()
                : List.of();

        List<ParetoEntry> sorted = new ArrayList<>(pareto);
        sorted.sort(Comparator.comparing(e -> ParameterVectorHasher.sha256(e.parameters())));

        StringBuilder sb = new StringBuilder();
        // header
        for (String p : paramNames) {
            sb.append("p.").append(p).append(',');
        }
        sb.append("fairness,diversity,apmProxy,avgDuration\n");

        for (ParetoEntry e : sorted) {
            Map<String, Double> vals = e.parameters() != null ? e.parameters().values() : Map.of();
            Map<String, Double> safe = new TreeMap<>(vals);

            for (String p : paramNames) {
                Double v = safe.get(p);
                sb.append(v == null ? "" : fmt(v)).append(',');
            }

            ObjectiveVector o = e.objectives();
            double fairness = o != null && o.values().size() > 0 ? o.values().get(0) : Double.NaN;
            double diversity = o != null && o.values().size() > 1 ? o.values().get(1) : Double.NaN;
            double apm = o != null && o.values().size() > 2 ? o.values().get(2) : Double.NaN;
            double dur = o != null && o.values().size() > 3 ? o.values().get(3) : Double.NaN;

            sb.append(fmt(fairness)).append(',')
                    .append(fmt(diversity)).append(',')
                    .append(fmt(apm)).append(',')
                    .append(fmt(dur))
                    .append('\n');
        }

        Files.writeString(file, sb.toString(), StandardCharsets.UTF_8);
    }

    private static String fmt(double v) {
        if (Double.isNaN(v)) return "";
        if (Double.isInfinite(v)) return v > 0 ? "inf" : "-inf";
        return String.format(Locale.ROOT, "%.10f", v)
                .replaceAll("0+$", "")
                .replaceAll("\\.$", "");
    }
}


