package com.logsmith.coldlogretriever.coldwriter.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class ColdLogQueryService {

    private final S3Client s3Client;
    private final ObjectMapper objectMapper;

    @Value("${logsmith.storage.bucket}")
    private String bucket;

    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {};

    public List<Map<String, Object>> queryByDateRange(String serviceId, LocalDate start, LocalDate end) {
        List<String> fileKeys = new ArrayList<>();

        for (LocalDate date = start; !date.isAfter(end); date = date.plusDays(1)) {
            String prefix = String.format("topics/logs.raw.%s/year=%d/month=%02d/day=%02d/",
                    serviceId,
                    date.getYear(),
                    date.getMonthValue(),
                    date.getDayOfMonth());

            fileKeys.addAll(listObjects(prefix));
        }

        log.info("Cold query for service {} ({} to {}): found {} files", serviceId, start, end, fileKeys.size());
        return downloadAndParse(fileKeys);
    }

    public List<Map<String, Object>> queryByHourRange(String serviceId, LocalDateTime start, LocalDateTime end) {
        List<String> fileKeys = new ArrayList<>();

        LocalDateTime current = start;
        while (!current.isAfter(end)) {
            String prefix = String.format("topics/logs.raw.%s/year=%d/month=%02d/day=%02d/hour=%02d/",
                    serviceId,
                    current.getYear(),
                    current.getMonthValue(),
                    current.getDayOfMonth(),
                    current.getHour());

            fileKeys.addAll(listObjects(prefix));
            current = current.plusHours(1);
        }

        log.info("Cold query for service {} ({} to {}): found {} files", serviceId, start, end, fileKeys.size());
        return downloadAndParse(fileKeys);
    }

    public List<String> listAllObjects() {
        List<String> keys = new ArrayList<>();
        ListObjectsV2Response response = s3Client.listObjectsV2(
                ListObjectsV2Request.builder().bucket(bucket).build());
        response.contents().forEach(obj -> keys.add(obj.key()));
        log.info("All objects in bucket '{}': {}", bucket, keys);
        return keys;
    }

    private List<String> listObjects(String prefix) {
        log.debug("Searching bucket '{}' with prefix '{}'", bucket, prefix);
        List<String> keys = new ArrayList<>();
        String continuationToken = null;

        do {
            ListObjectsV2Request.Builder reqBuilder = ListObjectsV2Request.builder()
                    .bucket(bucket)
                    .prefix(prefix);

            if (continuationToken != null) {
                reqBuilder.continuationToken(continuationToken);
            }

            ListObjectsV2Response response = s3Client.listObjectsV2(reqBuilder.build());
            response.contents().forEach(obj -> keys.add(obj.key()));
            continuationToken = response.isTruncated() ? response.nextContinuationToken() : null;
        } while (continuationToken != null);

        log.debug("Prefix '{}' matched {} files", prefix, keys.size());
        return keys;
    }

    private List<Map<String, Object>> downloadAndParse(List<String> fileKeys) {
        return fileKeys.parallelStream()
                .flatMap(key -> parseFile(key).stream())
                .toList();
    }

    private List<Map<String, Object>> parseFile(String key) {
        try {
            ResponseBytes<GetObjectResponse> objectBytes = s3Client.getObjectAsBytes(
                    GetObjectRequest.builder()
                            .bucket(bucket)
                            .key(key)
                            .build());

            String content = objectBytes.asUtf8String();
            List<Map<String, Object>> logs = new ArrayList<>();

            for (String line : content.split("\n")) {
                if (!line.isBlank()) {
                    logs.add(objectMapper.readValue(line, MAP_TYPE));
                }
            }

            return logs;
        } catch (Exception e) {
            log.error("Failed to download/parse S3 object: {}", key, e);
            return List.of();
        }
    }
}
