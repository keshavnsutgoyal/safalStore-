FROM gradle:8.14.3-jdk17 AS build
WORKDIR /src
COPY backend/settings.gradle backend/build.gradle ./backend/
RUN gradle --no-daemon --max-workers=2 -p backend dependencies
COPY backend/src ./backend/src
RUN gradle --no-daemon --max-workers=2 -p backend bootJar

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY --from=build /src/backend/build/libs/safal-backend-0.1.0.jar app.jar
COPY web ./web
COPY data/menu.json ./data/menu.json
ENV JAVA_TOOL_OPTIONS="-Xmx320m -Xms128m"
EXPOSE 8080
CMD ["java", "-jar", "app.jar", "--spring.web.resources.static-locations=file:/app/web/", "--safal.menu-file=/app/data/menu.json"]
