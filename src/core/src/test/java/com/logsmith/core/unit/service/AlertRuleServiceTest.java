package com.logsmith.core.unit.service;

import com.logsmith.core.dto.request.ChannelRequest;
import com.logsmith.core.dto.request.CreateAlertRuleRequest;
import com.logsmith.core.dto.request.UpdateAlertRuleRequest;
import com.logsmith.core.dto.request.UpdateAlertStatusRequest;
import com.logsmith.core.dto.response.AlertRuleFireResponse;
import com.logsmith.core.dto.response.AlertRuleResponse;
import com.logsmith.core.entity.AlertNotificationChannel;
import com.logsmith.core.entity.AlertRule;
import com.logsmith.core.entity.AlertStatus;
import com.logsmith.core.entity.AlertType;
import com.logsmith.core.entity.LogService;
import com.logsmith.core.entity.NotificationChannelType;
import com.logsmith.core.entity.NotificationStatus;
import com.logsmith.core.entity.AlertRuleFire;
import com.logsmith.core.entity.Tenant;
import com.logsmith.core.entity.User;
import com.logsmith.core.exception.ApiException;
import com.logsmith.core.exception.ErrorCode;
import com.logsmith.core.repository.AlertRuleFireRepository;
import com.logsmith.core.repository.AlertRuleRepository;
import com.logsmith.core.repository.LogServiceRepository;
import com.logsmith.core.repository.UserRepository;
import com.logsmith.core.service.AlertRuleService;
import com.logsmith.core.service.TenantService;
import com.logsmith.core.security.TenantContextHolder;
import com.logsmith.core.unit.base.BaseUnitTest;
import com.logsmith.core.util.TestDataFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@DisplayName("AlertRuleService Tests")
class AlertRuleServiceTest extends BaseUnitTest {

    @Mock
    private AlertRuleRepository alertRuleRepository;

    @Mock
    private AlertRuleFireRepository fireRepository;

    @Mock
    private TenantService tenantService;

    @Mock
    private LogServiceRepository logServiceRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private AlertRuleService alertRuleService;

    private Tenant tenant;
    private LogService logService;
    private User currentUser;

    @BeforeEach
    void setUp() {
        tenant = TestDataFactory.createTenant();
        logService = TestDataFactory.createLogService(tenant);
        currentUser = TestDataFactory.createUser(DEFAULT_KEYCLOAK_USER_ID, DEFAULT_EMAIL);

        lenient().when(tenantService.getCurrentTenantEntity()).thenReturn(tenant);
        lenient().when(userRepository.findByKeycloakId(DEFAULT_KEYCLOAK_USER_ID)).thenReturn(Optional.of(currentUser));
    }

    @Nested
    @DisplayName("createAlertRule()")
    class CreateAlertRuleTests {

        @Test
        @DisplayName("should create alert rule and map channels into response")
        void createAlertRule_Success() {
            // Given
            String name = "Test alert";
            CreateAlertRuleRequest request = CreateAlertRuleRequest.builder()
                    .name(name)
                    .description("desc")
                    .type(AlertType.SILENCE)
                    .query("level:ERROR")
                    .threshold(null)
                    .windowSeconds(60)
                    .cooldownSeconds(60)
                    .channels(List.of(
                            ChannelRequest.builder()
                                    .type(NotificationChannelType.EMAIL)
                                    .target("alerts@example.com")
                                    .build()
                    ))
                    .build();

            when(alertRuleRepository.existsByNameAndTenant(name, tenant)).thenReturn(false);
            when(alertRuleRepository.save(any(AlertRule.class)))
                    .thenAnswer(inv -> inv.getArgument(0));

            // When
            AlertRuleResponse response = alertRuleService.createAlertRule(request);

            // Then
            assertThat(response.getName()).isEqualTo(name);
            assertThat(response.getType()).isEqualTo(AlertType.SILENCE);
            assertThat(response.getQuery()).isEqualTo("level:ERROR");
            assertThat(response.getCreatedByEmail()).isEqualTo(DEFAULT_EMAIL);
            assertThat(response.getChannels()).hasSize(1);
            assertThat(response.getChannels().get(0).getType()).isEqualTo(NotificationChannelType.EMAIL);
            assertThat(response.getChannels().get(0).getTarget()).isEqualTo("alerts@example.com");

            verify(alertRuleRepository).save(any(AlertRule.class));
        }

        @Test
        @DisplayName("should throw ALERT_RULE_INVALID_TYPE when type is null")
        void createAlertRule_InvalidType_Throws() {
            // Given
            CreateAlertRuleRequest request = CreateAlertRuleRequest.builder()
                    .name("Test alert")
                    .description("desc")
                    .type(null)
                    .query("level:ERROR")
                    .windowSeconds(60)
                    .cooldownSeconds(60)
                    .channels(List.of(
                            ChannelRequest.builder()
                                    .type(NotificationChannelType.EMAIL)
                                    .target("alerts@example.com")
                                    .build()
                    ))
                    .build();

            // When/Then
            assertThatThrownBy(() -> alertRuleService.createAlertRule(request))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                            .isEqualTo(ErrorCode.ALERT_RULE_INVALID_TYPE));
        }

        @Test
        @DisplayName("should throw ALERT_RULE_THRESHOLD_REQUIRED for THRESHOLD with null threshold")
        void createAlertRule_ThresholdRequired_Throws() {
            // Given
            CreateAlertRuleRequest request = CreateAlertRuleRequest.builder()
                    .name("Test alert")
                    .description("desc")
                    .type(AlertType.THRESHOLD)
                    .query("level:ERROR")
                    .threshold(null)
                    .windowSeconds(60)
                    .cooldownSeconds(60)
                    .channels(List.of(
                            ChannelRequest.builder()
                                    .type(NotificationChannelType.EMAIL)
                                    .target("alerts@example.com")
                                    .build()
                    ))
                    .build();

            // When/Then
            assertThatThrownBy(() -> alertRuleService.createAlertRule(request))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                            .isEqualTo(ErrorCode.ALERT_RULE_THRESHOLD_REQUIRED));
        }
    }

    @Nested
    @DisplayName("updateAlertRule()")
    class UpdateAlertRuleTests {

        @Test
        @DisplayName("should throw ALERT_RULE_NOT_OWNER when current user is not creator and not admin")
        void updateAlertRule_NotOwner_Throws() {
            // Given
            UUID alertRuleId = UUID.randomUUID();
            AlertRule rule = AlertRule.builder()
                    .tenant(tenant)
                    .logService(logService)
                    .name("Old name")
                    .description("desc")
                    .type(AlertType.THRESHOLD)
                    .status(AlertStatus.ENABLED)
                    .query("level:ERROR")
                    .threshold(10L)
                    .windowSeconds(60)
                    .cooldownSeconds(60)
                    .createdBy("some-other-user")
                    .channels(List.of(
                            AlertNotificationChannel.builder()
                                    .alertRule(null)
                                    .type(NotificationChannelType.EMAIL)
                                    .target("alerts@example.com")
                                    .build()
                    ))
                    .build();

            when(alertRuleRepository.findByIdAndTenant(alertRuleId, tenant)).thenReturn(Optional.of(rule));

            UpdateAlertRuleRequest request = UpdateAlertRuleRequest.builder()
                    .name("New name")
                    .build();

            // When/Then
            assertThatThrownBy(() -> alertRuleService.updateAlertRule(alertRuleId, request))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                            .isEqualTo(ErrorCode.ALERT_RULE_NOT_OWNER));
        }

        @Test
        @DisplayName("should throw ALERT_RULE_EXISTS when renaming to an existing name")
        void updateAlertRule_NameConflict_Throws() {
            // Given
            UUID alertRuleId = UUID.randomUUID();
            String originalName = "Old name";
            String requestedName = "Conflicting name";

            AlertRule rule = AlertRule.builder()
                    .tenant(tenant)
                    .logService(logService)
                    .name(originalName)
                    .description("desc")
                    .type(AlertType.THRESHOLD)
                    .status(AlertStatus.ENABLED)
                    .query("level:ERROR")
                    .threshold(10L)
                    .windowSeconds(60)
                    .cooldownSeconds(60)
                    .createdBy(DEFAULT_KEYCLOAK_USER_ID)
                    .channels(List.of())
                    .build();

            when(alertRuleRepository.findByIdAndTenant(alertRuleId, tenant)).thenReturn(Optional.of(rule));
            when(alertRuleRepository.existsByNameAndTenant(requestedName, tenant)).thenReturn(true);

            UpdateAlertRuleRequest request = UpdateAlertRuleRequest.builder()
                    .name(requestedName)
                    .build();

            // When/Then
            assertThatThrownBy(() -> alertRuleService.updateAlertRule(alertRuleId, request))
                    .isInstanceOf(ApiException.class)
                    .satisfies(ex -> assertThat(((ApiException) ex).getErrorCode())
                            .isEqualTo(ErrorCode.ALERT_RULE_EXISTS));
        }
    }

    @Nested
    @DisplayName("getAlertRuleHistory()")
    class GetAlertRuleHistoryTests {

        @Test
        @DisplayName("should map AlertRuleFire entities to AlertRuleFireResponse")
        void getAlertRuleHistory_Success() {
            // Given
            UUID alertRuleId = UUID.randomUUID();
            Pageable pageable = PageRequest.of(0, 20);

            AlertRule rule = AlertRule.builder()
                    .tenant(tenant)
                    .logService(logService)
                    .name("rule")
                    .description("desc")
                    .type(AlertType.SILENCE)
                    .status(AlertStatus.ENABLED)
                    .query("level:ERROR")
                    .threshold(null)
                    .windowSeconds(60)
                    .cooldownSeconds(60)
                    .createdBy(DEFAULT_KEYCLOAK_USER_ID)
                    .channels(List.of())
                    .build();

            AlertRuleFire fire = AlertRuleFire.builder()
                    .alertRule(rule)
                    .tenant(tenant)
                    .firedAt(Instant.parse("2026-03-01T00:00:00Z"))
                    .evaluatedCount(5L)
                    .windowSeconds(60)
                    .notificationStatus(NotificationStatus.SUCCESS)
                    .errorMessage("boom")
                    .build();

            when(alertRuleRepository.findByIdAndTenant(alertRuleId, tenant)).thenReturn(Optional.of(rule));
            when(fireRepository.findByAlertRuleAndTenantOrderByFiredAtDesc(rule, tenant, pageable))
                    .thenReturn(new PageImpl<>(List.of(fire), pageable, 1));

            // When
            Page<AlertRuleFireResponse> page = alertRuleService.getAlertRuleHistory(alertRuleId, pageable);

            // Then
            assertThat(page.getTotalElements()).isEqualTo(1);
            assertThat(page.getContent()).hasSize(1);
            assertThat(page.getContent().get(0).getEvaluatedCount()).isEqualTo(5L);
            assertThat(page.getContent().get(0).getWindowSeconds()).isEqualTo(60);
            assertThat(page.getContent().get(0).getNotificationStatus()).isEqualTo(NotificationStatus.SUCCESS);
            assertThat(page.getContent().get(0).getErrorMessage()).isEqualTo("boom");
        }
    }
}

