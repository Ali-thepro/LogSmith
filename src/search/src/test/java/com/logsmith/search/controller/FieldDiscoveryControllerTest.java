package com.logsmith.search.controller;

import com.logsmith.search.config.SecurityConfig;
import com.logsmith.search.dto.response.FieldInfo;
import com.logsmith.search.exception.SearchExceptionHandler;
import com.logsmith.search.service.FieldDiscoveryService;
import com.logsmith.shared.security.JwtTenantExtractor;
import com.logsmith.shared.security.PermissionChecker;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(FieldDiscoveryController.class)
@Import({SecurityConfig.class, SearchExceptionHandler.class})
@AutoConfigureMockMvc(addFilters = false)
@DisplayName("FieldDiscoveryController Tests")
class FieldDiscoveryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private FieldDiscoveryService fieldDiscoveryService;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @MockitoBean
    private JwtTenantExtractor jwtTenantExtractor;

    @MockitoBean(name = "auth")
    private PermissionChecker permissionChecker;

    @BeforeEach
    void setUp() {
        lenient().when(permissionChecker.hasPermission(anyString())).thenReturn(true);
    }

    @Nested
    @DisplayName("GET /search/fields")
    class GetFieldsTests {

        @Test
        @DisplayName("should return field list")
        void shouldReturnFields() throws Exception {
            UUID serviceId = UUID.randomUUID();
            List<FieldInfo> fields = List.of(
                    new FieldInfo("@timestamp", "date", true),
                    new FieldInfo("level", "keyword", true),
                    new FieldInfo("message", "text", true)
            );

            when(fieldDiscoveryService.getFields(serviceId)).thenReturn(fields);

            mockMvc.perform(get("/search/fields")
                            .param("serviceId", serviceId.toString()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$").isArray())
                    .andExpect(jsonPath("$.length()").value(3))
                    .andExpect(jsonPath("$[0].name").value("@timestamp"))
                    .andExpect(jsonPath("$[0].searchable").value(true));
        }

        @Test
        @DisplayName("should return empty list for no fields")
        void shouldReturnEmptyList() throws Exception {
            UUID serviceId = UUID.randomUUID();
            when(fieldDiscoveryService.getFields(serviceId)).thenReturn(List.of());

            mockMvc.perform(get("/search/fields")
                            .param("serviceId", serviceId.toString()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$").isArray())
                    .andExpect(jsonPath("$.length()").value(0));
        }

        @Test
        @DisplayName("should return error when serviceId is missing")
        void shouldReturnErrorWhenServiceIdMissing() throws Exception {
            mockMvc.perform(get("/search/fields"))
                    .andExpect(status().isInternalServerError());
        }
    }
}
