package com.orderup.pos.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.orderup.pos.dto.ParseOrderResponse;
import com.orderup.pos.dto.ParsedOrderItemDto;
import com.orderup.pos.entity.MenuItem;
import com.orderup.pos.exception.BadRequestException;
import com.orderup.pos.repository.MenuItemRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class AiOrderParsingService {

    private final MenuItemRepository menuItemRepository;
    private final ObjectMapper objectMapper;
    private final RestClient restClient;

    @Value("${app.ai.api-key:}")
    private String apiKey;

    @Value("${app.ai.api-url:https://api.openai.com/v1/chat/completions}")
    private String apiUrl;

    @Value("${app.ai.model:gpt-4o-mini}")
    private String model;

    public AiOrderParsingService(MenuItemRepository menuItemRepository, ObjectMapper objectMapper) {
        this.menuItemRepository = menuItemRepository;
        this.objectMapper = objectMapper;
        this.restClient = RestClient.create();
    }

    public ParseOrderResponse parseOrder(String freeText) {
        List<MenuItem> menu = menuItemRepository.findByAvailableTrueOrderByNameAsc();
        if (menu.isEmpty()) {
            throw new BadRequestException("Menu is empty");
        }

        String menuContext = menu.stream()
                .map(m -> m.getId() + "|" + m.getName())
                .collect(Collectors.joining("\n"));

        String systemPrompt = """
                You convert restaurant order text into structured JSON for a POS system.
                Match items to the menu by id and name. Put modifiers (e.g. oat milk, no sugar) in notes.
                Respond ONLY with valid JSON, no markdown:
                {"items":[{"menuItemId":number,"quantity":number,"notes":"string or empty"}]}
                """;

        String userPrompt = "Menu (id|name):\n" + menuContext + "\n\nOrder:\n" + freeText;

        if (apiKey == null || apiKey.isBlank()) {
            throw new BadRequestException(
                    "OPENAI_API_KEY not configured. Set it in backend/.env or application-local.properties"
            );
        }

        Map<String, Object> body = Map.of(
                "model", model,
                "temperature", 0,
                "messages", List.of(
                        Map.of("role", "system", "content", systemPrompt),
                        Map.of("role", "user", "content", userPrompt)
                )
        );

        try {
            String responseBody = restClient.post()
                    .uri(apiUrl)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(String.class);

            JsonNode root = objectMapper.readTree(responseBody);
            String content = root.path("choices").path(0).path("message").path("content").asText();
            content = content.replace("```json", "").replace("```", "").trim();

            JsonNode itemsNode = objectMapper.readTree(content).path("items");
            List<ParsedOrderItemDto> parsed = new ArrayList<>();

            for (JsonNode node : itemsNode) {
                long menuItemId = node.path("menuItemId").asLong();
                int quantity = Math.max(1, node.path("quantity").asInt(1));
                String notes = node.path("notes").asText("");

                MenuItem matched = menu.stream()
                        .filter(m -> m.getId().equals(menuItemId))
                        .findFirst()
                        .orElse(null);

                if (matched == null) {
                    String nameHint = node.path("name").asText("");
                    matched = menu.stream()
                            .filter(m -> m.getName().equalsIgnoreCase(nameHint))
                            .findFirst()
                            .orElse(null);
                }

                if (matched != null) {
                    parsed.add(new ParsedOrderItemDto(
                            matched.getId(),
                            matched.getName(),
                            quantity,
                            notes.isBlank() ? null : notes
                    ));
                }
            }

            if (parsed.isEmpty()) {
                throw new BadRequestException("AI could not match any menu items. Try rephrasing.");
            }

            return new ParseOrderResponse(parsed, content);
        } catch (BadRequestException e) {
            throw e;
        } catch (Exception e) {
            throw new BadRequestException("AI parsing failed: " + e.getMessage());
        }
    }
}
