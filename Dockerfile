FROM eclipse-temurin:21-jre

WORKDIR /app

COPY target/proyectosModulares.jar proyectosModulares.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "proyectosModulares.jar"]