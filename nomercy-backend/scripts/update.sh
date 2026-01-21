#!/bin/bash
# ============================================================
# NoMercy Backend - Update Script
# ============================================================
# Run as root: sudo bash update.sh
# ============================================================

set -e

if [ "$EUID" -ne 0 ]; then
    echo "Please run as root: sudo bash update.sh"
    exit 1
fi

APP_DIR="/opt/nomercy-backend"
APP_USER="nomercy"

echo "=============================================="
echo "Updating NoMercy Backend..."
echo "=============================================="

# Stop service
echo "[1/5] Stopping service..."
systemctl stop nomercy-backend || true

# Backup current version
echo "[2/5] Creating backup..."
BACKUP_DIR="/opt/nomercy-backend-backup-$(date +%Y%m%d-%H%M%S)"
cp -r $APP_DIR $BACKUP_DIR
echo "Backup created at: $BACKUP_DIR"

# Copy new files
echo "[3/5] Copying new files..."
cp -r ../app $APP_DIR/
cp ../requirements.txt $APP_DIR/
chown -R $APP_USER:$APP_USER $APP_DIR

# Update dependencies
echo "[4/5] Updating Python dependencies..."
sudo -u $APP_USER $APP_DIR/venv/bin/pip install -r $APP_DIR/requirements.txt

# Start service
echo "[5/5] Starting service..."
systemctl start nomercy-backend

echo ""
echo "Update complete!"
echo "Check status: sudo systemctl status nomercy-backend"
echo "View logs: sudo journalctl -u nomercy-backend -f"
