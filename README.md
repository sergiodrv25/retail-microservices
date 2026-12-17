# retail-microservices

Dos microservicios Java que gestionan los pedidos y el stock de una tienda y se comunican por eventos en **Kafka**. Cada servicio guarda sus datos en **MongoDB** y los logs de ambos se centralizan en **Elasticsearch/Kibana**.

Proyecto personal para practicar el stack de backend que se usa en retail: Spring Boot, microservicios, MongoDB, Kafka y monitorización con Kibana.

## Arquitectura

```mermaid
flowchart LR
    C[Cliente REST] -->|POST /api/orders| O[orders-service :8081]
    O -->|guarda pedido PENDING| MO[(MongoDB orders)]
    O -->|OrderCreatedEvent| K1{{Kafka: orders.created}}
    K1 --> I[inventory-service :8082]
    I -->|reserva stock| MI[(MongoDB inventory)]
    I -->|StockResultEvent| K2{{Kafka: stock.results}}
    K2 --> O
    O -->|CONFIRMED / REJECTED| MO
    O -. logs JSON .-> F[Filebeat] --> E[(Elasticsearch)] --> KB[Kibana]
    I -. logs JSON .-> F
```

Flujo de un pedido:

1. `POST /api/orders` guarda el pedido como `PENDING` y publica `OrderCreatedEvent` en `orders.created`. Responde `201` al momento, sin esperar al stock.
2. `inventory-service` consume el evento, comprueba todas las líneas y reserva el stock (todas o ninguna).
3. Publica `StockResultEvent` (`RESERVED` o `REJECTED` con el motivo) en `stock.results`.
4. `orders-service` lo consume y pasa el pedido a `CONFIRMED` o `REJECTED`.

## Stack

| Pieza | Tecnología |
| --- | --- |
| Lenguaje | Java 21 |
| Framework | Spring Boot 3.5 (Web, Data MongoDB, Validation, Actuator) |
| Mensajería | Apache Kafka 3.9 (modo KRaft) con Spring for Apache Kafka |
| Base de datos | MongoDB 7 |
| Observabilidad | Logs estructurados ECS, Filebeat, Elasticsearch y Kibana 8.17 |
| Tests | JUnit 5, Mockito, AssertJ, MockMvc |
| Build y CI | Maven multimódulo, Docker Compose, GitHub Actions |

## Cómo arrancarlo

Necesitas Java 21, Maven 3.9 (o IntelliJ, que lo trae) y Docker Desktop.

```bash
# 1. Infraestructura: MongoDB, Kafka, Kafka UI, Elasticsearch, Kibana y Filebeat
docker compose up -d

# 2. Los servicios, cada uno en una terminal, desde la raíz del repo
mvn -pl inventory-service spring-boot:run
mvn -pl orders-service spring-boot:run
```

O todo dentro de Docker: `docker compose --profile apps up -d --build`.

Después abre `requests.http` (IntelliJ o la extensión REST Client de VS Code) y lanza las peticiones en orden. `inventory-service` carga tres productos de ejemplo al arrancar; `SKU-003` tiene 0 unidades para ver un rechazo.

| Herramienta | URL |
| --- | --- |
| orders-service | http://localhost:8081/api/orders |
| inventory-service | http://localhost:8082/api/stock |
| Kafka UI (topics y mensajes) | http://localhost:8090 |
| Kibana | http://localhost:5601 |

> Si arrancas los servicios desde IntelliJ con otra carpeta de trabajo, define la variable `LOG_DIR` con la ruta absoluta de la carpeta `logs` del repo para que Filebeat encuentre los ficheros.

## Seguir un pedido en Kibana

1. En Kibana: **Stack Management → Data Views → Create data view**, patrón `filebeat-*`, campo de tiempo `@timestamp`.
2. En **Discover** filtra por `orderId : "<id del pedido>"`.
3. Verás el recorrido completo del pedido en los dos servicios, porque cada línea de log lleva el `orderId` (MDC).

## Decisiones de diseño

- **Comunicación asíncrona por eventos.** `orders-service` no llama a `inventory-service`: si inventario está caído, los pedidos se siguen aceptando y se procesan cuando vuelve.
- **Clave del mensaje = id del pedido.** Todos los eventos de un pedido van a la misma partición y se consumen en orden.
- **Consumidor idempotente.** Kafka entrega *al menos una vez*. `inventory-service` guarda el resultado de cada pedido en `reservations`; si el evento llega dos veces, devuelve el mismo resultado sin volver a descontar stock.
- **Bloqueo optimista (`@Version`).** Dos pedidos simultáneos sobre el mismo SKU no pueden dejar el stock en negativo: el segundo falla y se reintenta con datos frescos.
- **Reintentos y Dead Letter Topic.** Un mensaje que falla se reintenta; si sigue fallando va a `<topic>.DLT` en lugar de bloquear la partición. `ErrorHandlingDeserializer` hace lo mismo con mensajes mal formados.
- **Contratos de eventos sin cabeceras de tipo Java.** El contrato es el JSON; cada servicio tiene su propia clase y se despliega por separado.
- **Errores HTTP con Problem Details (RFC 9457)** y validación con Bean Validation.
- **Logs estructurados en JSON (ECS)** y Actuator (`/actuator/health`, `/actuator/metrics`) para monitorización.

## Limitaciones conocidas y siguientes pasos

- **Doble escritura** al crear un pedido (MongoDB + Kafka): si Kafka falla justo después de guardar, el evento se pierde. Solución: patrón *Transactional Outbox*.
- **Sin transacciones multidocumento**: MongoDB en un solo nodo no las permite, así que la reserva de varios SKU no es atómica. Solución: replica set y `@Transactional`.
- Tests de integración con **Testcontainers** (Kafka y MongoDB reales).
- Métricas con Prometheus/Grafana y trazas distribuidas con Micrometer Tracing (`traceId` en los logs).
- Esquemas versionados con Avro y Schema Registry.

## Tests

```bash
mvn verify
```

---

Sergio del Rey Vázquez · [LinkedIn](https://www.linkedin.com/in/sergio-del-rey-vazquez-49ab362b1)
