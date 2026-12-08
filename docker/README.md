# Teapot AI 容器化（本地/单机）

四个容器：`mysql`（业务库 + agentscope 库，首次空卷自动建表）、`redis`（记忆文件系统，只走 compose 内网）、`teapot`（Spring Boot fat jar）、`web`（nginx 托管前端 + 反代 `/api/`、`/agui/`）。

⚠️ **这套东西还没在真机跑过**：交付这台机器没装 docker，compose 与 nginx 配置只做了人工核对。第一次用请逐条看输出，别当已验证。

## 前置（两条都必须，否则会静默拿到旧构件）

```bash
# 1) agentscope fork 的 2.1.0-SNAPSHOT 全家桶装进本机 Maven 仓库
#    （teapot 不依赖 Central 正式版，公共仓库里根本没有这个坐标，所以镜像不做「源码自构建」）
cd <agentscope-java 仓根> && mvn -T1 -DskipTests install

# 2) 后端 fat jar —— clean 是硬要求：target/app.jar 已存在时 repackage 不会刷新，
#    SDK 的改动带不进来（踩过：内嵌 a2ui 还是上一版的 50,783B）
cd teapot-ai-server && mvn -T1 -DskipTests clean package

# 3) 前端静态产物
cd teapot-ai-web && npm ci && npm run build
```

## 起

```bash
cp .env.example .env      # 填四条必填；TEAPOT_SECRET_KEY 必须是 32 字节 base64
docker build -t teapot-app:local .
docker build -f Dockerfile.web -t teapot-web:local .
docker compose up -d
docker compose logs -f teapot      # 等到 Started TeapotAiApplication
curl -s http://127.0.0.1:8080/actuator/health
```

浏览器进 `http://localhost:8080`。前端 axios 的 `baseURL` 是 `/`，与 API 同源，所以不用配 CORS；`application.yml` 里那串 `cors-allowed-origins` 用不上。

## 第一个账号（库里没有种子用户）

`sql/` 里没有任何 `INSERT INTO t_user`（SPEC §12 约定管理员口令在部署时生成），所以下面这步不能省，否则界面打不开也登不进。口令哈希直接从 fat jar 里带的 `spring-security-crypto` 生成：

```bash
mkdir -p /tmp/teapot-bcrypt && cd /tmp/teapot-bcrypt
unzip -o <repo>/teapot-ai-server/teapot-ai-start/target/app.jar \
  'BOOT-INF/lib/spring-security-crypto-*.jar' -d lib
cat > Gen.java <<'EOF'
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
public class Gen {
  public static void main(String[] a) {
    System.out.println(new BCryptPasswordEncoder().encode(a[0]));
  }
}
EOF
HASH=$(java -cp lib/BOOT-INF/lib/spring-security-crypto-6.5.11.jar Gen.java '你的口令')

docker compose exec -T mysql mysql --default-character-set=utf8mb4 -uroot -p"$MYSQL_ROOT_PASSWORD" teapot_ai \
  -e "INSERT INTO t_user (user_id, username, password, real_name, roles, status) VALUES ('admin','admin','$HASH','admin','admin',1)
      ON DUPLICATE KEY UPDATE password=VALUES(password);"
```

`POST /api/auth/login` 用 `username` 登录（不是 `/api/user/login`，那个被过滤器 401）。

## 与 114 线上形态的差异

| 项 | 114 现状 | 容器 |
|---|---|---|
| 后端进程 | systemd `teapot-ai` + `/opt/rising-sun/jdk21/bin/java -jar app.jar` | `teapot` 容器，`JAVA_OPTS` 同参（-Xms256m -Xmx1024m） |
| 密钥注入 | `EnvironmentFile=/main/apps/teapot-ai/app.env` | compose 读 `.env`（同样零落盘、值不进 git） |
| 静态站 | 源码编译 nginx（无 systemd unit，机器重启要手工拉起） | `web` 容器 = `nginx:1.27-alpine` + `docker/nginx.conf` |
| 库 | 宿主机 3306 上的 `teapot-mysql` 容器 | compose 自带 mysql，卷 `mysql-data` |
| 日志 | `/main/apps/teapot-ai/logs/teapot-ai.log` | `LOGGING_FILE_NAME=/app/logs/teapot-ai.log`（卷 `teapot-logs`） |
| prod 里写死的 `127.0.0.1:3306` | systemd 网络命名空间内可达 | 由 `SPRING_DATASOURCE_URL` / `TEAPOT_AI_AGENTSCOPE_DATASOURCE_URL` 覆盖成 `mysql:3306`（环境变量优先级高于 profile yaml） |

线上部署流程（`deploy/tmp-deploy-v*.sh` + ssh2 驱动）**不因这套容器而改变**，两套并存。

## 三条会咬人的默认值

- **`TEAPOT_SECRET_KEY` 一旦定了就别换**：模型 API Key、OSS 凭证在库里是 `v1:<base64(iv|ct|tag)>` 的 AES-256-GCM 密文，主密钥换了它们全部解不开（不是报错在密钥上，是表现为"模型不可用/存储不可用"，很难归因）。
- **`SANDBOX_*` / `STORAGE_OSS` / `SKILL_OSS` 默认关**：没有 E2B/OSS 凭证时开着只会启动探测失败；要开就先在 `.env` 里补凭证，或在管理界面把凭证写进 `t_sys_config`。
- **redis 不发布端口**：prod 配置默认 `memory-store: true`，无密码 redis 暴露到宿主机等于把会话记忆裸奔。要密码就同时填 `TEAPOT_REDIS_PASSWORD` 并给 redis 容器加 `--requirepass`。

## 文件清单

- `Dockerfile` / `Dockerfile.web` — 两个镜像，都只 COPY 已构建产物（不在容器里跑 maven/npm，因为 SNAPSHOT 依赖无法从公共仓库解析）
- `docker-compose.yml` — 四服务编排 + 四个命名卷
- `.dockerignore` — 上下文只留 `app.jar` 与 `dist/`，否则 `target/` + `node_modules` 会把上下文撑到 GB 级
- `.env.example` — 变量清单与必填项
- `docker/nginx.conf` — 容器版站点（逐条对照线上那份 vhost）
- `docker/initdb/01-databases.sql` — 建 `agentscope` 库并授权（表由框架自建，未验证）
- `docker/initdb/02-apply-sql.sh` — 按版本号顺序应用 `sql/V*.sql`（`sort -t_ -k1.2,1n -k2,2n`；字符串排序会把 `V2_1__fix_seed_encoding` 排到 `V2__seed_data` 之前、把 `V10` 排到 `V1` 之前）

## 这次验到哪、没验到哪

已静态验证：`docker-compose.yml` 用 js-yaml 解析通过（四服务/二十一环境变量/健康探针转义均符合预期）；`02-apply-sql.sh` `bash -n` 通过，并用桩 `mysql` 跑过一遍，输出顺序是 `V1 → V2 → V2_1 → V3 → V4×2 → … → V17`。

**未验证**（本机没有 docker，且 C 盘已满）：`docker build`、`docker compose up`、nginx 配置 `nginx -t`、`agentscope` 库的表是否真由框架自建、以及登录与一轮对话。第一次跑请按上面顺序看日志，任何一步的实际形态与本文不符就是文档错，不是我验过。
