# Network and firewall rules

## What the school exposes

The containers sit on the internal network 10.0.3.0/24 behind the school's Proxmox host. The only way in from outside is the port forwards on `vamk.net` set up by the teacher:

| Container | Internal IP | SSH from outside | Port 80 from outside |
|---|---|---|---|
| LXC 1 Nginx | 10.0.3.125 | vamk.net:23025 | vamk.net:33025 |
| LXC 2 API | 10.0.3.126 | vamk.net:23026 | vamk.net:33026 |
| LXC 3 MariaDB | 10.0.3.127 | vamk.net:23027 | vamk.net:33027 |

Because port 80 of every container is forwarded, anything listening on port 80 of LXC 2 or LXC 3 is public. In our design only LXC 1 should answer there, so Apache (from the LAMP template) is disabled on LXC 2 and LXC 3, and phpMyAdmin is not reachable from outside.

## Rules inside the containers

Each layer accepts traffic only from the layer in front of it.

| Container | Allowed in | From | Enforced by |
|---|---|---|---|
| LXC 1 Nginx | 80 (HTTPS) | anyone | school port forward vamk.net:33025 |
| LXC 2 API | 8080 | LXC 1 (10.0.3.125) only | nftables, `infra/firewall/lxc2-api.nft` |
| LXC 3 MariaDB | 3306 | LXC 2 (10.0.3.126) only | container firewall (database owner) |
| all | 22 (SSH) | via the school forward | not restricted |

### LXC 2 rule

`infra/firewall/lxc2-api.nft` adds its own nftables table and touches only port 8080, so SSH and other traffic are unaffected:

- traffic from the container itself (`lo`) is allowed, for health checks
- port 8080 from 10.0.3.125 (Nginx) is allowed
- port 8080 from anywhere else is dropped and counted

Apply it with `bash infra/scripts/firewall-lxc2.sh` on LXC 2. The script also stores the rule in `/etc/nftables.d/` and enables the `nftables` service, so it survives a reboot, and disables the template's Apache.

Inspect it: `nft list table inet companybrain` (the counter shows how many packets were dropped).

## Verifying

| Test | Run on | Expected |
|---|---|---|
| `curl -sk https://localhost:80/api/health` | LXC 1 | `200` |
| `https://vamk.net:33025/api/health` in a browser | laptop | JSON, no certificate warning once trusted |
| `http://vamk.net:33026/` and `http://vamk.net:33027/` | laptop | no answer (nothing on port 80) |
| `curl -s http://10.0.3.126:8080/api/health` | LXC 1 | `200` |
| `curl -s --max-time 3 http://10.0.3.126:8080/api/health` | LXC 3 | times out |
| `bash -c "echo > /dev/tcp/10.0.3.127/3306"` | LXC 2 | succeeds |
| `bash -c "echo > /dev/tcp/10.0.3.127/3306"` | LXC 1 | fails |

`infra/scripts/check-stack.sh` runs the scenario and the database check from LXC 1.

## Test results

| Date | Test | Result |
|---|---|---|
| | | |
