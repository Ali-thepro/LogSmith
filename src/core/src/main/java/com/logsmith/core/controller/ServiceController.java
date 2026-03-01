package com.logsmith.core.controller;

import com.logsmith.core.dto.request.CreateServiceRequest;
import com.logsmith.core.dto.request.UpdateServiceRequest;
import com.logsmith.core.dto.response.ServiceResponse;
import com.logsmith.core.service.LogServiceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@Slf4j
@RestController
@RequestMapping("/services")
@RequiredArgsConstructor
public class ServiceController {

    private final LogServiceService logServiceService;

    @PostMapping
    @PreAuthorize("@auth.hasPermission('service:create')")
    public ResponseEntity<ServiceResponse> createService(
            @Valid @RequestBody CreateServiceRequest request) {
        log.debug("Creating service: {}", request.getName());
        ServiceResponse response = logServiceService.createService(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    @PreAuthorize("@auth.hasPermission('service:read')")
    public ResponseEntity<List<ServiceResponse>> getServices() {
        log.debug("Getting all services for current tenant");
        List<ServiceResponse> services = logServiceService.getServices();
        return ResponseEntity.ok(services);
    }

    @GetMapping("/{id}")
    @PreAuthorize("@auth.hasPermission('service:read')")
    public ResponseEntity<ServiceResponse> getService(@PathVariable UUID id) {
        log.debug("Getting service: {}", id);
        ServiceResponse service = logServiceService.getServiceById(id);
        return ResponseEntity.ok(service);
    }

    @PutMapping("/{id}")
    @PreAuthorize("@auth.hasPermission('service:update')")
    public ResponseEntity<ServiceResponse> updateService(
            @PathVariable UUID id,
            @Valid @RequestBody UpdateServiceRequest request) {
        log.debug("Updating service: {}", id);
        ServiceResponse response = logServiceService.updateService(id, request);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("@auth.hasPermission('service:delete')")
    public ResponseEntity<Void> deleteService(@PathVariable UUID id) {
        log.debug("Deleting service: {}", id);
        logServiceService.deleteService(id);
        return ResponseEntity.noContent().build();
    }
}
