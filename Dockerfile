FROM eclipse-temurin:17-jdk-alpine
VOLUME /tmp
ARG JAR_FILE=target/*.jar
COPY ${JAR_FILE} app.jar
#ENTRYPOINT ["java","-jar","/app.jar"]
CMD ["sh", "-c", "echo '--- DEBUGGING ENV VARS ---'; echo 'DB_URL=[$SPRING_DATASOURCE_URL]'; echo 'DB_USER=[$SPRING_DATASOURCE_USERNAME]'; echo 'DB_PASS=[$SPRING_DATASOURCE_PASSWORD]'; echo '--- END DEBUG ---'; sleep 300"]

