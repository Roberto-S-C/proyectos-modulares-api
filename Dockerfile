FROM eclipse-temurin:21

WORKDIR /app

VOLUME /app

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "proyectosModulares.jar"]