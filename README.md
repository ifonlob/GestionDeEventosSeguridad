# Ejercicio 03 — Seguridad JWT en API de Gestión de Eventos

> **Tarea activa y evaluable.** El mínimo es completar las **siete tareas** de
> este documento. Lo que [el enunciado detallado](01-SeguridadJWT.md) marca como
> *Recomendado* (lista persistente de tokens revocados, refresh tokens) es
> ampliación: ayuda a entender el tema, pero no sustituye al mínimo. Para
> practicar cómo se conserva el historial y los datos al cambiar el esquema,
> consulta la [guía de migraciones con Flyway](recursos/GestionEventos/MIGRACIONES-FLYWAY.md).
> El [README del proyecto inicial](recursos/GestionEventos/README.md) describe el
> starter; sus avisos sobre seguridad pendiente son anteriores a esta tarea.

## Objetivo

Añadir autenticación y autorización JWT a una API REST de gestión de eventos existente (Spring Boot), preparándola para ser consumida desde un cliente Angular. Implementar registro de usuarios, login JWT, control de acceso por roles y CORS.

## Contenidos y Recursos

- `01-SeguridadJWT.md`: Enunciado detallado con requisitos mínimos y recomendaciones.
- `recursos/GestionEventos/`: Proyecto base (Spring Boot 4.0.5, Gradle, JPA, H2) con la API de eventos ya implementada (controladores, servicios, repositorios, DTOs y tests).

## Tareas

1. **Autenticación JWT**: Endpoints `POST /auth/login`, `POST /auth/register`, `GET /auth/me`, `POST /auth/logout`.
2. **Autorización por roles**: Restringir endpoints según rol (`PARTICIPANTE`, `ORGANIZADOR`).
3. **CORS**: Configurar CORS para el cliente Angular (orígenes, métodos, headers permitidos).
4. **Seguridad en endpoints**: Proteger creación/edición/borrado para ORGANIZADOR; consultas para autenticados.
5. **DTOs y manejo de errores**: No exponer entidades; usar DTOs, `@Valid`, y el `@ControllerAdvice` existente para 401/403.
6. **Persistencia reproducible**: Añadir Flyway, una migración inicial del
   esquema de eventos y una migración propia del slice; en producción no se
   permite crear ni actualizar el esquema con Hibernate.
7. **Contrato OpenAPI**: Versionar un documento OpenAPI de la API, con los
   endpoints de autenticación y del slice, esquemas, respuestas de error y
   seguridad JWT; contrastarlo con pruebas MockMvc.

El starter ya incluye `spring-boot-starter-flyway` y el módulo de Flyway para
PostgreSQL, pero aún no tiene una migración inicial. Las migraciones se guardan
en `src/main/resources/db/migration`
con nombres como `V1__esquema_inicial.sql` y `V2__slice_grupo.sql`; los datos
exclusivos de prueba van en `src/test/resources/db/migration`. El perfil de
producción debe validar el esquema migrado o no modificarlo, nunca crear tablas
automáticamente. El contrato se versiona junto al código, no se sustituye por
capturas de Swagger UI.

Antes de diseñar la migración real, completa el laboratorio de la guía de
Flyway. Es el mismo principio que se prueba en
[Battleship 04b, § 8.1](../../02-ejemplos/battleship/docs/01-construccion/04b-reglas-de-negocio.md#81-comprobar-también-una-base-que-ya-tiene-datos):
crear el esquema anterior, guardar datos, actualizar y comprobar que se conservan.
El [apunte de integridad, § 6](../../01-documentacion/04-persistencia/bloque-a/02-integridad-migraciones-y-pruebas.md#6-evolucionar-el-esquema-con-flyway)
explica cómo trasladar este criterio a restricciones sobre datos existentes.

## Entregables

- Repositorio Git con el código completo de la API segura.
- Declaración de uso de IA cumplimentada (ver plantilla en `00-recursos-comunes/plantillas/`).
- Migraciones Flyway, contrato OpenAPI y pruebas de conformidad del slice.

## Requisitos técnicos

- Spring Boot 4.0.5+, Java 25, Gradle
- JWT (jjwt 0.12.5), Spring Security, BCrypt
- Tests existentes deben seguir pasando tras añadir seguridad
- CORS configurado para el frontend Angular

### Ejecutar fuera de IntelliJ

Desde la raíz del proyecto `GestionEventos`, usa siempre el wrapper incluido:

```bash
bash gradlew test
bash gradlew bootRun --args='--spring.profiles.active=dev'
```

`bash gradlew` no depende de que el fichero tenga permiso ejecutable. El wrapper
se actualizó a Gradle 9.1 porque Gradle 8.14 fallaba al arrancar con Java 25
(`Unsupported class file major version 69`). No instales ni dependas de una
versión global de Gradle.

## Seguridad JWT

Genera una clave local y arranca con el perfil `dev`:

```bash
export JWT_SECRET_BASE64="$(openssl rand -base64 32)"
bash gradlew bootRun --args='--spring.profiles.active=dev'
```

La clave debe decodificar al menos 32 bytes. No se guarda en Git. Si el puerto
8080 está ocupado, añade `--server.port=8081` dentro de `--args`. El origen
de Angular por defecto es `http://localhost:4200`; se puede configurar con
`APP_CORS_ORIGINS` (varios orígenes separados por comas). La configuración en
`SecurityConfig.java` permite el preflight sin token, los métodos `GET`,
`POST`, `PUT`, `DELETE`, `OPTIONS` y las cabeceras `Authorization`,
`Content-Type` y `Accept`.

| Ruta | Ejemplo de petición | Respuesta correcta |
|---|---|---|
| `POST /auth/register` | `{"username":"ana01","email":"ana@example.com","password":"Ejemplo-2026"}` | `201` · `{"id":1,"username":"ana01","email":"ana@example.com","rol":"PARTICIPANTE"}` |
| `POST /auth/login` | `{"username":"ana01","password":"Ejemplo-2026"}` | `200` · `{"accessToken":"<jwt>","tokenType":"Bearer","expiresIn":900}` |
| `GET /auth/me` | Sin cuerpo, con Bearer | `200` · el mismo DTO público de usuario que en el registro |
| `POST /auth/logout` | Sin cuerpo, con Bearer | `204` sin cuerpo |

Registro y login son públicos. En las demás peticiones envía
`Authorization: Bearer <accessToken>`. Ambos roles pueden consultar eventos,
organizadores y participantes; solo `ORGANIZADOR` puede escribir en esas
rutas. El registro público siempre asigna `PARTICIPANTE`. Un token ausente,
inválido, caducado o revocado produce `401`; un usuario autenticado sin el
rol requerido recibe `403`. Al cerrar sesión, el cliente elimina su token
y la API revoca ese JWT en memoria hasta su caducidad. La lista se pierde
al reiniciar. No hay refresh tokens.

Para probar como `ORGANIZADOR`, antes de arrancar en `dev` puedes habilitar
la cuenta `organizador-demo`. El arranque la crea si no existe; no cambia
la contraseña ni el rol de una cuenta existente. No está disponible en
otros perfiles.

```bash
read -rsp 'Contraseña para organizador-demo: ' DEMO_ORGANIZADOR_PASSWORD
printf '\n'
export DEMO_ORGANIZADOR_PASSWORD
```

Usa una contraseña de 8 caracteres como mínimo y hasta 72 bytes UTF-8. La
cuenta de acceso es independiente del organizador de dominio: para crear
un evento, toma un `organizadorId` de `GET /api/v1/organizadores` o crea
primero uno con `POST /api/v1/organizadores`.

Las evidencias son reproducibles ejecutando las pruebas de integración que
ejercitan login, `/auth/me`, CRUD de eventos con `ORGANIZADOR`, `403` con
`PARTICIPANTE`, logout y CORS:

```bash
bash gradlew test --tests '*AuthControladorTest'
```

## Política de IA

| Aspecto | |
|---------|-|
| Uso de IA permitido | Sí, para comprender el flujo JWT o depurar errores de seguridad |
| Declaración obligatoria | Sí |
| Herramientas permitidas | ChatGPT, Claude, Gemini, GitHub Copilot |
| Qué NO está permitido | Copiar configuraciones de seguridad sin comprender el flujo de autenticación |

## Evaluación

Ver `rubrica.md` y `ra-ce.md` en este directorio.

## Relación con Battleship

Este ejercicio culmina las sesiones 7, 8 y 10 de Battleship: seguridad JWT,
perfiles, persistencia preparada para producción y contrato OpenAPI. Consulta
la [sesión de seguridad](../../02-ejemplos/battleship/docs/03-seguridad/07-seguridad-jwt.md),
la de [producción](../../02-ejemplos/battleship/docs/04-operacion/08-produccion-perfiles.md)
y la [trazabilidad SDD](../../02-ejemplos/battleship/docs/04-operacion/10-sdd-openapi.md).
Battleship muestra la referencia completa; aquí se reproducen esos conceptos
en la API de eventos, sin entregar Battleship.
