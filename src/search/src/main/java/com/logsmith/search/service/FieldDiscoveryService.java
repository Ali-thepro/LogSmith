package com.logsmith.search.service;

import com.logsmith.search.dto.response.FieldInfo;
import com.logsmith.search.exception.ServiceUnavailableException;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.opensearch.client.opensearch.OpenSearchClient;
import org.opensearch.client.opensearch._types.mapping.Property;
import org.opensearch.client.opensearch.indices.GetMappingResponse;
import org.opensearch.client.opensearch.indices.get_mapping.IndexMappingRecord;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class FieldDiscoveryService {

    private final OpenSearchClient openSearchClient;
    private final SearchTargetResolver searchTargetResolver;

    @CircuitBreaker(name = "opensearch-search", fallbackMethod = "getFieldsFallback")
    @Retry(name = "opensearch-search")
    public List<FieldInfo> getFields(String serviceId) throws Exception {
        String tenantId = getPostgresTenantId();
        String indexName = searchTargetResolver.resolve(serviceId, tenantId).indexName();

        GetMappingResponse response;
        try {
            response = openSearchClient.indices().getMapping(m -> m
                    .index(indexName)
                    .ignoreUnavailable(true)
                    .allowNoIndices(true)
            );
        } catch (Exception e) {
            String msg = e.getMessage();
            if (msg != null && (msg.contains("index_not_found_exception")
                    || msg.contains("no such index"))) {
                return List.of();
            }
            throw e;
        }

        List<FieldInfo> fields = new ArrayList<>();

        for (Map.Entry<String, IndexMappingRecord> indexEntry : response.result().entrySet()) {
            Map<String, Property> properties = indexEntry.getValue().mappings().properties();
            extractFields(properties, "", fields);
        }

        fields.sort(Comparator.comparing(FieldInfo::name));
        return fields;
    }

    private void extractFields(Map<String, Property> properties, String prefix, List<FieldInfo> fields) {
        if (properties == null) {
            return;
        }

        for (Map.Entry<String, Property> entry : properties.entrySet()) {
            String fieldName = prefix.isEmpty() ? entry.getKey() : prefix + "." + entry.getKey();
            Property property = entry.getValue();

            String type = property._kind().jsonValue();
            boolean searchable = !"object".equals(type) && !"nested".equals(type);

            fields.add(new FieldInfo(fieldName, type, searchable));

            if (property.isObject() && property.object().properties() != null) {
                extractFields(property.object().properties(), fieldName, fields);
            } else if (property.isNested() && property.nested().properties() != null) {
                extractFields(property.nested().properties(), fieldName, fields);
            }
        }
    }

    private String getPostgresTenantId() {
        try {
            ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attributes != null) {
                HttpServletRequest request = attributes.getRequest();
                String tenantId = request.getHeader("X-Postgres-Tenant-Id");
                if (tenantId != null && !tenantId.isBlank()) {
                    return tenantId.trim();
                }
            }
        } catch (Exception e) {
            log.debug("Could not get postgres tenant ID from request header: {}", e.getMessage());
        }
        throw new ServiceUnavailableException("Postgres tenant ID not found in request");
    }

    private List<FieldInfo> getFieldsFallback(String serviceId, CallNotPermittedException e) {
        throw new ServiceUnavailableException("Field discovery temporarily unavailable");
    }

    private List<FieldInfo> getFieldsFallback(String serviceId, Exception e) {
        log.error("Field discovery failed for service {}", serviceId, e);
        throw new ServiceUnavailableException("Field discovery backend unavailable");
    }
}
