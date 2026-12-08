package org.example.expenseservice.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.example.expenseservice.dto.RecordRequest;
import org.example.expenseservice.dto.RecordResponse;
import org.example.expenseservice.security.AuthUser;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;

@RestController
public class JsonRpcController {

    private final ExpenseController expenseController;
    private final ObjectMapper objectMapper;

    public JsonRpcController(ExpenseController expenseController, ObjectMapper objectMapper) {
        this.expenseController = expenseController;
        this.objectMapper = objectMapper;
    }

    @PostMapping("/rpc")
    public ResponseEntity<?> handleRpc(
            @RequestBody JsonNode payload,
            @AuthenticationPrincipal AuthUser auth
    ) {
        if (payload.isArray()) {
            if (payload.isEmpty()) {
                return ResponseEntity.badRequest().body(buildError(null, -32600, "Invalid Request: empty batch"));
            }
            ArrayNode batchResponses = objectMapper.createArrayNode();
            for (JsonNode item : payload) {
                ObjectNode singleResponse = processSingleRequest(item, auth);
                if (singleResponse != null) {
                    batchResponses.add(singleResponse);
                }
            }
            return ResponseEntity.ok(batchResponses);
        }

        if (payload.isObject()) {
            ObjectNode response = processSingleRequest(payload, auth);
            return response != null ? ResponseEntity.ok(response) : ResponseEntity.noContent().build();
        }

        return ResponseEntity.badRequest().body(buildError(null, -32600, "Invalid Request"));
    }

    private ObjectNode processSingleRequest(JsonNode req, AuthUser auth) {
        JsonNode idNode = req.get("id");
        if (!req.isObject()
                || !"2.0".equals(req.path("jsonrpc").asText())
                || !req.hasNonNull("method")) {
            return buildError(idNode, -32600, "Invalid Request");
        }

        String method = req.get("method").asText();
        JsonNode params = req.path("params");

        try {
            Object result = switch (method) {
                case "create_record" -> handleCreateRecord(params, auth);
                case "get_records" -> handleGetRecords(params, auth);
                case "delete_record" -> handleDeleteRecord(params, auth);
                default -> throw new IllegalArgumentException("METHOD_NOT_FOUND");
            };

            if (idNode == null || idNode.isNull()) {
                return null;
            }

            ObjectNode response = objectMapper.createObjectNode();
            response.put("jsonrpc", "2.0");
            response.set("result", objectMapper.valueToTree(result));
            response.set("id", idNode);
            return response;

        } catch (IllegalArgumentException ex) {
            if ("METHOD_NOT_FOUND".equals(ex.getMessage())) {
                return buildError(idNode, -32601, "Method not found: " + method);
            }
            return buildError(idNode, -32602, "Invalid params: " + ex.getMessage());
        } catch (ResponseStatusException ex) {
            int code = ex.getStatusCode().value() == 403 ? -32600 : -32000;
            return buildError(idNode, code, ex.getReason() != null ? ex.getReason() : "Request failed");
        } catch (Exception ex) {
            return buildError(idNode, -32603, "Internal error: " + ex.getMessage());
        }
    }

    private Object handleCreateRecord(JsonNode params, AuthUser auth) {
        if (!params.hasNonNull("category_id") || !params.hasNonNull("amount")) {
            throw new IllegalArgumentException("'category_id' and 'amount' are required");
        }
        Long userId = params.hasNonNull("user_id") ? params.get("user_id").asLong() : null;
        Long categoryId = params.get("category_id").asLong();
        BigDecimal amount = params.get("amount").decimalValue();
        String currencyCode = params.hasNonNull("currency_code") ? params.get("currency_code").asText() : null;

        RecordRequest req = new RecordRequest(userId, categoryId, amount, currencyCode, null);
        RecordResponse created = expenseController.createRecord(req, auth).getBody();

        ObjectNode res = objectMapper.createObjectNode();
        res.put("record_id", created.id());
        res.put("status", "created");
        res.put("currency_code", created.currencyCode());
        return res;
    }

    private List<RecordResponse> handleGetRecords(JsonNode params, AuthUser auth) {
        Long userId = params.hasNonNull("user_id") ? params.get("user_id").asLong() : null;
        Long categoryId = params.hasNonNull("category_id") ? params.get("category_id").asLong() : null;
        return expenseController.getRecords(userId, categoryId, auth);
    }

    private Object handleDeleteRecord(JsonNode params, AuthUser auth) {
        if (!params.hasNonNull("record_id")) {
            throw new IllegalArgumentException("'record_id' is required");
        }
        long recordId = params.get("record_id").asLong();
        expenseController.deleteRecord(recordId, auth);

        ObjectNode res = objectMapper.createObjectNode();
        res.put("record_id", recordId);
        res.put("status", "deleted");
        return res;
    }

    private ObjectNode buildError(JsonNode idNode, int code, String message) {
        ObjectNode root = objectMapper.createObjectNode();
        root.put("jsonrpc", "2.0");

        ObjectNode error = objectMapper.createObjectNode();
        error.put("code", code);
        error.put("message", message);

        root.set("error", error);
        root.set("id", idNode != null ? idNode : objectMapper.nullNode());
        return root;
    }
}
