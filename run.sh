#!/usr/bin/env bash
set -euo pipefail
cd -- "$(dirname -- "${BASH_SOURCE[0]}")"
if ! command -v java >/dev/null 2>&1; then
  echo 'Java 17 이상을 설치한 후 다시 실행하세요.' >&2
  exit 1
fi
if [[ -f DB.jar ]]; then
  exec java -Dfile.encoding=UTF-8 -jar DB.jar "$@"
fi
if [[ ! -f target/DB-1.0.0.jar ]]; then
  if ! command -v mvn >/dev/null 2>&1; then
    echo 'JDK 17 이상과 Maven을 설치한 뒤 mvn clean verify를 실행하세요.' >&2
    exit 1
  fi
  mvn clean verify
fi
exec java -Dfile.encoding=UTF-8 -jar target/DB-1.0.0.jar "$@"
