# AGENTS.md — Anyview Java Microservices (`background/backend`)

> Scoped rules for Java microservices (`basic`, `gateway`, `user`, `exam`, `exercise`, `scheme`, `gdb`, `test`). Inherited together with root [AGENTS.md](../../AGENTS.md).

## 1. Verified Stack & Architecture Constraints

- **Runtime & Frameworks**: Java 8 (`1.8`), Spring Boot `2.3.4.RELEASE`, Spring Cloud `Hoxton.SR8`, Alibaba Nacos `2.2.3.RELEASE` (discovery & config), OpenFeign `2.2.1.RELEASE`.
- **Data & Middleware**: MySQL 8 + Druid + MyBatis / MyBatis-Plus `3.5.2` + PageHelper; Redis (`spring-boot-starter-data-redis`, plus `jedis` in `gdb`); **RabbitMQ** (not RocketMQ); WebSocket (`exam`, `gdb`, `test`) and Netty (`gdb`).
- **Gateway**: `gateway` uses Spring Cloud Gateway + `sentinel-spring-cloud-gateway-adapter` + JWT (`jjwt`).
- **Independent Module Build**: Root `background/backend/pom.xml` intentionally does **not** aggregate `<modules>` for multi-module reactor packaging (`todo: 暂时不整多模块合并打包`). Build and test each service independently (install `basic` first if shared classes changed).

## 2. Mandatory Java Invariants

1. **Java 8 Compatibility**: Do not introduce Java 11/17+ syntax (`var`, records, text blocks, switch expressions) in any Java module.
2. **Serialization Safety**: `fastjson 1.2.83` is in use—never enable `autoType` or deserialize untrusted payloads into arbitrary types.
3. **Config & Environment Profiles**: Services use `bootstrap*.yml` (`bootstrap.yml`, `bootstrap-develop.yml`, `bootstrap-master.yml`, `bootstrap-cloud.yml`, `bootstrap-dev-res.yml`) with Nacos. Never hardcode production credentials or overwrite environment-specific startup scripts (`start-*.sh`) without confirmation.
4. **High-Risk `gdb` Isolation**: Any change under `background/backend/gdb/` touching `init_seccomp.cpp`, `init_seccomp.so`, `init.gdb`, `Dockerfile`, or Netty process execution MUST activate `anyview-gdb-sandbox-security` and require user confirmation.
5. **Cross-Service Compatibility**: Changes to Feign interfaces, RabbitMQ message payloads, Redis key formats, or `basic` DTOs require auditing all consuming modules before merging.

## 3. On-Demand Skills & Verification

- Load `anyview-java-microservice` for feature work, bug fixes, Redis/RabbitMQ/WebSocket changes, or Maven troubleshooting.
- Load `anyview-gdb-sandbox-security` for any `gdb` sandbox or `seccomp` work.
- **Verification**:
  - `mvn -f background/backend/basic/pom.xml install -DskipTests` (only if `basic` changed)
  - `mvn -f background/backend/<module>/pom.xml test`
