package com.ivan.taskflowapi.controller;

import com.ivan.taskflowapi.dto.ai.AIRequestDTO;
import com.ivan.taskflowapi.dto.ai.AIResponseDTO;
import com.ivan.taskflowapi.service.AIService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/ai")
@RequiredArgsConstructor
public class AIController {

    private final AIService aiService;

    @PostMapping
    ResponseEntity<AIResponseDTO> ask(@RequestBody @Valid AIRequestDTO request) {
        AIResponseDTO response = new AIResponseDTO(aiService.ask(request.message()));
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }
}
