# Teapot AI 后端运行镜像。
#
# 构建前置（两条都是必须的，否则会打到旧构件或依赖解析失败）：
#   1) agentscope fork 的 2.1.0-SNAPSHOT 全家桶先装进本机 Maven 仓库：
#      cd <agentscope-java 仓根> && mvn -T1 -DskipTests install
#   2) 打 fat jar：
#      cd teapot-ai-server && mvn -T1 -DskipTests clean package
#      （clean 是硬要求：target/app.jar 已存在时 repackage 不会刷新，SNAPSHOT 变更带不进来）
#
# 然后：docker build -t teapot-app:latest .
FROM eclipse-temurin:21-jre

WORKDIR /app

# JAVA_OPTS 与 114 的 systemd unit 同参；LOGGING_FILE_NAME 覆盖 prod 里写死的 /main/apps 路径
ENV TZ=Asia/Shanghai \
    JAVA_OPTS="-Xms256m -Xmx1024m" \
    AGENTSCOPE_WORKSPACE=/app/workspace \
    LOGGING_FILE_NAME=/app/logs/teapot-ai.log

RUN mkdir -p /app/workspace /app/logs

COPY teapot-ai-server/teapot-ai-start/target/app.jar /app/app.jar

EXPOSE 9126

# 密钥一律由环境注入（compose 的 env_file），镜像里不落任何默认值
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar --spring.profiles.active=${SPRING_PROFILES_ACTIVE:-prod}"]
