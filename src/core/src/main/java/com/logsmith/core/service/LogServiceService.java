package com.logsmith.core.service;

import com.logsmith.core.dto.request.CreateServiceRequest;
import com.logsmith.core.dto.request.UpdateServiceRequest;
import com.logsmith.core.dto.response.ServiceResponse;
import com.logsmith.core.entity.LogService;
import com.logsmith.core.entity.ParserProfile;
import com.logsmith.core.entity.Tenant;
import com.logsmith.core.exception.ApiException;
import com.logsmith.core.exception.ErrorCode;
import com.logsmith.core.repository.IngestionKeyRepository;
import com.logsmith.core.repository.LogServiceRepository;
import com.logsmith.core.repository.ParserProfileRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.opensearch.client.opensearch.OpenSearchClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class LogServiceService {

    private final LogServiceRepository logServiceRepository;
    private final TenantService tenantService;
    private final ParserProfileRepository parserProfileRepository;
    private final IngestionKeyRepository ingestionKeyRepository;
    private final OpenSearchClient openSearchClient;

    @Transactional
    public ServiceResponse createService(CreateServiceRequest request) {
        Tenant tenant = tenantService.getCurrentTenantEntity();

        if (logServiceRepository.existsByNameAndTenant(request.getName(), tenant)) {
            throw new ApiException(ErrorCode.SERVICE_EXISTS);
        }

        LogService logService = LogService.builder()
                .tenant(tenant)
                .name(request.getName())
                .description(request.getDescription())
                .build();

        logService = logServiceRepository.save(logService);
        log.info("Created log service: {} for tenant: {}", logService.getId(), tenant.getId());

        return ServiceResponse.fromEntity(logService, null, 0);
    }

    @Transactional(readOnly = true)
    public List<ServiceResponse> getServices() {
        Tenant tenant = tenantService.getCurrentTenantEntity();
        List<LogService> services = logServiceRepository.findByTenant(tenant);
        if (services.isEmpty()) {
            return List.of();
        }

        Map<UUID, UUID> profileIdByServiceId = parserProfileRepository.findByLogServiceIn(services)
                .stream()
                .collect(Collectors.toMap(
                        p -> p.getLogService().getId(),
                        ParserProfile::getId,
                        (a, b) -> a
                ));

        Map<UUID, Integer> keyCountByServiceId = new HashMap<>();
        for (Object[] row : ingestionKeyRepository.countByTenantGroupedByServiceId(tenant)) {
            keyCountByServiceId.put((UUID) row[0], ((Long) row[1]).intValue());
        }

        return services.stream()
                .map(svc -> ServiceResponse.fromEntity(
                        svc,
                        profileIdByServiceId.get(svc.getId()),
                        keyCountByServiceId.getOrDefault(svc.getId(), 0)))
                .toList();
    }

    @Transactional(readOnly = true)
    public ServiceResponse getServiceById(UUID serviceId) {
        Tenant tenant = tenantService.getCurrentTenantEntity();

        LogService logService = logServiceRepository.findByIdAndTenant(serviceId, tenant)
                .orElseThrow(() -> new ApiException(ErrorCode.SERVICE_NOT_FOUND));

        return toResponseWithRelations(logService);
    }

    @Transactional
    public ServiceResponse updateService(UUID serviceId, UpdateServiceRequest request) {
        Tenant tenant = tenantService.getCurrentTenantEntity();

        LogService logService = logServiceRepository.findByIdAndTenant(serviceId, tenant)
                .orElseThrow(() -> new ApiException(ErrorCode.SERVICE_NOT_FOUND));

        if (request.getName() != null && !request.getName().equals(logService.getName())) {
            if (logServiceRepository.existsByNameAndTenant(request.getName(), tenant)) {
                throw new ApiException(ErrorCode.SERVICE_EXISTS);
            }
            logService.setName(request.getName());
        }

        if (request.getDescription() != null) {
            logService.setDescription(request.getDescription());
        }

        logService = logServiceRepository.save(logService);
        log.info("Updated log service: {}", serviceId);

        return toResponseWithRelations(logService);
    }

    @Transactional
    public void deleteService(UUID serviceId) {
        Tenant tenant = tenantService.getCurrentTenantEntity();

        LogService logService = logServiceRepository.findByIdAndTenant(serviceId, tenant)
                .orElseThrow(() -> new ApiException(ErrorCode.SERVICE_NOT_FOUND));

        deleteServiceIndex(tenant.getId().toString(), serviceId.toString());
        logServiceRepository.delete(logService);
        log.info("Deleted log service: {}", serviceId);
    }

    private void deleteServiceIndex(String tenantId, String serviceId) {
        String indexName = buildServiceIndexName(tenantId, serviceId);
        try {
            openSearchClient.indices().delete(d -> d.index(indexName));
        } catch (Exception ex) {
            String message = ex.getMessage() == null ? "" : ex.getMessage();
            if (!message.contains("index_not_found_exception")) {
                throw new IllegalStateException("Failed deleting OpenSearch index " + indexName, ex);
            }
        }
    }

    private String buildServiceIndexName(String tenantId, String serviceId) {
        return "logs-" + tenantId + "--" + serviceId;
    }

    private ServiceResponse toResponseWithRelations(LogService logService) {
        UUID parserProfileId = parserProfileRepository.findByLogService(logService)
                .stream()
                .findFirst()
                .map(ParserProfile::getId)
                .orElse(null);

        int keyCount = ingestionKeyRepository.findByTenantAndLogServiceId(
                logService.getTenant(), logService.getId()).size();

        return ServiceResponse.fromEntity(logService, parserProfileId, keyCount);
    }
}
