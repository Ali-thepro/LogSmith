package com.logsmith.coldlogretriever.coldwriter.controller;

import com.logsmith.coldlogretriever.coldwriter.service.ColdLogQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/cold-logs")
@RequiredArgsConstructor
public class ColdLogQueryController {

    private final ColdLogQueryService coldLogQueryService;

    @GetMapping("/debug/list-all")
    public ResponseEntity<List<String>> listAll() {
        return ResponseEntity.ok(coldLogQueryService.listAllObjects());
    }

    @GetMapping("/{serviceId:.+}")
    public ResponseEntity<List<Map<String, Object>>> getLogsByDateRange(
            @PathVariable String serviceId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end) {

        if (start.isAfter(end)) {
            return ResponseEntity.badRequest().build();
        }

        List<Map<String, Object>> logs = coldLogQueryService.queryByDateRange(serviceId, start, end);
        return ResponseEntity.ok(logs);
    }

    @GetMapping("/{serviceId:.+}/hourly")
    public ResponseEntity<List<Map<String, Object>>> getLogsByHourRange(
            @PathVariable String serviceId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime end) {

        if (start.isAfter(end)) {
            return ResponseEntity.badRequest().build();
        }

        List<Map<String, Object>> logs = coldLogQueryService.queryByHourRange(serviceId, start, end);
        return ResponseEntity.ok(logs);
    }
}
