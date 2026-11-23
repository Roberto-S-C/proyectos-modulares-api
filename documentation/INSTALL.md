# Installation Manual — Proyectos Modulares CUCEI

This manual explains how to install, configure and deploy the whole system:

1. [Overview](#1-overview)
2. [Frontend app](#2-frontend-app) (Expo / React Native)
3. [Backend server](#3-backend-server) (Spring Boot)
4. [AWS resources](#4-aws-resources)
5. [Deployment checklist and troubleshooting](#5-deployment-checklist-and-troubleshooting)

> **Secrets.** No real credentials appear in this document. Every value written as `<LIKE_THIS>` is a placeholder you replace with your own. Never commit `application-stage.properties`, `application-prod.properties`, `.env` or `google-services.json`. They are all gitignored on purpose.

---

## 1. Overview

![Arquitectura](architecture.png)

| Component | Repository / service | Notes |
|---|---|---|
| Mobile app | `proyectos-modulares` (Expo SDK 54, expo-router 6, React Native 0.81) | Android and iOS, built with EAS |
| Backend API | `proyectosModulares` (this repo; Spring Boot 4.0.1, Java 21) | Docker image on ECS Fargate |
| Database | PostgreSQL hosted on **Supabase** | Schema managed by Flyway (`src/main/resources/db/migration`) |
| Authentication | Amazon Cognito + Google identity provider | The API only accepts **access tokens** |
| Files | S3 (uploads via presigned URLs) + CloudFront (downloads via signed URLs) | Bucket `proyectos-modulares-cucei` |
| Push notifications | Expo Push API → Firebase Cloud Messaging (Android) | |
| Lambda functions | `createUserOnDbAfterSignUp`, `getUserRole`, `validateFileMimeType`, `validateMalwareCheck` | |

### Prerequisites

| Tool | Version | Used for |
|---|---|---|
| Node.js | **v22.16.0** | Frontend |
| npm | Bundled with Node 22 | Frontend dependencies |
| Expo CLI | **6.3.12** (`npx expo`) | Frontend |
| EAS CLI | ≥ 16.32.0 (from `eas.json`) | Frontend builds and credentials |
| OpenJDK | **21.0.7 (2025-04-15 LTS)** | Backend |
| Maven | Not needed; use the wrapper `mvnw` / `mvnw.cmd` | Backend |
| PostgreSQL | 15 (Supabase, or local for development) | Database |
| Docker | Any recent version | Building the backend image |
| AWS CLI | v2 | ECR push and general AWS administration |
| Android Studio / Xcode | Latest stable | Local native builds and emulators |

Commands are written for **Windows PowerShell**. A bash equivalent is given where it differs.

---

## 2. Frontend app

Repository: `proyectos-modulares`.

### 2.1 Install Node.js v22.16.0

Using **nvm-windows** (https://github.com/coreybutler/nvm-windows):

```powershell
nvm install 22.16.0
nvm use 22.16.0
node -v   # v22.16.0
npm -v
```

On macOS/Linux use `nvm` (https://github.com/nvm-sh/nvm) with the same commands.

### 2.2 Install Expo (CLI 6.3.12)

The Expo CLI ships inside the project's `expo` package, so you don't need a global install. Run it with `npx`:

```powershell
npx expo --version   # should print 6.3.12 once dependencies are installed
```

Install the **EAS CLI**, which handles builds, credentials and the Expo account, then connect it to the Expo account that owns the project:

```powershell
npm install -g eas-cli          # EAS CLI >= 16.32.0 (required by eas.json)

eas login                       # sign in with the Expo account that owns the project
eas whoami                      # check which account is signed in
eas project:info                # check that the folder is linked to the EAS project in app.json

# Only when linking the app to a different / new EAS project:
eas init --id <EAS_PROJECT_ID>  # or plain `eas init` to create one; writes expo.extra.eas.projectId in app.json
```

Other Expo / EAS commands used in this manual:

| Command | Purpose | Section |
|---|---|---|
| `npx expo start` | Start Metro for the installed development build | 2.7 |
| `npx expo run:android` / `npx expo run:ios` | Compile and install a local development build | 2.7 |
| `npx expo install --fix` | Align dependency versions with the Expo SDK | 2.3 |
| `npx expo prebuild --clean` | Regenerate the native `android/` / `ios/` folders after changing `app.json` | 2.8 |
| `eas build -p android --profile <profile>` | Cloud build (`development`, `preview`, `production`) | 2.7 |
| `eas submit -p android\|ios --profile production` | Upload a store build | 2.7 |
| `eas credentials` | Manage signing keys, the FCM V1 key and the APNs key | 2.5 |

### 2.3 Install the package.json libraries

```powershell
cd <path>\proyectos-modulares
npm install
```

- Use `npm install`, not `npm ci`, unless `package-lock.json` is in sync. If Expo reports version mismatches, fix them with `npx expo install --fix`.
- The app uses native modules (`react-native-pdf`, `react-native-blob-util`, `react-native-zip-archive`, `react-native-date-picker`, `expo-dev-client`), so it **does not run in Expo Go**. It needs a development build (see 2.7).

### 2.4 Environment variables (`.env`)

Create a `.env` file in the project root. Every variable starts with `EXPO_PUBLIC_`, so it's embedded in the app bundle. Don't put secrets here.

```dotenv
EXPO_PUBLIC_AWS_REGION=<AWS_REGION>                              # us-east-1
EXPO_PUBLIC_COGNITO_USER_POOL_ID=<USER_POOL_ID>                  # e.g. us-east-1_XXXXXXXXX
EXPO_PUBLIC_COGNITO_CLIENT_ID=<APP_CLIENT_ID>
EXPO_PUBLIC_AUTHORIZATION_ENDPOINT=https://<COGNITO_DOMAIN>/oauth2/authorize
EXPO_PUBLIC_TOKEN_ENDPOINT=https://<COGNITO_DOMAIN>/oauth2/token
EXPO_PUBLIC_CDN_DOMAIN=<CLOUDFRONT_DOMAIN>                       # e.g. dxxxxxxxxxxxx.cloudfront.net
EXPO_PUBLIC_API_URL=https://<API_DOMAIN>                         # ALB / API domain
```

- The sign-out and revoke URLs are derived from the authorize and token endpoints, so the Cognito domain must be the same for both.
- `.easignore` mirrors `.gitignore` but **does not exclude `.env`**, so EAS cloud builds receive these values.
- For local development against a backend on your PC, set `EXPO_PUBLIC_API_URL=http://<YOUR_LAN_IP>:8080`. Cleartext HTTP is allowed on Android (`usesCleartextTraffic`).

### 2.5 Firebase notifications

Push notifications go **backend → Expo Push API → FCM → device**. Android needs Firebase Cloud Messaging (FCM). On iOS, EAS manages the APNs key.

1. **Create the Firebase project.** In the Firebase console (https://console.firebase.google.com), go to *Add project*. Google Analytics is optional.
2. **Register the Android app.**
   - Go to *Project settings → General → Add app → Android*.
   - Set the package name to **`com.cucei.proyectosmodulares`** (it must match `android.package` in `app.json`).
   - Download **`google-services.json`** and put it in the frontend project root. `app.json` references it as `"googleServicesFile": "./google-services.json"`. It's gitignored.
3. **Upload the FCM V1 credentials to EAS.**
   - Firebase console → *Project settings → Service accounts → Generate new private key*. This downloads a JSON key, which is a secret, so keep it out of the repo.
   - Upload the key to EAS:
     ```powershell
     eas credentials
     # Android → production (or the profile you build) → Google Service Account
     #   → "Manage your Google Service Account Key for Push Notifications (FCM V1)" → upload the JSON
     ```
4. **iOS (optional).** Run `eas credentials` → iOS → *Push Notifications* and let EAS create or upload an APNs key.
5. **Expo access token (optional).** If *Enhanced push security* is enabled for the Expo project, create an access token at expo.dev → *Account settings → Access tokens*. Give it to the backend as the env var `EXPO_ACCESS_TOKEN` (property `app.expo.access-token`). Otherwise leave it empty.

The app registers its Expo push token with the backend after sign-in (`PUT /accounts/me/push-token`) and removes it on sign-out (`DELETE /accounts/me/push-token`). Push notifications only work on **physical devices**, not emulators without Google Play services.

### 2.6 Google OAuth

The *Iniciar Sesión con Google* button opens the **Cognito Hosted UI**. Cognito federates with Google, so the app never talks to Google directly. Set it up in this order. Cognito itself is covered in [4.4](#44-cognito).

1. **Google Cloud project.** In https://console.cloud.google.com, create or select a project.
2. **OAuth consent screen.** Go to *APIs & Services → OAuth consent screen*.
   - User type: *External* (or *Internal* if every user is in the university's Google Workspace).
   - Scopes: `openid`, `.../auth/userinfo.email`, `.../auth/userinfo.profile`.
   - Authorized domain: `amazoncognito.com` (or your custom Cognito domain).
   - Publish the app, or add test users while it's in *Testing*.
3. **OAuth client.** Go to *APIs & Services → Credentials → Create credentials → OAuth client ID*.
   - Application type: **Web application**.
   - Authorized JavaScript origins: `https://<COGNITO_DOMAIN>`.
   - Authorized redirect URIs: `https://<COGNITO_DOMAIN>/oauth2/idpresponse`.
   - Copy the **Client ID** and **Client secret** into the Cognito Google identity provider ([4.4](#44-cognito), step 4).
4. **App redirect URIs.** Both are fixed in the code and must be registered in the Cognito app client:
   - Callback URL: `proyectosmodulares://login`
   - Sign-out URL: `proyectosmodulares://logout`

   They come from `"scheme": "proyectosmodulares"` in `app.json`.

### 2.7 Run and build the app

```powershell
# One-time: compile and install a development build on a connected device or emulator
npx expo run:android          # or: npx expo run:ios (macOS only)

# Day to day: start Metro and open the installed dev build
npx expo start
```

Requirements for a local Android build (`npx expo run:android`):
- **Android Studio** with the Android SDK, platform-tools (`adb`) and an emulator image. Set `ANDROID_HOME` (usually `%LOCALAPPDATA%\Android\Sdk`) and add `%ANDROID_HOME%\platform-tools` to `PATH`.
- Gradle uses the JDK in `JAVA_HOME`. React Native documents **JDK 17**. If the Android build fails with the backend's JDK 21, point `JAVA_HOME` to Android Studio's bundled JDK (`C:\Program Files\Android\Android Studio\jbr`) for that terminal.
- A physical device needs *USB debugging* turned on, and must be on the same Wi-Fi as the PC for Metro.

Reaching a backend running on your PC:
- Set `EXPO_PUBLIC_API_URL=http://<YOUR_LAN_IP>:8080` (2.4) and restart Metro with `npx expo start --clear`, because `.env` values are inlined at bundle time.
- Allow inbound TCP 8080 in Windows Defender Firewall. Over USB you can use `adb reverse tcp:8080 tcp:8080` with `http://localhost:8080` instead.

Cloud builds with EAS. The profiles are defined in `eas.json`:

| Profile | Output | Command |
|---|---|---|
| `development` | Dev client, internal distribution | `eas build -p android --profile development` |
| `preview` | Installable **APK**, internal distribution | `eas build -p android --profile preview` |
| `production` | Store build (AAB / IPA), auto-incremented version | `eas build -p android --profile production` |

Submit to the stores with `eas submit -p android|ios --profile production`.

### 2.8 `app.json` configuration

`app.json` holds the app's identity and native configuration. Most of its values are tied to an external service, so **changing one usually means changing that service too**. The critical fields:

**Identity**

| Field | Value | Why it matters |
|---|---|---|
| `expo.name` | `Proyectos Modulares CUCEI` | Name shown under the app icon |
| `expo.slug` | `proyectos-modulares` | Must match the slug of the EAS project on expo.dev. A mismatch makes `eas build` fail |
| `expo.version` | `1.0.0` | User-facing version. Build numbers are managed by EAS (`appVersionSource: "remote"` and `autoIncrement` in `eas.json`), so don't add `versionCode` / `buildNumber` here |
| `expo.android.package` | `com.cucei.proyectosmodulares` | Must match the Android app registered in **Firebase** (2.5). It can't change once the app is on Google Play |
| `expo.ios.bundleIdentifier` | `com.cucei.proyectosmodulares` | Same as above for iOS / App Store and the APNs key |
| `expo.extra.eas.projectId` | EAS project id | Links the folder to the EAS project. It's also passed to `getExpoPushTokenAsync` (`src/services/notificationService.ts`), so **push tokens belong to this project**. Changing it invalidates every registered token, and the FCM/APNs credentials must be set up again in the new project |

**Authentication**

| Field | Value | Why it matters |
|---|---|---|
| `expo.scheme` | `proyectosmodulares` | Deep-link scheme. It builds the OAuth redirect URIs `proyectosmodulares://login` and `proyectosmodulares://logout`, which must be registered in the Cognito app client (4.4). If you rename it, update Cognito too, along with `REDIRECT_URI` / `LOGOUT_REDIRECT_URI` in `src/services/authService.ts` |

**Android**

| Field | Value | Why it matters |
|---|---|---|
| `expo.android.googleServicesFile` | `./google-services.json` | Firebase config for FCM (2.5). The file is gitignored but **not** in `.easignore`, so it must exist locally for both local and EAS builds. Without it, Android push notifications don't work |
| `expo.android.usesCleartextTraffic` | `true` | Allows plain `http://` so the app can reach a local backend (2.4). Also set through the `expo-build-properties` plugin. Consider turning it off for production builds once the API is HTTPS-only |
| `expo.android.permissions` | `READ_EXTERNAL_STORAGE`, `WRITE_EXTERNAL_STORAGE`, `INTERNET` | Needed to upload, download and share project files |
| `expo.android.edgeToEdgeEnabled` | `true` | Layout relies on `react-native-safe-area-context` insets |

**Plugins.** Each one changes the generated native project:

| Plugin | Critical options |
|---|---|
| `expo-router` | File-based routing (`src/app`). `experiments.typedRoutes` generates typed routes |
| `expo-splash-screen` | Splash image `./src/assets/images/splash-logo.png`, background `#e2b520` (light and dark) |
| `expo-secure-store` | Stores the Cognito tokens on the device |
| `react-native-zip-archive` | Native module for zipping and unzipping files (no options) |
| `expo-video` | `supportsBackgroundPlayback: true`, `supportsPictureInPicture: false` |
| `expo-build-properties` | `android.usesCleartextTraffic: true`; **`ios.deploymentTarget: "15.5"`** (minimum iOS version) |
| `expo-image-picker` | `photosPermission` text (Spanish, shown in the iOS permission prompt); `microphonePermission: false` |
| `expo-file-system` | `supportsOpeningDocumentsInPlace` and `enableFileSharing` (iOS Files app access) |
| `expo-document-picker` | Picking files to upload (no options) |
| `expo-notifications` | Notification `icon` `./src/assets/images/logo.png` (white-on-transparent on Android), `color: "#003566"`, **`defaultChannel: "default"`**. The Android channel the notifications are delivered to |

**Other settings**

| Field | Value | Why it matters |
|---|---|---|
| `expo.newArchEnabled` | `true` | React Native New Architecture. Every native library must support it |
| `expo.experiments.reactCompiler` | `true` | React Compiler on: avoid manual memoization patterns it doesn't support |
| `expo.orientation` | `portrait` | Screens are designed for portrait only |

**After editing `app.json`:**
- `android/` and `ios/` are generated (Continuous Native Generation) and gitignored, so never edit them by hand.
- After changing any native field or plugin, regenerate the native folders and reinstall the development build. A Metro reload isn't enough:
  ```powershell
  npx expo prebuild --clean
  npx expo run:android
  ```
- EAS cloud builds regenerate the native folders on every build. Just run `eas build` again.

---

## 3. Backend server

Repository: `proyectosModulares` (this repo). Stack: Spring Boot 4.0.1, Spring Security (OAuth2 resource server), Spring Data JPA, Flyway, AWS SDK v2 (S3, CloudFront), PostgreSQL.

### 3.1 Install OpenJDK 21.0.7 (2025-04-15 LTS)

Install a JDK 21.0.7 distribution, for example Eclipse Temurin (https://adoptium.net) or Microsoft Build of OpenJDK. Then set `JAVA_HOME`:

```powershell
# PowerShell (current user)
[Environment]::SetEnvironmentVariable("JAVA_HOME", "C:\Program Files\Eclipse Adoptium\jdk-21.0.7-hotspot", "User")
# Add %JAVA_HOME%\bin to PATH, open a new terminal, then:
java -version   # openjdk version "21.0.7" 2025-04-15 LTS
```

Maven isn't needed, because the wrapper downloads it:

```powershell
.\mvnw.cmd -v      # Windows
./mvnw -v          # macOS / Linux
```

### 3.2 Configuration files and profiles

| File | Committed | Purpose |
|---|---|---|
| `src/main/resources/application.properties` | Yes | Shared settings. Sets `spring.profiles.active=stage` and `server.port=8080` |
| `src/main/resources/application-stage.properties` | **No** (gitignored) | Staging / development values |
| `src/main/resources/application-prod.properties` | **No** (gitignored) | Production values |

Create the profile file you need with these keys:

```properties
# --- Database ---
spring.datasource.url=jdbc:postgresql://aws-0-<SUPABASE_REGION>.pooler.supabase.com:5432/postgres?sslmode=require   # Supabase session pooler (3.3); local: jdbc:postgresql://localhost:5432/proyectosmodulares
spring.datasource.username=postgres.<SUPABASE_PROJECT_REF>                 # local: <DB_USER>
spring.datasource.password=<DB_PASSWORD>

# --- AWS ---
aws.region=us-east-1
aws.s3.bucket-name=proyectos-modulares-cucei
aws.s3.presign-duration-seconds=<SECONDS>            # lifetime of presigned upload URLs, e.g. 900
aws.cloudfront.domain=<CLOUDFRONT_DOMAIN>
aws.cloudfront.keyPairId=<CLOUDFRONT_PUBLIC_KEY_ID>
aws.cloudfront.privateKey=-----BEGIN RSA PRIVATE KEY-----\n<BASE64_LINE_1>\n<BASE64_LINE_2>\n...\n-----END RSA PRIVATE KEY-----

# --- Authentication (Cognito) ---
spring.security.oauth2.resourceserver.jwt.issuer-uri=https://cognito-idp.<AWS_REGION>.amazonaws.com/<USER_POOL_ID>
```

About `aws.cloudfront.privateKey`:
- It must be the key in **PKCS#1** format, so it starts with `-----BEGIN RSA PRIVATE KEY-----`. `CloudFrontService` reads it as a `PEMKeyPair`, so a PKCS#8 key (`-----BEGIN PRIVATE KEY-----`) makes the server **fail at startup** with a `ClassCastException`. See 4.5, step 1.
- In a `.properties` file, write it on **one line** with a literal `\n` at every line break of the PEM file. Java's properties loader turns them back into newlines.
- In an environment variable or a Secrets Manager secret (ECS), paste the PEM as is, with its real line breaks.

None of these properties has a default value, and the server reads the private key and the Cognito issuer at startup. It **won't start** until every key is filled in, and that includes running it locally.

`application-prod.properties` should also start with `spring.config.activate.on-profile=prod`. Select the profile with `SPRING_PROFILES_ACTIVE=prod` (env var) or `-Dspring.profiles.active=prod`.

Other settings in `application.properties`, which you can override with env vars:

| Property | Default | Production value |
|---|---|---|
| `app.evaluation.enforce-date` (`APP_EVALUATION_ENFORCEDATE`) | `false` | **`true`**: evaluations are only allowed on the semester's evaluation date |
| `app.preevaluation.enforce-date` (`APP_PREEVALUATION_ENFORCEDATE`) | `false` | **`true`**: preevaluations are only allowed inside their window |
| `app.expo.access-token` (`EXPO_ACCESS_TOKEN`) | empty | Only if Expo *Enhanced push security* is on |

Every property can also be passed as an environment variable through Spring's relaxed binding. For example, `spring.datasource.password` becomes `SPRING_DATASOURCE_PASSWORD`, and `aws.cloudfront.privateKey` becomes `AWS_CLOUDFRONT_PRIVATEKEY`. Use env vars in ECS ([4.3](#43-ecs)).

### 3.3 Configure the database

1. **Create the database.** Production and staging use **Supabase**. Local development can use any PostgreSQL 15+.
   - **Supabase:**
     1. In https://supabase.com/dashboard, go to *New project*:
        - organization `<SUPABASE_ORG>`, project name `<SUPABASE_PROJECT>`;
        - set a strong **database password** (`<DB_PASSWORD>`);
        - choose a region close to AWS `us-east-1`, for example *East US (North Virginia)*.
     2. Open *Connect* (top bar) → *Connection string* to find the connection details. Use the **Session pooler**, because AWS (ECS and Lambda) only reaches Supabase over IPv4, and the *Direct connection* host is IPv6-only unless you buy the IPv4 add-on:

        | Field | Session pooler value |
        |---|---|
        | Host | `aws-0-<SUPABASE_REGION>.pooler.supabase.com` |
        | Port | `5432` |
        | Database | `postgres` |
        | User | `postgres.<SUPABASE_PROJECT_REF>` |
        | Password | `<DB_PASSWORD>` |

        Use the *session* pooler (port 5432), not the *transaction* pooler (port 6543). Hibernate and Flyway use prepared statements and session settings, which transaction mode doesn't support.
     3. The tables live in the `public` schema of the `postgres` database. Flyway creates them, so you don't need to create anything by hand.
   - **Local PostgreSQL (development):**
     ```sql
     CREATE DATABASE proyectosmodulares;
     CREATE USER <DB_USER> WITH PASSWORD '<DB_PASSWORD>';
     GRANT ALL PRIVILEGES ON DATABASE proyectosmodulares TO <DB_USER>;
     \c proyectosmodulares
     GRANT ALL ON SCHEMA public TO <DB_USER>;
     ```

   The same connection values go in three places:
   - the backend's `spring.datasource.*` (3.2), as the JDBC URL `jdbc:postgresql://<DB_HOST>:5432/postgres?sslmode=require`;
   - the Flyway command below;
   - the Lambdas' `supabaseDb` secret ([4.1.1](#411-how-the-functions-connect-to-the-database)).
2. **Run the Flyway migrations.** They're in `src/main/resources/db/migration`, currently `V1` to `V21`:
   ```powershell
   # Supabase (session pooler)
   .\mvnw.cmd flyway:migrate "-Dflyway.url=jdbc:postgresql://aws-0-<SUPABASE_REGION>.pooler.supabase.com:5432/postgres?sslmode=require" "-Dflyway.user=postgres.<SUPABASE_PROJECT_REF>" "-Dflyway.password=<DB_PASSWORD>"

   # Local
   .\mvnw.cmd flyway:migrate "-Dflyway.url=jdbc:postgresql://localhost:5432/proyectosmodulares" "-Dflyway.user=<DB_USER>" "-Dflyway.password=<DB_PASSWORD>"
   ```
   Check the result with `flyway:info` and the same arguments. Supabase is reachable from the internet, so you can run migrations straight from your PC. You don't need a bastion host.
   - Don't create or change these tables from the Supabase *Table editor*. Every schema change must be a new Flyway migration, or `validate` fails (step 3).
   - Supabase enables its Data API on the `public` schema. The app doesn't use it, but anyone with the project's anon key could. Turn it off in *Project Settings → Data API*, or enable Row Level Security on the tables.
3. **Schema validation.** The app runs with `spring.jpa.hibernate.ddl-auto=validate`. It **never** creates or changes tables, and it won't start if the schema doesn't match the entities. Always migrate before deploying a new version.
4. **First admin.** Accounts are created by the `createUserOnDbAfterSignUp` Lambda the first time a user signs in, and the default role comes from that Lambda. To promote the first administrator, sign in once and then run:
   ```sql
   UPDATE accounts SET role = 'ADMIN' WHERE email = '<ADMIN_EMAIL>';
   ```
   The new role takes effect on that user's next token (sign-in or refresh). New accounts get `EVALUADOR` (`@academicos.udg.mx`), `ALUMNO` (`@alumnos.udg.mx`) or `USUARIO` (any other email). See [4.1.4](#414-createuserondbaftersignup).

### 3.4 Authentication server (Cognito)

The backend is an **OAuth2 resource server**. It doesn't sign users in. It only validates the JWTs that Cognito issues.

- `issuer-uri` must point to the user pool: `https://cognito-idp.<AWS_REGION>.amazonaws.com/<USER_POOL_ID>`. Spring downloads the signing keys from `<issuer-uri>/.well-known/jwks.json` at startup, so the server needs **outbound HTTPS** to Cognito.
- `JwtValidator` only accepts **access tokens** (`token_use = "access"`). Sending an ID token gets a `401`.
- `JwtConverterConfig` reads the custom **`role`** claim (`ADMIN`, `EVALUADOR`, `ALUMNO`, `USUARIO`) and maps it to the authorities `ROLE_ADMIN`, `ROLE_EVALUADOR`, `ROLE_ALUMNO` and `ROLE_USUARIO`. Cognito doesn't include this claim by default. The `getUserRole` Lambda adds it ([4.1.5](#415-getuserrole)).
- The account id used by the API is the token's `sub`, which is the primary key of `accounts.id`.
- `/actuator/health` is public. Every other endpoint needs a valid token.

### 3.5 S3 bucket and CloudFront

- **Uploads.** The API returns **S3 presigned PUT URLs** (`S3Service`). The app uploads straight to S3 with the declared `Content-Type`.
- **Downloads.** The API returns **CloudFront signed URLs** (`CloudFrontService`). This needs:
  - `aws.cloudfront.keyPairId`: the **ID of the public key** registered in CloudFront ([4.5](#45-cloudfront));
  - `aws.cloudfront.privateKey`: the matching **RSA private key in PEM format**. In production, store it in AWS Secrets Manager and inject it into the container as `AWS_CLOUDFRONT_PRIVATEKEY`. Don't put it in a file in the image.
- **AWS credentials.** The SDK uses the default credentials chain:
  - locally, your AWS CLI profile (`aws configure`, or `AWS_PROFILE`);
  - on ECS, the **task role** ([4.6](#46-iam-policies--roles)).

  No access keys go in the properties.

### 3.6 Build and run

```powershell
# Run tests. The only test (contextLoads) starts the whole application, so it needs a complete
# application-stage.properties, a reachable database and a valid CloudFront key
.\mvnw.cmd test

# Run locally with the stage profile
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=stage"

# Package the jar (target\proyectosModulares.jar)
.\mvnw.cmd clean package -DskipTests

# Run the jar with another profile
java -jar target\proyectosModulares.jar --spring.profiles.active=prod

# Health check
curl http://localhost:8080/actuator/health    # {"status":"UP"}
```

Docker image (the `Dockerfile` uses `eclipse-temurin:21-jre` and copies `target/proyectosModulares.jar`, so **package first**):

```powershell
.\mvnw.cmd clean package -DskipTests
docker build -t proyectos-modulares-api .
docker run -p 8080:8080 -e SPRING_PROFILES_ACTIVE=prod -e SPRING_DATASOURCE_URL=... proyectos-modulares-api
```

---

## 4. AWS resources

Create everything in **one region**, `<AWS_REGION>`. The values below are placeholders unless they're marked as the real name.

Recommended order: **Supabase database (3.3) → VPC/network → S3 → CloudFront → IAM roles → Secrets Manager + Lambda → Cognito → ECR → ECS**.

### 4.1 Lambda functions

The source code of the four functions is in this repository, in the [`aws/`](../aws) folder:

| Function | Source | Trigger | Layers |
|---|---|---|---|
| `createUserOnDbAfterSignUp` | `aws/createUserOnDbAfterSignUp.js` | Cognito *Post confirmation* | DB layer |
| `getUserRole` | `aws/getUserRole.js` | Cognito *Pre token generation* (V2_0) | DB layer |
| `validateFileMimeType` | `aws/validateFileMimeType.js` | S3 `ObjectCreated` event | DB layer + S3 layer (+ `file-type` bundled in the function) |
| `validateMalwareCheck` | `aws/validateMalwareCheck.js` | EventBridge ← GuardDuty Malware Protection scan result | DB layer + S3 layer |

#### 4.1.1 How the functions connect to the database

None of the functions hard-codes database credentials. On every invocation each one:

1. reads the secret **`supabaseDb`** from **AWS Secrets Manager in `us-east-1`** (`GetSecretValue`, stage `AWSCURRENT`);
2. opens a `pg` client with the secret's fields;
3. uses a 3-second connection timeout, and closes the client when it's done.

The secret name and region are hard-coded in each function's `getCredentials()`. If you change either one, update all four files.

**Create the secret.** Go to *Secrets Manager → Store a new secret → Other type of secret* in region **us-east-1**. Use the plaintext JSON below, with these exact keys (the code reads them by name), and name the secret `supabaseDb`:

```json
{
  "host": "<DB_HOST>",
  "port": 5432,
  "username": "<DB_USER>",
  "password": "<DB_PASSWORD>",
  "dbname": "<DB_NAME>"
}
```

- Use the same database the backend points to (`spring.datasource.*`, 3.2).
- The functions connect to the database **over the internet**, so **don't attach them to a VPC**. A Lambda function inside a VPC has no internet access without a NAT gateway, and then it can reach neither the database nor Secrets Manager.
- **Supabase:** Lambda outbound traffic is IPv4-only. If the database's direct host only resolves to IPv6, use Supabase's **connection pooler** host and port in `host`/`port`, from *Project → Connect*.
- The client doesn't set `ssl`. If SSL enforcement is turned on for the database, add an `ssl` option to `new Client({...})` in all four functions.

#### 4.1.2 Lambda layers

Every function imports its libraries from layers, so the deployment packages only contain the function code. The exception is `file-type`, which must be bundled with `validateFileMimeType` (see 4.1.6).

| Layer | `package.json` dependencies | Attached to |
|---|---|---|
| **DB layer** (`<DB_LAYER_NAME>`) | `@aws-sdk/client-secrets-manager` `^3.1079.0`, `pg` `^8.22.0` | All four functions |
| **`shareds3libraries`** | `@aws-sdk/client-s3` `^3.1103.0` | `validateFileMimeType`, `validateMalwareCheck` |

A Node.js layer must keep its packages under **`nodejs/node_modules`** inside the zip, because Lambda mounts the layer at `/opt` and resolves modules from `/opt/nodejs/node_modules`.

**Build and publish the DB layer.**

```powershell
mkdir db-layer\nodejs; cd db-layer\nodejs
# package.json with the DB layer dependencies (shown below)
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

**Build and publish `shareds3libraries`.** Use the same steps in a `s3-layer\nodejs` folder, with this `package.json`, and publish it with `--layer-name shareds3libraries`:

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

On bash, replace `Compress-Archive` with `zip -r db-layer.zip nodejs`, and the backtick line continuations with `\`.

Each `publish-layer-version` creates a **new layer version**. After rebuilding a layer, update every function that uses it to the new version: *Function → Layers → Edit*.

#### 4.1.3 Common function configuration

Create each function with *Lambda → Create function → Author from scratch* in **us-east-1**:

| Setting | Value |
|---|---|
| Runtime | **Node.js 22.x** (Node.js 20.x also works), architecture `x86_64` |
| Handler | `index.handler` |
| Code file | **`index.mjs`**. The sources use ES module syntax (`import` / `export const handler`), so they must be `.mjs`, or the zip needs a `package.json` with `"type": "module"`. Copy `aws/<function>.js` into `index.mjs` |
| Layers | See 4.1.2 (*Function → Layers → Add a layer → Custom layers*) |
| Execution role | One per function, or one shared role (see 4.6.3) |
| VPC | **None** (see 4.1.1) |
| Memory | 256 MB |
| Timeout | Cognito functions: **5 s**, because Cognito never waits longer than 5 seconds for a trigger. S3/EventBridge functions: **30 s** |
| Environment variables | None. Credentials come from Secrets Manager |
| Logs | CloudWatch log group `/aws/lambda/<function>`. The functions log JSON lines with a `level` field |

Upload the code from the console editor (paste it into `index.mjs` and click *Deploy*), or from a zip:

```powershell
mkdir build; Copy-Item aws\getUserRole.js build\index.mjs
Compress-Archive -Path build\index.mjs -DestinationPath getUserRole.zip -Force
aws lambda update-function-code --function-name getUserRole --zip-file fileb://getUserRole.zip --region us-east-1
```

#### 4.1.4 `createUserOnDbAfterSignUp`

- **Trigger:** Cognito user pool → *Post confirmation* (4.4, step 5). The function only acts when `triggerSource` is **`PostConfirmation_ConfirmSignUp`**, which runs once per user: on sign-up confirmation, and on a federated (Google) user's first sign-in. Other sources, like a forgotten-password confirmation, are ignored.
- **What it does:** it inserts the user into `accounts`.

  | Column | Source |
  |---|---|
  | `id` | `sub` |
  | `name` | `given_name` |
  | `lastname` | `family_name` |
  | `email` | `email` |
  | `profile_picture` | `picture` |
  | `role` | Derived from the email domain, below |

  | Email | Role |
  |---|---|
  | `*@academicos.udg.mx` | `EVALUADOR` |
  | `*@alumnos.udg.mx` | `ALUMNO` |
  | Anything else | `USUARIO` |

  `ADMIN` is never assigned automatically (see 3.3, step 4).
- **Requirements:**
  - the user pool must map `given_name`, `family_name`, `email` and `picture` from Google (4.4, step 4);
  - the function always returns the `event`. If the insert fails, the error is only logged and the sign-in still succeeds, but the user has no account row (see the troubleshooting table in 5).
- **Layers:** DB layer.
- **Permissions:** `secretsmanager:GetSecretValue` on `supabaseDb`. Cognito's permission to invoke the function is added when you attach the trigger.

#### 4.1.5 `getUserRole`

- **Trigger:** Cognito user pool → *Pre token generation*, with **trigger event version: Basic features + access token customization (V2_0)**. This requires the **Essentials** or **Plus** feature plan (4.4, step 1). Version 1 can only change the ID token, and the API only accepts access tokens (3.4).
- **What it does:** it runs on every sign-in and token refresh:
  1. reads `SELECT role FROM accounts WHERE id = <sub>`;
  2. adds the **`role` claim** to both the **ID token** and the **access token** (`claimsAndScopeOverrideDetails`).

  If the account doesn't exist or the query fails, no claim is added. The user can still sign in, but the API answers `403` to role-protected endpoints. A role changed in the database takes effect on the user's next token.
- **Layers:** DB layer.
- **Permissions:** `secretsmanager:GetSecretValue` on `supabaseDb`.

#### 4.1.6 `validateFileMimeType`

- **Trigger:** S3 bucket `proyectos-modulares-cucei` → *Properties → Event notifications → Create event notification*:
  - Event types: **All object create events** (`s3:ObjectCreated:*`).
  - Prefix: **`projects/`**. Project files and images are stored under `projects/{id}/…`. Without a prefix the function would also check the admin templates in `templates/`, and **delete any object whose type it can't confirm**.
  - Destination: Lambda function `validateFileMimeType`.
- **What it does:** for each uploaded object, it compares the declared `Content-Type` (`HeadObject`) with the type detected from the file's first 4,100 bytes (`file-type`).

  | Result | Action |
  |---|---|
  | Types match | Sets `project_files.mime_type_check = 'PASADO'`. If `malware_check` is already `PASADO`, it also moves `status` to `REVISION` |
  | Mismatch, or the type can't be detected | Sets `mime_type_check = 'FALLIDO'` and `status = 'FALLIDO'`, then **deletes the object** |

  The row is matched by `project_files.url = <object key>`. Both checks update the row in one atomic `UPDATE … CASE`, so the order in which the two validation functions finish doesn't matter.
- **Layers:** DB layer + `shareds3libraries`.
- **Extra dependency:** the function imports **`file-type`**, which is in neither layer, so bundle it in the function's zip:
  ```powershell
  mkdir build-mime; cd build-mime
  npm init -y; npm pkg set type=module
  npm install file-type
  Copy-Item ..\aws\validateFileMimeType.js index.mjs
  Compress-Archive -Path index.mjs, package.json, node_modules -DestinationPath ..\validateFileMimeType.zip -Force
  cd ..
  aws lambda update-function-code --function-name validateFileMimeType --zip-file fileb://validateFileMimeType.zip --region us-east-1
  ```
  Recent `file-type` versions are ES-module only and need Node.js 20 or newer. Plain-text formats such as `.txt` and `.csv` have no signature for `file-type` to detect, so they are always rejected.
- **Permissions:**
  - `s3:GetObject` (also covers `HeadObject`) and `s3:DeleteObject` on `arn:aws:s3:::proyectos-modulares-cucei/*`;
  - `secretsmanager:GetSecretValue` on `supabaseDb`.

  S3's permission to invoke the function is added when you create the event notification.

#### 4.1.7 `validateMalwareCheck`

- **Trigger:** **GuardDuty Malware Protection for S3** scans every new object in the bucket and publishes the result to **Amazon EventBridge**. An EventBridge rule then sends it to this function.
  1. *GuardDuty → Malware Protection → Protected resources → Enable for S3 bucket*:
     - bucket `proyectos-modulares-cucei`, with prefix `projects/` (or all objects);
     - tagging optional;
     - service role as in 4.6.4.
  2. *EventBridge → Rules → Create rule* on the **default** event bus:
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
     - Target: Lambda function `validateMalwareCheck`.
- **What it does:** it reads `detail.scanResultDetails.scanResultStatus`.

  | Status | Action |
  |---|---|
  | `NO_THREATS_FOUND` | Sets `malware_check = 'PASADO'`. If `mime_type_check` is already `PASADO`, it also moves `status` to `REVISION` |
  | `THREATS_FOUND` | Sets `malware_check = 'FALLIDO'` and `status = 'FALLIDO'`, then **deletes the object** |
  | Anything else (`UNSUPPORTED`, `ACCESS_DENIED`, `FAILED`) | Treated as a failure: same as `THREATS_FOUND` |
- **Layers:** DB layer + `shareds3libraries`.
- **Permissions:**
  - `s3:DeleteObject` on `arn:aws:s3:::proyectos-modulares-cucei/*`;
  - `secretsmanager:GetSecretValue` on `supabaseDb`.

  EventBridge's permission to invoke the function is added when you choose it as the rule target.

#### 4.1.8 Testing the functions

Use *Lambda → Test* with these events:

- **Cognito functions:** the console's *Cognito Post Confirmation* or *Pre Token Generation* templates. Set `request.userAttributes.sub` to an existing `accounts.id`, and `triggerSource` to `PostConfirmation_ConfirmSignUp` for the post-confirmation function.
- **`validateFileMimeType`:** the *S3 Put* template, with the bucket name and the key of a real `project_files.url`.
- **`validateMalwareCheck`:** an event with this shape:
  ```json
  {
    "detail": {
      "s3ObjectDetails": { "bucketName": "proyectos-modulares-cucei", "objectKey": "projects/<id>/<file>" },
      "scanResultDetails": { "scanResultStatus": "NO_THREATS_FOUND" }
    }
  }
  ```

Check the result in CloudWatch Logs and in the `accounts` / `project_files` rows.

### 4.2 ECR

1. Go to *Amazon ECR → Repositories → Create repository*. Make it **Private**, named `<ECR_REPO>` (for example `proyectos-modulares-api`). Turn on *Scan on push*.
2. Build and push the image:
   ```powershell
   .\mvnw.cmd clean package -DskipTests

   aws ecr get-login-password --region <AWS_REGION> |
     docker login --username AWS --password-stdin <ACCOUNT_ID>.dkr.ecr.<AWS_REGION>.amazonaws.com

   docker build -t <ECR_REPO> .
   docker tag <ECR_REPO>:latest <ACCOUNT_ID>.dkr.ecr.<AWS_REGION>.amazonaws.com/<ECR_REPO>:<TAG>
   docker push <ACCOUNT_ID>.dkr.ecr.<AWS_REGION>.amazonaws.com/<ECR_REPO>:<TAG>
   ```
3. Optionally add a lifecycle policy, for example to keep the last 10 images.

### 4.3 ECS

1. **Cluster.** Go to *Amazon ECS → Clusters → Create cluster*, named `<CLUSTER_NAME>`, with **AWS Fargate** infrastructure.
2. **Task definition.** Go to *Task definitions → Create new*:
   - Launch type: **Fargate**. OS: Linux/X86_64 (or ARM64 if the image is built for ARM).
   - CPU / memory: for example 0.5 vCPU / 1 GB, at least 512 MB.
   - **Task execution role:** `<ECS_EXECUTION_ROLE>` with `AmazonECSTaskExecutionRolePolicy` (see 4.6.1).
   - **Task role:** `<ECS_TASK_ROLE>` with `ECS-role-1f339111Policy` (see 4.6.2).
   - Container:
     - image `<ACCOUNT_ID>.dkr.ecr.<AWS_REGION>.amazonaws.com/<ECR_REPO>:<TAG>`;
     - port mapping **8080/TCP**;
     - essential.
   - Environment variables:

     | Name | Value |
     |---|---|
     | `SPRING_PROFILES_ACTIVE` | `prod` |
     | `APP_EVALUATION_ENFORCEDATE` | `true` |
     | `APP_PREEVALUATION_ENFORCEDATE` | `true` |

   - Secrets (*ValueFrom* = Secrets Manager or SSM ARN):
     - `SPRING_DATASOURCE_PASSWORD`;
     - `AWS_CLOUDFRONT_PRIVATEKEY`;
     - `EXPO_ACCESS_TOKEN` (optional).

     The other properties can come from `application-prod.properties` baked into the jar, or from env vars.
   - Logging: `awslogs`, log group `/ecs/<SERVICE_NAME>`.
   - Health check (optional, container level):

     `CMD-SHELL, curl -f http://localhost:8080/actuator/health || exit 1`

     The `eclipse-temurin` JRE image may not include `curl`. If it doesn't, rely on the ALB health check instead.
3. **Service.** Go to *Cluster → Services → Create*:
   - Launch type Fargate, task definition `<TASK_FAMILY>:<REVISION>`, desired tasks ≥ 1.
   - Networking as in 4.3.1.
   - Load balancing: *Application Load Balancer*, container `8080`, target group `<TG_NAME>`.
   - Deployment: rolling update, with the *deployment circuit breaker* and rollback turned on.
4. **New version deploy.** Push the new image tag, register a new task definition revision, and *Update service* (or use *Force new deployment* with the same tag).

#### 4.3.1 Network configuration for ECS

| Resource | Configuration |
|---|---|
| **VPC** | `<VPC_ID>`, at least **2 AZs** |
| **Public subnets** | `<PUBLIC_SUBNET_A>`, `<PUBLIC_SUBNET_B>`: ALB and NAT gateway |
| **Private subnets** | `<PRIVATE_SUBNET_A>`, `<PRIVATE_SUBNET_B>`: ECS tasks. The database is on Supabase, outside AWS, and the Lambdas run outside the VPC (4.1.1) |
| **Outbound internet** | NAT gateway in a public subnet, routed from the private subnets. Tasks need it to reach the **Supabase database (TCP 5432)**, Cognito JWKS, `exp.host` (Expo Push API) and AWS APIs. Alternatively use VPC endpoints for ECR (`ecr.api`, `ecr.dkr`), **S3 (gateway)**, CloudWatch Logs and Secrets Manager, but Supabase, `exp.host` and Cognito still need NAT |
| **ALB** | Internet-facing, in the public subnets. Listener **HTTPS:443** with an **ACM certificate** for `<API_DOMAIN>`. Optional HTTP:80 → redirect to 443 |
| **Target group** | Type **IP** (required for Fargate `awsvpc`), protocol HTTP, port **8080**, health check path **`/actuator/health`**, success code `200` |
| **DNS** | Route 53 (or your DNS) record `<API_DOMAIN>` → ALB alias. This is the app's `EXPO_PUBLIC_API_URL` |

**ECS security group (current configuration).**

Inbound rules:

| Rule ID | IP version | Type | Protocol | Port | Source | Purpose |
|---|---|---|---|---|---|---|
| `sgr-02c7082809118dc50` | IPv4 | SSH | TCP | 22 | `18.206.107.24/29` | SSH from **EC2 Instance Connect** (the AWS console's *Connect* button; this range belongs to `us-east-1`) |
| `sgr-03fefc0e3e4cd40cd` | IPv4 | SSH | TCP | 22 | `<ADMIN_IP>/32` | SSH from the administrator's IP |
| `sgr-0d4a3fb9ec54ce304` | IPv4 | PostgreSQL | TCP | 5432 | `0.0.0.0/0` | PostgreSQL. Not needed: the database is on Supabase, not in this security group |
| `sgr-0ae5570d2494216d5` | IPv4 | Custom TCP | TCP | 8080 | `0.0.0.0/0` | Spring Boot API (container port 8080) |

Outbound rules:

| Rule ID | IP version | Type | Protocol | Port | Destination | Purpose |
|---|---|---|---|---|---|---|
| `sgr-01e2080f81b41e7ac` | IPv4 | PostgreSQL | TCP | 5432 | `0.0.0.0/0` | Connections to the Supabase database |
| `sgr-04fd06db181a60f0c` | IPv4 | All traffic | All | All | `0.0.0.0/0` | Everything else: ECR image pulls, Cognito JWKS, S3, CloudWatch Logs, `exp.host` (Expo Push API) |

Notes on these rules:

- The all-traffic outbound rule already covers port 5432, so `sgr-01e2080f81b41e7ac` is redundant. It's harmless.
- The administrator's SSH rule (`<ADMIN_IP>/32`) only works from that public IP. If the administrator's IP changes, update the rule. Use *My IP* in the console.
- **Hardening for production:**
  - Inbound **5432 from `0.0.0.0/0`** (`sgr-0d4a3fb9ec54ce304`) can be **removed**. The database runs on Supabase, so nothing connects *into* this security group on 5432. Outbound connections to Supabase are covered by the outbound rules.
  - Inbound **8080 from `0.0.0.0/0`** lets clients reach the API directly. If an ALB sits in front, allow 8080 only from the ALB's security group.
  - The EC2 Instance Connect range must match the instance's region. Remove it if you don't use the console's *Connect* button.

The Lambdas run outside the VPC (4.1.1) and need no security group. Both ECS and the Lambdas reach Supabase over the internet. If you turn on *Network restrictions* in Supabase (*Project Settings → Database*), allow the NAT gateway's Elastic IP for ECS. The Lambdas have no fixed IP, so restricting the database to known IPs would block them.

- ECS service networking: private subnets, `<ECS_SG>`, **Public IP: off** (with NAT).
- If you skip NAT and place the tasks in public subnets, set *Public IP: on* so they can pull from ECR.
- Database: hosted on Supabase (3.3). There's no database inside the VPC, so you don't need a DB subnet group, a database security group or a bastion host. Migrations run straight from your PC.

### 4.4 Cognito

1. **User pool.** Go to *Amazon Cognito → User pools → Create*:
   - Sign-in identifiers: **email**.
   - Required attributes: `email`, `given_name` and `family_name` (or whatever `createUserOnDbAfterSignUp` reads).
   - **Feature plan: Essentials** (or Plus). This is required for the V2 pre-token trigger.
   - Note the **User pool ID** (`<USER_POOL_ID>`) for the backend `issuer-uri` and the app `.env`.
2. **Domain.** Go to *App integration → Domain*:
   - a Cognito domain `https://<prefix>.auth.<AWS_REGION>.amazoncognito.com`, or a custom domain with an ACM certificate in **us-east-1**;
   - this is `<COGNITO_DOMAIN>`.
3. **App client.** Go to *App integration → App clients → Create*:
   - Type: **Public client**, with **no client secret**, because the app uses PKCE.
   - OAuth 2.0 grant type: **Authorization code grant**.
   - OpenID Connect scopes: **`openid`, `email`, `phone`**. These are the scopes the app requests in `authService.ts`.
   - Allowed callback URLs: **`proyectosmodulares://login`**.
   - Allowed sign-out URLs: **`proyectosmodulares://logout`**.
   - Identity providers: **Google** (plus *Cognito user pool* if you also want email/password).
   - Token revocation: enabled (the app calls `/oauth2/revoke` on sign-out).
   - Note the **Client ID** (`<APP_CLIENT_ID>`).
4. **Google identity provider.** Go to *Authentication → Social and external providers → Add → Google*:
   - Client ID and client secret from Google Cloud ([2.6](#26-google-oauth), step 3).
   - Authorized scopes: `openid email profile`.
   - Attribute mapping:

     | User pool attribute | Google attribute |
     |---|---|
     | `email` | `email` |
     | `given_name` | `given_name` |
     | `family_name` | `family_name` |
     | `picture` | `picture` (optional) |

5. **Lambda triggers.** Go to *Extensions → Add Lambda trigger*:

   | Trigger | Function | Notes |
   |---|---|---|
   | Post confirmation | `createUserOnDbAfterSignUp` | Creates the `accounts` row |
   | Pre token generation | `getUserRole` | **Event version V2_0** (access token customization) |

6. **Token lifetimes.** Defaults are fine: access/ID 1 h, refresh 30 days. The role claim refreshes whenever the access token does.

### 4.5 CloudFront

The bucket stays **private**. Files are served only through CloudFront signed URLs.

1. **Key pair.** Generate an RSA 2048 key pair, keep the private key secret, and never commit it:
   ```bash
   openssl genrsa -traditional -out cloudfront_private_key.pem 2048
   openssl rsa -pubout -in cloudfront_private_key.pem -out cloudfront_public_key.pem
   ```
   `-traditional` writes the key in PKCS#1 format (`BEGIN RSA PRIVATE KEY`), which is the format the backend expects (3.2). OpenSSL 3 writes PKCS#8 by default. To convert an existing key, run `openssl rsa -in old_key.pem -traditional -out cloudfront_private_key.pem`.
2. **Public key.** Go to *CloudFront → Key management → Public keys → Create* and paste `cloudfront_public_key.pem`. Its **ID** is `aws.cloudfront.keyPairId`.
3. **Key group.** Go to *Key groups → Create* and add the public key.
4. **Distribution.** Go to *Create distribution*:
   - Origin: the S3 bucket `proyectos-modulares-cucei`, with **Origin access control (OAC)**. Create a new OAC with *Sign requests*.
   - Viewer protocol policy: *Redirect HTTP to HTTPS*.
   - **Restrict viewer access: Yes**, *Trusted key groups*, select the key group from step 3.
   - Cache policy: `CachingOptimized` (or a custom one).
   - The distribution domain (`dxxxx.cloudfront.net` or a custom domain) is `aws.cloudfront.domain` and the app's `EXPO_PUBLIC_CDN_DOMAIN`.
5. **Bucket policy.** After you create it, CloudFront shows a policy to copy into the bucket. It looks like this:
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
6. Store the private key PEM in Secrets Manager (`<CLOUDFRONT_KEY_SECRET>`) and inject it into ECS as `AWS_CLOUDFRONT_PRIVATEKEY`.

#### S3 bucket (`proyectos-modulares-cucei`)

The bucket stores every project file, image and template. It must **not allow public access**. Nobody reads objects from S3 directly: **all downloads go through CloudFront** signed URLs (OAC + trusted key group, above), and uploads use short-lived S3 presigned PUT URLs that the API generates.

| Setting | Value |
|---|---|
| Name / region | `proyectos-modulares-cucei`, the same region as `aws.region` |
| Block all public access | **On** (all four options). No public ACLs or public bucket policy |
| Object ownership | *Bucket owner enforced* (ACLs disabled) |
| Bucket policy | Only the CloudFront OAC statement above (`s3:GetObject` for the distribution) |
| CORS | Allows the presigned uploads (below) |
| Event notification | `s3:ObjectCreated:*`, prefix `projects/` → `validateFileMimeType` (4.1.6) |
| GuardDuty Malware Protection | On for this bucket → EventBridge → `validateMalwareCheck` (4.1.7) |
| Backend access | Only through the ECS task role (4.6.2) |

CORS configuration:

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

Object key layout, created by the backend:

| Prefix | Content |
|---|---|
| `projects/{id}/…` | Project files |
| `projects/{id}/images/…` | Project images |
| `templates/…` | File-type templates uploaded by admins |

Deleting a project removes its `projects/{id}/` directory.

### 4.6 IAM policies & roles

#### 4.6.1 ECS task execution role (`<ECS_EXECUTION_ROLE>`)

Used by the ECS agent to pull the image and write logs:

- Trust policy: `ecs-tasks.amazonaws.com`.
- Managed policy: **`AmazonECSTaskExecutionRolePolicy`** (ECR pull plus CloudWatch Logs).
- If the task definition uses **secrets**, add read access to them:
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

#### 4.6.2 ECS task role (`<ECS_TASK_ROLE>`)

Used by the **application** (AWS SDK default credentials chain) to work with S3. Its trust policy is `ecs-tasks.amazonaws.com`, and it has the inline/customer policy **`ECS-role-1f339111Policy`**:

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

> ⚠️ **Note:** `s3:ListBucket` is a **bucket-level** action. It only matches the bucket ARN (`arn:aws:s3:::proyectos-modulares-cucei`), not `.../*`, so the policy above never grants it. The backend lists objects when it deletes a project's S3 directory. The recommended version splits the statements:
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

CloudFront URL signing happens locally with the private key, so the task role needs **no** CloudFront permissions.

#### 4.6.3 Lambda execution roles

One role per function, or one shared role. Trust policy: `lambda.amazonaws.com`.

| Function | Policies |
|---|---|
| All | **`AWSLambdaBasicExecutionRole`** (managed: CloudWatch Logs) + read access to the `supabaseDb` secret (below) |
| `validateFileMimeType` | `s3:GetObject`, `s3:DeleteObject` on `arn:aws:s3:::proyectos-modulares-cucei/*` |
| `validateMalwareCheck` | `s3:DeleteObject` on `arn:aws:s3:::proyectos-modulares-cucei/*` |

The functions don't run in a VPC, so they don't need `AWSLambdaVPCAccessExecutionRole`.

Database secret policy, for all four functions:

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

Secrets Manager appends a random 6-character suffix to secret ARNs, hence the `-*`. If the secret is encrypted with a customer-managed KMS key, also allow `kms:Decrypt` on that key.

S3 policy for the validation functions. Drop `s3:GetObject` for `validateMalwareCheck`:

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

Resource-based permissions (who can invoke each function) are added automatically when you attach the trigger from Cognito, S3 or EventBridge in the console.

#### 4.6.4 GuardDuty Malware Protection role

When you turn on Malware Protection for S3, GuardDuty asks for (or creates) a service role that can read the bucket, tag objects, and publish to EventBridge. Use the policy template GuardDuty provides for the bucket `proyectos-modulares-cucei`.

---

## 5. Deployment checklist and troubleshooting

### Checklist

- [ ] VPC, subnets, NAT, security groups (4.3.1)
- [ ] Supabase project created; session pooler connection details noted; Flyway migrations applied (3.3)
- [ ] S3 bucket with public access blocked and CORS set (4.5)
- [ ] CloudFront distribution + OAC + key group; bucket policy applied (4.5)
- [ ] IAM roles: ECS execution, ECS task, Lambda (4.6)
- [ ] Secret `supabaseDb` in us-east-1; DB and S3 layers published; four Lambdas deployed (`index.mjs`, Node.js 22.x, no VPC) with their triggers (4.1)
- [ ] Cognito user pool (Essentials), domain, app client, Google IdP, triggers (4.4)
- [ ] Google Cloud OAuth client with redirect `https://<COGNITO_DOMAIN>/oauth2/idpresponse` (2.6)
- [ ] Image pushed to ECR (4.2); ECS service healthy behind the ALB (4.3)
- [ ] `https://<API_DOMAIN>/actuator/health` returns `{"status":"UP"}`
- [ ] App `.env` filled; Firebase `google-services.json` + FCM key in EAS (2.4, 2.5)
- [ ] EAS build installed; Google sign-in works; first admin promoted (3.3)
- [ ] Production flags `APP_EVALUATION_ENFORCEDATE=true` / `APP_PREEVALUATION_ENFORCEDATE=true`

### Troubleshooting

| Symptom | Likely cause |
|---|---|
| Every API call returns **401** | The app is sending the ID token instead of the access token; wrong `issuer-uri`; the task can't reach Cognito JWKS (no NAT) |
| **403** on every role-protected endpoint | The access token has no `role` claim. The pre-token trigger isn't attached, or isn't **V2_0**, or the pool isn't on the Essentials plan |
| User signs in but has no account (`404` on `/accounts/{id}`) | `createUserOnDbAfterSignUp` failed. The sign-in still succeeds, because the error is only logged. Look in its CloudWatch logs for `Failed to get secret manager credentials`, `Database connection failed` or `Failed to insert account after sign-up` |
| Lambda logs `Failed to get secret manager credentials` | Secret not named `supabaseDb` or not in **us-east-1**; execution role missing `secretsmanager:GetSecretValue` |
| Lambda logs `Database connection failed` / timeouts | Function attached to a VPC without NAT; wrong `host`/`port` in the secret; IPv6-only database host (use the pooler); SSL required by the database |
| Lambda fails with `Cannot find package 'pg'` / `'@aws-sdk/…'` / `'file-type'` | Layer not attached, or zipped without the `nodejs/node_modules` folder; `file-type` not bundled with `validateFileMimeType` |
| Lambda fails with `Cannot use import statement outside a module` | Code file named `index.js` instead of `index.mjs` (or no `"type": "module"`) |
| Uploaded files stay pending and never reach `REVISION` | The S3 event notification or the EventBridge rule is missing, so one of the two checks never runs |
| Valid uploads are deleted right away | `validateFileMimeType` couldn't detect the type (plain text, CSV), or the app declared a `Content-Type` that differs from the file's real type |
| Backend or Flyway can't connect to Supabase (`UnknownHost`, `Network is unreachable`, timeouts) | Using the IPv6-only *Direct connection* host from AWS or an IPv4 network. Use the **session pooler** host (3.3); user must be `postgres.<SUPABASE_PROJECT_REF>`; Supabase *Network restrictions* blocking the NAT IP |
| `prepared statement "S_1" already exists` errors | Connected through the *transaction* pooler (port 6543). Use the session pooler on port 5432 |
| Backend fails at startup in `CloudFrontService.loadSigningKey` (`ClassCastException`, or a `NullPointerException` from `PEMKeyPair`) | The CloudFront private key is PKCS#8 (`BEGIN PRIVATE KEY`), or its line breaks were lost. Convert it with `openssl rsa -traditional`, and use `\n` escapes in `.properties` (3.2) |
| Backend fails at startup with a schema validation error | Migrations not applied. Run `flyway:migrate` against that database |
| ECS tasks stuck in *PENDING* / `CannotPullContainerError` | No route to ECR: missing NAT or VPC endpoints, or public IP off in a public subnet; execution role missing `AmazonECSTaskExecutionRolePolicy` |
| ALB targets *unhealthy* | Target group isn't type IP / port 8080 / path `/actuator/health`; `<ECS_SG>` doesn't allow 8080 from `<ALB_SG>` |
| Upload to the presigned URL fails | Expired URL (`aws.s3.presign-duration-seconds`), `Content-Type` mismatch, task role without `s3:PutObject` |
| Files don't open / CloudFront **403** | Wrong `keyPairId`/private key pair; key group not trusted by the distribution; bucket policy missing the OAC statement |
| Project deletion leaves objects in S3 | Task role lacks `s3:ListBucket` on the **bucket ARN** (see 4.6.2) |
| Push notifications never arrive (Android) | `google-services.json` missing from the build, or the FCM V1 key not uploaded to EAS; testing on an emulator; `EXPO_ACCESS_TOKEN` required but missing |
| Google button shows `redirect_mismatch` | Callback `proyectosmodulares://login` not in the app client, or Google's redirect URI isn't `https://<COGNITO_DOMAIN>/oauth2/idpresponse` |
