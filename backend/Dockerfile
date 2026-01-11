# 使用 OpenJDK 8 作为基础镜像
FROM openjdk:8-jdk-alpine

# 设置工作目录
WORKDIR /app

# 安装 Maven 和 Docker 客户端（用于调用 Python 服务容器）
RUN apk add --no-cache maven docker-cli

# 复制 pom.xml 和源代码
COPY pom.xml .
COPY src ./src

# 构建应用
RUN mvn clean package -DskipTests

# 运行应用程序
ENTRYPOINT ["java", "-jar", "target/tts-backend-1.0.0.jar"]

# 暴露端口
EXPOSE 8080
