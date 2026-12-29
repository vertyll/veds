ARG JDK_IMAGE=azul/zulu-openjdk:25.0.5.1-25.38
ARG JRE_IMAGE=azul/zulu-openjdk:25.0.5.1-25.38-jre-headless

FROM ${JDK_IMAGE} AS build
WORKDIR /workspace
COPY shared-saga-api/ ./shared-saga-api/
COPY shared-translation/ ./shared-translation/
COPY shared-web/ ./shared-web/
COPY shared-authz/ ./shared-authz/
COPY shared-error/ ./shared-error/
COPY shared-flow/ ./shared-flow/
COPY shared-paging/ ./shared-paging/
COPY shared-translation-client/ ./shared-translation-client/
COPY shared-authz-client/ ./shared-authz-client/
COPY shared-saga-engine/ ./shared-saga-engine/
COPY shared-messaging-kafka/ ./shared-messaging-kafka/
COPY shared-archunit/ ./shared-archunit/
COPY contracts/ ./contracts/
COPY project-management-contracts/ ./project-management-contracts/
COPY iam-contracts/ ./iam-contracts/
COPY mail-contracts/ ./mail-contracts/
COPY file-contracts/ ./file-contracts/
COPY project-management-service/ ./project-management-service/
WORKDIR /workspace/project-management-service
RUN --mount=type=cache,target=/root/.gradle ./gradlew --no-daemon bootJar

FROM ${JDK_IMAGE} AS extract
WORKDIR /extract
COPY --from=build /workspace/project-management-service/project-management-bootstrap/build/libs/*.jar app.jar
RUN java -Djarmode=tools -jar app.jar extract --layers --launcher --destination layers

FROM ${JRE_IMAGE} AS runtime
WORKDIR /app
RUN groupadd --system --gid 1001 veds && useradd --system --uid 1001 --gid veds veds

COPY --from=extract --chown=veds:veds /extract/layers/dependencies/ ./
COPY --from=extract --chown=veds:veds /extract/layers/spring-boot-loader/ ./
COPY --from=extract --chown=veds:veds /extract/layers/snapshot-dependencies/ ./
COPY --from=extract --chown=veds:veds /extract/layers/application/ ./

USER veds
EXPOSE 8080

ENV SPRING_PROFILES_ACTIVE=prod \
    SERVER_PORT=8080 \
    JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75 -XX:+ExitOnOutOfMemoryError"

HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=3 \
  CMD ["bash", "-c", "exec 3<>/dev/tcp/127.0.0.1/8080 && printf 'GET /actuator/health/liveness HTTP/1.0\\r\\n\\r\\n' >&3 && grep -q '\"UP\"' <&3"]

ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
