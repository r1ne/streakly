# Deploy and rollback (Cloud Run)

Normally GitHub Actions deploys (see "CI/CD" below). The manual steps here are the fallback,
and the reference for what the pipeline does.
Prerequisite: steps 0–8 of `docs/gcp-setup.md` are done (Cloud SQL, the `db-password` secret,
the `streakly-api` / `streakly-web` service accounts) and Docker Desktop is running.

All commands are for **Windows PowerShell 5.1**. Run them from the repository root,
one block at a time. Every push and deploy changes a live, billable resource.

## 1. Variables

```powershell
$env:PROJECT_ID = [Environment]::GetEnvironmentVariable("PROJECT_ID", "User")
$env:REGION     = [Environment]::GetEnvironmentVariable("REGION", "User")
$ar  = "$($env:REGION)-docker.pkg.dev/$($env:PROJECT_ID)/streakly"
$sha = git rev-parse --short HEAD
git status --porcelain     # must print nothing, so the tag really describes the code
$apiSa = "streakly-api@$($env:PROJECT_ID).iam.gserviceaccount.com"
$webSa = "streakly-web@$($env:PROJECT_ID).iam.gserviceaccount.com"
```

## 2. Build and push (images tagged with the git SHA)

Cloud Run runs `linux/amd64`, so the platform is set explicitly.

```powershell
docker build --platform linux/amd64 -t "$ar/streakly-api:$sha" backend
docker build --platform linux/amd64 -t "$ar/streakly-web:$sha" frontend
docker push "$ar/streakly-api:$sha"
docker push "$ar/streakly-web:$sha"
```

## 3. Deploy the API first

`--cpu-boost` and 512Mi speed up JVM start-up. Scale to zero when idle, at most 2 instances.
`--allow-unauthenticated` makes the service public (see "Open points" below).

**Database.** The API reaches Cloud SQL through the Cloud SQL Java connector, which the JDBC
URL names (`socketFactory=...`). It runs as `streakly-api`, which has `roles/cloudsql.client`.
Flyway migrates the schema on start-up. The password is never on the command line or in a
plain env var: `--set-secrets` maps `SPRING_DATASOURCE_PASSWORD` to the `db-password` secret.

The URL and user go in through a small env-vars file. Passing the URL on the command line
doesn't work on Windows: `gcloud` is a `.cmd` file, and cmd.exe treats the `&` in the URL as
a command separator. `WriteAllText` writes UTF-8 without a BOM, which gcloud's YAML reader needs.

```powershell
$conn = gcloud sql instances describe streakly-db --format='value(connectionName)'
$apiEnv = Join-Path $env:TEMP "streakly-api-env.yaml"
[IO.File]::WriteAllText($apiEnv, @"
SPRING_DATASOURCE_URL: "jdbc:postgresql:///streakly?cloudSqlInstance=$conn&socketFactory=com.google.cloud.sql.postgres.SocketFactory"
SPRING_DATASOURCE_USERNAME: "streakly"
"@)
```

```powershell
$apiArgs = @(
  "run", "deploy", "streakly-api",
  "--image=$ar/streakly-api:$sha",
  "--region=$env:REGION",
  "--allow-unauthenticated",
  "--port=8080",
  "--memory=512Mi",
  "--cpu=1",
  "--cpu-boost",
  "--min-instances=0",
  "--max-instances=2",
  "--service-account=$apiSa",
  "--env-vars-file=$apiEnv",
  "--set-secrets=SPRING_DATASOURCE_PASSWORD=db-password:latest"
)
gcloud @apiArgs
```

## 4. Deploy the web app, pointed at the API

```powershell
$apiUrl = gcloud run services describe streakly-api --region=$env:REGION --format='value(status.url)'
$webArgs = @(
  "run", "deploy", "streakly-web",
  "--image=$ar/streakly-web:$sha",
  "--region=$env:REGION",
  "--allow-unauthenticated",
  "--port=3000",
  "--memory=512Mi",
  "--cpu=1",
  "--min-instances=0",
  "--max-instances=2",
  "--service-account=$webSa",
  "--set-env-vars=NUXT_API_BASE=$apiUrl"
)
gcloud @webArgs
```

## 5. Verify

```powershell
$webUrl = gcloud run services describe streakly-web --region=$env:REGION --format='value(status.url)'
curl.exe -fsS "$webUrl/api/health"                                 # {"components":{"db":{"status":"UP"},...},"status":"UP"}
(curl.exe -fsS "$webUrl/") -match 'Backend: up'                     # True
```

Check the API's start-up settings:

```powershell
$api = gcloud run services describe streakly-api --region=$env:REGION --format=json | Out-String | ConvertFrom-Json
$api.spec.template.metadata.annotations.'run.googleapis.com/startup-cpu-boost'   # true
$api.spec.template.spec.containers[0].resources.limits.memory                    # 512Mi
$api.spec.template.spec.containers[0].image                                      # ...:<sha>
$api.spec.template.spec.serviceAccountName                                       # streakly-api@...
$api.spec.template.spec.containers[0].env | Format-Table name, value, valueFrom   # password: valueFrom only, no value
```

End-to-end check against production (the test deletes the habit it creates):

```powershell
cd frontend; $env:BASE_URL = $webUrl; npx playwright test -g 'add a habit'; Remove-Item Env:BASE_URL; cd ..
```

## Rollback

Each deploy creates a new revision. List them, then send all traffic back to an older one:

```powershell
gcloud run revisions list --service=streakly-api --region=$env:REGION
gcloud run services update-traffic streakly-api --region=$env:REGION --to-revisions=<REVISION>=100
```

The same works for `streakly-web`. To return to "latest revision gets the traffic" after a
rollback, run `update-traffic` with `--to-latest`.

Rolling back code does **not** roll back the database. Flyway migrations only go forward, and an
older revision starts against the newer schema. Keep migrations backward-compatible (add
columns and tables; drop them only in a later release) so any recent revision can still run.

**Exception: accounts (F13).** Migration V2 deleted every habit that existed before accounts and
made `habits.account_id` required. An API revision from before F13 can't create habits against
that schema (its inserts have no `account_id`), so **don't roll the API back past F13**: fix
forward instead. Rolling back the web service alone is safe as long as the API stays on F13 or
later, though a pre-F13 web revision has no login page.

## Cloud SQL: stop and start

The Cloud Run services cost nothing while idle, but the Cloud SQL instance bills for as long as
it runs, used or not. Stop it when you're not using the app:

```powershell
gcloud sql instances patch streakly-db --activation-policy=NEVER    # stop
gcloud sql instances patch streakly-db --activation-policy=ALWAYS   # start again (a few minutes)
gcloud sql instances describe streakly-db --format='value(state)'  # RUNNABLE or STOPPED
```

While it's stopped you pay only for its storage, and the API's health shows the db `DOWN`, so
the app can't load habits. Data is kept. Start it again before using the app or deploying.

## Taking it down

Cloud Run with `--min-instances=0` costs nothing while idle, so leaving the services up is fine.
To remove them completely:

```powershell
gcloud run services delete streakly-web --region=$env:REGION
gcloud run services delete streakly-api --region=$env:REGION
```

Old images can be removed in the console (Artifact Registry → `streakly`) or with
`gcloud artifacts docker images delete "$ar/streakly-api:<sha>"`.

Deleting the database instance removes all habits for good. It's in "Cleaning up when you're done" in
`docs/gcp-setup.md`, and not something to run casually.

## CI/CD (GitHub Actions)

- **`.github/workflows/ci.yml`** runs on every pull request to `main`: the full `./init.sh`
  gate (backend, frontend, images, e2e) via `.github/actions/gate`. Branch protection on
  `main` requires its "init.sh gate" check, for admins too, so a red PR can't be merged and
  every change to `main` goes through a PR.
- **`.github/workflows/deploy.yml`** runs on every push to `main` (except commits that only
  touch `*.md`, `feature-list.json` or `.claude/`), one job in this order:
  1. the same gate, which builds `streakly-api:local` and `streakly-web:local`
  2. Google auth through Workload Identity Federation as `github-deployer@` (no key file;
     `docs/gcp-setup.md` step 9)
  3. tag those exact images with the full commit SHA and push them (never `:latest`)
  4. deploy the API, then the web app, with the flags in sections 3 and 4 above
  5. `scripts/smoke.sh <api-url> <web-url>`: API health and database UP, web `/api/health` UP,
     and "Backend: up" on the home page, retried for about two minutes; failure fails the run
- Runs: `gh run list --workflow deploy.yml` or the repo's Actions tab. The deployed SHA is the
  image tag: `gcloud run services describe streakly-api --region=$env:REGION --format='value(spec.template.spec.containers[0].image)'`.
- Run it again without a code change: `gh workflow run deploy.yml`. Roll back with
  `update-traffic` as above; the pipeline doesn't roll back by itself.

## Open points

- The API is public, like the web app. The web server reaches it server-to-server, so it
  could be made private later (`--no-allow-unauthenticated` plus an ID token in the proxy).

## Deploy log

| Date       | SHA     | streakly-api revision  | streakly-web revision  |
|------------|---------|------------------------|------------------------|
| 2026-12-11 | 7b45929 | streakly-api-00001-kn6 | streakly-web-00001-xw7 |
| 2026-12-11 | 96df386 | streakly-api-00002-z5l | streakly-web-00002-d6c |
| 2026-12-11 | 96df386 | streakly-api-00003-wrq (redeploy check, same image) | streakly-web-00002-d6c |
| 2026-12-11 | 5fc677b (deploy.yml run 48851336538) | streakly-api-00004-cq7 | streakly-web-00003-4fw |
