package org.apache.camel.learn;

import org.apache.camel.Header;

import java.util.Map;

public class ServicioAnalitica {

    private final DatabaseHelper db;

    public ServicioAnalitica(DatabaseHelper db) {
        this.db = db;
    }

    // Called by Camel RPC server route
    public String getUltimoValor(@Header("id_sensor") String id) {
        Map<String,Object> m = db.getLatestById(id);
        if (m == null) {
            return "{\"id\":\""+id+"\",\"error\":\"not_found\"}";
        }
        // build a simple JSON string (small, deterministic)
        return String.format("{\"id\":\"%s\",\"humedad\":%s,\"temperatura\":%s,\"fecha\":\"%s\"}",
                m.get("id_sensor"),
                m.get("humedad"),
                m.get("temperatura"),
                m.get("fecha")
        );
    }

}
