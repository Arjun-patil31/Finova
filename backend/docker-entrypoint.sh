#!/bin/sh
set -eu

# Auto-convert Render/Heroku DATABASE_URL (postgres:// or postgresql://) into Spring JDBC env vars if DB_URL is unset
if [ -z "${DB_URL:-}" ] && [ -n "${DATABASE_URL:-}" ]; then
  stripped="${DATABASE_URL#*://}"
  creds="${stripped%%@*}"
  hostdb="${stripped#*@}"
  hostport="${hostdb%%/*}"
  dbquery="${hostdb#*/}"

  if [ -z "${DB_USERNAME:-}" ]; then
    export DB_USERNAME="${creds%%:*}"
  fi
  if [ -z "${DB_PASSWORD:-}" ]; then
    export DB_PASSWORD="${creds#*:}"
  fi

  case "$hostport" in
    *:*) export DB_URL="jdbc:postgresql://${hostport}/${dbquery}" ;;
    *)   export DB_URL="jdbc:postgresql://${hostport}:5432/${dbquery}" ;;
  esac
fi

exec java -XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0 "-Dserver.port=${PORT:-8080}" -jar /app/app.jar
