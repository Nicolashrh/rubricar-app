# RubriCar (EcoReporte) – App Android · Documentación técnica

App Android (Kotlin + Jetpack Compose + Material 3) para evaluar con rúbricas y emitir actas en PDF con QR.
Paquete: `cl.duoc.ecoreporte`. Contexto: instrucción en Carabineros de Chile (datos ficticios).
Backend propio: repositorio/carpeta **`actas-service`** (Spring Boot).

## Arquitectura (MVVM + repositorios)

```
ui/         Pantallas Compose + ViewModels (ui/feriados, ui/actas)
domain/     Lógica pura sin Android (RUT, feriados, autenticación, validación de ID y nota)
data/       Repositorios: AuthRepository, ActasRepository, FeriadosRepository
data/local  Room / SQLite: UsuarioEntity, UsuarioDao, EcoDatabase
data/remote Retrofit: FeriadosApi (API externa), ActasApi (microservicio propio), modelos Acta y Feriado
```
Flujo: `UI (Compose) → ViewModel (estado) → Repository → Room | Retrofit`.
La UI nunca habla directo con la red ni con la BD.

## Persistencia local (Room / SQLite)
- Archivo `ecoreporte.db`, tabla `usuarios(rut PK, nombre, claveHash, rol)`.
- La clave se guarda como SHA-256, nunca en texto plano. Registrar un RUT repetido se rechaza.
- Usuarios demo precargados una sola vez: `111111111 / 1234` (Instructor) y `222222222 / 1234` (Docente).

## Persistencia remota (microservicio Spring Boot)
Al emitir un acta, la app hace `POST /api/v1/actas`. Desde la tarjeta "Actas en el microservicio" se puede
listar (GET), consultar (GET por ID), actualizar la nota (GET + PUT) y eliminar (DELETE).
Si el servidor está apagado, el acta queda pendiente y aparece el botón "Reintentar envío".

URL base en `ActasClient.BASE_URL`:
- Emulador: `http://10.0.2.2:8080/api/v1/` (por defecto)
- Celular por USB: `adb reverse tcp:8080 tcp:8080` y `http://localhost:8080/api/v1/`
- Celular por WiFi: `http://<IP-del-PC>:8080/api/v1/`
El manifest tiene `usesCleartextTraffic="true"` porque el microservicio local usa http.

## API externa
Nager.Date (`https://date.nager.at/api/v3/`): GET de feriados de Chile para avisar días no hábiles.
Diferencia con el microservicio: la API externa es de terceros (solo lectura, sin control de datos);
el microservicio es propio (entidades, endpoints, validaciones y BD definidos por nosotros).

## Formularios validados
Login/registro (RUT con dígito verificador, clave mínima 4, apellido obligatorio), rúbrica
(evaluado y criterios completos), ID de acta (numérico > 0) y nota (1.0 a 7.0).

## Pruebas
```
./gradlew :app:testDebugUnitTest          # unitarias (JUnit, sin emulador)
./gradlew :app:connectedDebugAndroidTest  # instrumentadas (Room real, requieren emulador)
```
- `AuthRepositoryTest` (7) · `AutenticacionTest` (4) · `ActasLogicaTest` (8) · `ActasRepositoryTest` (8) · `FeriadosLogicaTest` (7)
- Qué se simula: el microservicio con `FakeActasApi`, la BD con `FakeUsuarioDao`. Así se prueba la lógica sin red ni emulador.
- `UsuarioDaoInstrumentedTest` (6): SQLite real en memoria.

## APK release firmado
Android Studio → Build → Generate Signed App Bundle / APK → APK → crear keystore (`.jks`), alias y claves →
variante `release` → Create. Resultado: `app/release/app-release.apk`. No subir el `.jks` a GitHub.
