package com.senior.infrastructure.logging;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.senior.infrastructure.web.ApiError;
import com.senior.infrastructure.web.ApiErrors;
import java.time.Instant;
import java.util.Iterator;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;

@Component
public class InvocationLogger {
    private static final Logger LOG = LoggerFactory.getLogger("com.senior.observability.invocations");
    private static final String REDACTED = "[REDACTED]";
    private static final String UNAVAILABLE = "[UNAVAILABLE]";
    private static final Set<String> SENSITIVE_FIELDS = Set.of(
            "name", "firstname", "lastname", "fullname", "email", "emailaddress",
            "password", "secret", "token", "accesstoken", "refreshtoken", "apikey",
            "authorization", "credential", "credentials", "cpf", "document",
            "phone", "address", "birthdate", "ssn", "creditcard", "id",
            "employeeid", "userid", "personid");
    private final ObjectMapper mapper;

    public InvocationLogger(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    public void input(String layer, String target, String method, String id, String[] names, Object[] args) {
        try {
            ObjectNode payload = mapper.createObjectNode();
            for (int i = 0; i < args.length; i++) {
                boolean known = names != null && i < names.length && names[i] != null;
                String name = known ? names[i] : "arg" + i;
                payload.set(name, !known || sensitive(name) ? mapper.valueToTree(REDACTED) : safeValue(args[i]));
            }
            emit(event("input", layer, target, method, id).set("data", payload));
        } catch (RuntimeException ignored) {
            // Logging must not alter application behavior.
        }
    }

    public void output(String layer, String target, String method, String id, Object result) {
        try {
            emit(event("output", layer, target, method, id).set("data", safeValue(result)));
        } catch (RuntimeException ignored) {
            // Logging must not alter application behavior.
        }
    }

    public void error(String layer, String target, String method, String id, Throwable failure) {
        try {
            ObjectNode event = event("error", layer, target, method, id);
            ObjectNode error = event.putObject("error");
            error.put("type", failure.getClass().getName());
            ApiError standard = ApiErrors.forStatus(ApiErrors.status(failure));
            error.put("status", standard.status());
            error.put("message", standard.message());
            emit(event);
        } catch (RuntimeException ignored) {
            // Logging must not alter application behavior.
        }
    }

    public void httpError(String method, String route, int status) {
        try {
            ObjectNode event = event("error", "http", null, method, null);
            if (route != null) {
                event.put("route", route);
            }
            ObjectNode error = event.putObject("error");
            error.put("status", status);
            error.put("message", ApiErrors.forStatus(status).message());
            emit(event);
        } catch (RuntimeException ignored) {
            // Logging must not alter application behavior.
        }
    }

    private ObjectNode event(String type, String layer, String target, String method, String id) {
        ObjectNode event = mapper.createObjectNode();
        event.put("timestamp", Instant.now().toString());
        event.put("event", type);
        event.put("layer", layer);
        if (target != null) {
            event.put("class", target);
        }
        event.put("method", method);
        if (id != null) {
            event.put("invocationId", id);
        }
        return event;
    }

    private JsonNode safeValue(Object value) {
        try {
            if (value instanceof ResponseEntity<?> response) {
                ObjectNode node = mapper.createObjectNode();
                node.put("status", response.getStatusCode().value());
                node.set("body", safeValue(response.getBody()));
                return node;
            }
            if (value != null && !allowedType(value)) {
                return mapper.valueToTree(UNAVAILABLE);
            }
            JsonNode node = mapper.valueToTree(value);
            mask(node);
            return node;
        } catch (RuntimeException ignored) {
            return mapper.valueToTree(UNAVAILABLE);
        }
    }

    private boolean allowedType(Object value) {
        return value instanceof CharSequence || value instanceof Number || value instanceof Boolean
                || value instanceof Enum<?> || value instanceof Iterable<?> || value instanceof Map<?, ?>
                || value.getClass().isArray() || value.getClass().getName().startsWith("com.senior.");
    }

    private void mask(JsonNode node) {
        if (node instanceof ObjectNode object) {
            Iterator<Map.Entry<String, JsonNode>> fields = object.fields();
            while (fields.hasNext()) {
                Map.Entry<String, JsonNode> field = fields.next();
                if (sensitive(field.getKey())) {
                    object.put(field.getKey(), REDACTED);
                } else {
                    mask(field.getValue());
                }
            }
        } else if (node instanceof ArrayNode array) {
            array.forEach(this::mask);
        }
    }

    private boolean sensitive(String field) {
        String normalized = field.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
        return SENSITIVE_FIELDS.contains(normalized) || normalized.endsWith("name")
                || normalized.contains("email") || normalized.contains("password")
                || normalized.contains("secret") || normalized.contains("token")
                || normalized.contains("credential") || normalized.contains("apikey");
    }

    private void emit(ObjectNode event) {
        try {
            LOG.info("{}", mapper.writeValueAsString(event));
        } catch (Exception ignored) {
            // Do not log the original event if JSON serialization fails.
        }
    }
}
