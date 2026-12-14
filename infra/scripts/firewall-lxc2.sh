#!/bin/bash
# Run as root on LXC 2 from the repository root:  bash infra/scripts/firewall-lxc2.sh
# Restricts the API port 8080 to LXC 1, makes the rule survive reboots,
# and turns off the template's Apache (port 80 of LXC 2 is public via vamk.net:33026).
set -euo pipefail

RULES_SRC="infra/firewall/lxc2-api.nft"
RULES_DST="/etc/nftables.d/companybrain.nft"

apt-get install -y nftables

# Load the rule now
nft -f "$RULES_SRC"

# Keep it after a reboot: Debian's nftables service reads /etc/nftables.conf
mkdir -p /etc/nftables.d
cp "$RULES_SRC" "$RULES_DST"
if ! grep -q 'include "/etc/nftables.d/\*.nft"' /etc/nftables.conf; then
    echo 'include "/etc/nftables.d/*.nft"' >> /etc/nftables.conf
fi
nft -c -f /etc/nftables.conf      # check the whole file before trusting it at boot
systemctl enable nftables

# The API is not served on port 80, so Apache there is only an open door
if systemctl is-active --quiet apache2; then
    echo "Stopping and disabling Apache (re-enable with: systemctl enable --now apache2)"
    systemctl disable --now apache2
fi

echo
echo "Active rule:"
nft list table inet companybrain
echo
echo "API from this container (must still work):"
curl -s --max-time 5 http://localhost:8080/api/health && echo
