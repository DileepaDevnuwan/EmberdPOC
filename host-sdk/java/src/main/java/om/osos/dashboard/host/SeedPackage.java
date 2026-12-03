package om.osos.dashboard.host;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public record SeedPackage(byte[] contents, String fileName, JsonNode data) {

    public static SeedPackage fromFile(Path path, ObjectMapper mapper) {
        try {
            return fromContents(Files.readAllBytes(path), path.getFileName().toString(), mapper);
        } catch (IOException e) {
            throw new IllegalArgumentException("The seed package file could not be read", e);
        }
    }

    public static SeedPackage fromContents(byte[] contents, String fileName, ObjectMapper mapper) {
        try {
            JsonNode data = mapper.readTree(contents);
            if (data == null || !data.isObject()) {
                throw new IllegalArgumentException("The seed package is not a JSON object");
            }
            return new SeedPackage(contents, fileName, data);
        } catch (IOException e) {
            throw new IllegalArgumentException("The seed package is not valid JSON", e);
        }
    }

    public List<String> connectionKeys() {
        return new ArrayList<>(connectionCodes().keySet());
    }

    public Map<String, String> connectionCodes() {
        Map<String, String> codes = new LinkedHashMap<>();
        for (JsonNode connection : data.path("connections")) {
            codes.put(connection.path("key").asText(), connection.path("code").asText());
        }
        return codes;
    }

    public List<JsonNode> modules() {
        List<JsonNode> modules = new ArrayList<>();
        data.path("modules").forEach(modules::add);
        return modules;
    }
}
