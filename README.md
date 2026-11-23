# Reservas DuocUC

Aplicación móvil Android para la gestión y reserva de salas de DuocUC, desarrollada para el cliente **THERIONLABS SpA** (DSY1105 – Desarrollo de Aplicaciones Móviles).

## Integrantes

- Ricardo León
- Manuel Guzmán
- Felipe Vera

## Funcionalidades

- **Login con roles** (Administrador, Coordinador, Relator) usando JWT y contraseñas cifradas con BCrypt.
- **Relator:** busca salas disponibles por fecha, horario, capacidad, zona y equipamiento; envía solicitudes; cancela; confirma el uso de la sala con foto de inicio y de término.
- **Coordinador:** administra el catálogo de salas; confirma o rechaza solicitudes (con motivo); resuelve conflictos de horario (rechazar o dejar en espera); aprueba o rechaza cancelaciones; cancela reservas en caso de emergencia.
- **Administrador:** panel de resumen, gestión de usuarios y calendario de ocupación.
- **Notificaciones push** al relator cada vez que su solicitud cambia de estado.
- **Control automático:** una reserva que no se usa dentro de 15 minutos pasa a "No utilizada".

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
