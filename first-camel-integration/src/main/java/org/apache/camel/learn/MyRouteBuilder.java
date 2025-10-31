package org.apache.camel.learn;

import org.apache.camel.builder.RouteBuilder;
import java.util.HashMap;
import java.util.Map;

/**
 * A Camel Java DSL Router
 */
public class MyRouteBuilder extends RouteBuilder {

    /**
     * Let's configure the Camel routing rules using Java code...
     */
    public void configure() {

        // create and bind helper beans
        DatabaseHelper db = new DatabaseHelper();
        getContext().getRegistry().bind("dbHelper", db);
        getContext().getRegistry().bind("agroAnalyzer", new AgroAnalyzer(db));
        getContext().getRegistry().bind("servicioAnalitica", new ServicioAnalitica(db));

        // 1) CSV file reader: read sensores.csv from parent folder, move processed file
        from("file:..?fileName=sensores.csv&move=target/processed/${file:name}&initialDelay=1000&delay=5000")
            .routeId("csv-transfer")
            .log("[CSV] Found sensores.csv - processing lines")
            .convertBodyTo(String.class)
            // split by newline, keep header as first token
            .split(body().tokenize("\n", 1, true)).streaming()
                .filter().simple("${body} != 'id_sensor,fecha,humedad,temperatura'")
                .process(exchange -> {
                    String line = exchange.getIn().getBody(String.class).trim();
                    if (line.isEmpty()) return;
                    String[] p = line.split(",");
                    Map<String,Object> map = new HashMap<>();
                    map.put("id_sensor", p[0]);
                    map.put("fecha", p[1]);
                    try {
                        map.put("humedad", Double.parseDouble(p[2]));
                    } catch (Exception e) {
                        map.put("humedad", 0.0);
                    }
                    try {
                        map.put("temperatura", Double.parseDouble(p[3]));
                    } catch (Exception e) {
                        map.put("temperatura", 0.0);
                    }
                    exchange.getIn().setHeader("id_sensor", p[0]);
                    exchange.getIn().setBody(map);
                })
                .log("[CSV] Parsed record for sensor ${header.id_sensor}: ${body}")
                // send to AgroAnalyzer bean to persist
                .to("bean:agroAnalyzer?method=save")
                .marshal().json(org.apache.camel.model.dataformat.JsonLibrary.Jackson)
                .to("file:target/messages/json?fileName=${header.id_sensor}-${date:now:yyyyMMddHHmmss}.json")
            .end();

        // 3) RPC - server: AgroAnalyzer / ServicioAnalitica responds with latest value
        from("direct:rpc.obtenerUltimo")
            .routeId("rpc-servidor")
            .log("[SERVIDOR] Solicitud recibida para sensor ${header.id_sensor}")
            .bean("servicioAnalitica", "getUltimoValor")
            ;

        // 3) RPC - client
        from("direct:solicitarLectura")
            .routeId("rpc-cliente")
            .setHeader("id_sensor", simple("${body}"))
            .log("[CLIENTE] Solicitando lectura del sensor ${header.id_sensor}")
            .toD("direct:rpc.obtenerUltimo?timeout=2000")
            .log("[CLIENTE] Respuesta recibida: ${body}")
            ;

        // Trigger a demo RPC request once after startup (optional)
        from("timer:rpcTrigger?repeatCount=1&delay=8000")
            .setBody(constant("S002"))
            .to("direct:solicitarLectura");
    }

}
