. Escenario técnico a desarrollar
1⃣ Transferencia de archivos (SensData → AgroAnalyzer)
• Generar un archivo sensores.csv con lecturas:
id_sensor,fecha,humedad,temperatura
S001,2025-05-22,45,26.4
S002,2025-05-22,50,25.1
S003,2025-05-22,47,27.3
• La ruta debe leer este archivo y transferirlo automáticamente (moverlo o
copiarlo a otra carpeta).
• Convertir los datos a JSON y enviarlos al módulo AgroAnalyzer.
2⃣ Base de datos compartida (AgroAnalyzer ↔ FieldControl)
• AgroAnalyzer debe guardar los datos procesados en una base de datos H2 o
SQLite:
CREATE TABLE lecturas (
id_sensor VARCHAR(10),
fecha TEXT,
humedad DOUBLE,
temperatura DOUBLE
);
• FieldControl debe leer directamente la base de datos para obtener los
valores más recientes de cada sensor.
3⃣ Remote Procedure Call (RPC simulado con Apache Camel)
Simula una llamada remota síncrona entre FieldControl y AgroAnalyzer.
Cliente (FieldControl):
from("direct:solicitarLectura")
.routeId("rpc-cliente")
.setHeader("id_sensor", simple("${body}"))
.log("[CLIENTE] Solicitando lectura del sensor ${header.id_sensor}")
.toD("direct:rpc.obtenerUltimo?timeout=2000")
.log("[CLIENTE] Respuesta recibida: ${body}");
Servidor (AgroAnalyzer):
from("direct:rpc.obtenerUltimo")
.routeId("rpc-servidor")
.log("[SERVIDOR] Solicitud recibida para sensor ${header.id_sensor}")
.bean(ServicioAnalitica.class, "getUltimoValor");
Clase Java simulada:
public class ServicioAnalitica {
public String getUltimoValor(@Header("id_sensor") String id) {
return """
{\"id\":\"%s\",\"humedad\":48,\"temperatura\":26.7,\"fecha\":\"2025-05-
22T10:30:00Z\"}
""".formatted(id);
}
}
VI. Contrato de entrega uniforme
Elemento Requerimiento Validación
1. Archivo fuente
(sensores.csv)
Contiene al menos 3 registros
válidos.
Verificación manual.
2. Transferencia de
archivos
Lectura automática del CSV y
conversión a JSON.
Evidencia en logs.
3. Base de datos
compartida
Inserción y consulta de lecturas
procesadas.
Validación de ejecución.
4. RPC simulado
(Camel)
Flujo síncrono con logs
cliente/servidor.
Revisión funcional.
5. Evidencias Capturas o logs que muestren el
flujo completo.
Revisión visual.
6. Documentación
técnica
README con explicación de
patrones y pasos de ejecución.
Revisión manual.
7. Reflexión individual Documento PDF con respuestas
a las preguntas indicadas.
Verificación conceptual.