package com.ivan.taskflowapi.dto.ai;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Message sent to the AI.")
public record AIRequestDTO(
        @Schema(description = "Message for the AI.", example = "Summarize my project tasks.",
                requiredMode = Schema.RequiredMode.REQUIRED)
        @NotBlank String message
) {}
