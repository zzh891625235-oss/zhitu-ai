# ============================================================
# 智途AI · 在线演示部署仓库专用镜像（Render / Koyeb / Northflank / 微信云托管）
#
# 本仓库（演示部署仓库）只放 3 个文件：
#   Dockerfile / render.yaml / zhitu-ai.jar（取自 便携版-双击即用/zhitu-ai.jar）
#
# 本地验证：
#   docker build -t zhitu-ai .
#   docker run --rm -p 8080:8080 zhitu-ai
#
# 版本依据：jar 内业务 class 为 major 52（Java 8）、Spring Boot 2.7.18，
#   故用 8-jre 更省内存（免费层 512MB）。
#   源码仓库里的 backend/Dockerfile 是「从源码多阶段构建 MySQL 版」的另一套方案，勿混用。
#
# 内存参数：免费层 512MB → 固定 -Xmx320m（Java 8 不支持 -XX:MaxRAMPercentage），
#   加 SerialGC / C1 编译 / 懒初始化；若平台给 1GB 可把 -Xmx 提到 640m。
# ============================================================
FROM eclipse-temurin:8-jre

WORKDIR /app
COPY zhitu-ai.jar app.jar
RUN mkdir -p data

ENV TZ=Asia/Shanghai \
    SQL_LOG_IMPL=org.apache.ibatis.logging.nologging.NoLoggingImpl

# 免费 PaaS 通常通过 PORT 环境变量指定端口，缺省回落到 8080
EXPOSE 8080

ENTRYPOINT ["sh", "-c", "exec java \
  -XX:+UseContainerSupport -Xms128m -Xmx320m \
  -XX:+UseSerialGC -Xss512k -XX:TieredStopAtLevel=1 -XX:MaxMetaspaceSize=112m \
  -Dspring.main.lazy-initialization=true -Dfile.encoding=UTF-8 \
  -jar app.jar --server.port=${PORT:-8080}"]
