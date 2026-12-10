# Deploy and rollback (Cloud Run)

Manual deploy of both services from your machine. CI takes this over in F12.
Prerequisite: steps 0–5 of `docs/gcp-setup.md` are done and Docker Desktop is running.

All commands are for **Windows PowerShell 5.1**. Run them from the repository root,
one block at a time. Every push and deploy changes a live, billable resource.

## 1. Variables

```powershell
$env:PROJECT_ID = [Environment]::GetEnvironmentVariable("PROJECT_ID", "User")
$env:REGION     = [Environment]::GetEnvironmentVariable("REGION", "User")
$ar  = "$($env:REGION)-docker.pkg.dev/$($env:PROJECT_ID)/streakly"
$sha = git rev-parse --short HEAD
git status --porcelain     # must print nothing, so the tag really describes the code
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
  "--max-instances=2"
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
  "--set-env-vars=NUXT_API_BASE=$apiUrl"
)
gcloud @webArgs
```

## 5. Verify

```powershell
$webUrl = gcloud run services describe streakly-web --region=$env:REGION --format='value(status.url)'
curl.exe -fsS "$webUrl/api/health"                                 # {"groups":[...],"status":"UP"}
(curl.exe -fsS "$webUrl/") -match 'Backend: up'                     # True
```

Check the API's start-up settings:

```powershell
$api = gcloud run services describe streakly-api --region=$env:REGION --format=json | Out-String | ConvertFrom-Json
$api.spec.template.metadata.annotations.'run.googleapis.com/startup-cpu-boost'   # true
$api.spec.template.spec.containers[0].resources.limits.memory                    # 512Mi
$api.spec.template.spec.containers[0].image                                      # ...:<sha>
```

## Rollback

Each deploy creates a new revision. List them, then send all traffic back to an older one:

```powershell
gcloud run revisions list --service=streakly-api --region=$env:REGION
gcloud run services update-traffic streakly-api --region=$env:REGION --to-revisions=<REVISION>=100
```

The same works for `streakly-web`. To return to "latest revision gets the traffic" after a
rollback, run `update-traffic` with `--to-latest`.

## Taking it down

Cloud Run with `--min-instances=0` costs nothing while idle, so leaving the services up is fine.
To remove them completely:

```powershell
gcloud run services delete streakly-web --region=$env:REGION
gcloud run services delete streakly-api --region=$env:REGION
```

Old images can be removed in the console (Artifact Registry → `streakly`) or with
`gcloud artifacts docker images delete "$ar/streakly-api:<sha>"`.

## Open points

- The API is public, like the web app. The web server reaches it server-to-server, so it
  could be made private later (`--no-allow-unauthenticated` plus an ID token in the proxy).
- Both services run as the default compute service account until F11 switches to the
  `streakly-api` / `streakly-web` accounts from `docs/gcp-setup.md` step 8.

## Deploy log

| Date       | SHA     | streakly-api revision  | streakly-web revision  |
|------------|---------|------------------------|------------------------|
| 2026-12-11 | 7b45929 | streakly-api-00001-kn6 | streakly-web-00001-xw7 |
