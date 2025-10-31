package org.apache.camel.learn;

import java.util.Map;

public class AgroAnalyzer {

    private final DatabaseHelper db;

    public AgroAnalyzer(DatabaseHelper db) {
        this.db = db;
    }

    // Camel will call this to save a Map payload representing a sensor reading
    public void save(Map<String,Object> body) {
        if (body == null) return;
        String id = (String) body.get("id_sensor");
        String fecha = (String) body.get("fecha");
        double humedad = 0.0;
        double temperatura = 0.0;
        try { humedad = ((Number) body.get("humedad")).doubleValue(); } catch (Exception ignored) {}
        try { temperatura = ((Number) body.get("temperatura")).doubleValue(); } catch (Exception ignored) {}
        db.insertReading(id, fecha, humedad, temperatura);
    }

}
