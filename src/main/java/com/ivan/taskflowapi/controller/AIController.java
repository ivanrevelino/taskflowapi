package com.ivan.taskflowapi.controller;

import com.ivan.taskflowapi.dto.ai.AIRequestDTO;
import com.ivan.taskflowapi.dto.ai.AIResponseDTO;
import com.ivan.taskflowapi.handler.RestErrorMessage;
import com.ivan.taskflowapi.service.AIService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "AI")
@SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/ai")
@RequiredArgsConstructor
public class AIController {

    private final AIService aiService;

    @PostMapping
    @Operation(summary = "Ask AI", description = "Sends a message to the AI service and returns its response.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "AI response generated successfully"),
            @ApiResponse(responseCode = "400", description = "Request body is invalid",
                    content = @Content(schema = @Schema(implementation = RestErrorMessage.class))),
            @ApiResponse(responseCode = "500", description = "AI service failed to generate a response",
                    content = @Content(schema = @Schema(implementation = RestErrorMessage.class)))
    })
    ResponseEntity<AIResponseDTO> ask(@RequestBody @Valid AIRequestDTO request) {
        AIResponseDTO response = new AIResponseDTO(aiService.ask(request.message()));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }
}
