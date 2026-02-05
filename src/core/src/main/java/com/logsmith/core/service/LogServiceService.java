package com.logsmith.core.service;

import com.logsmith.core.dto.request.CreateServiceRequest;
import com.logsmith.core.dto.request.UpdateServiceRequest;
import com.logsmith.core.dto.response.ServiceResponse;
import com.logsmith.core.dto.response.TenantResponse;
import com.logsmith.core.entity.LogService;
import com.logsmith.core.entity.Tenant;
import com.logsmith.core.exception.ApiException;
import com.logsmith.core.exception.ErrorCode;
import com.logsmith.core.repository.LogServiceRepository;
import com.logsmith.core.repository.TenantRepository;
import com.logsmith.core.security.TenantContextHolder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class LogServiceService {

    private final LogServiceRepository logServiceRepository;
    private final TenantRepository tenantRepository;
    private final TenantService tenantService;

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

        return ServiceResponse.fromEntity(logService);
    }

    @Transactional(readOnly = true)
    public List<ServiceResponse> getServices() {
        Tenant tenant = tenantService.getCurrentTenantEntity();

        return logServiceRepository.findByTenant(tenant).stream()
                .map(ServiceResponse::fromEntity)
                .toList();
    }

    @Transactional(readOnly = true)
    public ServiceResponse getServiceById(UUID serviceId) {
        Tenant tenant = tenantService.getCurrentTenantEntity();

        LogService logService = logServiceRepository.findByIdAndTenant(serviceId, tenant)
                .orElseThrow(() -> new ApiException(ErrorCode.SERVICE_NOT_FOUND));

        return ServiceResponse.fromEntity(logService);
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

        return ServiceResponse.fromEntity(logService);
    }

    @Transactional
    public void deleteService(UUID serviceId) {
        Tenant tenant = tenantService.getCurrentTenantEntity();

        LogService logService = logServiceRepository.findByIdAndTenant(serviceId, tenant)
                .orElseThrow(() -> new ApiException(ErrorCode.SERVICE_NOT_FOUND));

        logServiceRepository.delete(logService);
        log.info("Deleted log service: {}", serviceId);
    }
}
