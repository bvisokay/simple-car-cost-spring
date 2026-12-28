# Production install

For a Rocky Linux 10 server that already runs Nginx, PostgreSQL 16 and Docker. Nothing here has been applied to a server.

| Part | Runs as |
|---|---|
| React build | Static files served by Nginx |
| `cost-service`, `insights-service` | Docker containers, listening on `127.0.0.1` only |
| PostgreSQL | The one already on the server |
| Kafka | Optional container, off by default |

**The server does not need Java, Maven or Node.** The images are built in Docker, which brings its own copies.
There is no systemd unit for the app: `restart: unless-stopped` brings the containers back after a reboot, as long as
Docker itself starts at boot (`systemctl enable docker`).

## Before you start

- Run everything as root (`sudo -i`), from `/opt/simple-car-cost` once it exists.
- The domain's DNS and HTTPS certificate must already work. `certbot certificates` lists the certificate paths.
- Only Nginx is public, on ports 80 and 443. It forwards `/api/`, because the website calls it from the visitor's browser.
- Anyone can register. This is intended. Per IP address, Nginx limits sign-in and registration to 30 requests a
  minute after a burst of 10, and the rest of the API to 10 a second after a burst of 40.

## First install

1. **Get the code.** If the repository is private, use a read-only deploy key. Do not put a token in the URL: git saves it.
   ```sh
   git clone <repository> /opt/simple-car-cost && cd /opt/simple-car-cost
   chmod 750 /opt/simple-car-cost
   ```
   Never use this folder as an Nginx `root`. It contains `.git` and the passwords in `deploy/.env`.
2. **Create the database.** This creates the roles, database and schemas, with random passwords that you replace next:
   ```sh
   sudo -u postgres psql -v ON_ERROR_STOP=1 -v cost_password=$(openssl rand -hex 24) \
     -v insights_password=$(openssl rand -hex 24) < deploy/postgres/init.sql
   ```
   Make two passwords with `openssl rand -hex 24` and keep them for step 4. Set them at psql's prompt, so that they
   stay out of the shell history:
   ```sh
   sudo -u postgres psql
   \password scc_cost
   \password scc_insights
   SHOW hba_file;
   SHOW listen_addresses;
   \q
   ```
   `listen_addresses` should be `localhost`, unless something else on the server needs more. Add these lines **above** the
   existing ones in the `hba_file`. They let the app reach its own database and none of the others on the server:
   ```
   host  simplecarcost  scc_cost,scc_insights  127.0.0.1/32  scram-sha-256
   host  all            scc_cost,scc_insights  all           reject
   local all            scc_cost,scc_insights                reject
   ```
   Then load the change:
   ```sh
   sudo -u postgres psql -c 'SELECT pg_reload_conf()'
   ```
3. **Create the signing key.** The containers run as user 10001 and must be able to read it:
   ```sh
   mkdir -p /etc/simple-car-cost
   openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out /etc/simple-car-cost/jwt.pem
   chown 10001 /etc/simple-car-cost/jwt.pem && chmod 400 /etc/simple-car-cost/jwt.pem
   ```
4. **Configure.** Fill in `deploy/.env` with the passwords from step 2 and two free ports (`ss -ltn` lists the used ones).
   Keep a copy of the passwords somewhere safe.
   ```sh
   cp deploy/.env.example deploy/.env && chmod 600 deploy/.env
   git rev-parse --short HEAD      # use this as TAG
   ```
5. **Build and start**
   ```sh
   docker compose -f deploy/compose.yml up -d --build
   curl http://127.0.0.1:<COST_PORT>/actuator/health        # {"status":"UP"...}
   curl http://127.0.0.1:<INSIGHTS_PORT>/actuator/health
   ```
   Each service is limited to 400 MB of memory in `compose.yml` and used about 190 MB in testing. `docker stats` shows current use.
6. **Publish the website files**
   ```sh
   RELEASE=/var/www/simplecarcost/releases/$(git rev-parse --short HEAD)
   mkdir -p "$RELEASE"
   docker build --target dist --output "$RELEASE" frontend && ln -sfn "$RELEASE" /var/www/simplecarcost/current
   ```
7. **Nginx.** Copy `deploy/nginx/simplecarcost.conf` to `/etc/nginx/conf.d/`, then edit the copy:
   - Replace `COST_PORT` and `INSIGHTS_PORT`. For another domain, replace the domain everywhere in the file.
   - Check that the two `ssl_certificate` paths match `certbot certificates`.
   - If the certificate's file in `/etc/letsencrypt/renewal/` has a `webroot_path`, put that folder in the
     `/.well-known/acme-challenge/` block. Otherwise renewal will fail.

   **Remove the domain's placeholder site** from the Nginx configuration. If both exist, Nginx may keep serving the placeholder.
   ```sh
   nginx -t                     # must not warn about a "conflicting server name"
   systemctl reload nginx
   certbot renew --dry-run      # the certificate must still renew without the placeholder site
   ```
   HTTPS is required: browsers do not keep the sign-in cookie over plain HTTP.

If Nginx answers 502 while the health checks work, SELinux may be blocking Nginx from connecting to local ports.
`setsebool -P httpd_can_network_connect 1` allows it, for every site on the server.

## Check what is public

```sh
ss -ltnp                     # PostgreSQL and both service ports: only on 127.0.0.1 or [::1]
firewall-cmd --list-all      # http, https, ssh, and nothing you do not recognize
nmap -Pn -p- <server IP>     # from another computer: only 22, 80 and 443, unless you run other public services
```

Ports published by Docker bypass the firewall. This app publishes none, but other containers on the server might.

## Update

The dump contains email addresses and password hashes, so only root may read it:

```sh
(umask 077; sudo -u postgres pg_dump -Fc simplecarcost > ~/simplecarcost-$(date +%F).dump)
git pull
```

Set the new `TAG` in `deploy/.env`, then repeat steps 5 and 6. Keep the previous images and release folder for rollback.

## Roll back

1. Set `TAG` in `deploy/.env` to the previous version.
2. **Only if the update added a migration that the old version cannot use**, restore the dump. This replaces the whole
   database and loses everything saved since the dump was made:
   ```sh
   docker compose -f deploy/compose.yml down
   sudo -u postgres pg_restore --clean --if-exists --create -d postgres < ~/simplecarcost-<date>.dump
   ```
3. Start the previous version:
   ```sh
   docker compose -f deploy/compose.yml up -d --no-build
   ln -sfn /var/www/simplecarcost/releases/<previous> /var/www/simplecarcost/current
   ```

## Remove

```sh
docker compose -f deploy/compose.yml --profile activity down
```

Then delete the Nginx file and reload Nginx. The database, signing key and `/var/www/simplecarcost` stay until you delete them.

## Turning on the activity log

Set `ACTIVITY_ENABLED=true` in `deploy/.env`, then run `docker compose -f deploy/compose.yml --profile activity up -d`.
Kafka used about 360 MB in development.

## Without Docker

The services are ordinary jar files, so they can also run directly on the server with only a Java 25 runtime:
build with `./mvnw package`, copy the jar, and run it from a systemd unit with the same environment variables as in
`compose.yml`. That saves Docker's overhead, but you then maintain Java on the server and write the units yourself.
