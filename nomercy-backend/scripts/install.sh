#!/bin/bash
# ============================================================
# NoMercy Backend - Installation Script for Ubuntu 24.04 LTS
# ============================================================
# Run as root: sudo bash install.sh
# ============================================================

set -e  # Exit on error

echo "=============================================="
echo "NoMercy Backend - Installation Script"
echo "Ubuntu 24.04 LTS"
echo "=============================================="

# Check if running as root
if [ "$EUID" -ne 0 ]; then
    echo "Please run as root: sudo bash install.sh"
    exit 1
fi

# Variables
APP_USER="nomercy"
APP_DIR="/opt/nomercy-backend"
PYTHON_VERSION="3.11"

echo ""
echo "[1/7] Updating system packages..."
apt update && apt upgrade -y

echo ""
echo "[2/7] Installing Python ${PYTHON_VERSION} and dependencies..."
apt install -y \
    python${PYTHON_VERSION} \
    python${PYTHON_VERSION}-venv \
    python3-pip \
    nginx \
    certbot \
    python3-certbot-nginx \
    git \
    curl \
    ufw

echo ""
echo "[3/7] Creating application user..."
if ! id "$APP_USER" &>/dev/null; then
    useradd --system --create-home --shell /bin/bash $APP_USER
    echo "User $APP_USER created"
else
    echo "User $APP_USER already exists"
fi

echo ""
echo "[4/7] Creating application directory..."
mkdir -p $APP_DIR
mkdir -p $APP_DIR/logs

echo ""
echo "[5/7] Copying application files..."
# Copy all files from current directory to app directory
cp -r ../app $APP_DIR/
cp ../requirements.txt $APP_DIR/
cp ../.env.example $APP_DIR/.env.example

# Set permissions
chown -R $APP_USER:$APP_USER $APP_DIR
chmod 755 $APP_DIR

echo ""
echo "[6/7] Setting up Python virtual environment..."
cd $APP_DIR
sudo -u $APP_USER python${PYTHON_VERSION} -m venv venv
sudo -u $APP_USER $APP_DIR/venv/bin/pip install --upgrade pip
sudo -u $APP_USER $APP_DIR/venv/bin/pip install -r requirements.txt

echo ""
echo "[7/7] Creating systemd service..."
cat > /etc/systemd/system/nomercy-backend.service << 'EOF'
[Unit]
Description=NoMercy Backend API
After=network.target

[Service]
Type=exec
User=nomercy
Group=nomercy
WorkingDirectory=/opt/nomercy-backend
Environment="PATH=/opt/nomercy-backend/venv/bin"
Environment="PYTHONPATH=/opt/nomercy-backend"
ExecStart=/opt/nomercy-backend/venv/bin/gunicorn app.main:app -w 4 -k uvicorn.workers.UvicornWorker -b 127.0.0.1:8000
Restart=always
RestartSec=5

# Security hardening
NoNewPrivileges=yes
PrivateTmp=yes
ProtectSystem=strict
ReadWritePaths=/opt/nomercy-backend/logs

[Install]
WantedBy=multi-user.target
EOF

# Reload systemd
systemctl daemon-reload

echo ""
echo "=============================================="
echo "Installation complete!"
echo "=============================================="
echo ""
echo "Next steps:"
echo ""
echo "1. Configure your API key:"
echo "   sudo cp $APP_DIR/.env.example $APP_DIR/.env"
echo "   sudo nano $APP_DIR/.env"
echo "   (Set GEMINI_API_KEY=your_key_here)"
echo ""
echo "2. Start the service:"
echo "   sudo systemctl start nomercy-backend"
echo "   sudo systemctl enable nomercy-backend"
echo ""
echo "3. Check status:"
echo "   sudo systemctl status nomercy-backend"
echo ""
echo "4. Configure Nginx (run configure_nginx.sh):"
echo "   sudo bash configure_nginx.sh your-domain.com"
echo ""
echo "5. Test the API:"
echo "   curl http://localhost:8000/health"
echo ""
