package com.logsmith.core.unit.config;

import com.logsmith.core.config.RbacSeeder;
import com.logsmith.core.entity.Permission;
import com.logsmith.core.repository.PermissionRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.ApplicationArguments;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("RbacSeeder Tests")
class RbacSeederTest {

    @Mock
    private PermissionRepository permissionRepository;

    @Mock
    private ApplicationArguments applicationArguments;

    @InjectMocks
    private RbacSeeder rbacSeeder;

    @Test
    @DisplayName("should seed all 32 permissions when database is empty")
    void run_EmptyDatabase_SeedsAllPermissions() {
        // Given
        when(permissionRepository.existsByName(anyString())).thenReturn(false);
        when(permissionRepository.save(any(Permission.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        // When
        rbacSeeder.run(applicationArguments);

        // Then
        verify(permissionRepository, times(32)).save(any(Permission.class));
    }

    @Test
    @DisplayName("should skip existing permissions (idempotent)")
    void run_AllPermissionsExist_SkipsAll() {
        // Given
        when(permissionRepository.existsByName(anyString())).thenReturn(true);

        // When
        rbacSeeder.run(applicationArguments);

        // Then
        verify(permissionRepository, never()).save(any(Permission.class));
    }

    @Test
    @DisplayName("should only create missing permissions")
    void run_SomeExist_CreatesOnlyMissing() {
        // Given - first call returns false (new), rest return true (existing)
        when(permissionRepository.existsByName(anyString()))
                .thenReturn(false)  // first permission is new
                .thenReturn(true);  // rest already exist

        when(permissionRepository.save(any(Permission.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        // When
        rbacSeeder.run(applicationArguments);

        // Then
        verify(permissionRepository, times(1)).save(any(Permission.class));
    }

    @Test
    @DisplayName("should create permissions with correct categories")
    void run_CreatesPermissionsWithCorrectCategories() {
        // Given
        when(permissionRepository.existsByName(anyString())).thenReturn(false);
        when(permissionRepository.save(any(Permission.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        // When
        rbacSeeder.run(applicationArguments);

        // Then
        ArgumentCaptor<Permission> captor = ArgumentCaptor.forClass(Permission.class);
        verify(permissionRepository, atLeastOnce()).save(captor.capture());

        var savedPermissions = captor.getAllValues();

        // Verify some specific permissions
        assertThat(savedPermissions)
                .extracting(Permission::getName)
                .contains("tenant:read", "user:read", "log:read", "alert:acknowledge");

        // Verify categories
        Permission tenantRead = savedPermissions.stream()
                .filter(p -> "tenant:read".equals(p.getName()))
                .findFirst()
                .orElseThrow();
        assertThat(tenantRead.getCategory()).isEqualTo("tenant");

        Permission alertAck = savedPermissions.stream()
                .filter(p -> "alert:acknowledge".equals(p.getName()))
                .findFirst()
                .orElseThrow();
        assertThat(alertAck.getCategory()).isEqualTo("alert");
    }

    @Test
    @DisplayName("should seed permissions from all 9 categories")
    void run_CoversAllCategories() {
        // Given
        when(permissionRepository.existsByName(anyString())).thenReturn(false);
        when(permissionRepository.save(any(Permission.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        // When
        rbacSeeder.run(applicationArguments);

        // Then
        ArgumentCaptor<Permission> captor = ArgumentCaptor.forClass(Permission.class);
        verify(permissionRepository, atLeastOnce()).save(captor.capture());

        var categories = captor.getAllValues().stream()
                .map(Permission::getCategory)
                .distinct()
                .toList();

        assertThat(categories).containsExactlyInAnyOrder(
                "tenant", "user", "role", "service", "parser",
                "ingestion_key", "log", "retrieval", "alert"
        );
    }
}
