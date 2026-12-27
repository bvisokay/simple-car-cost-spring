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

## First install

1. **Get the code**
   ```sh
   git clone <repository> /opt/simple-car-cost && cd /opt/simple-car-cost
   ```
2. **Create the database.** Pick two passwords made only of letters and digits. This creates the roles, database and schemas:
   ```sh
   cp deploy/postgres/init.sql /tmp/scc-init.sql && chmod 644 /tmp/scc-init.sql   # so the postgres user can read it
   sudo -u postgres psql -v ON_ERROR_STOP=1 -v cost_password=... -v insights_password=... -f /tmp/scc-init.sql
   ```
   PostgreSQL must accept password logins on `127.0.0.1`. Check that `pg_hba.conf` has a `host ... 127.0.0.1/32 scram-sha-256` line.
3. **Create the signing key.** The containers run as user 10001 and must be able to read it:
   ```sh
   sudo mkdir -p /etc/simple-car-cost
   sudo openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out /etc/simple-car-cost/jwt.pem
   sudo chown 10001 /etc/simple-car-cost/jwt.pem && sudo chmod 400 /etc/simple-car-cost/jwt.pem
   ```
4. **Configure.** Choose two free ports (`ss -ltn` lists the used ones):
   ```sh
   cp deploy/.env.example deploy/.env && chmod 600 deploy/.env
   git rev-parse --short HEAD      # use this as TAG
   ```
5. **Build and start**
   ```sh
   docker compose -f deploy/compose.yaml up -d --build
   curl http://127.0.0.1:<COST_PORT>/actuator/health        # {"status":"UP"...}
   curl http://127.0.0.1:<INSIGHTS_PORT>/actuator/health
   ```
6. **Publish the website files**
   ```sh
   TAG=$(git rev-parse --short HEAD)
   sudo mkdir -p /var/www/simplecarcost/releases
   docker build --target dist --output /tmp/scc-$TAG frontend
   sudo cp -r /tmp/scc-$TAG /var/www/simplecarcost/releases/$TAG
   sudo ln -sfn /var/www/simplecarcost/releases/$TAG /var/www/simplecarcost/current
   ```
7. **Nginx.** Copy `deploy/nginx/simplecarcost.conf` to `/etc/nginx/conf.d/` and replace `COST_PORT` and `INSIGHTS_PORT`.
   For another domain, change `server_name`; nothing else depends on it.
   ```sh
   sudo nginx -t && sudo systemctl reload nginx
   sudo certbot --nginx -d simplecarcost.brandonvisokay.com
   ```
   HTTPS is required: browsers do not keep the sign-in cookie over plain HTTP.

If Nginx answers 502 while the health checks work, SELinux may be blocking Nginx from connecting to local ports.

## Update

```sh
sudo -u postgres pg_dump -Fc simplecarcost > ~/simplecarcost-$(date +%F).dump
git pull
```

Set the new `TAG` in `deploy/.env`, then repeat steps 5 and 6. Keep the previous images and release folder for rollback.

## Roll back

1. Set `TAG` in `deploy/.env` to the previous version, then:
   ```sh
   docker compose -f deploy/compose.yaml up -d --no-build
   sudo ln -sfn /var/www/simplecarcost/releases/<previous> /var/www/simplecarcost/current
   ```
2. Database changes are not undone by this. If the update added a migration that the old version cannot use, stop the
   services and restore the dump. This loses everything saved since the dump was made:
   ```sh
   docker compose -f deploy/compose.yaml down
   sudo -u postgres pg_restore --clean --if-exists -d simplecarcost < ~/simplecarcost-<date>.dump
   ```

## Remove

```sh
docker compose -f deploy/compose.yaml --profile activity down
```

Then delete the Nginx file and reload Nginx. The database, signing key and `/var/www/simplecarcost` stay until you delete them.

## Turning on the activity log

Set `ACTIVITY_ENABLED=true` in `deploy/.env`, then run `docker compose -f deploy/compose.yaml --profile activity up -d`.
Kafka used about 360 MB in development.

## Without Docker

The services are ordinary jar files, so they can also run directly on the server with only a Java 25 runtime:
build with `./mvnw package`, copy the jar, and run it from a systemd unit with the same environment variables as in
`compose.yaml`. That saves Docker's overhead, but you then maintain Java on the server and write the units yourself.
