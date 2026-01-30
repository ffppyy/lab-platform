FROM maven:3.8-eclipse-temurin-17 AS builder

WORKDIR /app

COPY pom.xml .
COPY src ./src

RUN mvn clean package -DskipTests

FROM eclipse-temurin:17-jre-alpine

# 设置时区为上海
RUN apk add --no-cache tzdata && \
    cp /usr/share/zoneinfo/Asia/Shanghai /etc/localtime && \
    echo "Asia/Shanghai" > /etc/timezone && \
    apk del tzdata

WORKDIR /app

COPY --from=builder /app/target/lab-platform-1.0.0.jar app.jar

RUN mkdir -p /tmp /app/uploads && \
    chmod 777 /tmp

EXPOSE 8080

# JVM 内存优化参数
# -Xms: 初始堆大小
# -Xmx: 最大堆大小
# -MetaspaceSize/MaxMetaspaceSize: 元空间大小限制
# -XX:+UseG1GC: 使用 G1 垃圾回收器
# -XX:MaxGCPauseMillis: GC 最大暂停时间目标
# -XX:ParallelGCThreads/ConcGCThreads: GC 线程数
# -XX:InitiatingHeapOccupancyPercent: 触发并发 GC 的堆占用率
# -XX:+UseStringDeduplication: 字符串去重，节省内存
# -XX:+HeapDumpOnOutOfMemoryError: OOM 时自动生成堆转储
# -Xlog: GC 日志配置
ENTRYPOINT ["java", \
  "-Xms256m", \
  "-Xmx448m", \
  "-XX:MetaspaceSize=128m", \
  "-XX:MaxMetaspaceSize=224m", \
  "-XX:+UseG1GC", \
  "-XX:MaxGCPauseMillis=200", \
  "-XX:ParallelGCThreads=2", \
  "-XX:ConcGCThreads=2", \
  "-XX:InitiatingHeapOccupancyPercent=42", \
  "-XX:+UseStringDeduplication", \
  "-XX:+HeapDumpOnOutOfMemoryError", \
  "-XX:HeapDumpPath=/tmp/heapdump.hprof", \
  "-Xlog:gc*:file=/tmp/gc.log:time,uptime:filecount=5,filesize=10m", \
  "-jar", "app.jar"]
