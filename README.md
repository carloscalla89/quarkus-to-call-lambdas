# quarkus-to-call-lambdas

Proyecto de ejemplo en **Quarkus 3.33.3.1** que expone endpoints REST y, por debajo, invoca
funciones **AWS Lambda** de forma **síncrona para el cliente** (una petición → una respuesta)
pero **no bloqueante internamente**, usando el cliente asíncrono del AWS SDK v2 sobre
`netty-nio-client` y `Uni` (Mutiny).

La estructura sigue **Clean Architecture / puertos y adaptadores**.

---

## Dependencias clave

| Dependencia | Para qué |
|---|---|
| `io.quarkiverse.amazonservices:quarkus-amazon-lambda` | Cliente para **invocar** lambdas (`LambdaAsyncClient`) |
| `software.amazon.awssdk:netty-nio-client` | Transporte HTTP asíncrono no bloqueante |
| `io.quarkus:quarkus-rest` + `quarkus-rest-jackson` | Capa REST reactiva |

> **Ojo con el nombre.** `io.quarkiverse.amazonservices:quarkus-amazon-lambda` (el que usamos)
> sirve para **llamar** lambdas. El homónimo `io.quarkus:quarkus-amazon-lambda` hace lo
> contrario: empaqueta *esta* aplicación **como** una Lambda. No los confundas.

Las versiones no se fijan a mano: las gestionan los BOM
`io.quarkus.platform:quarkus-bom` y `io.quarkus.platform:quarkus-amazon-services-bom`.

---

## Estructura

```
src/main/java/com/example/lambdas/
├── domain/                        # Núcleo. No conoce AWS, ni JAX-RS, ni configuración.
│   ├── model/                     #   LambdaFunction, LambdaInvocation, LambdaInvocationResult
│   ├── exception/                 #   Errores de negocio (NotFound, Execution, Timeout, Invocation)
│   └── port/
│       ├── in/                    #   InvokeLambdaUseCase, ListLambdaFunctionsUseCase
│       └── out/                   #   LambdaInvokerPort, LambdaFunctionCatalogPort
│
├── application/                   # Orquestación de casos de uso. Solo depende de domain.
│   └── service/                   #   InvokeLambdaService, ListLambdaFunctionsService
│
└── infrastructure/                # Detalles reemplazables. Depende hacia dentro.
    ├── rest/                      #   Adaptador de ENTRADA: recurso, DTOs, mapper, ExceptionMappers
    ├── aws/                       #   Adaptador de SALIDA: AwsLambdaInvokerAdapter (AWS SDK v2)
    └── config/                    #   Catálogo de funciones vía @ConfigMapping
```

**Regla de dependencias:** las flechas apuntan siempre hacia el dominio. El dominio declara
los puertos; la infraestructura los implementa. Cambiar AWS Lambda por otro proveedor
(o por un stub) solo toca `infrastructure/aws`.

---

## Flujo de una petición

```
POST /api/v1/lambdas/echo/invocations
   │
   ├─ LambdaInvocationResource        (infra/rest)   devuelve Uni → libera el event loop
   ├─ InvokeLambdaService             (application)  resuelve alias + aplica timeout
   ├─ LambdaFunctionCatalogPort       (infra/config) alias "echo" → "echo-function"
   └─ AwsLambdaInvokerAdapter         (infra/aws)    LambdaAsyncClient.invoke() → CompletableFuture → Uni
```

---

## Configuración

- **`application.properties`** — base, común a todos los perfiles. Región y credenciales por
  la cadena por defecto de AWS (variables de entorno, perfil, rol IRSA/EC2/ECS).
- **`application-dev.properties`** — perfil `dev`: apunta todo a **LocalStack**
  (`endpoint-override=http://localhost:4566`, credenciales estáticas `test`/`test`).

El catálogo de funciones es declarativo; añadir una lambda no requiere tocar código:

```properties
app.lambda.default-timeout=10s
app.lambda.functions.<alias>.name=nombre-o-arn-en-aws
app.lambda.functions.<alias>.qualifier=PROD   # opcional, por defecto $LATEST
app.lambda.functions.<alias>.timeout=5s       # opcional
```

---

## Ejecutar en local con LocalStack

```bash
# 1. Levanta LocalStack. El init hook despliega echo-function y greeting-function.
docker compose up -d

# 2. Arranca la app en modo dev (usa application-dev.properties)
mvn quarkus:dev
```

Si necesitas redesplegar las funciones a mano (requiere aws cli):

```bash
bash scripts/bootstrap-localstack.sh
# ...o desde dentro del contenedor, sin instalar nada:
docker exec localstack-lambdas bash /etc/localstack/init/ready.d/bootstrap-localstack.sh
```

### Probar

```bash
# Catálogo de funciones invocables
curl http://localhost:8080/api/v1/lambdas

# Invocación correcta
curl -X POST http://localhost:8080/api/v1/lambdas/echo/invocations \
     -H 'Content-Type: application/json' -d '{"name":"carlos","n":42}'
# → {"alias":"echo","statusCode":200,"executedVersion":"$LATEST",
#    "payload":{"received":{"name":"carlos","n":42},"source":"echo-function"}}

# El handler lanza una excepción → 502
curl -X POST http://localhost:8080/api/v1/lambdas/greeting/invocations \
     -H 'Content-Type: application/json' -d '{"name":"boom"}'
```

Swagger UI en `http://localhost:8080/swagger-ui`, health en `http://localhost:8080/q/health`.

### Invocar una lambda que no recibe payload

El body es **opcional**. Si la función no espera evento, basta con un POST pelado:

```bash
curl -X POST http://localhost:8080/api/v1/lambdas/echo/invocations
```

La aplicación envía a AWS el evento vacío `{}`, que es lo que reciben los handlers
Python/Node cuando no hay datos. Todos estos casos son equivalentes y devuelven 200:

| Petición | Payload enviado a la lambda |
|---|---|
| Sin body y sin `Content-Type` | `{}` |
| Sin body con cualquier `Content-Type` | `{}` |
| Body vacío o `Content-Length: 0` | `{}` |
| Body `{}` o `null` | `{}` |

> El recurso declara `@Consumes({APPLICATION_JSON, WILDCARD})` y lee el body como texto en
> crudo, no como `JsonNode`. Es deliberado: muchos clientes (RestAssured, formularios, algunos
> SDKs) mandan un `Content-Type` por defecto que no es JSON al hacer POST sin cuerpo, y con un
> `@Consumes` estricto la petición moriría con un **415** antes de llegar al recurso.

Si la función **tampoco devuelve nada**, la respuesta es un 200 con `payload` nulo:

```json
{"alias":"void","statusCode":200,"executedVersion":"$LATEST","payload":null}
```

### Mapeo de errores

| Situación | HTTP | `code` |
|---|---|---|
| Body presente pero no es JSON válido | 400 | `INVALID_PAYLOAD` |
| Alias no configurado | 404 | `LAMBDA_NOT_CONFIGURED` |
| El handler falló (`FunctionError`) | 502 | `LAMBDA_EXECUTION_ERROR` |
| Superado el timeout de la función | 504 | `LAMBDA_TIMEOUT` |
| Fallo de red / permisos / throttling | 503 | `LAMBDA_UNAVAILABLE` |

> AWS devuelve **200 aunque el handler lance una excepción**, señalándolo en `FunctionError`.
> `InvokeLambdaService` detecta ese caso y lo convierte en error de dominio, para que un
> fallo no se cuele como éxito.

---

## Tests

```bash
mvn test
```

- `InvokeLambdaServiceTest` — caso de uso aislado con mocks de los puertos (sin CDI ni AWS).
- `LambdaInvocationResourceTest` — `@QuarkusTest` con `@InjectMock LambdaInvokerPort`:
  valida cableado CDI, serialización y mapeo de errores a HTTP.

---

## Producción

En AWS no se usa `endpoint-override`; basta con la región y un rol con permiso
`lambda:InvokeFunction`:

```properties
quarkus.lambda.aws.region=${AWS_REGION}
quarkus.lambda.aws.credentials.type=default
```

Los nombres reales de las funciones se inyectan por variables de entorno
(`LAMBDA_ECHO_NAME`, `LAMBDA_GREETING_NAME`).
