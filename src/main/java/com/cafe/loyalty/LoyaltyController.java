package com.cafe.loyalty;

import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class LoyaltyController {

    private final JdbcTemplate jdbc;

    public LoyaltyController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public static boolean isValidPhone(String phone) {
        return phone != null && phone.matches("^\\d{10}$");
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        try {
            jdbc.queryForObject("SELECT 1", Integer.class);
            return ResponseEntity.ok(Map.of("status", "ok"));
        } catch (Exception e) {
            return ResponseEntity.status(503).body(Map.of("status", "error", "message", e.getMessage()));
        }
    }

    @PostMapping("/customers/join")
    public ResponseEntity<?> join(@RequestBody Map<String, String> body) {
        String name = body.getOrDefault("name", "").trim();
        String phone = body.getOrDefault("phone", "").trim();
        if (name.isEmpty() || !isValidPhone(phone)) {
            return ResponseEntity.badRequest().body(Map.of("error", "Valid name and 10-digit phone required"));
        }

        List<Map<String, Object>> existing = jdbc.queryForList(
                "SELECT id, name, stamps FROM customers WHERE phone = ?", phone);
        if (!existing.isEmpty()) {
            return ResponseEntity.ok(existing.get(0));
        }

        UUID id = jdbc.queryForObject(
                "INSERT INTO customers (name, phone) VALUES (?, ?) RETURNING id",
                UUID.class, name, phone);
        return ResponseEntity.ok(Map.of("id", id, "name", name, "stamps", 0));
    }

    @GetMapping("/customers/{id}")
    public ResponseEntity<?> getCard(@PathVariable UUID id) {
        List<Map<String, Object>> rows = jdbc.queryForList(
                "SELECT id, name, stamps, last_stamp FROM customers WHERE id = ?", id);
        return rows.isEmpty() ? ResponseEntity.notFound().build() : ResponseEntity.ok(rows.get(0));
    }

    @PostMapping("/staff/stamp")
    public ResponseEntity<?> addStamp(@RequestBody Map<String, String> body) {
        String phone = body.getOrDefault("phone", "").trim();
        if (!isValidPhone(phone)) {
            return ResponseEntity.badRequest().body(Map.of("error", "Valid 10-digit phone required"));
        }
        int updated = jdbc.update(
                "WITH c AS (" +
                "  UPDATE customers SET stamps = stamps + 1, last_stamp = now()" +
                "  WHERE phone = ? AND stamps < 10" +
                "    AND (last_stamp IS NULL OR last_stamp < now() - interval '10 minutes')" +
                "  RETURNING id" +
                ") INSERT INTO events (customer_id, type) SELECT id, 'stamp' FROM c",
                phone);
        return ResponseEntity.ok(Map.of("stamped", updated > 0));
    }

    @PostMapping("/staff/redeem")
    public ResponseEntity<?> redeem(@RequestBody Map<String, String> body) {
        String phone = body.getOrDefault("phone", "").trim();
        if (!isValidPhone(phone)) {
            return ResponseEntity.badRequest().body(Map.of("error", "Valid 10-digit phone required"));
        }
        int updated = jdbc.update(
                "WITH c AS (" +
                "  UPDATE customers SET stamps = 0 WHERE phone = ? AND stamps = 10 RETURNING id" +
                ") INSERT INTO events (customer_id, type) SELECT id, 'reward' FROM c",
                phone);
        return ResponseEntity.ok(Map.of("redeemed", updated > 0));
    }
}
