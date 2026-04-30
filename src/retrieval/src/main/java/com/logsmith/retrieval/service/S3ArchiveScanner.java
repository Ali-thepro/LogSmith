package com.logsmith.retrieval.service;

import com.logsmith.retrieval.config.RetrievalProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Request;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Response;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;
import software.amazon.awssdk.services.s3.model.S3Object;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
@RequiredArgsConstructor
public class S3ArchiveScanner {

    private static final Pattern PARTITION_PATTERN = Pattern.compile("year=(\\d{4})/month=(\\d{2})/day=(\\d{2})/hour=(\\d{2})");

    private final S3Client s3Client;
    private final RetrievalProperties properties;

    public List<String> listCandidateObjects(String tenantId, String serviceId, Instant from, Instant to) {
        String prefix = "topics/logs.normalised." + tenantId + "." + serviceId + "/";
        Instant bufferedFrom = from.minusSeconds(properties.s3().timeSkewBufferHours() * 3600L);
        Instant bufferedTo = to.plusSeconds(properties.s3().timeSkewBufferHours() * 3600L);

        List<String> keys = new ArrayList<>();
        String continuationToken = null;
        try {
            do {
                ListObjectsV2Request request = ListObjectsV2Request.builder()
                        .bucket(properties.s3().bucket())
                        .prefix(prefix)
                        .continuationToken(continuationToken)
                        .build();
                ListObjectsV2Response response = s3Client.listObjectsV2(request);
                for (S3Object object : response.contents()) {
                    String key = object.key();
                    if (isWithinPartitionWindow(key, bufferedFrom, bufferedTo)) {
                        keys.add(key);
                    }
                }
                continuationToken = response.nextContinuationToken();
            } while (continuationToken != null);
        } catch (NoSuchBucketException ex) {
            throw new IllegalStateException("S3 bucket not found: " + properties.s3().bucket(), ex);
        }

        keys.sort(Comparator.naturalOrder());
        return keys;
    }

    public List<String> listTenantObjectsOlderThan(String tenantId, Instant cutoff) {
        String prefix = "topics/logs.normalised." + tenantId + ".";
        List<String> keys = new ArrayList<>();
        String continuationToken = null;
        try {
            do {
                ListObjectsV2Request request = ListObjectsV2Request.builder()
                        .bucket(properties.s3().bucket())
                        .prefix(prefix)
                        .continuationToken(continuationToken)
                        .build();
                ListObjectsV2Response response = s3Client.listObjectsV2(request);
                for (S3Object object : response.contents()) {
                    String key = object.key();
                    if (isOlderThanCutoff(key, cutoff)) {
                        keys.add(key);
                    }
                }
                continuationToken = response.nextContinuationToken();
            } while (continuationToken != null);
        } catch (NoSuchBucketException ex) {
            throw new IllegalStateException("S3 bucket not found: " + properties.s3().bucket(), ex);
        }
        keys.sort(Comparator.naturalOrder());
        return keys;
    }

    public void streamObjectLines(String key, LineConsumer lineConsumer) throws Exception {
        GetObjectRequest request = GetObjectRequest.builder()
                .bucket(properties.s3().bucket())
                .key(key)
                .build();

        try (ResponseInputStream<?> inputStream = s3Client.getObject(request);
             BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            String line;
            long lineNo = 0;
            while ((line = reader.readLine()) != null) {
                lineNo++;
                lineConsumer.accept(key, lineNo, line);
            }
        }
    }

    private boolean isWithinPartitionWindow(String key, Instant from, Instant to) {
        Matcher matcher = PARTITION_PATTERN.matcher(key);
        if (!matcher.find()) {
            return true;
        }
        int year = Integer.parseInt(matcher.group(1));
        int month = Integer.parseInt(matcher.group(2));
        int day = Integer.parseInt(matcher.group(3));
        int hour = Integer.parseInt(matcher.group(4));

        Instant partitionHour = ZonedDateTime.of(year, month, day, hour, 0, 0, 0, ZoneOffset.UTC).toInstant();
        return !partitionHour.isBefore(from) && !partitionHour.isAfter(to);
    }

    public static Instant extractPartitionHour(String key) {
        Matcher matcher = PARTITION_PATTERN.matcher(key);
        if (!matcher.find()) {
            return null;
        }
        int year = Integer.parseInt(matcher.group(1));
        int month = Integer.parseInt(matcher.group(2));
        int day = Integer.parseInt(matcher.group(3));
        int hour = Integer.parseInt(matcher.group(4));
        return ZonedDateTime.of(year, month, day, hour, 0, 0, 0, ZoneOffset.UTC).toInstant();
    }

    public static boolean isTenantScopedKey(String key, String tenantId) {
        return key != null && key.startsWith("topics/logs.normalised." + tenantId + ".");
    }

    public static String extractServiceId(String key, String tenantId) {
        if (!isTenantScopedKey(key, tenantId)) {
            return null;
        }
        String prefix = "topics/logs.normalised." + tenantId + ".";
        int start = prefix.length();
        int slash = key.indexOf('/', start);
        if (slash <= start) {
            return null;
        }
        return key.substring(start, slash);
    }

    private boolean isOlderThanCutoff(String key, Instant cutoff) {
        Instant partitionHour = extractPartitionHour(key);
        if (partitionHour == null) {
            return false;
        }
        return partitionHour.isBefore(cutoff);
    }

    @FunctionalInterface
    public interface LineConsumer {
        void accept(String objectKey, long lineNo, String line) throws Exception;
    }
}
