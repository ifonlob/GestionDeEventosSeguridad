package daw2a.gestioneventos.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import daw2a.gestioneventos.dto.EventoResponseDTO;
import daw2a.gestioneventos.exception.EventoNoEncontradoException;
import daw2a.gestioneventos.servicio.EventoServicio;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.yaml.snakeyaml.Yaml;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(EventoControlador.class)
class OpenApiConformidadTest {
    @Autowired MockMvc mvc;
    @MockitoBean EventoServicio servicio;

    @Test
    void respuestasDeExitoYErrorCoincidenConEsquemasPublicados() throws Exception {
        Map<?, ?> openapi;
        try (var input = Files.newInputStream(Path.of("docs/openapi.yaml"))) {
            openapi = new Yaml().load(input);
        }
        var paths = (Map<?, ?>) openapi.get("paths");
        var operation = (Map<?, ?>) ((Map<?, ?>) paths.get("/api/v1/eventos/id/{id}")).get("get");
        var responses = (Map<?, ?>) operation.get("responses");
        assertTrue(responses.containsKey("200"));
        assertTrue(responses.containsKey("404"));

        when(servicio.obtenEventoPorId(1L)).thenReturn(new EventoResponseDTO(1L, "Evento", null, null, null));
        when(servicio.obtenEventoPorId(2L)).thenThrow(new EventoNoEncontradoException(2L));
        String success = mvc.perform(get("/api/v1/eventos/id/1").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        String error = mvc.perform(get("/api/v1/eventos/id/2").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isNotFound()).andReturn().getResponse().getContentAsString();
        assertRequired(openapi, "EventoResponse", success);
        assertRequired(openapi, "ApiError", error);
    }

    private void assertRequired(Map<?, ?> openapi, String name, String json) throws Exception {
        var components = (Map<?, ?>) openapi.get("components");
        var schemas = (Map<?, ?>) components.get("schemas");
        var schema = (Map<?, ?>) schemas.get(name);
        var parsed = new ObjectMapper().readTree(json);
        var properties = (Map<?, ?>) schema.get("properties");
        for (Object field : (List<?>) schema.get("required")) {
            assertTrue(parsed.has(field.toString()), name + " no contiene " + field);
        }
        for (var entry : properties.entrySet()) {
            var value = parsed.get(entry.getKey().toString());
            if (value == null) continue;
            var property = (Map<?, ?>) entry.getValue();
            if (value.isNull()) {
                assertEquals(Boolean.TRUE, property.get("nullable"), entry.getKey() + " no permite null");
                continue;
            }
            String type = (String) property.get("type");
            if ("string".equals(type)) assertTrue(value.isTextual(), entry.getKey().toString());
            if ("integer".equals(type)) assertTrue(value.isIntegralNumber(), entry.getKey().toString());
            if ("boolean".equals(type)) assertTrue(value.isBoolean(), entry.getKey().toString());
        }
    }
}
