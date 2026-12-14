#!/bin/bash
# Run as root on LXC 2 from the repository root:  bash infra/scripts/deploy-backend-lxc2.sh /tmp/company-brain-api.jar
# Installs (or updates) the API jar and its systemd service, then restarts it.
set -euo pipefail

JAR="${1:-/tmp/company-brain-api.jar}"

if [ ! -f "$JAR" ]; then
    echo "Jar not found: $JAR  (build it first, see infra/README.md)" >&2
    exit 1
fi

java -version 2>&1 | head -1   # Spring Boot 4 needs Java 17 or newer

mkdir -p /opt/company-brain /etc/company-brain
cp "$JAR" /opt/company-brain/company-brain-api.jar

# Password file is created once by hand and never committed
if [ ! -f /etc/company-brain/api.env ]; then
    read -rsp "Password for backend_user: " DB_PASSWORD; echo
    echo "DB_PASSWORD=$DB_PASSWORD" > /etc/company-brain/api.env
    chmod 600 /etc/company-brain/api.env
    unset DB_PASSWORD
fi

cp backend/deploy/company-brain-api.service /etc/systemd/system/company-brain-api.service
systemctl daemon-reload
systemctl enable company-brain-api
systemctl restart company-brain-api

echo "Waiting for the API to start..."
for i in $(seq 1 30); do
    if curl -sf http://localhost:8080/api/health >/dev/null; then
        curl -s http://localhost:8080/api/health; echo
        echo "API is up."
        exit 0
    fi
    sleep 1
done

echo "API did not answer in 30 s. Check: journalctl -u company-brain-api -n 50" >&2
exit 1
