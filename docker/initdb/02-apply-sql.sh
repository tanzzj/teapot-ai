#!/bin/bash
# 按版本号顺序把仓库里的 sql/V*.sql 打进业务库（mysql 镜像的 initdb 钩子，仅首次初始化空卷时执行）。
#
# 两个刻意的点：
#   1) 排序键：`sort -t_ -k1.2,1n -k2,2n` —— 以 `_` 切列、主版本取第一列去掉首字母 V、次版本取第二列。
#      纯字符串排序会让 V2_1__fix_seed_encoding 排到 V2__seed_data 之前（'1' < '_'），
#      `sort -V` 在双下划线上同样不可靠，`ls | sort` 更是把 V10 排到 V1 后面。实测这一条给出
#      V1 → V2 → V2_1 → V3 → V4a/V4b → … → V17。
#   2) 客户端必须显式带 --default-character-set=utf8mb4：不带时 MySQL 8 客户端按 latin1 送字节，
#      SQL 里的中文注释与中文字面量会双重编码落库（历史上线上就因此把空间名写歪过）。
set -euo pipefail

cd /sql
files=$(ls V*.sql | sort -t_ -k1.2,1n -k2,2n)

for f in $files; do
  echo "[initdb] applying $f"
  mysql --default-character-set=utf8mb4 -uroot -p"${MYSQL_ROOT_PASSWORD}" < "$f"
done
echo "[initdb] done: $(echo "$files" | wc -w) scripts applied"
