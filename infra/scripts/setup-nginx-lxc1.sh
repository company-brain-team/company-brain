#!/bin/bash
# Run as root on LXC 1 from the repository root:  bash infra/scripts/setup-nginx-lxc1.sh
# Replaces the template's Apache with Nginx, creates a self-signed certificate
# for vamk.net and enables the HTTPS proxy on port 80.
set -euo pipefail

LXC1_IP="10.0.3.125"
PUBLIC_NAME="vamk.net"

echo "This container's addresses (LXC 1 should be $LXC1_IP):"
hostname -I

# The LAMP template runs Apache on port 80; Nginx needs that port
if systemctl is-active --quiet apache2; then
    echo "Stopping and disabling Apache (it can be re-enabled with: systemctl enable --now apache2)"
    systemctl disable --now apache2
fi

apt-get update
apt-get install -y nginx openssl curl

# Self-signed certificate; the client checks the name it connects to (vamk.net)
mkdir -p /etc/nginx/ssl
if [ ! -f /etc/nginx/ssl/company-brain.crt ]; then
    openssl req -x509 -newkey rsa:2048 -nodes -days 365 \
        -keyout /etc/nginx/ssl/company-brain.key \
        -out /etc/nginx/ssl/company-brain.crt \
        -subj "/CN=$PUBLIC_NAME" \
        -addext "subjectAltName=DNS:$PUBLIC_NAME,IP:$LXC1_IP,DNS:localhost"
    chmod 600 /etc/nginx/ssl/company-brain.key
fi

# Install our site and turn off the default page
cp infra/nginx/company-brain.conf /etc/nginx/sites-available/company-brain.conf
ln -sf /etc/nginx/sites-available/company-brain.conf /etc/nginx/sites-enabled/company-brain.conf
rm -f /etc/nginx/sites-enabled/default

nginx -t
systemctl enable nginx
systemctl restart nginx

echo
echo "Test through the proxy:"
curl -sk "https://localhost:80/api/health" && echo
echo
echo "Copy this certificate to the Windows laptop and import it (see infra/README.md):"
echo "  /etc/nginx/ssl/company-brain.crt"
