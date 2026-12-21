<!-- viewsAndroidKotlin/README.md -->
# viewsAndroidKotlin

Native Android client (Kotlin, XML views, coroutines) for the Spring Boot data-entry server. Same screens and behaviour as `viewsAndroidJava`.

- Open the `viewsAndroidKotlin` folder in Android Studio and let Gradle sync.
- `API_BASE_URL` lives in `app/build.gradle` (default `http://10.0.2.2:3000`, the host machine from the emulator). For a physical device use your LAN IP (and add it to `res/xml/network_security_config.xml`) or an HTTPS URL.
- Auth uses `/api/auth/login`; the JWT is sent as `Authorization: Bearer <token>`.
- The applicationId is `com.example.dataentry.kotlin`, so it installs side by side with the Java app.
