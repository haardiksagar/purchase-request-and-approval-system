package com.strainx.pr.service;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import com.strainx.pr.dto.ParsedRequestResponse;
import com.strainx.pr.dto.ParsedRequestResponse.ParsedItem;
import com.strainx.pr.exception.ApiException;
import com.strainx.pr.model.Entities.Product;
import com.strainx.pr.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

import java.time.LocalDate;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class AiParserService {

    private final RestClient aiRestClient;
    private final ProductRepository productRepo;
    private final ObjectMapper objectMapper;

    @Value("${ai.model}")
    private String model;

    @Transactional(readOnly = true)
    public ParsedRequestResponse parse(String userPrompt) {
        List<Product> products = productRepo.findAll();
        Map<Long, Product> validProducts = products.stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));

        String catalogue = products.stream()
                .map(p -> "id=%d | %s | %s (%s) | INR %s"
                        .formatted(p.getId(), p.getSku(), p.getName(), p.getCategory(), p.getUnitPriceInr()))
                .collect(Collectors.joining("\n"));

        String systemPrompt = """
                You extract biotech purchase requests into strict JSON.
                Today's date is %s.

                Available product catalogue (ONLY use IDs from this list):
                %s

                Rules:
                - Return ONLY a JSON object with keys: "items", "neededByDate", "justification".
                - "items": array of { "productId": <number>, "quantity": <positive integer> }.
                - Skip any requested item that is NOT in the catalogue above. Never invent productIds.
                - "neededByDate": ISO date YYYY-MM-DD resolved from today's date, or null if not mentioned.
                - "justification": clear lab justification (at least 20 characters).
                """.formatted(LocalDate.now(), catalogue);

        Map<String, Object> body = Map.of(
                "model", model,
                "temperature", 0,
                "response_format", Map.of("type", "json_object"),
                "messages", List.of(
                        Map.of("role", "system", "content", systemPrompt),
                        Map.of("role", "user", "content", userPrompt)
                )
        );

        try {
            JsonNode response = aiRestClient.post()
                    .uri("/chat/completions")
                    .body(body)
                    .retrieve()
                    .body(JsonNode.class);

            String rawContent = response.path("choices").get(0).path("message").path("content").asText();
            String cleanJson = stripCodeFences(rawContent);

            ParsedRequestResponse raw = objectMapper.readValue(cleanJson, ParsedRequestResponse.class);
            return validateAndSanitize(raw, validProducts);

        } catch (ApiException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("AI parsing failed", ex);
            throw new ApiException(HttpStatus.BAD_GATEWAY, "AI_PARSE_FAILED",
                    "Could not parse purchase request with AI provider");
        }
    }

    private ParsedRequestResponse validateAndSanitize(ParsedRequestResponse raw, Map<Long, Product> validProducts) {
        Map<Long, Integer> merged = new LinkedHashMap<>();

        if (raw.items() != null) {
            for (ParsedItem item : raw.items()) {
                if (item.productId() == null || !validProducts.containsKey(item.productId())) {
                    log.warn("Blocked hallucinated productId from LLM: {}", item.productId());
                    continue;
                }
                if (item.quantity() == null || item.quantity() <= 0) {
                    continue;
                }
                merged.merge(item.productId(), item.quantity(), Integer::sum);
            }
        }

        List<ParsedItem> validatedItems = merged.entrySet().stream()
                .map(e -> new ParsedItem(e.getKey(), e.getValue()))
                .toList();

        String justification = (raw.justification() != null) ? raw.justification().trim() : "";
        return new ParsedRequestResponse(validatedItems, raw.neededByDate(), justification);
    }

    private String stripCodeFences(String text) {
        String trimmed = text.trim();
        if (trimmed.startsWith("```")) {
            trimmed = trimmed.replaceAll("^```(?:json)?\\s*", "").replaceAll("\\s*```$", "");
        }
        return trimmed;
    }
}
