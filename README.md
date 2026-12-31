# Café Loyalty Card — Java / Spring Boot / Maven DevOps Demo

Separate Java 21 + Spring Boot 3.3 + Maven project for practicing the full Maven CI/CD lifecycle:
`mvn clean validate` → `mvn test` → `mvn sonar:sonar` → `mvn package` (`.jar`) → Trivy → Docker → AWS ECR → AWS EKS.

## Maven Commands
```sh
mvn clean validate
mvn test
mvn package
```
