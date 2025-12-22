package com.mycompany.rtsstand.pipeline.optimize;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Objects;

/**
 * Загрузка optimize.yaml.
 */
public final class OptimizeSpecLoader {

    private static final ObjectMapper YAML = new ObjectMapper(new YAMLFactory())
            .registerModule(new JavaTimeModule());

    private OptimizeSpecLoader() {
    }

    public static OptimizeSpec load(Path yamlPath) throws IOException {
        Objects.requireNonNull(yamlPath, "yamlPath");
        OptimizeSpec spec = YAML.readValue(yamlPath.toFile(), OptimizeSpec.class);
        spec.validate();
        return spec;
    }
}


