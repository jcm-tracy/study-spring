# study-spring (minimal)

This is a minimal Maven project to study Spring lifecycle behavior. It contains `TestBeanLifecycle` under `com.example.studyspring`.

Build:

```powershell
mvn -q -DskipTests package
```

Run TestBeanLifecycle (example):

```powershell
java -cp target\studyspring-1.0-SNAPSHOT.jar com.example.studyspring.TestBeanLifecycle
```

Run the Camel sample (starts an HTTP server on port 8081):

```powershell
java -cp target\studyspring-1.0-SNAPSHOT.jar com.example.studyspring.camel.CamelSampleMain
```

Test the Camel endpoint (PowerShell example):

```powershell
curl -Method POST -ContentType 'application/json' -Body '{"message":"hello"}' http://localhost:8081/api/echo
```

Notes:
- IntelliJ: Open this folder as a Maven project and enable "Download Sources" for dependencies to inspect Spring sources.
- Some examples (Redis) require a running Redis instance on localhost:6379.
- I added Camel dependencies and a small route so you can play with ESB-like routing locally without Spring Boot.
