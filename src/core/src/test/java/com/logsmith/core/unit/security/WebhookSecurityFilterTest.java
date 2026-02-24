package com.logsmith.core.unit.security;

import com.logsmith.core.security.WebhookSecurityFilter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.util.ContentCachingRequestWrapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

import static java.nio.charset.StandardCharsets.UTF_8;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("WebhookSecurityFilter Tests")
class WebhookSecurityFilterTest {

    private WebhookSecurityFilter filter;

    @Mock
    private FilterChain filterChain;

    private MockHttpServletRequest request;
    private MockHttpServletResponse response;

    private static final String SECRET = "test-secret";
    private static final String SIGNATURE_HEADER = "X-Webhook-Signature";
    private static final String TIMESTAMP_HEADER = "X-Webhook-Timestamp";

    @BeforeEach
    void setUp() {
        filter = new WebhookSecurityFilter();
        ReflectionTestUtils.setField(filter, "webhookSecret", SECRET);

        request = new MockHttpServletRequest();
        response = new MockHttpServletResponse();
    }

    @Nested
    @DisplayName("Path Filtering")
    class PathFilteringTests {

        @Test
        @DisplayName("should filter webhook endpoints")
        void shouldFilterWebhookPath() throws Exception {
            // Given
            String body = "{}";
            long timestamp = System.currentTimeMillis();
            String signature = computeSignature(body);

            request.setRequestURI("/internal/webhook/user-org-sync");
            request.addHeader(TIMESTAMP_HEADER, String.valueOf(timestamp));
            request.addHeader(SIGNATURE_HEADER, signature);
            request.setContent(body.getBytes(UTF_8));

            // When
            filter.doFilter(request, response, filterChain);

            // Then - filter was applied and passed (valid signature)
            assertThat(response.getStatus()).isEqualTo(HttpServletResponse.SC_OK);
            verify(filterChain).doFilter(any(), eq(response));
        }

        @Test
        @DisplayName("should not filter non-webhook endpoints")
        void shouldNotFilterNonWebhookPath() throws Exception {
            // Given
            request.setRequestURI("/api/users/me");

            // When
            filter.doFilter(request, response, filterChain);

            // Then - filter chain was called directly without validation
            verify(filterChain).doFilter(request, response);
        }

        @Test
        @DisplayName("should not filter API auth endpoints")
        void shouldNotFilterAuthPath() throws Exception {
            // Given
            request.setRequestURI("/api/auth/register");

            // When
            filter.doFilter(request, response, filterChain);

            // Then
            verify(filterChain).doFilter(request, response);
        }
    }

    @Nested
    @DisplayName("Header Validation")
    class HeaderValidationTests {

        @Test
        @DisplayName("should reject request missing signature header")
        void doFilter_MissingSignature_Returns401() throws Exception {
            // Given
            request.setRequestURI("/internal/webhook/user-org-sync");
            request.addHeader(TIMESTAMP_HEADER, String.valueOf(System.currentTimeMillis()));
            request.setContent("{}".getBytes(UTF_8));
            // No signature header

            // When
            filter.doFilter(request, response, filterChain);

            // Then
            assertThat(response.getStatus()).isEqualTo(HttpServletResponse.SC_UNAUTHORIZED);
            verify(filterChain, never()).doFilter(any(), any());
        }

        @Test
        @DisplayName("should reject request missing timestamp header")
        void doFilter_MissingTimestamp_Returns401() throws Exception {
            // Given
            request.setRequestURI("/internal/webhook/user-org-sync");
            request.addHeader(SIGNATURE_HEADER, "some-signature");
            request.setContent("{}".getBytes(UTF_8));
            // No timestamp header

            // When
            filter.doFilter(request, response, filterChain);

            // Then
            assertThat(response.getStatus()).isEqualTo(HttpServletResponse.SC_UNAUTHORIZED);
            verify(filterChain, never()).doFilter(any(), any());
        }

        @Test
        @DisplayName("should reject request missing both headers")
        void doFilter_MissingBothHeaders_Returns401() throws Exception {
            // Given
            request.setRequestURI("/internal/webhook/user-org-sync");
            request.setContent("{}".getBytes(UTF_8));
            // No headers

            // When
            filter.doFilter(request, response, filterChain);

            // Then
            assertThat(response.getStatus()).isEqualTo(HttpServletResponse.SC_UNAUTHORIZED);
            verify(filterChain, never()).doFilter(any(), any());
        }
    }

    @Nested
    @DisplayName("Timestamp Validation")
    class TimestampValidationTests {

        @Test
        @DisplayName("should reject expired timestamp")
        void doFilter_ExpiredTimestamp_Returns401() throws Exception {
            // Given
            request.setRequestURI("/internal/webhook/user-org-sync");
            long expiredTimestamp = System.currentTimeMillis() - (6 * 60 * 1000); // 6 minutes ago
            request.addHeader(TIMESTAMP_HEADER, String.valueOf(expiredTimestamp));
            request.addHeader(SIGNATURE_HEADER, "some-signature");
            request.setContent("{}".getBytes(UTF_8));

            // When
            filter.doFilter(request, response, filterChain);

            // Then
            assertThat(response.getStatus()).isEqualTo(HttpServletResponse.SC_UNAUTHORIZED);
            verify(filterChain, never()).doFilter(any(), any());
        }

        @Test
        @DisplayName("should reject future timestamp")
        void doFilter_FutureTimestamp_Returns401() throws Exception {
            // Given
            request.setRequestURI("/internal/webhook/user-org-sync");
            long futureTimestamp = System.currentTimeMillis() + (6 * 60 * 1000); // 6 minutes in future
            request.addHeader(TIMESTAMP_HEADER, String.valueOf(futureTimestamp));
            request.addHeader(SIGNATURE_HEADER, "some-signature");
            request.setContent("{}".getBytes(UTF_8));

            // When
            filter.doFilter(request, response, filterChain);

            // Then
            assertThat(response.getStatus()).isEqualTo(HttpServletResponse.SC_UNAUTHORIZED);
            verify(filterChain, never()).doFilter(any(), any());
        }

        @Test
        @DisplayName("should reject invalid timestamp format")
        void doFilter_InvalidTimestampFormat_Returns401() throws Exception {
            // Given
            request.setRequestURI("/internal/webhook/user-org-sync");
            request.addHeader(TIMESTAMP_HEADER, "not-a-number");
            request.addHeader(SIGNATURE_HEADER, "some-signature");
            request.setContent("{}".getBytes(UTF_8));

            // When
            filter.doFilter(request, response, filterChain);

            // Then
            assertThat(response.getStatus()).isEqualTo(HttpServletResponse.SC_UNAUTHORIZED);
            verify(filterChain, never()).doFilter(any(), any());
        }

        @Test
        @DisplayName("should accept timestamp within 5 minutes")
        void doFilter_ValidTimestamp_Passes() throws Exception {
            // Given
            String body = "{}";
            long timestamp = System.currentTimeMillis();
            String signature = computeSignature(body);

            request.setRequestURI("/internal/webhook/user-org-sync");
            request.addHeader(TIMESTAMP_HEADER, String.valueOf(timestamp));
            request.addHeader(SIGNATURE_HEADER, signature);
            request.setContent(body.getBytes(UTF_8));

            // When
            filter.doFilter(request, response, filterChain);

            // Then
            assertThat(response.getStatus()).isEqualTo(HttpServletResponse.SC_OK);
            verify(filterChain).doFilter(any(), eq(response));
        }
    }

    @Nested
    @DisplayName("Signature Validation")
    class SignatureValidationTests {

        @Test
        @DisplayName("should accept valid signature")
        void doFilter_ValidSignature_Passes() throws Exception {
            // Given
            String body = "{\"eventType\":\"USER_REGISTERED\"}";
            long timestamp = System.currentTimeMillis();
            String signature = computeSignature(body);

            request.setRequestURI("/internal/webhook/user-org-sync");
            request.addHeader(TIMESTAMP_HEADER, String.valueOf(timestamp));
            request.addHeader(SIGNATURE_HEADER, signature);
            request.setContent(body.getBytes(UTF_8));

            // When
            filter.doFilter(request, response, filterChain);

            // Then
            assertThat(response.getStatus()).isEqualTo(HttpServletResponse.SC_OK);
            verify(filterChain).doFilter(any(), eq(response));
        }

        @Test
        @DisplayName("should reject invalid signature")
        void doFilter_InvalidSignature_Returns401() throws Exception {
            // Given
            String body = "{}";
            long timestamp = System.currentTimeMillis();

            request.setRequestURI("/internal/webhook/user-org-sync");
            request.addHeader(TIMESTAMP_HEADER, String.valueOf(timestamp));
            request.addHeader(SIGNATURE_HEADER, "invalid-signature");
            request.setContent(body.getBytes(UTF_8));

            // When
            filter.doFilter(request, response, filterChain);

            // Then
            assertThat(response.getStatus()).isEqualTo(HttpServletResponse.SC_UNAUTHORIZED);
            verify(filterChain, never()).doFilter(any(), any());
        }

        @Test
        @DisplayName("should reject tampered body")
        void doFilter_TamperedBody_Returns401() throws Exception {
            // Given
            String originalBody = "{\"eventType\":\"USER_REGISTERED\"}";
            String tamperedBody = "{\"eventType\":\"ADMIN_PROMOTED\"}";
            long timestamp = System.currentTimeMillis();
            String signature = computeSignature(originalBody); // Signature for original

            request.setRequestURI("/internal/webhook/user-org-sync");
            request.addHeader(TIMESTAMP_HEADER, String.valueOf(timestamp));
            request.addHeader(SIGNATURE_HEADER, signature);
            request.setContent(tamperedBody.getBytes(UTF_8)); // Send tampered

            // When
            filter.doFilter(request, response, filterChain);

            // Then
            assertThat(response.getStatus()).isEqualTo(HttpServletResponse.SC_UNAUTHORIZED);
            verify(filterChain, never()).doFilter(any(), any());
        }
    }

    @Nested
    @DisplayName("Body Caching")
    class BodyCachingTests {

        @Test
        @DisplayName("should allow body to be read again after filter")
        void doFilter_CachesBody_AllowsReRead() throws Exception {
            // Given
            String body = "{\"eventType\":\"USER_REGISTERED\",\"userId\":\"123\"}";
            long timestamp = System.currentTimeMillis();
            String signature = computeSignature(body);

            request.setRequestURI("/internal/webhook/user-org-sync");
            request.addHeader(TIMESTAMP_HEADER, String.valueOf(timestamp));
            request.addHeader(SIGNATURE_HEADER, signature);
            request.setContent(body.getBytes(UTF_8));

            // Capture the wrapped request
            doAnswer(invocation -> {
                var wrappedRequest = invocation.getArgument(0, jakarta.servlet.http.HttpServletRequest.class);
                String readBody = new String(wrappedRequest.getInputStream().readAllBytes(), UTF_8);
                assertThat(readBody).isEqualTo(body);
                return null;
            }).when(filterChain).doFilter(any(), any());

            // When
            filter.doFilter(request, response, filterChain);

            // Then
            verify(filterChain).doFilter(any(), eq(response));
        }
    }

    private String computeSignature(String payload) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        SecretKeySpec secretKey = new SecretKeySpec(
                SECRET.getBytes(UTF_8),
                "HmacSHA256"
        );
        mac.init(secretKey);
        byte[] hmacBytes = mac.doFinal(payload.getBytes(UTF_8));
        return Base64.getEncoder().encodeToString(hmacBytes);
    }
}
