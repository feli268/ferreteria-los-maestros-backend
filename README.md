# Ferretería Los Maestros — Backend (Spring Boot)

API REST de la tienda **Ferretería Los Maestros** — DSY1104 *Desarrollo Fullstack II*, Evaluación Parcial 3 (Duoc UC).
Reemplaza la "base de datos" simulada con `localStorage` del frontend por un backend real con base de datos relacional,
autenticación con **JWT** y permisos por **roles**.

Frontend (React): https://github.com/feli268/ferreteria-los-maestros-react

## Tecnologías

| Pieza | Tecnología |
|---|---|
| Lenguaje y framework | Java 17 · Spring Boot 3.3 |
| Base de datos | MySQL 8 (producción) · H2 en memoria (pruebas y demostración) |
| Acceso a datos | Spring Data JPA / Hibernate |
| Seguridad | Spring Security + JWT (jjwt) + roles |
| Documentación | Swagger UI (springdoc-openapi) |
| Pruebas | JUnit 5 · MockMvc · JaCoCo |

## Modelo de datos

Cinco tablas, tal como la propuesta del Anexo 1:

```
USUARIO ┄┄► BOLETA ──► DETALLE_BOLETA ◄── PRODUCTO ◄── CATEGORIA
```

* `USUARIO` — cuentas (RUN como clave primaria, contraseña con hash BCrypt, rol).
* `BOLETA` — una compra (pagada o rechazada). El usuario es opcional: también se puede comprar como invitado.
* `DETALLE_BOLETA` — líneas de la boleta; guarda nombre y precio vigentes al momento de comprar.
* `PRODUCTO` — catálogo con precio, descuento, stock y stock crítico.
* `CATEGORIA` — agrupa los productos.

Las tablas se crean solas (`ddl-auto: update`) y, si están vacías, se cargan con los datos de ejemplo de
`src/main/resources/seed/datos-iniciales.json`.

## Cómo ejecutarlo

Requisitos: **JDK 17 o superior** y **Maven 3.9+**.

### Opción A — con MySQL (lo normal)

1. Tener MySQL corriendo en `localhost:3306`. La base `ferreteria` se crea sola.
2. Configurar el usuario y la clave si no son `root` sin contraseña (variables de entorno):

   ```bash
   # Linux / macOS
   export DB_USER=root DB_PASSWORD=tu_clave
   # Windows PowerShell
   $env:DB_USER="root"; $env:DB_PASSWORD="tu_clave"
   ```
3. Levantar la API:

   ```bash
   mvn spring-boot:run
   ```

### Opción B — sin MySQL (base H2 en memoria, ideal para demostrar)

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=h2
```

La API queda en **http://localhost:8080** y Swagger en **http://localhost:8080/swagger-ui.html**.

Variables opcionales: `DB_URL`, `DB_USER`, `DB_PASSWORD`, `JWT_SECRET`, `CORS_ORIGINS` (por defecto `http://localhost:5173`).

## Usuarios de demostración

| Rol | Correo | Contraseña |
|---|---|---|
| Administrador | `admin@duoc.cl` | `admin123` |
| Vendedor | `vendedor@profesor.duoc.cl` | `vende123` |
| Cliente | `contratista@gmail.com` | `cliente1` |
| Cliente | `maria.rojas@gmail.com` | `maria123` |

Cupones: `CONTRATISTA10` y `MAESTRO10` (10 %). Despacho gratis desde $50.000.

## Roles y permisos

| Operación | Público | Cliente | Vendedor | Administrador |
|---|:-:|:-:|:-:|:-:|
| Ver catálogo (productos y categorías) | ✅ | ✅ | ✅ | ✅ |
| Comprar (`POST /boletas`) | ✅ | ✅ | ✅ | ✅ |
| Ver órdenes y su detalle | ❌ | ❌ | ✅ | ✅ |
| Crear / editar / eliminar productos y categorías | ❌ | ❌ | ❌ | ✅ |
| Mantenedor de usuarios | ❌ | ❌ | ❌ | ✅ |

## Endpoints (todos bajo `/api/v1`)

| Método | Ruta | Acceso | Descripción |
|---|---|---|---|
| POST | `/auth/login` | Público | Inicia sesión y devuelve el token JWT |
| POST | `/auth/renovar` | Con sesión | Entrega un token nuevo a partir de uno vigente (renovación de la sesión) |
| POST | `/auth/registro` | Público | Registra un cliente |
| GET / PUT | `/auth/me` | Con sesión | Ver / editar el perfil propio |
| GET | `/categorias`, `/categorias/{id}` | Público | Listar / detalle |
| POST / PUT / DELETE | `/categorias`, `/categorias/{id}` | Administrador | Crear / editar / eliminar |
| GET | `/productos`, `/productos/{id}` | Público | Listar / detalle |
| POST / PUT / DELETE | `/productos`, `/productos/{id}` | Administrador | Crear / editar / eliminar |
| GET / POST / PUT / DELETE | `/usuarios`, `/usuarios/{run}` | Administrador | Mantenedor de usuarios |
| POST | `/boletas` | Público | Realiza una compra (el servidor calcula totales, cobra y descuenta stock) |
| GET | `/boletas`, `/boletas/{numero}` | Vendedor y Administrador | Órdenes y su detalle |

Las rutas protegidas exigen el encabezado `Authorization: Bearer <token>`.
Los errores usan siempre el mismo formato: `{ status, error, message, errors, path, timestamp }`.

## Pruebas

```bash
mvn verify
```

Ejecuta las pruebas unitarias y de integración (usan H2, no necesitan MySQL) y genera el informe de cobertura en
`target/site/jacoco/index.html`.

## Estructura

```
src/main/java/cl/duoc/ferreteria/
├── config/       SecurityConfig, OpenApiConfig, DataInitializer
├── controller/   AuthController, CategoriaController, ProductoController, UsuarioController, BoletaController
├── service/      Lógica de negocio (Precios, BoletaService, UsuarioService, ...)
├── repository/   Interfaces de Spring Data JPA
├── model/        Entidades JPA (las 5 tablas) y enumeraciones
├── dto/          Objetos que viajan por la API
├── security/     JwtService, JwtAuthenticationFilter
├── exception/    Errores de negocio y manejador global
└── util/         Validaciones, mapeo a DTO, textos
```
