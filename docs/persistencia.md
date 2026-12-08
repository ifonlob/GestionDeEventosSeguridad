# Persistencia y migraciones

Flyway aplica las migraciones de `src/main/resources/db/migration` en orden:

1. `V1` reproduce el esquema inicial de eventos, organizadores y participantes.
2. `V2` amplía la descripción del evento a 500 caracteres.
3. `V3` crea la tabla de cuentas `usuario` acordada para seguridad.

En `dev` se usa H2 en memoria y Hibernate valida el esquema creado por Flyway.
En `prod`, configurar externamente `DB_URL`, `DB_USERNAME` y `DB_PASSWORD` para una base
PostgreSQL; Hibernate valida el esquema, no lo crea ni lo modifica. No guardar
credenciales en el repositorio.

Para adoptar Flyway en una base existente sin historial, verificar primero que
su esquema coincide con la versión inicial y planificar expresamente la
adopción y una copia de seguridad. No se habilita `baseline` automático ni se
debe borrar la base para forzar el arranque.

`FlywayMigrationTest` comprueba en H2 tanto la instalación vacía como la
actualización de V1 con datos anteriores. La validación en PostgreSQL requiere
una base de pruebas independiente; las pruebas H2 no la sustituyen.
