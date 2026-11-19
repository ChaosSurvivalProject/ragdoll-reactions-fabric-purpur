#!/usr/bin/env bash
# 所属模块：部署脚本 / 职责：启动 Purpur 1.21.11 服务端 / 依赖：Java 21 + Purpur jar / 线程约束：进程级
set -euo pipefail

JAVA="${JAVA_HOME:-/usr/lib/jvm/java-21-openjdk}/bin/java"
JAR="${PURPUR_JAR:-purpur-1.21.11-2568.jar}"   # TODO(需核实) 精确 build 号

if [[ ! -x "$JAVA" ]]; then
  JAVA="$(command -v java)"
fi
if [[ ! -f "$JAR" ]]; then
  echo "[ragdoll] 未找到 Purpur jar: $JAR" >&2
  echo "[ragdoll] 请设置 PURPUR_JAR 环境变量或把 jar 放到当前目录" >&2
  exit 1
fi

echo "[ragdoll] Java: $($JAVA -version 2>&1 | head -1)"
echo "[ragdoll] 启动 $JAR（插件位于 plugins/，插件 message 走 MC 默认端口）"
exec "$JAVA" -Xms2G -Xmx4G \
  -Dpaper.playerconnection.keepalive=30 \
  -jar "$JAR" nogui
