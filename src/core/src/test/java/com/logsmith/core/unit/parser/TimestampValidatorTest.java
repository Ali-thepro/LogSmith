package com.logsmith.core.unit.parser;

import com.logsmith.parser.TimestampValidator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TimestampValidatorTest {

    @Nested
    @DisplayName("ISO8601 validation")
    class Iso8601 {

        @Test
        @DisplayName("should accept Instant format")
        void shouldAcceptInstant() {
            assertThat(TimestampValidator.isValid("2026-03-04T09:07:07.236Z", "ISO8601")).isTrue();
        }

        @Test
        @DisplayName("should accept LocalDateTime format")
        void shouldAcceptLocalDateTime() {
            assertThat(TimestampValidator.isValid("2026-03-04T09:07:07", "ISO8601")).isTrue();
        }

        @Test
        @DisplayName("should reject invalid ISO8601")
        void shouldRejectInvalid() {
            assertThat(TimestampValidator.isValid("not-a-date", "ISO8601")).isFalse();
        }
    }

    @Nested
    @DisplayName("epoch_seconds validation")
    class EpochSeconds {

        @Test
        @DisplayName("should accept valid epoch seconds")
        void shouldAcceptValidEpochSeconds() {
            assertThat(TimestampValidator.isValid("1709537227", "epoch_seconds")).isTrue();
        }

        @Test
        @DisplayName("should accept zero")
        void shouldAcceptZero() {
            assertThat(TimestampValidator.isValid("0", "epoch_seconds")).isTrue();
        }

        @Test
        @DisplayName("should accept upper bound (year 2100)")
        void shouldAcceptUpperBound() {
            assertThat(TimestampValidator.isValid("4102444800", "epoch_seconds")).isTrue();
        }

        @Test
        @DisplayName("should reject negative values")
        void shouldRejectNegative() {
            assertThat(TimestampValidator.isValid("-1", "epoch_seconds")).isFalse();
        }

        @Test
        @DisplayName("should reject values beyond year 2100")
        void shouldRejectBeyondUpperBound() {
            assertThat(TimestampValidator.isValid("4102444801", "epoch_seconds")).isFalse();
        }

        @Test
        @DisplayName("should reject millis-range values")
        void shouldRejectMillisRange() {
            assertThat(TimestampValidator.isValid("1709537227000", "epoch_seconds")).isFalse();
        }

        @Test
        @DisplayName("should reject non-numeric")
        void shouldRejectNonNumeric() {
            assertThat(TimestampValidator.isValid("abc", "epoch_seconds")).isFalse();
        }
    }

    @Nested
    @DisplayName("epoch_millis validation")
    class EpochMillis {

        @Test
        @DisplayName("should accept valid epoch millis")
        void shouldAcceptValidEpochMillis() {
            assertThat(TimestampValidator.isValid("1709537227000", "epoch_millis")).isTrue();
        }

        @Test
        @DisplayName("should accept lower bound")
        void shouldAcceptLowerBound() {
            assertThat(TimestampValidator.isValid("1000000000000", "epoch_millis")).isTrue();
        }

        @Test
        @DisplayName("should accept upper bound")
        void shouldAcceptUpperBound() {
            assertThat(TimestampValidator.isValid("4102444800000", "epoch_millis")).isTrue();
        }

        @Test
        @DisplayName("should reject seconds-range values")
        void shouldRejectSecondsRange() {
            assertThat(TimestampValidator.isValid("1709537227", "epoch_millis")).isFalse();
        }

        @Test
        @DisplayName("should reject values beyond upper bound")
        void shouldRejectBeyondUpperBound() {
            assertThat(TimestampValidator.isValid("4102444800001", "epoch_millis")).isFalse();
        }

        @Test
        @DisplayName("should reject non-numeric")
        void shouldRejectNonNumeric() {
            assertThat(TimestampValidator.isValid("abc", "epoch_millis")).isFalse();
        }
    }

    @Nested
    @DisplayName("Custom format validation")
    class CustomFormat {

        @Test
        @DisplayName("should validate custom date format")
        void shouldValidateCustomFormat() {
            assertThat(TimestampValidator.isValid("15/Jan/2024:10:30:00 +0000", "dd/MMM/yyyy:HH:mm:ss Z")).isTrue();
        }

        @Test
        @DisplayName("should reject mismatched format")
        void shouldRejectMismatch() {
            assertThat(TimestampValidator.isValid("not-a-date", "dd/MMM/yyyy:HH:mm:ss Z")).isFalse();
        }

        @Test
        @DisplayName("should auto-detect Apache format when format is blank")
        void shouldAutoDetectApacheWhenBlank() {
            assertThat(TimestampValidator.isValid("12/Apr/2026:19:27:32 +0000", "")).isTrue();
        }

        @Test
        @DisplayName("should auto-detect epoch seconds when format is blank")
        void shouldAutoDetectEpochSecondsWhenBlank() {
            assertThat(TimestampValidator.isValid("1709537227", "")).isTrue();
        }

        @Test
        @DisplayName("should reject unknown format when auto-detecting")
        void shouldRejectUnknownWhenBlank() {
            assertThat(TimestampValidator.isValid("definitely-not-a-date", "")).isFalse();
        }
    }

    @Nested
    @DisplayName("Null/edge cases")
    class EdgeCases {

        @Test
        @DisplayName("should return false for null value")
        void shouldReturnFalseForNullValue() {
            assertThat(TimestampValidator.isValid(null, "ISO8601")).isFalse();
        }

        @Test
        @DisplayName("should return false for null format")
        void shouldReturnFalseForNullFormat() {
            assertThat(TimestampValidator.isValid("2026-03-04T09:07:07.236Z", null)).isFalse();
        }
    }
}
