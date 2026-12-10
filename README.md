# Plataforma Web de Reservas y Gestión Hotelera: Las Bromelias Lodge

Aplicación web transaccional para la gestión de reservas en línea de **Las Bromelias Lodge**, un alojamiento de dos cabañas ubicado en el Cerro de la Muerte, Costa Rica. Está desarrollada con Java (Spring Boot), Thymeleaf, Bootstrap y MySQL.

---

## Integrantes del Equipo (Grupo 5)
* María José Segura Díaz
* María Alejandra Granada Vega

**Profesor:** Andrés Aiello Rodríguez  
**Curso:** SC-403 Desarrollo de Aplicaciones Web y Patrones | Universidad Fidélitas

---

## Objetivo

Desarrollar una plataforma web que permita a Las Bromelias Lodge gestionar sus reservas, pagos y servicios adicionales desde un solo lugar, reemplazando el control manual por llamadas, mensajería y hojas de cálculo.

### Necesidad que atiende

Las Bromelias Lodge es un **cliente real** del sector turístico. Antes del proyecto, las reservas se coordinaban de forma manual, lo que generaba riesgo de reservas solapadas, demoras para informar disponibilidad y precios, y la falta de un historial centralizado de huéspedes, reservas y pagos. El planteamiento completo del problema está en [`docs/planteamiento_y_backlog.md`](docs/planteamiento_y_backlog.md).

---

## Estado del Proyecto

**Versión final (entrega de semana 15).** Las funciones principales de los cuatro perfiles (visitante, cliente, recepción y administrador) están implementadas y funcionando en el entorno local.

---

## Tecnologías Utilizadas

| Tecnología | Versión / uso |
|---|---|
| Java | 21 |
| Spring Boot | 4.1.1 (Web MVC, Data JPA, Security, Mail, Thymeleaf) |
| Hibernate / JPA | Persistencia y relaciones entre entidades |
| MySQL | 8.0 |
| Thymeleaf | Plantillas, fragmentos y archivos de idioma (`thymeleaf-extras-springsecurity6`) |
| Bootstrap | 5.3.8 (WebJars), junto con Popper, jQuery y Font Awesome |
| Spring Security | Inicio de sesión, roles y rutas protegidas; contraseñas con BCrypt |
| Spring Mail | Correos de activación de cuenta y recuperación de contraseña (Gmail SMTP) |
| Lombok | Getters, setters y constructores de las entidades |
| Maven | Gestión de dependencias y construcción |
| Git / GitHub | Control de versiones y trabajo colaborativo |

### Temas del curso integrados

| Tema | Dónde se aplica |
|---|---|
| Spring Boot y modelo MVC | Paquetes `Controller`, `Service`, `Repository` y `Domain` |
| Thymeleaf | Vistas por módulo con fragmentos reutilizables (`templates/*/fragmentos.html`) |
| Bootstrap | Diseño responsive, tablas, formularios y ventanas modales |
| Hibernate/JPA y relaciones | 10 entidades con relaciones uno a muchos y muchos a muchos |
| CRUD | Mantenimiento de cabañas y usuarios (administrador) |
| Consultas | Filtros de reservas por estado y fechas; validación de disponibilidad |
| Autenticación y roles | Spring Security con roles `USER`, `RECEPCION` y `ADMIN` |
| Internacionalización | Español e inglés con `messages.properties` y `messages_en.properties` |
| Spring Mail | Activación de cuenta y recuperación de contraseña por correo |

### Investigación adicional

**Control de estados de reservas con bitácora de auditoría (patrón máquina de estados)**

En clase se trabajó el CRUD, donde un registro se puede editar libremente. Una reserva no funciona así: pasa por etapas en un orden definido y no puede saltarse pasos ni devolverse sin una razón válida. Para resolverlo, el equipo investigó y aplicó el patrón **máquina de estados**, junto con un **registro de auditoría**.

**Cómo funciona**
- Cada reserva tiene un estado: `PENDIENTE_PAGO`, `PAGO_POR_VERIFICAR`, `CONFIRMADA`, `EN_CURSO`, `FINALIZADA` o `CANCELADA`.
- Todos los cambios pasan por un solo método, `ReservaService.cambiarEstado()`. Antes de guardar, el método `transicionPermitida()` revisa que el cambio sea válido:

  | Estado actual | Puede pasar a |
  |---|---|
  | `PENDIENTE_PAGO` | `PAGO_POR_VERIFICAR`, `CONFIRMADA` (pago en mostrador), `CANCELADA` |
  | `PAGO_POR_VERIFICAR` | `CONFIRMADA`, `PENDIENTE_PAGO` (pago rechazado), `CANCELADA` |
  | `CONFIRMADA` | `EN_CURSO` (check-in), `CANCELADA` |
  | `EN_CURSO` | `FINALIZADA` (check-out) |
  | `FINALIZADA` / `CANCELADA` | Ninguno: son estados finales |

- Si el cambio no es válido, se rechaza y la reserva no se modifica.
- Cada cambio válido se guarda en la tabla `bitacora_reserva`, con la fecha y hora, el estado anterior, el estado nuevo y el usuario que lo hizo. El cambio de estado y su registro en la bitácora se guardan en una misma transacción (`@Transactional`): se guardan los dos o ninguno.

**Qué aporta al sistema**
- **Integridad de los datos:** evita errores como hacer el check-in de una reserva sin pagar o reabrir una reserva cancelada, sin importar si el cambio viene del cliente, de recepción o de la verificación de pagos.
- **Trazabilidad:** el lodge puede consultar quién cambió cada reserva y cuándo, lo cual sirve para aclarar reclamos y revisar el trabajo de recepción.
- **Mantenimiento:** como las reglas están en un solo lugar, agregar un estado nuevo o cambiar una regla no requiere modificar los controladores.

---

## Módulos y Funcionalidades

### Visitante (sin cuenta)
- Página principal, catálogo de cabañas con fotos, capacidad y precios.
- Información del lugar: clima y mapa de ubicación.
- Formulario de contacto (los mensajes se guardan en la base de datos).
- Registro de cuenta con activación por correo, inicio de sesión y recuperación de contraseña.
- Cambio de idioma entre español e inglés.

### Cliente (`USER`)
- **Mis reservas:** listado con código, cabaña, fechas, huéspedes, total y estado.
- **Nueva reserva:** selección de fechas, cabaña, nombre del huésped y cantidad de personas. Se valida la capacidad y que la cabaña no esté reservada en esas fechas.
- **Detalle de reserva:** desglose del total, fecha límite de pago (48 horas) y servicios extra (leña, toallas) que se pueden agregar mientras la reserva está pendiente de pago.
- **Pago:** reporte por SINPE (con número de comprobante) o elección de pago en efectivo en recepción.
- **Cancelación** de reservas pendientes de pago.

### Recepción (`RECEPCION`)
- **Panel de reservas** con filtros por estado y rango de fechas, y contador de pagos por verificar.
- **Reserva manual** para huéspedes que reservan por teléfono o en persona, en CRC o USD.
- **Verificación de pagos** reportados por el cliente: aceptar o rechazar.
- **Pago en mostrador** (efectivo o SINPE).
- **Check-in, check-out y cancelación** de reservas.
- **Bitácora de reservas:** historial de cada cambio de estado con fecha, usuario responsable, estado anterior y estado nuevo.

### Administrador (`ADMIN`)
- **Cabañas:** crear, editar y eliminar, con carga de fotografía, precios en CRC y USD y estado activa o inactiva.
- **Usuarios:** crear, editar, asignar roles y desactivar cuentas.

### Ciclo de estados de una reserva

`PENDIENTE_PAGO` → `PAGO_POR_VERIFICAR` → `CONFIRMADA` → `EN_CURSO` → `FINALIZADA`  
(y `CANCELADA` desde cualquiera de los primeros tres estados)

---

## Base de Datos

El script [`LasBromelias/src/main/resources/las_bromelias_lodge.sql`](LasBromelias/src/main/resources/las_bromelias_lodge.sql) crea la base de datos `las_bromelias_lodge` con **11 tablas**:

| Tabla | Descripción |
|---|---|
| `usuario` | Cuentas de usuario (contraseña cifrada con BCrypt) |
| `rol` | Roles del sistema: `USER`, `RECEPCION`, `ADMIN` |
| `usuario_rol` | Relación muchos a muchos entre usuarios y roles |
| `ruta` | Rutas protegidas y el rol que requiere cada una |
| `cabana` | Cabañas, capacidad, tarifas y foto |
| `servicio_extra` | Catálogo de servicios adicionales |
| `reserva` | **Tabla transaccional principal**: fechas, huésped, total, moneda y estado |
| `reserva_servicio` | Servicios agregados a cada reserva, con el precio aplicado |
| `pago` | **Transacciones de pago**: método, monto, comprobante y verificación |
| `bitacora_reserva` | **Registro de transacciones**: historial de cambios de estado de cada reserva |
| `consulta` | Mensajes del formulario de contacto |

---

## Estructura del Proyecto

```
las-bromelias-lodge/
├── docs/                         Planteamiento del problema y backlog
└── LasBromelias/                 Proyecto Spring Boot (Maven)
    ├── pom.xml
    ├── uploads/                  Fotos de las cabañas
    └── src/main/
        ├── java/proyectoG5/LasBromelias/
        │   ├── Controller/       Controladores (rutas y solicitudes)
        │   ├── Service/          Lógica de negocio
        │   ├── Repository/       Acceso a datos (Spring Data JPA)
        │   ├── Domain/           Entidades JPA
        │   ├── ProjectConfig.java    Idioma, archivos de mensajes y recursos
        │   └── SecurityConfig.java   Seguridad y roles
        └── resources/
            ├── templates/        Vistas Thymeleaf por módulo
            ├── static/           CSS, JavaScript e imágenes
            ├── messages*.properties   Textos en español e inglés
            ├── application.properties
            └── las_bromelias_lodge.sql
```

---

## Instalación y Ejecución

### 1. Requisitos
- Java 21
- MySQL Server 8.0 en ejecución en el puerto `3306`
- Apache NetBeans, IntelliJ IDEA u otro IDE compatible con proyectos Maven
- MySQL Workbench (recomendado para ejecutar el script)

### 2. Obtener el código
```bash
git clone https://github.com/Alejandra23556/las-bromelias-lodge.git
```
El proyecto Spring Boot está dentro de la carpeta `LasBromelias`.

### 3. Preparar la base de datos
1. Abre MySQL Workbench e inicia sesión con un usuario administrador (por ejemplo `root`).
2. Abre el archivo `LasBromelias/src/main/resources/las_bromelias_lodge.sql`.
3. Ejecuta el script completo. Este crea:
   - la base de datos `las_bromelias_lodge` y sus 11 tablas;
   - el usuario MySQL `app_bromelias`, que usa la aplicación;
   - los datos de prueba: roles, rutas, 2 cabañas, 2 servicios extra, 3 usuarios de prueba y 2 reservas.

> Si ejecutas el script desde la consola de `mysql` en Windows, agrega `--default-character-set=utf8mb4` para que las tildes y la ñ se guarden correctamente.

### 4. Configuración
La configuración está en `LasBromelias/src/main/resources/application.properties`:

| Propiedad | Valor por defecto |
|---|---|
| `server.port` | `8081` |
| `spring.datasource.url` | `jdbc:mysql://localhost:3306/las_bromelias_lodge` |
| `spring.datasource.username` / `password` | Usuario `app_bromelias`, con la misma contraseña que crea el script |
| `spring.mail.*` | Cuenta de Gmail usada para enviar los correos de activación y recuperación |

No es necesario cambiar nada si el script se ejecutó sin modificaciones.

### 5. Iniciar la aplicación
1. Abre la carpeta `LasBromelias` en el IDE y espera a que Maven descargue las dependencias.
2. Ejecuta la clase principal `LasBromeliasApplication`, o desde una terminal ubicada en `LasBromelias`:
   ```bash
   mvn spring-boot:run
   ```
3. Abre en el navegador: **http://localhost:8081**

> Ejecuta la aplicación desde la carpeta `LasBromelias`: las fotos de las cabañas se leen de la carpeta `uploads` que está ahí.

---

## Usuarios de Prueba

Para iniciar sesión se usa el **nombre de usuario** (no el correo).

| Rol | Usuario | Correo | Contraseña |
|---|---|---|---|
| Cliente (`USER`) | `cliente` | `cliente@example.com` | `ClienteG5!2026` |
| Recepción (`RECEPCION`) | `recepcion` | `recepcion@example.com` |  `recep1234` |
| Administrador (`ADMIN`) | `admin` | `admin@example.com` | `1234` |

El cliente de prueba tiene dos reservas confirmadas: `RES-PRUEBA-001` (Cabaña #1) y `RES-PRUEBA-002` (Cabaña #2).

---

## Prototipo y Documentación
* **Prototipo en Figma:** [Ver Prototipo Navegable](https://www.figma.com/design/H83VJLCOkHO54u5D0KVTvD/Prototipo-Las-Bromelias?node-id=0-1)
* **Planteamiento y backlog (Avance 1):** [`docs/planteamiento_y_backlog.md`](docs/planteamiento_y_backlog.md)
* **Artículo científico (IEEE):** ⚠️ **PENDIENTE: agregar enlace**

---

## Acuerdo de Trabajo por Ramas (Git Workflow)

Para asegurar un desarrollo ordenado y colaborativo, el equipo aplicó la siguiente estrategia de trabajo:

1. **Estructura de Ramas Principales:**
   * `main`: Código estable y probado para entregas oficiales.
   * `develop`: Rama de integración donde se unen las funcionalidades en desarrollo.

2. **Ramas de Trabajo (Feature Branches):**
   * Cada estudiante crea una rama partiendo de `develop` para trabajar en sus historias de usuario, usando la nomenclatura: `feature/HUXX-descripcion-corta` (Ejemplo: `feature/HU05-registro-usuario`).

3. **Reglas para Integrar Código (Pull Requests):**
   * Queda prohibido hacer `push` directo a `main` o `develop`.
   * Para integrar código a `develop`, se debe abrir un Pull Request (PR).
   * Cada PR debe ser revisado y aprobado por al menos un compañero de equipo antes de fusionarlo (merge).
