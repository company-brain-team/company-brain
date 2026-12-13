# Infrastructure

Company Brain runs in three Proxmox LXC containers on the school server. They share the internal network 10.0.3.0/24; the outside world reaches them only through the teacher's port forwards on `vamk.net`.

```
Desktop client --HTTPS--> vamk.net:33025 --> LXC 1 Nginx :80 --HTTP--> LXC 2 API :8080 --SQL--> LXC 3 MariaDB :3306
                                             10.0.3.125                10.0.3.126              10.0.3.127
```

| Container | SSH | Runs | Config in this repo |
|---|---|---|---|
| LXC 1 | `ssh root@vamk.net -p 23025` | Nginx reverse proxy, TLS | `infra/nginx/company-brain.conf`, `infra/scripts/setup-nginx-lxc1.sh` |
| LXC 2 | `ssh root@vamk.net -p 23026` | Spring Boot API (systemd) | `backend/deploy/company-brain-api.service`, `infra/scripts/deploy-backend-lxc2.sh` |
| LXC 3 | `ssh root@vamk.net -p 23027` | MariaDB 11.8, nightly backup | `database/`, `scripts/backup.sh` |

Only port 80 of each container is forwarded, so Nginx serves **HTTPS on port 80**. The client address is `https://vamk.net:33025/`.

Passwords are never stored in this repository.

Firewall rules and tests: `infra/firewall.md`.

## 1. Deploy the API to LXC 2

Build the jar on a laptop with Docker (no Java or Maven needed):

```powershell
docker run --rm -v "${PWD}\backend:/app" -w /app maven:3.9-eclipse-temurin-21 mvn -q -DskipTests package
scp -P 23026 backend\target\company-brain-api.jar root@vamk.net:/tmp/
```

On LXC 2, from a clone of this repository:

```bash
bash infra/scripts/deploy-backend-lxc2.sh /tmp/company-brain-api.jar
```

The first run asks for the `backend_user` password and stores it in `/etc/company-brain/api.env` (root only, not in git).

## 2. Set up Nginx on LXC 1

```bash
bash infra/scripts/setup-nginx-lxc1.sh
```

This disables the template's Apache, which also listens on port 80.

## 3. Trust the certificate on the Windows laptop

The certificate is self-signed, so Windows (and the WPF client) must be told to trust it.

```powershell
scp -P 23025 root@vamk.net:/etc/nginx/ssl/company-brain.crt .
```

Run `certmgr.msc` → *Trusted Root Certification Authorities* → *Certificates* → right-click → *All Tasks* → *Import* → choose `company-brain.crt`.

Open `https://vamk.net:33025/api/health` in Edge: no warning means it worked.

## 4. Point the client at the server

In `CompanyBrain/CompanyBrain/Services/ApiService.cs` change `BaseAddress` from `http://localhost:8090/` to `https://vamk.net:33025/`.

## 5. Check everything

On LXC 1:

```bash
bash infra/scripts/check-stack.sh
```

Then run the LT-1042 scenario in the desktop client.

## Updating the API later

Build and copy the jar again (step 1) and rerun `deploy-backend-lxc2.sh`. The password file is kept.
