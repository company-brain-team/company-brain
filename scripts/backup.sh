
#!/bin/bash

set -euo pipefail
umask 077

BACKUP_DIR="/opt/school-project/database/backups"
DATE=$(date +%F_%H-%M-%S)
BACKUP_FILE="$BACKUP_DIR/auto_school_project_$DATE.sql"

mkdir -p "$BACKUP_DIR"

# Create database backup
if mariadb-dump \
    --defaults-extra-file=/root/.school-backup.cnf \
    --single-transaction \
    --hex-blob \
    --databases school_project \
    > "$BACKUP_FILE.tmp"; then

    mv "$BACKUP_FILE.tmp" "$BACKUP_FILE"
    echo "$(date): Backup successful: $BACKUP_FILE"

else
    rm -f "$BACKUP_FILE.tmp"
    echo "$(date): Backup failed" >&2
    exit 1
fi

# Remove automated backups older than 14 days
find "$BACKUP_DIR" -type f \
    -name "auto_school_project_*.sql" \
    -mtime +13 -delete
