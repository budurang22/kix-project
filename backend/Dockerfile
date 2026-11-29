# 백엔드 이미지: Gradle로 빌드한 실행 JAR만 담는다. 비밀값은 이미지에 넣지 않고 실행 때 환경변수로 받는다.
# 빌드: docker build -t kix-backend ./backend
FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace
COPY gradlew settings.gradle build.gradle ./
COPY gradle gradle
RUN chmod +x gradlew
COPY src src
# 테스트는 CI에서 실행한다(실제 MySQL이 필요하다). 일반 JAR(-plain)이 아닌 실행 JAR만 복사한다.
RUN ./gradlew --no-daemon bootJar -x test \
    && cp "$(ls build/libs/*.jar | grep -v -- '-plain.jar' | head -n 1)" /workspace/app.jar

FROM eclipse-temurin:21-jre
RUN useradd --system --uid 1001 --no-create-home kix
WORKDIR /app
COPY --from=build /workspace/app.jar app.jar
USER kix
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
