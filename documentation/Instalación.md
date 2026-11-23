# Manual de instalación — Proyectos Modulares CUCEI

Este manual explica cómo instalar, configurar y desplegar el sistema completo:

1. [Descripción general](#1-descripción-general)
2. [Aplicación móvil (frontend)](#2-aplicación-móvil-frontend) (Expo / React Native)
3. [Servidor backend](#3-servidor-backend) (Spring Boot)
4. [Recursos de AWS](#4-recursos-de-aws)
5. [Lista de verificación de despliegue y solución de problemas](#5-lista-de-verificación-de-despliegue-y-solución-de-problemas)

> **Secretos.** En este documento no aparece ninguna credencial real. Cada valor escrito como `<LIKE_THIS>` es un marcador de posición que debes reemplazar con tu propio valor. Nunca hagas commit de `application-stage.properties`, `application-prod.properties`, `.env` ni `google-services.json`. Todos están en el `.gitignore` a propósito.

---

## 1. Descripción general

![Arquitectura](architecture.png)

| Componente | Repositorio / servicio | Notas |
|---|---|---|
| Aplicación móvil | `proyectos-modulares` (Expo SDK 54, expo-router 6, React Native 0.81) | Android e iOS, compilada con EAS |
| API backend | `proyectosModulares` (este repositorio; Spring Boot 4.0.1, Java 21) | Imagen de Docker en ECS Fargate |
| Base de datos | PostgreSQL alojado en **Supabase** | Esquema administrado por Flyway (`src/main/resources/db/migration`) |
| Autenticación | Amazon Cognito + Google como proveedor de identidad | La API solo acepta **access tokens** |
| Archivos | S3 (subidas con presigned URLs) + CloudFront (descargas con signed URLs) | Bucket `proyectos-modulares-cucei` |
| Notificaciones push | Expo Push API → Firebase Cloud Messaging (Android) | |
| Funciones Lambda | `createUserOnDbAfterSignUp`, `getUserRole`, `validateFileMimeType`, `validateMalwareCheck` | |

### Requisitos previos

| Herramienta | Versión | Uso |
|---|---|---|
| Node.js | **v22.16.0** | Frontend |
| npm | Incluido con Node 22 | Dependencias del frontend |
| Expo CLI | **6.3.12** (`npx expo`) | Frontend |
| EAS CLI | ≥ 16.32.0 (según `eas.json`) | Compilaciones y credenciales del frontend |
| OpenJDK | **21.0.7 (2025-04-15 LTS)** | Backend |
| Maven | No es necesario; usa el wrapper `mvnw` / `mvnw.cmd` | Backend |
| PostgreSQL | 15 (Supabase, o local para desarrollo) | Base de datos |
| Docker | Cualquier versión reciente | Construir la imagen del backend |
| AWS CLI | v2 | Subir imágenes a ECR y administración general de AWS |
| Android Studio / Xcode | Última versión estable | Compilaciones nativas locales y emuladores |

Los comandos están escritos para **Windows PowerShell**. Cuando cambian, se incluye su equivalente en bash.

---

## 2. Aplicación móvil (frontend)

Repositorio: `proyectos-modulares`.

### 2.1 Instalar Node.js v22.16.0

Con **nvm-windows** (https://github.com/coreybutler/nvm-windows):

```powershell
nvm install 22.16.0
nvm use 22.16.0
node -v   # v22.16.0
npm -v
```

En macOS/Linux usa `nvm` (https://github.com/nvm-sh/nvm) con los mismos comandos.

### 2.2 Instalar Expo (CLI 6.3.12)

La Expo CLI viene incluida en el paquete `expo` del proyecto, así que no necesitas instalarla de forma global. Ejecútala con `npx`:

```powershell
npx expo --version   # debe mostrar 6.3.12 una vez instaladas las dependencias
```

Instala la **EAS CLI**, que se encarga de las compilaciones, las credenciales y la cuenta de Expo, y conéctala con la cuenta de Expo dueña del proyecto:

```powershell
npm install -g eas-cli          # EAS CLI >= 16.32.0 (requerida por eas.json)

eas login                       # inicia sesión con la cuenta de Expo dueña del proyecto
eas whoami                      # muestra con qué cuenta iniciaste sesión
eas project:info                # verifica que la carpeta esté vinculada al proyecto de EAS de app.json

# Solo para vincular la app con un proyecto de EAS distinto o nuevo:
eas init --id <EAS_PROJECT_ID>  # o solo `eas init` para crear uno; escribe expo.extra.eas.projectId en app.json
```

Otros comandos de Expo / EAS que se usan en este manual:

| Comando | Propósito | Sección |
|---|---|---|
| `npx expo start` | Inicia Metro para la development build instalada | 2.7 |
| `npx expo run:android` / `npx expo run:ios` | Compila e instala una development build local | 2.7 |
| `npx expo install --fix` | Alinea las versiones de las dependencias con el Expo SDK | 2.3 |
| `npx expo prebuild --clean` | Regenera las carpetas nativas `android/` / `ios/` después de cambiar `app.json` | 2.8 |
| `eas build -p android --profile <profile>` | Compilación en la nube (`development`, `preview`, `production`) | 2.7 |
| `eas submit -p android\|ios --profile production` | Sube una compilación a la tienda | 2.7 |
| `eas credentials` | Administra las llaves de firma, la llave FCM V1 y la llave APNs | 2.5 |

### 2.3 Instalar las librerías de package.json

```powershell
cd <path>\proyectos-modulares
npm install
```

- Usa `npm install`, no `npm ci`, a menos que `package-lock.json` esté sincronizado. Si Expo reporta versiones incompatibles, corrígelas con `npx expo install --fix`.
- La app usa módulos nativos (`react-native-pdf`, `react-native-blob-util`, `react-native-zip-archive`, `react-native-date-picker`, `expo-dev-client`), así que **no funciona en Expo Go**. Necesita una development build (ver 2.7).

### 2.4 Variables de entorno (`.env`)

Crea un archivo `.env` en la raíz del proyecto. Todas las variables empiezan con `EXPO_PUBLIC_`, por lo que se incluyen dentro del bundle de la app. No pongas secretos aquí.

```dotenv
EXPO_PUBLIC_AWS_REGION=<AWS_REGION>                              # us-east-1
EXPO_PUBLIC_COGNITO_USER_POOL_ID=<USER_POOL_ID>                  # p. ej. us-east-1_XXXXXXXXX
EXPO_PUBLIC_COGNITO_CLIENT_ID=<APP_CLIENT_ID>
EXPO_PUBLIC_AUTHORIZATION_ENDPOINT=https://<COGNITO_DOMAIN>/oauth2/authorize
EXPO_PUBLIC_TOKEN_ENDPOINT=https://<COGNITO_DOMAIN>/oauth2/token
EXPO_PUBLIC_CDN_DOMAIN=<CLOUDFRONT_DOMAIN>                       # p. ej. dxxxxxxxxxxxx.cloudfront.net
EXPO_PUBLIC_API_URL=https://<API_DOMAIN>                         # dominio del ALB / de la API
```

- Las URLs de cierre de sesión y de revocación se derivan de los endpoints de autorización y de token, así que ambos deben usar el mismo dominio de Cognito.
- `.easignore` es una copia de `.gitignore`, pero **no excluye `.env`**, por lo que las compilaciones de EAS en la nube reciben estos valores.
- Para desarrollo local con un backend en tu PC, usa `EXPO_PUBLIC_API_URL=http://<YOUR_LAN_IP>:8080`. Android permite tráfico HTTP sin cifrar (`usesCleartextTraffic`).

### 2.5 Notificaciones con Firebase

Las notificaciones push siguen el camino **backend → Expo Push API → FCM → dispositivo**. Android necesita Firebase Cloud Messaging (FCM). En iOS, EAS administra la llave APNs.

1. **Crear el proyecto de Firebase.** En la consola de Firebase (https://console.firebase.google.com), entra a *Add project*. Google Analytics es opcional.
2. **Registrar la app de Android.**
   - Ve a *Project settings → General → Add app → Android*.
   - Usa como nombre de paquete **`com.cucei.proyectosmodulares`** (debe coincidir con `android.package` de `app.json`).
   - Descarga **`google-services.json`** y colócalo en la raíz del proyecto del frontend. `app.json` lo referencia como `"googleServicesFile": "./google-services.json"`. Está en el `.gitignore`.
3. **Subir las credenciales FCM V1 a EAS.**
   - Consola de Firebase → *Project settings → Service accounts → Generate new private key*. Esto descarga una llave JSON, que es un secreto, así que mantenla fuera del repositorio.
   - Sube la llave a EAS:
     ```powershell
     eas credentials
     # Android → production (o el perfil que compiles) → Google Service Account
     #   → "Manage your Google Service Account Key for Push Notifications (FCM V1)" → sube el JSON
     ```
4. **iOS (opcional).** Ejecuta `eas credentials` → iOS → *Push Notifications* y deja que EAS cree o suba una llave APNs.
5. **Access token de Expo (opcional).** Si *Enhanced push security* está activado en el proyecto de Expo, crea un access token en expo.dev → *Account settings → Access tokens*. Dáselo al backend como la variable de entorno `EXPO_ACCESS_TOKEN` (propiedad `app.expo.access-token`). Si no, déjala vacía.

La app registra su push token de Expo en el backend después de iniciar sesión (`PUT /accounts/me/push-token`) y lo elimina al cerrar sesión (`DELETE /accounts/me/push-token`). Las notificaciones push solo funcionan en **dispositivos físicos**, no en emuladores sin Google Play services.

### 2.6 Google OAuth

El botón *Iniciar Sesión con Google* abre la **Cognito Hosted UI**. Cognito se federa con Google, así que la app nunca se comunica directamente con Google. Configúralo en este orden. Cognito se explica en [4.4](#44-cognito).

1. **Proyecto de Google Cloud.** En https://console.cloud.google.com, crea o selecciona un proyecto.
2. **Pantalla de consentimiento de OAuth.** Ve a *APIs & Services → OAuth consent screen*.
   - Tipo de usuario: *External* (o *Internal* si todos los usuarios pertenecen al Google Workspace de la universidad).
   - Scopes: `openid`, `.../auth/userinfo.email`, `.../auth/userinfo.profile`.
   - Dominio autorizado: `amazoncognito.com` (o tu dominio personalizado de Cognito).
   - Publica la app, o agrega usuarios de prueba mientras esté en *Testing*.
3. **Cliente de OAuth.** Ve a *APIs & Services → Credentials → Create credentials → OAuth client ID*.
   - Tipo de aplicación: **Web application**.
   - Authorized JavaScript origins: `https://<COGNITO_DOMAIN>`.
   - Authorized redirect URIs: `https://<COGNITO_DOMAIN>/oauth2/idpresponse`.
   - Copia el **Client ID** y el **Client secret** en el proveedor de identidad de Google de Cognito ([4.4](#44-cognito), paso 4).
4. **URIs de redirección de la app.** Ambas están fijas en el código y deben registrarse en el app client de Cognito:
   - Callback URL: `proyectosmodulares://login`
   - Sign-out URL: `proyectosmodulares://logout`

   Provienen de `"scheme": "proyectosmodulares"` en `app.json`.

### 2.7 Ejecutar y compilar la app

```powershell
# Una sola vez: compila e instala una development build en un dispositivo conectado o un emulador
npx expo run:android          # o: npx expo run:ios (solo en macOS)

# En el día a día: inicia Metro y abre la development build instalada
npx expo start
```

Requisitos para una compilación local de Android (`npx expo run:android`):
- **Android Studio** con el Android SDK, platform-tools (`adb`) y una imagen de emulador. Define `ANDROID_HOME` (normalmente `%LOCALAPPDATA%\Android\Sdk`) y agrega `%ANDROID_HOME%\platform-tools` al `PATH`.
- Gradle usa el JDK de `JAVA_HOME`. React Native documenta **JDK 17**. Si la compilación de Android falla con el JDK 21 del backend, apunta `JAVA_HOME` al JDK incluido en Android Studio (`C:\Program Files\Android\Android Studio\jbr`) en esa terminal.
- Un dispositivo físico necesita tener activada la *depuración por USB* y estar en la misma red Wi-Fi que la PC para conectarse a Metro.

Para conectarte a un backend que se ejecuta en tu PC:
- Usa `EXPO_PUBLIC_API_URL=http://<YOUR_LAN_IP>:8080` (2.4) y reinicia Metro con `npx expo start --clear`, porque los valores de `.env` se incrustan al generar el bundle.
- Permite el tráfico entrante TCP 8080 en el Firewall de Windows Defender. Por USB, puedes usar en su lugar `adb reverse tcp:8080 tcp:8080` con `http://localhost:8080`.

Compilaciones en la nube con EAS. Los perfiles están definidos en `eas.json`:

| Perfil | Resultado | Comando |
|---|---|---|
| `development` | Dev client, distribución interna | `eas build -p android --profile development` |
| `preview` | **APK** instalable, distribución interna | `eas build -p android --profile preview` |
| `production` | Compilación para tienda (AAB / IPA), versión autoincrementada | `eas build -p android --profile production` |

Para subir a las tiendas, usa `eas submit -p android|ios --profile production`.

### 2.8 Configuración de `app.json`

`app.json` contiene la identidad y la configuración nativa de la app. La mayoría de sus valores están ligados a un servicio externo, así que **cambiar uno normalmente implica cambiar también ese servicio**. Los campos críticos son:

**Identidad**

| Campo | Valor | Por qué importa |
|---|---|---|
| `expo.name` | `Proyectos Modulares CUCEI` | Nombre que aparece debajo del ícono de la app |
| `expo.slug` | `proyectos-modulares` | Debe coincidir con el slug del proyecto de EAS en expo.dev. Si no coincide, `eas build` falla |
| `expo.version` | `1.0.0` | Versión visible para el usuario. Los números de compilación los administra EAS (`appVersionSource: "remote"` y `autoIncrement` en `eas.json`), así que no agregues `versionCode` / `buildNumber` aquí |
| `expo.android.package` | `com.cucei.proyectosmodulares` | Debe coincidir con la app de Android registrada en **Firebase** (2.5). No puede cambiar una vez que la app está en Google Play |
| `expo.ios.bundleIdentifier` | `com.cucei.proyectosmodulares` | Igual que el anterior, para iOS / App Store y la llave APNs |
| `expo.extra.eas.projectId` | Id del proyecto de EAS | Vincula la carpeta con el proyecto de EAS. También se pasa a `getExpoPushTokenAsync` (`src/services/notificationService.ts`), así que **los push tokens pertenecen a este proyecto**. Cambiarlo invalida todos los tokens registrados, y las credenciales FCM/APNs deben configurarse de nuevo en el proyecto nuevo |

**Autenticación**

| Campo | Valor | Por qué importa |
|---|---|---|
| `expo.scheme` | `proyectosmodulares` | Esquema de deep links. Forma las URIs de redirección de OAuth `proyectosmodulares://login` y `proyectosmodulares://logout`, que deben estar registradas en el app client de Cognito (4.4). Si lo cambias, actualiza también Cognito y `REDIRECT_URI` / `LOGOUT_REDIRECT_URI` en `src/services/authService.ts` |

**Android**

| Campo | Valor | Por qué importa |
|---|---|---|
| `expo.android.googleServicesFile` | `./google-services.json` | Configuración de Firebase para FCM (2.5). El archivo está en el `.gitignore` pero **no** en `.easignore`, así que debe existir localmente tanto para compilaciones locales como de EAS. Sin él, las notificaciones push de Android no funcionan |
| `expo.android.usesCleartextTraffic` | `true` | Permite `http://` sin cifrar para que la app se conecte a un backend local (2.4). También se configura con el plugin `expo-build-properties`. Considera desactivarlo en las compilaciones de producción cuando la API solo use HTTPS |
| `expo.android.permissions` | `READ_EXTERNAL_STORAGE`, `WRITE_EXTERNAL_STORAGE`, `INTERNET` | Necesarios para subir, descargar y compartir los archivos de los proyectos |
| `expo.android.edgeToEdgeEnabled` | `true` | El diseño depende de los insets de `react-native-safe-area-context` |

**Plugins.** Cada uno modifica el proyecto nativo generado:

| Plugin | Opciones críticas |
|---|---|
| `expo-router` | Enrutamiento basado en archivos (`src/app`). `experiments.typedRoutes` genera rutas tipadas |
| `expo-splash-screen` | Imagen de splash `./src/assets/images/splash-logo.png`, fondo `#e2b520` (modo claro y oscuro) |
| `expo-secure-store` | Guarda los tokens de Cognito en el dispositivo |
| `react-native-zip-archive` | Módulo nativo para comprimir y descomprimir archivos (sin opciones) |
| `expo-video` | `supportsBackgroundPlayback: true`, `supportsPictureInPicture: false` |
| `expo-build-properties` | `android.usesCleartextTraffic: true`; **`ios.deploymentTarget: "15.5"`** (versión mínima de iOS) |
| `expo-image-picker` | Texto de `photosPermission` (en español, se muestra en la solicitud de permiso de iOS); `microphonePermission: false` |
| `expo-file-system` | `supportsOpeningDocumentsInPlace` y `enableFileSharing` (acceso desde la app Archivos de iOS) |
| `expo-document-picker` | Selección de archivos para subir (sin opciones) |
| `expo-notifications` | `icon` de notificación `./src/assets/images/logo.png` (blanco sobre transparente en Android), `color: "#003566"`, **`defaultChannel: "default"`**: el canal de Android al que llegan las notificaciones |

**Otras opciones**

| Campo | Valor | Por qué importa |
|---|---|---|
| `expo.newArchEnabled` | `true` | New Architecture de React Native. Todas las librerías nativas deben ser compatibles con ella |
| `expo.experiments.reactCompiler` | `true` | React Compiler activado: evita patrones de memoización manual que no soporta |
| `expo.orientation` | `portrait` | Las pantallas están diseñadas solo para orientación vertical |

**Después de editar `app.json`:**
- `android/` e `ios/` se generan automáticamente (Continuous Native Generation) y están en el `.gitignore`, así que nunca los edites a mano.
- Después de cambiar cualquier campo nativo o plugin, regenera las carpetas nativas y reinstala la development build. Recargar Metro no es suficiente:
  ```powershell
  npx expo prebuild --clean
  npx expo run:android
  ```
- Las compilaciones de EAS en la nube regeneran las carpetas nativas en cada compilación. Solo vuelve a ejecutar `eas build`.

---

## 3. Servidor backend

Repositorio: `proyectosModulares` (este repositorio). Stack: Spring Boot 4.0.1, Spring Security (OAuth2 resource server), Spring Data JPA, Flyway, AWS SDK v2 (S3, CloudFront), PostgreSQL.

### 3.1 Instalar OpenJDK 21.0.7 (2025-04-15 LTS)

Instala una distribución del JDK 21.0.7, por ejemplo Eclipse Temurin (https://adoptium.net) o Microsoft Build of OpenJDK. Después define `JAVA_HOME`:

```powershell
# PowerShell (usuario actual)
[Environment]::SetEnvironmentVariable("JAVA_HOME", "C:\Program Files\Eclipse Adoptium\jdk-21.0.7-hotspot", "User")
# Agrega %JAVA_HOME%\bin al PATH, abre una terminal nueva y luego:
java -version   # openjdk version "21.0.7" 2025-04-15 LTS
```

No necesitas Maven, porque el wrapper lo descarga:

```powershell
.\mvnw.cmd -v      # Windows
./mvnw -v          # macOS / Linux
```

### 3.2 Archivos de configuración y perfiles

| Archivo | En el repositorio | Propósito |
|---|---|---|
| `src/main/resources/application.properties` | Sí | Configuración compartida. Define `spring.profiles.active=stage` y `server.port=8080` |
| `src/main/resources/application-stage.properties` | **No** (en el `.gitignore`) | Valores de staging / desarrollo |
| `src/main/resources/application-prod.properties` | **No** (en el `.gitignore`) | Valores de producción |

Crea el archivo del perfil que necesites con estas propiedades:

```properties
# --- Base de datos ---
spring.datasource.url=jdbc:postgresql://aws-0-<SUPABASE_REGION>.pooler.supabase.com:5432/postgres?sslmode=require   # session pooler de Supabase (3.3); local: jdbc:postgresql://localhost:5432/proyectosmodulares
spring.datasource.username=postgres.<SUPABASE_PROJECT_REF>                 # local: <DB_USER>
spring.datasource.password=<DB_PASSWORD>

# --- AWS ---
aws.region=us-east-1
aws.s3.bucket-name=proyectos-modulares-cucei
aws.s3.presign-duration-seconds=<SECONDS>            # duración de las presigned URLs de subida, p. ej. 900
aws.cloudfront.domain=<CLOUDFRONT_DOMAIN>
aws.cloudfront.keyPairId=<CLOUDFRONT_PUBLIC_KEY_ID>
aws.cloudfront.privateKey=-----BEGIN RSA PRIVATE KEY-----\n<BASE64_LINE_1>\n<BASE64_LINE_2>\n...\n-----END RSA PRIVATE KEY-----

# --- Autenticación (Cognito) ---
spring.security.oauth2.resourceserver.jwt.issuer-uri=https://cognito-idp.<AWS_REGION>.amazonaws.com/<USER_POOL_ID>
```

Sobre `aws.cloudfront.privateKey`:
- Debe ser la llave en formato **PKCS#1**, es decir, que empiece con `-----BEGIN RSA PRIVATE KEY-----`. `CloudFrontService` la lee como un `PEMKeyPair`, así que una llave PKCS#8 (`-----BEGIN PRIVATE KEY-----`) hace que el servidor **falle al iniciar** con un `ClassCastException`. Ver 4.5, paso 1.
- En un archivo `.properties`, escríbela en **una sola línea**, con un `\n` literal en cada salto de línea del archivo PEM. El cargador de propiedades de Java los convierte de nuevo en saltos de línea.
- En una variable de entorno o en un secreto de Secrets Manager (ECS), pega el PEM tal cual, con sus saltos de línea reales.

Ninguna de estas propiedades tiene un valor por defecto, y el servidor lee la llave privada y el issuer de Cognito al iniciar. **No arrancará** hasta que todas estén completas, y eso incluye ejecutarlo localmente.

`application-prod.properties` también debe empezar con `spring.config.activate.on-profile=prod`. Selecciona el perfil con `SPRING_PROFILES_ACTIVE=prod` (variable de entorno) o con `-Dspring.profiles.active=prod`.

Otras opciones de `application.properties`, que puedes sobrescribir con variables de entorno:

| Propiedad | Valor por defecto | Valor en producción |
|---|---|---|
| `app.evaluation.enforce-date` (`APP_EVALUATION_ENFORCEDATE`) | `false` | **`true`**: las evaluaciones solo se permiten en la fecha de evaluación del semestre |
| `app.preevaluation.enforce-date` (`APP_PREEVALUATION_ENFORCEDATE`) | `false` | **`true`**: las preevaluaciones solo se permiten dentro de su periodo |
| `app.expo.access-token` (`EXPO_ACCESS_TOKEN`) | vacío | Solo si *Enhanced push security* de Expo está activado |

Cualquier propiedad también puede pasarse como variable de entorno gracias al relaxed binding de Spring. Por ejemplo, `spring.datasource.password` se convierte en `SPRING_DATASOURCE_PASSWORD`, y `aws.cloudfront.privateKey` en `AWS_CLOUDFRONT_PRIVATEKEY`. Usa variables de entorno en ECS ([4.3](#43-ecs)).

### 3.3 Configurar la base de datos

1. **Crear la base de datos.** Producción y staging usan **Supabase**. Para desarrollo local puedes usar cualquier PostgreSQL 15+.
   - **Supabase:**
     1. En https://supabase.com/dashboard, entra a *New project*:
        - organización `<SUPABASE_ORG>`, nombre del proyecto `<SUPABASE_PROJECT>`;
        - define una **contraseña de base de datos** segura (`<DB_PASSWORD>`);
        - elige una región cercana a `us-east-1` de AWS, por ejemplo *East US (North Virginia)*.
     2. Abre *Connect* (barra superior) → *Connection string* para ver los datos de conexión. Usa el **Session pooler**, porque AWS (ECS y Lambda) solo llega a Supabase por IPv4, y el host de *Direct connection* es solo IPv6, a menos que compres el complemento de IPv4:

        | Campo | Valor del session pooler |
        |---|---|
        | Host | `aws-0-<SUPABASE_REGION>.pooler.supabase.com` |
        | Puerto | `5432` |
        | Base de datos | `postgres` |
        | Usuario | `postgres.<SUPABASE_PROJECT_REF>` |
        | Contraseña | `<DB_PASSWORD>` |

        Usa el pooler en modo *session* (puerto 5432), no el pooler en modo *transaction* (puerto 6543). Hibernate y Flyway usan prepared statements y configuraciones de sesión, que el modo transaction no soporta.
     3. Las tablas viven en el esquema `public` de la base de datos `postgres`. Flyway las crea, así que no necesitas crear nada a mano.
   - **PostgreSQL local (desarrollo):**
     ```sql
     CREATE DATABASE proyectosmodulares;
     CREATE USER <DB_USER> WITH PASSWORD '<DB_PASSWORD>';
     GRANT ALL PRIVILEGES ON DATABASE proyectosmodulares TO <DB_USER>;
     \c proyectosmodulares
     GRANT ALL ON SCHEMA public TO <DB_USER>;
     ```

   Los mismos datos de conexión se usan en tres lugares:
   - en `spring.datasource.*` del backend (3.2), con la URL JDBC `jdbc:postgresql://<DB_HOST>:5432/postgres?sslmode=require`;
   - en el comando de Flyway de abajo;
   - en el secreto `supabaseDb` de las Lambdas ([4.1.1](#411-cómo-se-conectan-las-funciones-a-la-base-de-datos)).
2. **Ejecutar las migraciones de Flyway.** Están en `src/main/resources/db/migration`, actualmente de `V1` a `V21`:
   ```powershell
   # Supabase (session pooler)
   .\mvnw.cmd flyway:migrate "-Dflyway.url=jdbc:postgresql://aws-0-<SUPABASE_REGION>.pooler.supabase.com:5432/postgres?sslmode=require" "-Dflyway.user=postgres.<SUPABASE_PROJECT_REF>" "-Dflyway.password=<DB_PASSWORD>"

   # Local
   .\mvnw.cmd flyway:migrate "-Dflyway.url=jdbc:postgresql://localhost:5432/proyectosmodulares" "-Dflyway.user=<DB_USER>" "-Dflyway.password=<DB_PASSWORD>"
   ```
   Revisa el resultado con `flyway:info` y los mismos argumentos. Supabase es accesible desde internet, así que puedes ejecutar las migraciones directamente desde tu PC. No necesitas un bastion host.
   - No crees ni modifiques estas tablas desde el *Table editor* de Supabase. Cada cambio de esquema debe ser una nueva migración de Flyway; si no, `validate` falla (paso 3).
   - Supabase activa su Data API sobre el esquema `public`. La app no la usa, pero cualquiera con la anon key del proyecto podría usarla. Desactívala en *Project Settings → Data API*, o activa Row Level Security en las tablas.
3. **Validación del esquema.** La app se ejecuta con `spring.jpa.hibernate.ddl-auto=validate`. **Nunca** crea ni modifica tablas, y no arranca si el esquema no coincide con las entidades. Ejecuta siempre las migraciones antes de desplegar una versión nueva.
4. **Primer administrador.** Las cuentas las crea la Lambda `createUserOnDbAfterSignUp` la primera vez que un usuario inicia sesión, y el rol inicial lo asigna esa misma Lambda. Para promover al primer administrador, inicia sesión una vez y luego ejecuta:
   ```sql
   UPDATE accounts SET role = 'ADMIN' WHERE email = '<ADMIN_EMAIL>';
   ```
   El nuevo rol se aplica en el siguiente token de ese usuario (inicio de sesión o refresh). Las cuentas nuevas reciben `EVALUADOR` (`@academicos.udg.mx`), `ALUMNO` (`@alumnos.udg.mx`) o `USUARIO` (cualquier otro correo). Ver [4.1.4](#414-createuserondbaftersignup).

### 3.4 Servidor de autenticación (Cognito)

El backend es un **OAuth2 resource server**. No inicia la sesión de los usuarios; solo valida los JWT que emite Cognito.

- `issuer-uri` debe apuntar al user pool: `https://cognito-idp.<AWS_REGION>.amazonaws.com/<USER_POOL_ID>`. Spring descarga las llaves de firma desde `<issuer-uri>/.well-known/jwks.json` al iniciar, así que el servidor necesita **HTTPS de salida** hacia Cognito.
- `JwtValidator` solo acepta **access tokens** (`token_use = "access"`). Enviar un ID token devuelve un `401`.
- `JwtConverterConfig` lee el claim personalizado **`role`** (`ADMIN`, `EVALUADOR`, `ALUMNO`, `USUARIO`) y lo convierte en las authorities `ROLE_ADMIN`, `ROLE_EVALUADOR`, `ROLE_ALUMNO` y `ROLE_USUARIO`. Cognito no incluye este claim por defecto; lo agrega la Lambda `getUserRole` ([4.1.5](#415-getuserrole)).
- El id de cuenta que usa la API es el `sub` del token, que es la llave primaria de `accounts.id`.
- `/actuator/health` es público. Todos los demás endpoints requieren un token válido.

### 3.5 Bucket de S3 y CloudFront

- **Subidas.** La API devuelve **presigned PUT URLs de S3** (`S3Service`). La app sube los archivos directamente a S3 con el `Content-Type` declarado.
- **Descargas.** La API devuelve **signed URLs de CloudFront** (`CloudFrontService`). Esto requiere:
  - `aws.cloudfront.keyPairId`: el **ID de la llave pública** registrada en CloudFront ([4.5](#45-cloudfront));
  - `aws.cloudfront.privateKey`: la **llave privada RSA en formato PEM** correspondiente. En producción, guárdala en AWS Secrets Manager e inyéctala en el contenedor como `AWS_CLOUDFRONT_PRIVATEKEY`. No la pongas en un archivo dentro de la imagen.
- **Credenciales de AWS.** El SDK usa la cadena de credenciales por defecto:
  - localmente, tu perfil de AWS CLI (`aws configure`, o `AWS_PROFILE`);
  - en ECS, el **task role** ([4.6](#46-políticas-y-roles-de-iam)).

  No se ponen access keys en las propiedades.

### 3.6 Compilar y ejecutar

```powershell
# Ejecutar las pruebas. La única prueba (contextLoads) levanta toda la aplicación, así que necesita un
# application-stage.properties completo, una base de datos accesible y una llave de CloudFront válida
.\mvnw.cmd test

# Ejecutar localmente con el perfil stage
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=stage"

# Empaquetar el jar (target\proyectosModulares.jar)
.\mvnw.cmd clean package -DskipTests

# Ejecutar el jar con otro perfil
java -jar target\proyectosModulares.jar --spring.profiles.active=prod

# Health check
curl http://localhost:8080/actuator/health    # {"status":"UP"}
```

Imagen de Docker (el `Dockerfile` usa `eclipse-temurin:21-jre` y copia `target/proyectosModulares.jar`, así que **empaqueta primero**):

```powershell
.\mvnw.cmd clean package -DskipTests
docker build -t proyectos-modulares-api .
docker run -p 8080:8080 -e SPRING_PROFILES_ACTIVE=prod -e SPRING_DATASOURCE_URL=... proyectos-modulares-api
```

---

## 4. Recursos de AWS

Crea todo en **una sola región**, `<AWS_REGION>`. Los valores de abajo son marcadores de posición, salvo los que se indican como nombre real.

Orden recomendado: **base de datos en Supabase (3.3) → VPC/red → S3 → CloudFront → roles de IAM → Secrets Manager + Lambda → Cognito → ECR → ECS**.

### 4.1 Funciones Lambda

El código fuente de las cuatro funciones está en este repositorio, en la carpeta [`aws/`](../aws):

| Función | Código fuente | Disparador | Layers |
|---|---|---|---|
| `createUserOnDbAfterSignUp` | `aws/createUserOnDbAfterSignUp.js` | Cognito *Post confirmation* | Layer de BD |
| `getUserRole` | `aws/getUserRole.js` | Cognito *Pre token generation* (V2_0) | Layer de BD |
| `validateFileMimeType` | `aws/validateFileMimeType.js` | Evento `ObjectCreated` de S3 | Layer de BD + layer de S3 (+ `file-type` incluido en la función) |
| `validateMalwareCheck` | `aws/validateMalwareCheck.js` | EventBridge ← resultado de escaneo de GuardDuty Malware Protection | Layer de BD + layer de S3 |

#### 4.1.1 Cómo se conectan las funciones a la base de datos

Ninguna función tiene las credenciales de la base de datos escritas en el código. En cada invocación, cada una:

1. lee el secreto **`supabaseDb`** de **AWS Secrets Manager en `us-east-1`** (`GetSecretValue`, stage `AWSCURRENT`);
2. abre un cliente `pg` con los campos del secreto;
3. usa un timeout de conexión de 3 segundos y cierra el cliente al terminar.

El nombre y la región del secreto están escritos en el código, dentro de `getCredentials()` de cada función. Si cambias alguno de los dos, actualiza los cuatro archivos.

**Crear el secreto.** Ve a *Secrets Manager → Store a new secret → Other type of secret* en la región **us-east-1**. Usa el siguiente JSON en texto plano, con exactamente estas llaves (el código las lee por nombre), y nombra el secreto `supabaseDb`:

```json
{
  "host": "<DB_HOST>",
  "port": 5432,
  "username": "<DB_USER>",
  "password": "<DB_PASSWORD>",
  "dbname": "<DB_NAME>"
}
```

- Usa la misma base de datos a la que apunta el backend (`spring.datasource.*`, 3.2).
- Las funciones se conectan a la base de datos **por internet**, así que **no las asocies a una VPC**. Una función Lambda dentro de una VPC no tiene acceso a internet sin un NAT gateway, y entonces no puede llegar ni a la base de datos ni a Secrets Manager.
- **Supabase:** el tráfico de salida de Lambda es solo IPv4. Si el host directo de la base de datos solo resuelve a IPv6, usa en `host`/`port` el host y puerto del **connection pooler** de Supabase, que encuentras en *Project → Connect*.
- El cliente no configura `ssl`. Si la base de datos exige SSL, agrega la opción `ssl` a `new Client({...})` en las cuatro funciones.

#### 4.1.2 Layers de Lambda

Todas las funciones importan sus librerías desde layers, así que los paquetes de despliegue solo contienen el código de la función. La excepción es `file-type`, que debe incluirse en el paquete de `validateFileMimeType` (ver 4.1.6).

| Layer | Dependencias de `package.json` | Asociado a |
|---|---|---|
| **Layer de BD** (`<DB_LAYER_NAME>`) | `@aws-sdk/client-secrets-manager` `^3.1079.0`, `pg` `^8.22.0` | Las cuatro funciones |
| **`shareds3libraries`** | `@aws-sdk/client-s3` `^3.1103.0` | `validateFileMimeType`, `validateMalwareCheck` |

Un layer de Node.js debe guardar sus paquetes en **`nodejs/node_modules`** dentro del zip, porque Lambda monta el layer en `/opt` y resuelve los módulos desde `/opt/nodejs/node_modules`.

**Construir y publicar el layer de BD.**

```powershell
mkdir db-layer\nodejs; cd db-layer\nodejs
# package.json con las dependencias del layer de BD (se muestra abajo)
npm install --omit=dev
cd ..
Compress-Archive -Path nodejs -DestinationPath db-layer.zip -Force

aws lambda publish-layer-version `
  --layer-name <DB_LAYER_NAME> `
  --zip-file fileb://db-layer.zip `
  --compatible-runtimes nodejs22.x `
  --region us-east-1
```

`db-layer/nodejs/package.json`:

```json
{
  "name": "<DB_LAYER_NAME>",
  "version": "1.0.0",
  "main": "index.js",
  "license": "ISC",
  "dependencies": {
    "@aws-sdk/client-secrets-manager": "^3.1079.0",
    "pg": "^8.22.0"
  }
}
```

**Construir y publicar `shareds3libraries`.** Sigue los mismos pasos en una carpeta `s3-layer\nodejs`, con este `package.json`, y publícalo con `--layer-name shareds3libraries`:

```json
{
  "name": "shareds3libraries",
  "version": "1.0.0",
  "main": "index.js",
  "license": "ISC",
  "dependencies": {
    "@aws-sdk/client-s3": "^3.1103.0"
  }
}
```

En bash, reemplaza `Compress-Archive` por `zip -r db-layer.zip nodejs`, y las continuaciones de línea con backtick por `\`.

Cada `publish-layer-version` crea una **nueva versión del layer**. Después de reconstruir un layer, actualiza a la nueva versión todas las funciones que lo usan: *Function → Layers → Edit*.

#### 4.1.3 Configuración común de las funciones

Crea cada función con *Lambda → Create function → Author from scratch* en **us-east-1**:

| Opción | Valor |
|---|---|
| Runtime | **Node.js 22.x** (Node.js 20.x también funciona), arquitectura `x86_64` |
| Handler | `index.handler` |
| Archivo de código | **`index.mjs`**. El código usa sintaxis de módulos ES (`import` / `export const handler`), así que el archivo debe ser `.mjs`, o el zip necesita un `package.json` con `"type": "module"`. Copia `aws/<function>.js` a `index.mjs` |
| Layers | Ver 4.1.2 (*Function → Layers → Add a layer → Custom layers*) |
| Execution role | Uno por función, o uno compartido (ver 4.6.3) |
| VPC | **Ninguna** (ver 4.1.1) |
| Memoria | 256 MB |
| Timeout | Funciones de Cognito: **5 s**, porque Cognito nunca espera más de 5 segundos a un disparador. Funciones de S3/EventBridge: **30 s** |
| Variables de entorno | Ninguna. Las credenciales vienen de Secrets Manager |
| Logs | Grupo de logs de CloudWatch `/aws/lambda/<function>`. Las funciones escriben líneas JSON con un campo `level` |

Sube el código desde el editor de la consola (pégalo en `index.mjs` y da clic en *Deploy*), o desde un zip:

```powershell
mkdir build; Copy-Item aws\getUserRole.js build\index.mjs
Compress-Archive -Path build\index.mjs -DestinationPath getUserRole.zip -Force
aws lambda update-function-code --function-name getUserRole --zip-file fileb://getUserRole.zip --region us-east-1
```

#### 4.1.4 `createUserOnDbAfterSignUp`

- **Disparador:** user pool de Cognito → *Post confirmation* (4.4, paso 5). La función solo actúa cuando `triggerSource` es **`PostConfirmation_ConfirmSignUp`**, que se ejecuta una vez por usuario: al confirmar el registro, y en el primer inicio de sesión de un usuario federado (Google). Los demás orígenes, como la confirmación de una contraseña olvidada, se ignoran.
- **Qué hace:** inserta al usuario en `accounts`.

  | Columna | Origen |
  |---|---|
  | `id` | `sub` |
  | `name` | `given_name` |
  | `lastname` | `family_name` |
  | `email` | `email` |
  | `profile_picture` | `picture` |
  | `role` | Se obtiene del dominio del correo, abajo |

  | Correo | Rol |
  |---|---|
  | `*@academicos.udg.mx` | `EVALUADOR` |
  | `*@alumnos.udg.mx` | `ALUMNO` |
  | Cualquier otro | `USUARIO` |

  `ADMIN` nunca se asigna automáticamente (ver 3.3, paso 4).
- **Requisitos:**
  - el user pool debe mapear `given_name`, `family_name`, `email` y `picture` desde Google (4.4, paso 4);
  - la función siempre devuelve el `event`. Si la inserción falla, el error solo se registra en los logs y el inicio de sesión se completa igual, pero el usuario se queda sin fila en `accounts` (ver la tabla de solución de problemas en 5).
- **Layers:** layer de BD.
- **Permisos:** `secretsmanager:GetSecretValue` sobre `supabaseDb`. El permiso de Cognito para invocar la función se agrega al asociar el disparador.

#### 4.1.5 `getUserRole`

- **Disparador:** user pool de Cognito → *Pre token generation*, con **trigger event version: Basic features + access token customization (V2_0)**. Requiere el feature plan **Essentials** o **Plus** (4.4, paso 1). La versión 1 solo puede modificar el ID token, y la API solo acepta access tokens (3.4).
- **Qué hace:** se ejecuta en cada inicio de sesión y en cada refresh del token:
  1. ejecuta `SELECT role FROM accounts WHERE id = <sub>`;
  2. agrega el **claim `role`** tanto al **ID token** como al **access token** (`claimsAndScopeOverrideDetails`).

  Si la cuenta no existe o la consulta falla, no se agrega ningún claim. El usuario puede iniciar sesión, pero la API responde `403` en los endpoints protegidos por rol. Un rol cambiado en la base de datos se aplica en el siguiente token del usuario.
- **Layers:** layer de BD.
- **Permisos:** `secretsmanager:GetSecretValue` sobre `supabaseDb`.

#### 4.1.6 `validateFileMimeType`

- **Disparador:** bucket de S3 `proyectos-modulares-cucei` → *Properties → Event notifications → Create event notification*:
  - Tipos de evento: **All object create events** (`s3:ObjectCreated:*`).
  - Prefijo: **`projects/`**. Los archivos e imágenes de los proyectos se guardan en `projects/{id}/…`. Sin prefijo, la función también revisaría las plantillas de los administradores en `templates/`, y **borraría cualquier objeto cuyo tipo no pueda confirmar**.
  - Destino: la función Lambda `validateFileMimeType`.
- **Qué hace:** para cada objeto subido, compara el `Content-Type` declarado (`HeadObject`) con el tipo detectado a partir de los primeros 4,100 bytes del archivo (`file-type`).

  | Resultado | Acción |
  |---|---|
  | Los tipos coinciden | Asigna `project_files.mime_type_check = 'PASADO'`. Si `malware_check` ya es `PASADO`, también cambia `status` a `REVISION` |
  | No coinciden, o no se pudo detectar el tipo | Asigna `mime_type_check = 'FALLIDO'` y `status = 'FALLIDO'`, y luego **borra el objeto** |

  La fila se identifica con `project_files.url = <object key>`. Las dos validaciones actualizan la fila con un solo `UPDATE … CASE` atómico, así que no importa en qué orden terminen las dos funciones de validación.
- **Layers:** layer de BD + `shareds3libraries`.
- **Dependencia adicional:** la función importa **`file-type`**, que no está en ningún layer, así que inclúyela en el zip de la función:
  ```powershell
  mkdir build-mime; cd build-mime
  npm init -y; npm pkg set type=module
  npm install file-type
  Copy-Item ..\aws\validateFileMimeType.js index.mjs
  Compress-Archive -Path index.mjs, package.json, node_modules -DestinationPath ..\validateFileMimeType.zip -Force
  cd ..
  aws lambda update-function-code --function-name validateFileMimeType --zip-file fileb://validateFileMimeType.zip --region us-east-1
  ```
  Las versiones recientes de `file-type` solo funcionan como módulo ES y requieren Node.js 20 o superior. Los formatos de texto plano, como `.txt` y `.csv`, no tienen una firma que `file-type` pueda detectar, así que siempre se rechazan.
- **Permisos:**
  - `s3:GetObject` (también cubre `HeadObject`) y `s3:DeleteObject` sobre `arn:aws:s3:::proyectos-modulares-cucei/*`;
  - `secretsmanager:GetSecretValue` sobre `supabaseDb`.

  El permiso de S3 para invocar la función se agrega al crear la notificación de evento.

#### 4.1.7 `validateMalwareCheck`

- **Disparador:** **GuardDuty Malware Protection for S3** escanea cada objeto nuevo del bucket y publica el resultado en **Amazon EventBridge**. Luego, una regla de EventBridge lo envía a esta función.
  1. *GuardDuty → Malware Protection → Protected resources → Enable for S3 bucket*:
     - bucket `proyectos-modulares-cucei`, con prefijo `projects/` (o todos los objetos);
     - etiquetado opcional;
     - service role como en 4.6.4.
  2. *EventBridge → Rules → Create rule* en el event bus **default**:
     - Event pattern:
       ```json
       {
         "source": ["aws.guardduty"],
         "detail-type": ["GuardDuty Malware Protection Object Scan Result"],
         "detail": {
           "s3ObjectDetails": { "bucketName": ["proyectos-modulares-cucei"] }
         }
       }
       ```
     - Target: la función Lambda `validateMalwareCheck`.
- **Qué hace:** lee `detail.scanResultDetails.scanResultStatus`.

  | Estado | Acción |
  |---|---|
  | `NO_THREATS_FOUND` | Asigna `malware_check = 'PASADO'`. Si `mime_type_check` ya es `PASADO`, también cambia `status` a `REVISION` |
  | `THREATS_FOUND` | Asigna `malware_check = 'FALLIDO'` y `status = 'FALLIDO'`, y luego **borra el objeto** |
  | Cualquier otro (`UNSUPPORTED`, `ACCESS_DENIED`, `FAILED`) | Se trata como fallo: igual que `THREATS_FOUND` |
- **Layers:** layer de BD + `shareds3libraries`.
- **Permisos:**
  - `s3:DeleteObject` sobre `arn:aws:s3:::proyectos-modulares-cucei/*`;
  - `secretsmanager:GetSecretValue` sobre `supabaseDb`.

  El permiso de EventBridge para invocar la función se agrega al elegirla como target de la regla.

#### 4.1.8 Probar las funciones

Usa *Lambda → Test* con estos eventos:

- **Funciones de Cognito:** las plantillas *Cognito Post Confirmation* o *Pre Token Generation* de la consola. Pon en `request.userAttributes.sub` un `accounts.id` existente, y en `triggerSource` el valor `PostConfirmation_ConfirmSignUp` para la función de post confirmation.
- **`validateFileMimeType`:** la plantilla *S3 Put*, con el nombre del bucket y la llave de un `project_files.url` real.
- **`validateMalwareCheck`:** un evento con esta forma:
  ```json
  {
    "detail": {
      "s3ObjectDetails": { "bucketName": "proyectos-modulares-cucei", "objectKey": "projects/<id>/<file>" },
      "scanResultDetails": { "scanResultStatus": "NO_THREATS_FOUND" }
    }
  }
  ```

Revisa el resultado en CloudWatch Logs y en las filas de `accounts` / `project_files`.

### 4.2 ECR

1. Ve a *Amazon ECR → Repositories → Create repository*. Hazlo **Private**, con el nombre `<ECR_REPO>` (por ejemplo `proyectos-modulares-api`). Activa *Scan on push*.
2. Construye y sube la imagen:
   ```powershell
   .\mvnw.cmd clean package -DskipTests

   aws ecr get-login-password --region <AWS_REGION> |
     docker login --username AWS --password-stdin <ACCOUNT_ID>.dkr.ecr.<AWS_REGION>.amazonaws.com

   docker build -t <ECR_REPO> .
   docker tag <ECR_REPO>:latest <ACCOUNT_ID>.dkr.ecr.<AWS_REGION>.amazonaws.com/<ECR_REPO>:<TAG>
   docker push <ACCOUNT_ID>.dkr.ecr.<AWS_REGION>.amazonaws.com/<ECR_REPO>:<TAG>
   ```
3. Opcionalmente, agrega una lifecycle policy, por ejemplo para conservar las últimas 10 imágenes.

### 4.3 ECS

1. **Cluster.** Ve a *Amazon ECS → Clusters → Create cluster*, con el nombre `<CLUSTER_NAME>` e infraestructura **AWS Fargate**.
2. **Task definition.** Ve a *Task definitions → Create new*:
   - Launch type: **Fargate**. Sistema operativo: Linux/X86_64 (o ARM64 si la imagen se construye para ARM).
   - CPU / memoria: por ejemplo 0.5 vCPU / 1 GB, mínimo 512 MB.
   - **Task execution role:** `<ECS_EXECUTION_ROLE>` con `AmazonECSTaskExecutionRolePolicy` (ver 4.6.1).
   - **Task role:** `<ECS_TASK_ROLE>` con `ECS-role-1f339111Policy` (ver 4.6.2).
   - Contenedor:
     - imagen `<ACCOUNT_ID>.dkr.ecr.<AWS_REGION>.amazonaws.com/<ECR_REPO>:<TAG>`;
     - port mapping **8080/TCP**;
     - essential.
   - Variables de entorno:

     | Nombre | Valor |
     |---|---|
     | `SPRING_PROFILES_ACTIVE` | `prod` |
     | `APP_EVALUATION_ENFORCEDATE` | `true` |
     | `APP_PREEVALUATION_ENFORCEDATE` | `true` |

   - Secretos (*ValueFrom* = ARN de Secrets Manager o de SSM):
     - `SPRING_DATASOURCE_PASSWORD`;
     - `AWS_CLOUDFRONT_PRIVATEKEY`;
     - `EXPO_ACCESS_TOKEN` (opcional).

     Las demás propiedades pueden venir del `application-prod.properties` incluido en el jar, o de variables de entorno.
   - Logs: `awslogs`, grupo de logs `/ecs/<SERVICE_NAME>`.
   - Health check (opcional, a nivel de contenedor):

     `CMD-SHELL, curl -f http://localhost:8080/actuator/health || exit 1`

     Puede que la imagen JRE de `eclipse-temurin` no incluya `curl`. En ese caso, usa solo el health check del ALB.
3. **Service.** Ve a *Cluster → Services → Create*:
   - Launch type Fargate, task definition `<TASK_FAMILY>:<REVISION>`, tareas deseadas ≥ 1.
   - Red como en 4.3.1.
   - Balanceo de carga: *Application Load Balancer*, contenedor `8080`, target group `<TG_NAME>`.
   - Despliegue: rolling update, con el *deployment circuit breaker* y el rollback activados.
4. **Desplegar una versión nueva.** Sube la nueva etiqueta de la imagen, registra una nueva revisión de la task definition y usa *Update service* (o *Force new deployment* con la misma etiqueta).

#### 4.3.1 Configuración de red para ECS

| Recurso | Configuración |
|---|---|
| **VPC** | `<VPC_ID>`, al menos **2 AZs** |
| **Subredes públicas** | `<PUBLIC_SUBNET_A>`, `<PUBLIC_SUBNET_B>`: ALB y NAT gateway |
| **Subredes privadas** | `<PRIVATE_SUBNET_A>`, `<PRIVATE_SUBNET_B>`: tareas de ECS. La base de datos está en Supabase, fuera de AWS, y las Lambdas se ejecutan fuera de la VPC (4.1.1) |
| **Salida a internet** | NAT gateway en una subred pública, enrutado desde las subredes privadas. Las tareas lo necesitan para llegar a la **base de datos de Supabase (TCP 5432)**, al JWKS de Cognito, a `exp.host` (Expo Push API) y a las APIs de AWS. Como alternativa, puedes usar VPC endpoints para ECR (`ecr.api`, `ecr.dkr`), **S3 (gateway)**, CloudWatch Logs y Secrets Manager, pero Supabase, `exp.host` y Cognito siguen necesitando NAT |
| **ALB** | Internet-facing, en las subredes públicas. Listener **HTTPS:443** con un **certificado de ACM** para `<API_DOMAIN>`. Opcional: HTTP:80 → redirección a 443 |
| **Target group** | Tipo **IP** (obligatorio para Fargate con `awsvpc`), protocolo HTTP, puerto **8080**, ruta del health check **`/actuator/health`**, código de éxito `200` |
| **DNS** | Registro en Route 53 (o tu DNS) `<API_DOMAIN>` → alias del ALB. Es el `EXPO_PUBLIC_API_URL` de la app |

**Security group de ECS (configuración actual).**

Reglas de entrada:

| ID de regla | Versión de IP | Tipo | Protocolo | Puerto | Origen | Propósito |
|---|---|---|---|---|---|---|
| `sgr-02c7082809118dc50` | IPv4 | SSH | TCP | 22 | `18.206.107.24/29` | SSH desde **EC2 Instance Connect** (el botón *Connect* de la consola de AWS; este rango pertenece a `us-east-1`) |
| `sgr-03fefc0e3e4cd40cd` | IPv4 | SSH | TCP | 22 | `<ADMIN_IP>/32` | SSH desde la IP del administrador |
| `sgr-0d4a3fb9ec54ce304` | IPv4 | PostgreSQL | TCP | 5432 | `0.0.0.0/0` | PostgreSQL. No es necesaria: la base de datos está en Supabase, no en este security group |
| `sgr-0ae5570d2494216d5` | IPv4 | Custom TCP | TCP | 8080 | `0.0.0.0/0` | API de Spring Boot (puerto 8080 del contenedor) |

Reglas de salida:

| ID de regla | Versión de IP | Tipo | Protocolo | Puerto | Destino | Propósito |
|---|---|---|---|---|---|---|
| `sgr-01e2080f81b41e7ac` | IPv4 | PostgreSQL | TCP | 5432 | `0.0.0.0/0` | Conexiones a la base de datos de Supabase |
| `sgr-04fd06db181a60f0c` | IPv4 | All traffic | All | All | `0.0.0.0/0` | Todo lo demás: descarga de imágenes de ECR, JWKS de Cognito, S3, CloudWatch Logs, `exp.host` (Expo Push API) |

Notas sobre estas reglas:

- La regla de salida de todo el tráfico ya cubre el puerto 5432, así que `sgr-01e2080f81b41e7ac` es redundante. No causa problemas.
- La regla de SSH del administrador (`<ADMIN_IP>/32`) solo funciona desde esa IP pública. Si la IP del administrador cambia, actualiza la regla. Usa *My IP* en la consola.
- **Endurecimiento para producción:**
  - La regla de entrada **5432 desde `0.0.0.0/0`** (`sgr-0d4a3fb9ec54ce304`) se puede **eliminar**. La base de datos está en Supabase, así que nada se conecta *hacia* este security group por el 5432. Las conexiones de salida a Supabase ya están cubiertas por las reglas de salida.
  - La regla de entrada **8080 desde `0.0.0.0/0`** permite que los clientes lleguen directamente a la API. Si hay un ALB delante, permite el 8080 solo desde el security group del ALB.
  - El rango de EC2 Instance Connect debe coincidir con la región de la instancia. Elimínalo si no usas el botón *Connect* de la consola.

Las Lambdas se ejecutan fuera de la VPC (4.1.1) y no necesitan security group. Tanto ECS como las Lambdas llegan a Supabase por internet. Si activas *Network restrictions* en Supabase (*Project Settings → Database*), permite la Elastic IP del NAT gateway para ECS. Las Lambdas no tienen una IP fija, así que limitar la base de datos a IPs conocidas las bloquearía.

- Red del servicio de ECS: subredes privadas, `<ECS_SG>`, **Public IP: off** (con NAT).
- Si no usas NAT y colocas las tareas en subredes públicas, activa *Public IP: on* para que puedan descargar la imagen de ECR.
- Base de datos: alojada en Supabase (3.3). No hay ninguna base de datos dentro de la VPC, así que no necesitas un DB subnet group, un security group para la base de datos ni un bastion host. Las migraciones se ejecutan directamente desde tu PC.

### 4.4 Cognito

1. **User pool.** Ve a *Amazon Cognito → User pools → Create*:
   - Identificadores de inicio de sesión: **email**.
   - Atributos requeridos: `email`, `given_name` y `family_name` (o los que lea `createUserOnDbAfterSignUp`).
   - **Feature plan: Essentials** (o Plus). Es obligatorio para el disparador pre-token V2.
   - Anota el **User pool ID** (`<USER_POOL_ID>`) para el `issuer-uri` del backend y el `.env` de la app.
2. **Dominio.** Ve a *App integration → Domain*:
   - un dominio de Cognito `https://<prefix>.auth.<AWS_REGION>.amazoncognito.com`, o un dominio personalizado con un certificado de ACM en **us-east-1**;
   - este es `<COGNITO_DOMAIN>`.
3. **App client.** Ve a *App integration → App clients → Create*:
   - Tipo: **Public client**, **sin client secret**, porque la app usa PKCE.
   - Grant type de OAuth 2.0: **Authorization code grant**.
   - Scopes de OpenID Connect: **`openid`, `email`, `phone`**. Son los scopes que la app solicita en `authService.ts`.
   - Allowed callback URLs: **`proyectosmodulares://login`**.
   - Allowed sign-out URLs: **`proyectosmodulares://logout`**.
   - Proveedores de identidad: **Google** (y también *Cognito user pool* si quieres permitir correo y contraseña).
   - Revocación de tokens: activada (la app llama a `/oauth2/revoke` al cerrar sesión).
   - Anota el **Client ID** (`<APP_CLIENT_ID>`).
4. **Proveedor de identidad de Google.** Ve a *Authentication → Social and external providers → Add → Google*:
   - Client ID y client secret de Google Cloud ([2.6](#26-google-oauth), paso 3).
   - Scopes autorizados: `openid email profile`.
   - Mapeo de atributos:

     | Atributo del user pool | Atributo de Google |
     |---|---|
     | `email` | `email` |
     | `given_name` | `given_name` |
     | `family_name` | `family_name` |
     | `picture` | `picture` (opcional) |

5. **Disparadores de Lambda.** Ve a *Extensions → Add Lambda trigger*:

   | Disparador | Función | Notas |
   |---|---|---|
   | Post confirmation | `createUserOnDbAfterSignUp` | Crea la fila en `accounts` |
   | Pre token generation | `getUserRole` | **Event version V2_0** (personalización del access token) |

6. **Duración de los tokens.** Los valores por defecto funcionan: access/ID 1 h, refresh 30 días. El claim del rol se actualiza cada vez que se renueva el access token.

### 4.5 CloudFront

El bucket se mantiene **privado**. Los archivos solo se sirven mediante signed URLs de CloudFront.

1. **Par de llaves.** Genera un par de llaves RSA de 2048 bits, mantén la llave privada en secreto y nunca la subas al repositorio:
   ```bash
   openssl genrsa -traditional -out cloudfront_private_key.pem 2048
   openssl rsa -pubout -in cloudfront_private_key.pem -out cloudfront_public_key.pem
   ```
   `-traditional` escribe la llave en formato PKCS#1 (`BEGIN RSA PRIVATE KEY`), que es el formato que espera el backend (3.2). OpenSSL 3 escribe PKCS#8 por defecto. Para convertir una llave existente, ejecuta `openssl rsa -in old_key.pem -traditional -out cloudfront_private_key.pem`.
2. **Llave pública.** Ve a *CloudFront → Key management → Public keys → Create* y pega `cloudfront_public_key.pem`. Su **ID** es `aws.cloudfront.keyPairId`.
3. **Key group.** Ve a *Key groups → Create* y agrega la llave pública.
4. **Distribución.** Ve a *Create distribution*:
   - Origen: el bucket de S3 `proyectos-modulares-cucei`, con **Origin access control (OAC)**. Crea un OAC nuevo con *Sign requests*.
   - Viewer protocol policy: *Redirect HTTP to HTTPS*.
   - **Restrict viewer access: Yes**, *Trusted key groups*, selecciona el key group del paso 3.
   - Cache policy: `CachingOptimized` (o una personalizada).
   - El dominio de la distribución (`dxxxx.cloudfront.net` o un dominio personalizado) es `aws.cloudfront.domain` y el `EXPO_PUBLIC_CDN_DOMAIN` de la app.
5. **Bucket policy.** Al crearla, CloudFront muestra una policy para copiar al bucket. Se ve así:
   ```json
   {
     "Version": "2012-10-17",
     "Statement": [{
       "Sid": "AllowCloudFrontServicePrincipalReadOnly",
       "Effect": "Allow",
       "Principal": { "Service": "cloudfront.amazonaws.com" },
       "Action": "s3:GetObject",
       "Resource": "arn:aws:s3:::proyectos-modulares-cucei/*",
       "Condition": { "StringEquals": { "AWS:SourceArn": "arn:aws:cloudfront::<ACCOUNT_ID>:distribution/<DISTRIBUTION_ID>" } }
     }]
   }
   ```
6. Guarda el PEM de la llave privada en Secrets Manager (`<CLOUDFRONT_KEY_SECRET>`) e inyéctalo en ECS como `AWS_CLOUDFRONT_PRIVATEKEY`.

#### Bucket de S3 (`proyectos-modulares-cucei`)

El bucket guarda todos los archivos, imágenes y plantillas de los proyectos. **No debe permitir acceso público**. Nadie lee objetos directamente desde S3: **todas las descargas pasan por las signed URLs de CloudFront** (OAC + trusted key group, arriba), y las subidas usan presigned PUT URLs de S3 de corta duración que genera la API.

| Opción | Valor |
|---|---|
| Nombre / región | `proyectos-modulares-cucei`, en la misma región que `aws.region` |
| Block all public access | **On** (las cuatro opciones). Sin ACLs públicas ni bucket policy pública |
| Object ownership | *Bucket owner enforced* (ACLs desactivadas) |
| Bucket policy | Solo la declaración del OAC de CloudFront de arriba (`s3:GetObject` para la distribución) |
| CORS | Permite las subidas con presigned URLs (abajo) |
| Notificación de evento | `s3:ObjectCreated:*`, prefijo `projects/` → `validateFileMimeType` (4.1.6) |
| GuardDuty Malware Protection | Activado para este bucket → EventBridge → `validateMalwareCheck` (4.1.7) |
| Acceso del backend | Solo mediante el task role de ECS (4.6.2) |

Configuración de CORS:

```json
[
  {
    "AllowedMethods": ["PUT", "GET"],
    "AllowedOrigins": ["*"],
    "AllowedHeaders": ["*"],
    "ExposeHeaders": ["ETag"],
    "MaxAgeSeconds": 3000
  }
]
```

Estructura de las llaves de los objetos, creada por el backend:

| Prefijo | Contenido |
|---|---|
| `projects/{id}/…` | Archivos de los proyectos |
| `projects/{id}/images/…` | Imágenes de los proyectos |
| `templates/…` | Plantillas de tipos de archivo subidas por los administradores |

Al eliminar un proyecto se borra su directorio `projects/{id}/`.

### 4.6 Políticas y roles de IAM

#### 4.6.1 Task execution role de ECS (`<ECS_EXECUTION_ROLE>`)

Lo usa el agente de ECS para descargar la imagen y escribir los logs:

- Trust policy: `ecs-tasks.amazonaws.com`.
- Managed policy: **`AmazonECSTaskExecutionRolePolicy`** (descarga desde ECR y CloudWatch Logs).
- Si la task definition usa **secretos**, agrega permisos para leerlos:
  ```json
  {
    "Version": "2012-10-17",
    "Statement": [{
      "Effect": "Allow",
      "Action": ["secretsmanager:GetSecretValue", "ssm:GetParameters", "kms:Decrypt"],
      "Resource": ["arn:aws:secretsmanager:<AWS_REGION>:<ACCOUNT_ID>:secret:<SECRET_NAME>*"]
    }]
  }
  ```

#### 4.6.2 Task role de ECS (`<ECS_TASK_ROLE>`)

Lo usa la **aplicación** (cadena de credenciales por defecto del AWS SDK) para trabajar con S3. Su trust policy es `ecs-tasks.amazonaws.com`, y tiene la policy inline/administrada por el cliente **`ECS-role-1f339111Policy`**:

```json
{
  "Version": "2012-10-17",
  "Statement": [
    {
      "Effect": "Allow",
      "Action": [
        "s3:GetObject",
        "s3:PutObject",
        "s3:DeleteObject",
        "s3:ListBucket"
      ],
      "Resource": [
        "arn:aws:s3:::proyectos-modulares-cucei/*"
      ]
    }
  ]
}
```

> ⚠️ **Nota:** `s3:ListBucket` es una acción **a nivel de bucket**. Solo aplica al ARN del bucket (`arn:aws:s3:::proyectos-modulares-cucei`), no a `.../*`, así que la policy de arriba nunca la concede. El backend lista objetos al borrar el directorio de S3 de un proyecto. La versión recomendada separa las declaraciones:
>
> ```json
> {
>   "Version": "2012-10-17",
>   "Statement": [
>     {
>       "Effect": "Allow",
>       "Action": ["s3:GetObject", "s3:PutObject", "s3:DeleteObject"],
>       "Resource": "arn:aws:s3:::proyectos-modulares-cucei/*"
>     },
>     {
>       "Effect": "Allow",
>       "Action": "s3:ListBucket",
>       "Resource": "arn:aws:s3:::proyectos-modulares-cucei"
>     }
>   ]
> }
> ```

La firma de URLs de CloudFront se hace localmente con la llave privada, así que el task role **no** necesita permisos de CloudFront.

#### 4.6.3 Execution roles de Lambda

Un rol por función, o uno compartido. Trust policy: `lambda.amazonaws.com`.

| Función | Policies |
|---|---|
| Todas | **`AWSLambdaBasicExecutionRole`** (administrada: CloudWatch Logs) + permiso de lectura sobre el secreto `supabaseDb` (abajo) |
| `validateFileMimeType` | `s3:GetObject`, `s3:DeleteObject` sobre `arn:aws:s3:::proyectos-modulares-cucei/*` |
| `validateMalwareCheck` | `s3:DeleteObject` sobre `arn:aws:s3:::proyectos-modulares-cucei/*` |

Las funciones no se ejecutan en una VPC, así que no necesitan `AWSLambdaVPCAccessExecutionRole`.

Policy del secreto de la base de datos, para las cuatro funciones:

```json
{
  "Version": "2012-10-17",
  "Statement": [{
    "Effect": "Allow",
    "Action": "secretsmanager:GetSecretValue",
    "Resource": "arn:aws:secretsmanager:us-east-1:<ACCOUNT_ID>:secret:supabaseDb-*"
  }]
}
```

Secrets Manager agrega un sufijo aleatorio de 6 caracteres al ARN de cada secreto, por eso el `-*`. Si el secreto está cifrado con una llave KMS administrada por el cliente, permite también `kms:Decrypt` sobre esa llave.

Policy de S3 para las funciones de validación. Quita `s3:GetObject` para `validateMalwareCheck`:

```json
{
  "Version": "2012-10-17",
  "Statement": [{
    "Effect": "Allow",
    "Action": ["s3:GetObject", "s3:DeleteObject"],
    "Resource": "arn:aws:s3:::proyectos-modulares-cucei/*"
  }]
}
```

Los permisos basados en recursos (quién puede invocar cada función) se agregan automáticamente al asociar el disparador desde Cognito, S3 o EventBridge en la consola.

#### 4.6.4 Rol de GuardDuty Malware Protection

Al activar Malware Protection for S3, GuardDuty pide (o crea) un service role que pueda leer el bucket, etiquetar objetos y publicar en EventBridge. Usa la plantilla de policy que proporciona GuardDuty para el bucket `proyectos-modulares-cucei`.

---

## 5. Lista de verificación de despliegue y solución de problemas

### Lista de verificación

- [ ] VPC, subredes, NAT y security groups (4.3.1)
- [ ] Proyecto de Supabase creado; datos de conexión del session pooler anotados; migraciones de Flyway aplicadas (3.3)
- [ ] Bucket de S3 con el acceso público bloqueado y CORS configurado (4.5)
- [ ] Distribución de CloudFront + OAC + key group; bucket policy aplicada (4.5)
- [ ] Roles de IAM: ECS execution, ECS task, Lambda (4.6)
- [ ] Secreto `supabaseDb` en us-east-1; layers de BD y de S3 publicados; las cuatro Lambdas desplegadas (`index.mjs`, Node.js 22.x, sin VPC) con sus disparadores (4.1)
- [ ] User pool de Cognito (Essentials), dominio, app client, IdP de Google y disparadores (4.4)
- [ ] Cliente de OAuth de Google Cloud con la redirección `https://<COGNITO_DOMAIN>/oauth2/idpresponse` (2.6)
- [ ] Imagen subida a ECR (4.2); servicio de ECS saludable detrás del ALB (4.3)
- [ ] `https://<API_DOMAIN>/actuator/health` devuelve `{"status":"UP"}`
- [ ] `.env` de la app completo; `google-services.json` de Firebase + llave FCM en EAS (2.4, 2.5)
- [ ] Compilación de EAS instalada; el inicio de sesión con Google funciona; primer administrador promovido (3.3)
- [ ] Banderas de producción `APP_EVALUATION_ENFORCEDATE=true` / `APP_PREEVALUATION_ENFORCEDATE=true`

### Solución de problemas

| Síntoma | Causa probable |
|---|---|
| Todas las llamadas a la API devuelven **401** | La app envía el ID token en lugar del access token; `issuer-uri` incorrecto; la tarea no puede llegar al JWKS de Cognito (sin NAT) |
| **403** en todos los endpoints protegidos por rol | El access token no tiene el claim `role`. El disparador pre-token no está asociado, no es **V2_0**, o el pool no está en el plan Essentials |
| El usuario inicia sesión pero no tiene cuenta (`404` en `/accounts/{id}`) | `createUserOnDbAfterSignUp` falló. El inicio de sesión se completa igual, porque el error solo se registra en los logs. Busca en sus logs de CloudWatch `Failed to get secret manager credentials`, `Database connection failed` o `Failed to insert account after sign-up` |
| La Lambda registra `Failed to get secret manager credentials` | El secreto no se llama `supabaseDb` o no está en **us-east-1**; al execution role le falta `secretsmanager:GetSecretValue` |
| La Lambda registra `Database connection failed` / timeouts | Función asociada a una VPC sin NAT; `host`/`port` incorrectos en el secreto; host de la base de datos solo IPv6 (usa el pooler); la base de datos exige SSL |
| La Lambda falla con `Cannot find package 'pg'` / `'@aws-sdk/…'` / `'file-type'` | El layer no está asociado, o se comprimió sin la carpeta `nodejs/node_modules`; `file-type` no se incluyó en `validateFileMimeType` |
| La Lambda falla con `Cannot use import statement outside a module` | El archivo de código se llama `index.js` en lugar de `index.mjs` (o falta `"type": "module"`) |
| Los archivos subidos se quedan pendientes y nunca llegan a `REVISION` | Falta la notificación de evento de S3 o la regla de EventBridge, así que una de las dos validaciones nunca se ejecuta |
| Archivos válidos se borran inmediatamente | `validateFileMimeType` no pudo detectar el tipo (texto plano, CSV), o la app declaró un `Content-Type` distinto del tipo real del archivo |
| El backend o Flyway no se conectan a Supabase (`UnknownHost`, `Network is unreachable`, timeouts) | Se usa el host de *Direct connection* (solo IPv6) desde AWS o desde una red IPv4. Usa el host del **session pooler** (3.3); el usuario debe ser `postgres.<SUPABASE_PROJECT_REF>`; las *Network restrictions* de Supabase bloquean la IP del NAT |
| Errores `prepared statement "S_1" already exists` | Conexión a través del pooler en modo *transaction* (puerto 6543). Usa el session pooler en el puerto 5432 |
| El backend falla al iniciar en `CloudFrontService.loadSigningKey` (`ClassCastException`, o un `NullPointerException` desde `PEMKeyPair`) | La llave privada de CloudFront es PKCS#8 (`BEGIN PRIVATE KEY`), o se perdieron sus saltos de línea. Conviértela con `openssl rsa -traditional`, y usa escapes `\n` en `.properties` (3.2) |
| El backend falla al iniciar con un error de validación del esquema | No se aplicaron las migraciones. Ejecuta `flyway:migrate` contra esa base de datos |
| Las tareas de ECS se quedan en *PENDING* / `CannotPullContainerError` | No hay ruta hacia ECR: falta NAT o VPC endpoints, o la IP pública está desactivada en una subred pública; al execution role le falta `AmazonECSTaskExecutionRolePolicy` |
| Los targets del ALB aparecen *unhealthy* | El target group no es tipo IP / puerto 8080 / ruta `/actuator/health`; `<ECS_SG>` no permite el 8080 desde `<ALB_SG>` |
| Falla la subida a la presigned URL | URL expirada (`aws.s3.presign-duration-seconds`), `Content-Type` distinto, task role sin `s3:PutObject` |
| Los archivos no abren / CloudFront devuelve **403** | `keyPairId` y llave privada no corresponden; el key group no es de confianza para la distribución; falta la declaración del OAC en la bucket policy |
| Al borrar un proyecto quedan objetos en S3 | Al task role le falta `s3:ListBucket` sobre el **ARN del bucket** (ver 4.6.2) |
| Las notificaciones push nunca llegan (Android) | Falta `google-services.json` en la compilación, o no se subió la llave FCM V1 a EAS; se está probando en un emulador; `EXPO_ACCESS_TOKEN` es obligatorio pero no está configurado |
| El botón de Google muestra `redirect_mismatch` | El callback `proyectosmodulares://login` no está en el app client, o la URI de redirección de Google no es `https://<COGNITO_DOMAIN>/oauth2/idpresponse` |
