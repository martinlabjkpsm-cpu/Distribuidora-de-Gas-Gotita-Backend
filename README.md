# Gas Gotita — Backend

API REST de **Distribuidora de Gas Gotita** (DSY1104 · Duoc UC · 2026): guarda los datos en PostgreSQL y maneja el inicio de sesión con JWT para el frontend React.

| | |
|---|---|
| Integrantes | Martín Escobar · Rocío Sáez |
| Frontend (código) | https://github.com/martinlabjkpsm-cpu/Distribuidora-de-Gas-Gotita |
| Frontend (en línea) | http://98.95.65.102:5173 (EC2 `mpi1`) |
| Tecnología | Java 21 · Spring Boot 4.1 · Spring Security (JWT) · JPA · PostgreSQL 18 (AWS RDS) |
| Dónde corre | EC2 `lab-springboot` · IP elástica `54.226.1.248` · puerto 8080 · servicio systemd |
| Swagger | http://54.226.1.248:8080/swagger-ui.html |

---

## 1. Estado del proyecto

**Listo** = probado · **En avance** = programado, falta probar · **Pendiente** = no iniciado

| Módulo | Qué incluye | Estado |
|---|---|---|
| Base de datos | 10 tablas en RDS creadas con `db/01_crear_tablas.sql` | Listo |
| Inicio de sesión y registro | `POST /auth/login` (JWT) · `POST /auth/register` (rol CLIENTE) | Listo |
| CRUD de usuarios con roles | `/usuarios`: listar, ver, crear, modificar, cambiar rol, activar/desactivar, eliminar | Listo |
| Seguridad JWT | 401 sin token, alterado o vencido · 403 sin permiso | Listo |
| Frontend con Axios: login, registro, sesión y CRUD de usuarios | `services/`, `dto/`, `AuthContext` | Listo |
| Acceso público y despliegue permanente | IP elásticas, puertos 8080 y 5173, CORS, servicios systemd | Listo |
| Catálogo: productos, categorías, zonas | `/productos`, `/categorias`, `/zonas` | Listo |
| Pedidos: crear, listar, detalle, asignar, cambiar estado | `/pedidos` (409 sin repartidor, 409 sin stock) | Listo |
| Frontend con Axios: catálogo y pedidos | `catalogoApiService`, `pedidoApiService`, menú por rol, 24 pruebas Vitest | Listo |
| HTTPS | | Pendiente |

**Fechas:** avance de usuarios (18/11) · CRUD de usuarios (22/11) · presentación (26/11) · entrega Parcial 3 (29/11).

**Pruebas en Swagger (25/11):**

| Prueba | Ruta | Resultado |
|---|---|---|
| Login administrador | `POST /auth/login` | 200 con JWT (30 min) |
| Crear usuario | `POST /usuarios` | 201, sin contraseña en la respuesta |
| Usuario repetido | `POST /usuarios` | 409 |
| Cambiar rol | `PATCH /usuarios/{id}/rol` | 200 |
| Sin token | `GET /usuarios` | 401 |
| Token alterado | `GET /usuarios` | 401 (firma inválida) |
| Cliente lista usuarios | `GET /usuarios` | 403 |
| Cliente consulta su perfil | `GET /auth/me` | 200 |
| Token vencido | `GET /auth/me` | 401 (Jwt expired) |

**Pruebas del flujo completo desde el frontend (29/11):**

| Prueba | Ruta | Resultado |
|---|---|---|
| Cliente crea un pedido | `POST /pedidos` | 201, código `PED-10xx` y stock descontado |
| Despachar sin repartidor | `PATCH /pedidos/{id}/estado` | 409 |
| Asignar repartidor y despachar | `PATCH /pedidos/{id}/repartidor` · `/estado` | 200, EN CAMINO |
| Repartidor confirma entrega | `PATCH /pedidos/{id}/estado` | 200, ENTREGADO y pago registrado |
| Pedido sin stock suficiente | `POST /pedidos` | 409 |
| Producto con código repetido | `POST /productos` | 409 |

---

## 2. Cómo está organizado

```
backend-gotita/
├── db/                     Scripts SQL: 01 crea las tablas, 02 carga datos de ejemplo
├── deploy/                 Servicio systemd para dejar la API siempre activa
├── src/main/java/cl/duoc/backend/
│   ├── controlador/        Rutas HTTP (/api/v1/...) y permisos por rol
│   ├── servicio/           Reglas del negocio (precios, stock, estados, propiedad)
│   ├── repositorio/        Consultas a la base (Spring Data JPA)
│   ├── modelo/             Una clase por tabla
│   ├── dto/                Datos que entran y salen de la API (nunca la contraseña)
│   ├── seguridad/          JWT, BCrypt, CORS, validación de RUT
│   ├── excepcion/          Errores → JSON con 400/401/403/404/409
│   └── config/             Swagger y datos iniciales
└── src/main/resources/application.properties   Configuración (lee variables de entorno)
```

**Recorrido de una solicitud:** React (Axios) → `controlador` (valida datos y rol) → `servicio` (aplica reglas) → `repositorio` → PostgreSQL → respuesta JSON.

---

## 3. Cómo ejecutarlo

**1. Variables de entorno.** Copiar `.env.example` como `.env.local` y completarlo. `.env.local` **no se sube a Git**.

| Variable | Para qué |
|---|---|
| `DB_URL` | `jdbc:postgresql://<endpoint-rds>:5432/gotita_db?sslmode=require` |
| `DB_USER` / `DB_PASSWORD` | Usuario y contraseña de la base |
| `JWT_SECRET` | Clave para firmar tokens (`openssl rand -base64 48`) |
| `JWT_MINUTOS` | Vigencia del token (30 por defecto) |
| `DEMO_PASSWORD` | Contraseña que reciben los usuarios de ejemplo |
| `CORS_ORIGINS` | Orígenes del frontend, separados por coma: `http://localhost:5173,http://98.95.65.102:5173` |

**2. Crear la base** (solo la primera vez):
```bash
psql "host=<endpoint-rds> dbname=gotita_db user=postgres sslmode=require" -f db/01_crear_tablas.sql
psql "host=<endpoint-rds> dbname=gotita_db user=postgres sslmode=require" -f db/02_datos_ejemplo.sql
```

**3. Compilar e instalar como servicio** (arranca sola al encender la instancia):
```bash
./mvnw clean package -DskipTests
sudo cp deploy/gotita-backend.service /etc/systemd/system/
sudo systemctl daemon-reload
sudo systemctl enable --now gotita-backend
```

**4. Comprobar:** `curl http://localhost:8080/api/v1/estado` → `{"api":"ok","baseDatos":"gotita_db"}` y abrir Swagger en http://54.226.1.248:8080/swagger-ui.html. Logs: `journalctl -u gotita-backend -f`.

**Usuarios de ejemplo** (contraseña = `DEMO_PASSWORD`): `11.111.111-1` administrador · `22.222.222-2` operadora · `33.333.333-3` repartidor · `44.444.444-4` cliente.

---

## 4. Endpoints

Todas las rutas empiezan con `/api/v1`. Las protegidas llevan `Authorization: Bearer <token>`.

| Recurso | Rutas | Quién |
|---|---|---|
| Autenticación | `POST /auth/register` · `POST /auth/login` · `GET /auth/me` | Público · Público · Con token |
| Usuarios | `GET /usuarios` · `POST /usuarios` · `PATCH /usuarios/{id}/rol` · `PATCH /usuarios/{id}/activo` · `DELETE /usuarios/{id}` | Administrador |
| | `GET /usuarios/{id}` · `PUT /usuarios/{id}` | El propio usuario o administrador |
| | `GET /usuarios/repartidores` | Operadora o administrador |
| Catálogo | `GET /productos` · `GET /productos/{codigo}` · `GET /categorias` · `GET /zonas` | Público |
| | `POST/PUT/DELETE /productos` · `/categorias` | Administrador |
| Reportes | `GET /pagos` · `GET /reportes/resumen?desde=&hasta=` | Administrador |
| | `GET /productos/criticos` | Administrador u operadora |
| Pedidos | `POST /pedidos` | Cliente |
| | `GET /pedidos` · `GET /pedidos/{id}` · `GET /pedidos/{id}/historial` | Cada uno ve solo lo suyo |
| | `GET /pedidos?clienteId={id}` (historial de un usuario) | Administrador |
| | `PATCH /pedidos/{id}/repartidor` | Operadora |
| | `PATCH /pedidos/{id}/estado` | Repartidor (solo sus pedidos) u operadora |
| | `GET /pedidos/rendicion` | Repartidor |

**Códigos de respuesta:** 200/201/204 éxito · 400 datos inválidos · 401 sin token o vencido · 403 sin permiso · 404 no existe · 409 conflicto con una regla · 429 demasiados intentos de login.

**Regla de negocio (409):** un pedido pasa a **EN CAMINO** solo si tiene repartidor asignado. También: no se vende más que el stock disponible.

---

## 5. Base de datos

10 tablas en PostgreSQL (AWS RDS, base `gotita_db`). Detalle de columnas y restricciones en [`db/01_crear_tablas.sql`](db/01_crear_tablas.sql).

```mermaid
erDiagram
  ROL ||--o{ USUARIO : tiene
  USUARIO ||--o{ PEDIDO : "pide (cliente)"
  USUARIO |o--o{ PEDIDO : "entrega (repartidor)"
  ZONA_DESPACHO ||--o{ PEDIDO : "se despacha en"
  CATEGORIA ||--o{ PRODUCTO : agrupa
  PEDIDO ||--|{ DETALLE_PEDIDO : contiene
  PRODUCTO ||--o{ DETALLE_PEDIDO : "se vende en"
  PEDIDO ||--o| PAGO : "se paga con"
  PEDIDO ||--|{ HISTORIAL_ESTADO_PEDIDO : registra
  USUARIO ||--o{ UBICACION_REPARTIDOR : reporta
```

La API no crea tablas: al arrancar comprueba que el código coincide con la base (`ddl-auto=validate`).

---

## 6. Seguridad

- **Contraseñas:** se guardan con **BCrypt** (costo 12), nunca en texto plano. No se usa MD5 porque es rápido y sin sal.
- **JWT:** firmado con HS256, dura **30 minutos**, contiene el RUT (`sub`) y el rol. La clave vive solo en el servidor.
- **Roles:** el registro siempre crea CLIENTE; solo el administrador cambia roles.
- **Propiedad:** nadie puede ver ni modificar datos de otra persona cambiando el id en la URL (403).
- **Login:** 5 intentos fallidos seguidos bloquean ese RUT por 15 minutos (429).
- **CORS:** solo acepta solicitudes de los orígenes del frontend definidos en `CORS_ORIGINS`.
- **Base de datos:** sin acceso público; solo el grupo de seguridad de la API entra al puerto 5432.
- **Pendiente:** HTTPS.

---

## 7. Próximos pasos

- [x] CRUD de usuarios probado en Swagger (18/11 y 25/11)
- [x] Login, registro y CRUD de usuarios del frontend conectados con Axios (25/11)
- [x] IP elásticas, acceso público y servicios systemd (25/11)
- [x] Conectar catálogo y pedidos del frontend con Axios (29/11)
- [x] Probar catálogo y pedidos con cada rol (29/11)
- [x] ERS, manual de usuario, documentación de la API y documento de integración (entrega 29/11)
- [ ] HTTPS con certificado (mejora futura)