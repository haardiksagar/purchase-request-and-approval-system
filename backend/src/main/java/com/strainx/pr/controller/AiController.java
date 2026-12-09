package com.strainx.pr.controller;

import com.strainx.pr.dto.ParseRequestInput;
import com.strainx.pr.dto.ParsedRequestResponse;
import com.strainx.pr.service.AiParserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiController {

    private final AiParserService aiParserService;

    @PostMapping("/parse-request")
    public ParsedRequestResponse parseRequest(@Valid @RequestBody ParseRequestInput input) {
        return aiParserService.parse(input.prompt());
    }
}
