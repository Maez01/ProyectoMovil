# Reservas DuocUC

### Caso: Gestión y Reserva Dinámica de Salas e Infraestructura de Capacitación
**Cliente:** THERIONLABS SpA · **Asignatura:** DSY1105 – Desarrollo de Aplicaciones Móviles

## Integrantes

| Integrantes | Rol en el proyecto |
|---|---|
| Ricardo León | Módulo A: base de la app y login / backend admin |
| Manuel Guzmán | Módulo B: vista Relator / backend relator |
| Felipe Vera | Módulo C: vista Coordinador / backend coordinador |

## Caso planteado

THERIONLABS SpA gestiona salas y espacios de capacitación que usan distintos relatores. Hoy las reservas se coordinan de forma manual (correos, planillas, mensajes), lo que genera:

- **Choques de horario:** dos relatores reservan la misma sala en el mismo bloque.
- **Falta de visibilidad:** no se sabe qué salas están libres ni qué equipamiento tienen.
- **Cancelaciones desordenadas:** no hay plazos ni registro de quién cancela y por qué.
- **Salas reservadas que no se usan**, lo que bloquea espacios para otros relatores.
- **Sin control del estado de la sala:** no hay evidencia de cómo se recibió y entregó.

El cliente necesita una aplicación móvil que centralice las reservas, separe las responsabilidades por rol y deje un registro de cada solicitud.

## Solución propuesta

Desarrollamos **Reservas DuocUC**, una app Android (Kotlin + Jetpack Compose) conectada a un backend de microservicios Spring Boot en AWS. La solución se basa en:

1. **Tres roles con permisos distintos:** el relator solicita, el coordinador aprueba y resuelve, y el administrador supervisa.
2. **Flujo de estados para cada solicitud:** cada reserva pasa por estados definidos (pendiente, confirmada, en espera, cancelada, no utilizada, etc.), así nunca queda una sala asignada dos veces.
3. **Reglas de negocio:** la cancelación se pide hasta 24 h antes, una reserva pasa a "No utilizada" si no se usa en 15 minutos y el coordinador puede cancelar por emergencia.
4. **Evidencia fotográfica:** el relator sube una foto al inicio y otra al término, y el coordinador revisa el estado de la sala.
5. **Notificaciones push (Firebase)** y **calendario con feriados (Nager.Date)**.
   
## Funcionalidades

- **Login con roles** (Administrador, Coordinador, Relator) usando JWT y contraseñas cifradas con BCrypt.
- **Relator:** busca salas disponibles por fecha, horario, capacidad, zona y equipamiento; envía solicitudes; cancela; confirma el uso de la sala con foto de inicio y de término.
- **Coordinador:** administra el catálogo de salas; confirma o rechaza solicitudes (con motivo); resuelve conflictos de horario (rechazar o dejar en espera); aprueba o rechaza cancelaciones; cancela reservas en caso de emergencia.
- **Administrador:** panel de resumen, gestión de usuarios y calendario de ocupación.
- **Notificaciones push** al relator cada vez que su solicitud cambia de estado.
- **Control automático:** una reserva que no se usa dentro de 15 minutos pasa a "No utilizada".

## Capturas de pantalla

| Login | Relator – Inicio | Relator – Buscar espacio |
|:---:|:---:|:---:|
| <img src="docs/capturas/login.png" width="220"> | <img src="docs/capturas/relator_inicio.png" width="220"> | <img src="docs/capturas/relator_buscar.png" width="220"> |

| Relator – Espacios disponibles | Relator – Mis solicitudes | Relator – Confirmar uso |
|:---:|:---:|:---:|
| <img src="docs/capturas/relator_espacios.png" width="220"> | <img src="docs/capturas/relator_solicitudes.png" width="220"> | <img src="docs/capturas/relator_confirmar_uso.png" width="220"> |

| Coordinador – Solicitudes | Coordinador – Catálogo | Calendario (con feriados) |
|:---:|:---:|:---:|
| <img src="docs/capturas/coord_solicitudes.png" width="220"> | <img src="docs/capturas/coord_catalogo.png" width="220"> | <img src="docs/capturas/coord_calendario.png" width="220"> |

| Admin – Panel | Admin – Usuarios |
|:---:|:---:|
| <img src="docs/capturas/admin_panel.png" width="220"> | <img src="docs/capturas/admin_usuarios.png" width="220"> |

## Endpoints utilizados

La app se conecta a un **API Gateway** (puerto 8080) que redirige a dos microservicios propios, desplegados con Docker en AWS EC2.

### Microservicio `usuarios-service`
| Método | Endpoint | Uso |
|---|---|---|
| POST | `/api/usuarios/login` | Iniciar sesión (devuelve el token JWT) |
| GET | `/api/usuarios` | Listar usuarios |
| POST / PUT | `/api/usuarios`, `/api/usuarios/{id}` | Crear y editar usuarios |
| PATCH | `/api/usuarios/{id}/activo` | Activar o desactivar un usuario |

### Microservicio `reservas-service`
| Método | Endpoint | Uso |
|---|---|---|
| GET / POST / PUT | `/api/espacios`, `/api/espacios/{id}` | Catálogo de salas |
| PATCH | `/api/espacios/{id}/activo` | Activar o desactivar una sala |
| GET | `/api/solicitudes?estado=` | Solicitudes por estado (coordinador) |
| PUT | `/api/solicitudes/{id}/confirmar` | Confirmar una solicitud |
| PUT | `/api/solicitudes/{id}/resolver-conflictos` | Rechazar o dejar en espera las que chocan |
| PUT | `/api/solicitudes/{id}/rechazar` | Rechazar con motivo |
| PUT | `/api/solicitudes/{id}/aprobar-cancelacion` · `/rechazar-cancelacion` | Responder una cancelación |
| PUT | `/api/solicitudes/{id}/cancelar-por-gestor` | Cancelación de emergencia |
| POST | `/api/solicitudes` | Crear solicitud (relator) |
| GET | `/api/solicitudes/mias` | Mis solicitudes (relator) |
| GET | `/api/solicitudes/ocupadas` | Horarios ocupados de un día |
| PUT | `/api/solicitudes/{id}/cancelar` | Cancelar solicitud (relator) |
| POST | `/api/solicitudes/{id}/confirmar-uso` · `/foto-despues` | Fotos de inicio y término |
|GET| `/api/solicitudes/{id}/foto/{momento}:` | ver las fotos. |
|DELETE| `/api/usuarios/{id}:` | eliminar un usuario. |

### API externa: Firebase Cloud Messaging & Nager.Date
`reservas-service` usa **Firebase Admin SDK** para enviar las notificaciones push. Cada relator recibe los avisos de sus solicitudes (confirmada, rechazada, en espera, cancelada, no utilizada). Ademas se utiliza Nager.Date para mostrar los feriados en el calendario.

### Diagrama de arquitectura

```mermaid
flowchart LR
    App["📱 App Android<br/>(Kotlin)"] -->|HTTP + JWT| GW["API Gateway<br/>:8080"]
    subgraph AWS EC2 - Docker
        GW --> US["usuarios-service"]
        GW --> RS["reservas-service"]
        US --> DB[("MySQL 8.4")]
        RS --> DB
    end
    RS -->|Push| FCM["Firebase Cloud Messaging"]
    FCM -.-> App
    App -->|Feriados| ND["Nager.Date API"]
```

### Ciclo de vida de una solicitud

```mermaid
stateDiagram-v2
    [*] --> Pendiente: Relator envía solicitud
    Pendiente --> Confirmada: Coordinador confirma
    Pendiente --> Rechazada: Coordinador rechaza (con motivo)
    Pendiente --> EnEspera: Conflicto de horario
    EnEspera --> Confirmada: Coordinador resuelve
    EnEspera --> Rechazada
    Confirmada --> CancelacionSolicitada: Relator pide cancelar (hasta 24 h antes)
    CancelacionSolicitada --> Cancelada: Coordinador aprueba
    CancelacionSolicitada --> Confirmada: Coordinador rechaza
    Confirmada --> Cancelada: Cancelación de emergencia
    Confirmada --> EnUso: Foto de inicio
    Confirmada --> NoUtilizada: 15 min sin uso
    EnUso --> Finalizada: Foto de término
    Rechazada --> [*]
    Cancelada --> [*]
    NoUtilizada --> [*]
    Finalizada --> [*]
```

## Flujos de navegación

```mermaid
flowchart TD
    L[Login] -->|Relator| R[Inicio Relator]
    L -->|Coordinador| C[Solicitudes]
    L -->|Administrador| A[Panel de administración]

    subgraph Relator
        R --> R1[Buscar espacio<br/>fecha, módulo, zona, equipamiento]
        R1 --> R2[Resultados] --> R3[Enviar solicitud]
        R --> R4[Mis solicitudes]
        R4 --> R5[Cancelar]
        R4 --> R6[Confirmar uso<br/>foto inicio / término]
    end

    subgraph Coordinador
        C --> C1[Pendiente / Confirmada /<br/>Rechazada / En espera]
        C1 --> C2[Confirmar o Rechazar]
        C --> C3[Catálogo de espacios<br/>agregar, editar, desactivar]
        C --> C4[Calendario<br/>semana / mes + feriados]
    end

    subgraph Administrador
        A --> A1[Solicitudes]
        A --> A2[Usuarios<br/>crear, editar, activar, eliminar]
        A --> A3[Calendario]
    end
```

## Pasos para ejecutar

### Backend (Docker)
1. Instalar **Docker Desktop**.
2. En la carpeta `backend`, copiar `.env.example` como `.env` y completar:
   - `JWT_SECRET`: clave de al menos 32 caracteres.
   - `FIREBASE_CLAVE`: ruta a la clave de Firebase (opcional; sin ella no hay notificaciones).
   - `DATOS_PRUEBA=true` para cargar datos de ejemplo.
3. Levantar los servicios:
   ```bash
   cd backend
   docker compose up -d --build
   ```
4. El gateway queda disponible en `http://localhost:8080`.

### App (Android Studio)
1. Abrir el proyecto en Android Studio.
2. En `app/src/main/java/cl/therionlabs/espacios/data/remote/ApiConfig.kt`, definir la URL del backend:
   - Emulador con backend local: `http://10.0.2.2:8080/`
   - Backend en AWS (IP elástica de la EC2): `http://100.60.194.43:8080/`
3. Ejecutar la app en un emulador o celular (Android 8.0 o superior).

También se puede instalar directamente el **APK firmado** publicado en la sección *Releases* del repositorio.

### Usuarios de prueba
| Rol | Correo | Contraseña |
|---|---|---|
| Administrador | admin@duocuc.cl | admin123 |
| Coordinador | coordinador@duocuc.cl | coord123 |
| Relator | relator1@duocuc.cl | relator123 |

### Pruebas unitarias
```bash
# App (cobertura con Kover)
./gradlew testDebugUnitTest koverHtmlReportDebug

# Backend (cobertura con JaCoCo)
cd backend/reservas-service && ./mvnw verify
```
