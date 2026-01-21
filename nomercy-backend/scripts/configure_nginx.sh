#!/bin/bash
# ============================================================
# NoMercy Backend - Nginx Configuration Script
# ============================================================
# Run as root: sudo bash configure_nginx.sh your-domain.com
# ============================================================

set -e

if [ "$EUID" -ne 0 ]; then
    echo "Please run as root: sudo bash configure_nginx.sh your-domain.com"
    exit 1
fi

if [ -z "$1" ]; then
    echo "Usage: sudo bash configure_nginx.sh your-domain.com"
    echo "Example: sudo bash configure_nginx.sh api.nomercy.com"
    exit 1
fi

DOMAIN=$1

echo "=============================================="
echo "Configuring Nginx for: $DOMAIN"
echo "=============================================="

# Create Nginx configuration
cat > /etc/nginx/sites-available/nomercy-backend << EOF
server {
    listen 80;
    server_name $DOMAIN;

    # Max upload size for video files
    client_max_body_size 25M;

    # Timeouts for video processing
    proxy_read_timeout 180s;
    proxy_connect_timeout 60s;
    proxy_send_timeout 180s;

    location / {
        proxy_pass http://127.0.0.1:8000;
        proxy_http_version 1.1;
        proxy_set_header Host \$host;
        proxy_set_header X-Real-IP \$remote_addr;
        proxy_set_header X-Forwarded-For \$proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto \$scheme;

        # For video uploads
        proxy_request_buffering off;
    }

    # Health check endpoint
    location /health {
        proxy_pass http://127.0.0.1:8000/health;
        proxy_http_version 1.1;
        proxy_set_header Host \$host;
    }
}
EOF

# Enable site
ln -sf /etc/nginx/sites-available/nomercy-backend /etc/nginx/sites-enabled/

# Remove default site if exists
rm -f /etc/nginx/sites-enabled/default

# Test Nginx configuration
nginx -t

# Reload Nginx
systemctl reload nginx

echo ""
echo "Nginx configured successfully!"
echo ""
echo "Next steps:"
echo ""
echo "1. Point your domain's DNS A record to this server's IP"
echo ""
echo "2. Get SSL certificate (HTTPS):"
echo "   sudo certbot --nginx -d $DOMAIN"
echo ""
echo "3. Test your API:"
echo "   curl http://$DOMAIN/health"
echo ""
