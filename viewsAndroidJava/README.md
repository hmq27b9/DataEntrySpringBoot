<!-- viewsAndroidJava/README.md -->
# viewsAndroidJava

Native Android client (Java, no Kotlin, no third-party HTTP/JSON libraries) for the Spring Boot data-entry server.

- Open the `viewsAndroidJava` folder in Android Studio and let Gradle sync.
- `API_BASE_URL` lives in `app/build.gradle`. The default `http://10.0.2.2:8080` reaches a server running on your computer from the emulator. For a physical device use your LAN IP (and add it to `res/xml/network_security_config.xml`) or an HTTPS URL.
- Auth uses the same `/api/auth/login` endpoint as the web app; the JWT is sent as `Authorization: Bearer <token>`.
- Screens: Login, Dashboard, and one Data Entry screen shared by the MongoDB and Postgres endpoints (overflow menu = the web header).
