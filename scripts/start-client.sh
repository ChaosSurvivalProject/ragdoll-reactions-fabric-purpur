#!/usr/bin/env bash
# 所属模块：部署脚本 / 职责：Fabric 客户端开发调试启动 / 依赖：Loom + MC 1.21.11 / 线程约束：进程级
set -euo pipefail

# 通过 Loom 拉起带 companion mod 的 Fabric 客户端（jar 需先放入 mods/）
exec ./gradlew :fabric-client:runClient
