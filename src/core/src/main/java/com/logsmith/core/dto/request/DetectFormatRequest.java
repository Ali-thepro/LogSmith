package com.logsmith.core.dto.request;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DetectFormatRequest {

    @NotEmpty(message = "Sample lines are required")
    @Size(max = 50, message = "Maximum 50 sample lines allowed")
    private List<String> sampleLines;
}
