package om.osos.dashboard.host;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class CatalogCoverageTest {

    static final Path CATALOG = Path.of("..", "catalog", "endpoints.json");

    @Test
    void everyCatalogEndpointHasAPublicClientMethod() throws Exception {
        assertThat(CATALOG).as("catalog file").exists();
        JsonNode catalog = new ObjectMapper().readTree(Files.readAllBytes(CATALOG));
        Set<String> methods = Arrays.stream(OsosDashboardClient.class.getMethods())
                .filter(method -> Modifier.isPublic(method.getModifiers()))
                .map(Method::getName)
                .collect(Collectors.toSet());

        List<String> missing = new ArrayList<>();
        catalog.forEach(endpoint -> {
            if (!methods.contains(endpoint.path("name").asText())) {
                missing.add(endpoint.path("name").asText());
            }
        });

        assertThat(catalog.size()).isEqualTo(107);
        assertThat(missing).as("catalog endpoints without a client method").isEmpty();
    }

    @Test
    void version100MethodNamesStillExist() {
        Set<String> methods = Arrays.stream(OsosDashboardClient.class.getMethods())
                .map(Method::getName)
                .collect(Collectors.toSet());

        assertThat(methods).contains("getConfig", "getModules", "getMyCapabilities", "listDashboards",
                "listPublishedDashboards", "listHubDashboards", "getDashboard", "createDashboard", "updateDashboard",
                "deleteDashboard", "listDatasets", "getDataset", "deleteDataset", "listFilters", "getFilter",
                "deleteFilter", "listHierarchies", "getHierarchy", "deleteHierarchy", "send", "exchange", "get",
                "forUser");
    }
}
