# Google Cloud set-up (done by you, not the agent)

These steps involve billing, accounts and permissions, so do them yourself.
Steps 1–5 unblock **F04**, steps 6–8 unblock **F11**, step 9 unblocks **F12**.
Everything else (F01–F03, F05–F10) runs locally, so the agent can keep working while this is pending.

All commands are for **Windows PowerShell 5.1** (the `powershell.exe` that ships with Windows).
They also work in PowerShell 7. Run them one block at a time.

## 0. Set your project ID and region

Pick your own project ID and a region near you. This sets them for the current window
and saves them for your user, so new terminals see them too:

```powershell
$env:PROJECT_ID = "streakly-<something-unique>"
$env:REGION = "europe-west1"
[Environment]::SetEnvironmentVariable("PROJECT_ID", $env:PROJECT_ID, "User")
[Environment]::SetEnvironmentVariable("REGION", $env:REGION, "User")
```

The agent's verification commands for F04 and F11 read `$REGION`. **Restart the Claude
desktop app** after this step so its sessions pick up the saved variables.

## 1. Create an account and billing

1. Sign in at https://console.cloud.google.com with a Google account.
2. Set up a billing account (Billing → Create account). New accounts usually get free-trial credit; check the current offer on the sign-up page.
3. **Set a budget alert right away:** Billing → Budgets & alerts → Create budget, e.g. a small monthly amount with alerts at 50%, 90%, 100%. This is your safety net if something is left running.

## 2. Install and sign in to the gcloud CLI

Install the Google Cloud CLI, either with the Windows installer from
https://cloud.google.com/sdk/docs/install or with winget:

```powershell
winget install --id Google.CloudSDK -e
```

Open a **new** PowerShell window so `gcloud` is on your PATH, then:

```powershell
gcloud auth login
gcloud auth application-default login
```

If PowerShell says *"running scripts is disabled on this system"*, it is blocking
`gcloud.ps1`. Either allow signed local scripts for your user:

```powershell
Set-ExecutionPolicy -Scope CurrentUser -ExecutionPolicy RemoteSigned
```

or type `gcloud.cmd` instead of `gcloud` in the commands below.

## 3. Create the project and link billing

```powershell
gcloud projects create $env:PROJECT_ID
gcloud config set project $env:PROJECT_ID
gcloud billing accounts list                     # copy the ACCOUNT_ID
gcloud billing projects link $env:PROJECT_ID --billing-account=<ACCOUNT_ID>
gcloud config set run/region $env:REGION
```

## 4. Enable the APIs

```powershell
$apis = @(
  "run.googleapis.com",
  "artifactregistry.googleapis.com",
  "cloudbuild.googleapis.com",
  "sqladmin.googleapis.com",
  "secretmanager.googleapis.com",
  "iamcredentials.googleapis.com"
)
gcloud services enable @apis
```

## 5. Artifact Registry repo and Docker auth

Docker Desktop must be running.

```powershell
gcloud artifacts repositories create streakly --repository-format=docker --location=$env:REGION
gcloud auth configure-docker "$($env:REGION)-docker.pkg.dev"
```

Images will be pushed as `<REGION>-docker.pkg.dev/<PROJECT_ID>/streakly/streakly-api` and `.../streakly-web`.

You are now ready for **F04**. Tell Claude Code to start it; it will ask before deploying.

---

## 6. Cloud SQL instance (needed for F11)

> Cloud SQL bills for as long as the instance exists, even when idle. Create it when you reach F11, not before. Stop it when you're not using it:
> `gcloud sql instances patch streakly-db --activation-policy=NEVER` (start again with `ALWAYS`).

Generate a random password. It's letters and digits only, so PowerShell's quoting
can't mangle it on the way to `gcloud`, and you never type it where it would land
in your command history:

```powershell
$bytes = New-Object byte[] 24
[Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
$dbPassword = [Convert]::ToBase64String($bytes) -replace '[+/=]', ''
```

Then create the instance, database and user (keep the same PowerShell window open
through step 7, so `$dbPassword` is still set):

```powershell
$sqlArgs = @(
  "sql", "instances", "create", "streakly-db",
  "--database-version=POSTGRES_16",
  "--edition=enterprise",
  "--tier=db-f1-micro",
  "--region=$env:REGION",
  "--storage-size=10GB"
)
gcloud @sqlArgs

gcloud sql databases create streakly --instance=streakly-db
gcloud sql users create streakly --instance=streakly-db --password=$dbPassword
```

If `db-f1-micro` is rejected for your region or version, list allowed tiers with
`gcloud sql tiers list` and pick the smallest shared-core one.

## 7. Store the database password in Secret Manager

Don't pipe the password into `gcloud`: Windows PowerShell 5.1 adds a line break to
piped text, which would become part of the secret. Write it to a temporary file
with no line break instead, then delete the file:

```powershell
$tmp = [IO.Path]::GetTempFileName()
[IO.File]::WriteAllText($tmp, $dbPassword)
gcloud secrets create db-password --data-file=$tmp
Remove-Item $tmp
```

Check that the stored value is exactly the password, with no trailing line break
(this should print `True`). It compares the raw bytes through a file, because
PowerShell strips line breaks from command output you capture directly:

```powershell
$check = [IO.Path]::GetTempFileName()
gcloud secrets versions access latest --secret=db-password --out-file=$check
[IO.File]::ReadAllText($check) -ceq $dbPassword
Remove-Item $check
```

If you ever need the password again: `gcloud secrets versions access latest --secret=db-password`.

The agent builds the JDBC URL itself in F11. It looks like this (not secret):
`jdbc:postgresql:///streakly?cloudSqlInstance=<connection-name>&socketFactory=com.google.cloud.sql.postgres.SocketFactory`
Get `<connection-name>` with:

```powershell
gcloud sql instances describe streakly-db --format='value(connectionName)'
```

## 8. Service accounts for Cloud Run

```powershell
gcloud iam service-accounts create streakly-api
gcloud iam service-accounts create streakly-web
$apiSa = "streakly-api@$($env:PROJECT_ID).iam.gserviceaccount.com"

gcloud projects add-iam-policy-binding $env:PROJECT_ID --member="serviceAccount:$apiSa" --role=roles/cloudsql.client
gcloud secrets add-iam-policy-binding db-password --member="serviceAccount:$apiSa" --role=roles/secretmanager.secretAccessor
```

`streakly-web` needs no roles; giving it its own account keeps it off the default compute account.

You are now ready for **F11**.

---

## 9. GitHub Actions auth with Workload Identity Federation (needed for F12)

This lets GitHub deploy without a stored key file. Follow Google's guide for
`google-github-actions/auth` ("Workload Identity Federation through a Service Account"),
restricting the provider to your repository. Grant the deploy service account:
`roles/run.admin`, `roles/artifactregistry.writer`, and `roles/iam.serviceAccountUser`
on the `streakly-api` and `streakly-web` service accounts.

The guide's commands are written for bash. In PowerShell, set variables as
`$env:NAME = "value"`, put each command on one line (or use a backtick `` ` `` as the
very last character to continue a line), and write `"$($env:NAME)"` wherever the
variable is followed by text, as in step 8.

Then add these as GitHub repository variables: `GCP_PROJECT_ID`, `GCP_REGION`,
`WIF_PROVIDER`, `WIF_SERVICE_ACCOUNT`.

---

## Cleaning up when you're done

```powershell
gcloud projects delete $env:PROJECT_ID
```

This removes everything, including Cloud SQL, so nothing keeps billing.
