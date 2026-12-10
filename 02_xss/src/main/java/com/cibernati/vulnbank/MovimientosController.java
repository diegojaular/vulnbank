package com.cibernati.vulnbank;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/movimientos")
public class MovimientosController {

    private final JdbcTemplate jdbc;

    public MovimientosController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @GetMapping
    public List<Map<String, Object>> listar() {
        return jdbc.queryForList("SELECT concepto, importe FROM movimientos ORDER BY id DESC");
    }

    @PostMapping
    public void nuevo(@RequestBody Map<String, String> body) {
        int importe;
        try {
            importe = Integer.parseInt(body.getOrDefault("importe", "0"));
        } catch (NumberFormatException e) {
            importe = 0;
        }
        jdbc.update("INSERT INTO movimientos (concepto, importe) VALUES (?, ?)",
                body.get("concepto"), importe);
    }
}
