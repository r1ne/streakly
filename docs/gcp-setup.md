# Google Cloud set-up (done by you, not the agent)

These steps involve billing, accounts and permissions, so do them yourself.
Steps 1–5 unblock **F04**, steps 6–8 unblock **F11**, step 9 unblocks **F12**.
Everything else (F01–F03, F05–F10) runs locally, so the agent can keep working while this is pending.

Set these once in your shell (pick your own project ID and a region near you):

```bash
export PROJECT_ID=streakly-<something-unique>
export REGION=europe-west1
```

## 1. Create an account and billing

1. Sign in at https://console.cloud.google.com with a Google account.
2. Set up a billing account (Billing → Create account). New accounts usually get free-trial credit; check the current offer on the sign-up page.
3. **Set a budget alert right away:** Billing → Budgets & alerts → Create budget, e.g. a small monthly amount with alerts at 50%, 90%, 100%. This is your safety net if something is left running.

## 2. Install and sign in to the gcloud CLI

Install the Google Cloud CLI (https://cloud.google.com/sdk/docs/install), then:

```bash
gcloud auth login
gcloud auth application-default login
```

## 3. Create the project and link billing

```bash
gcloud projects create "$PROJECT_ID"
gcloud config set project "$PROJECT_ID"
gcloud billing accounts list                     # copy the ACCOUNT_ID
gcloud billing projects link "$PROJECT_ID" --billing-account=<ACCOUNT_ID>
gcloud config set run/region "$REGION"
```

## 4. Enable the APIs

```bash
gcloud services enable \
  run.googleapis.com \
  artifactregistry.googleapis.com \
  cloudbuild.googleapis.com \
  sqladmin.googleapis.com \
  secretmanager.googleapis.com \
  iamcredentials.googleapis.com
```

## 5. Artifact Registry repo and Docker auth

```bash
gcloud artifacts repositories create streakly \
  --repository-format=docker --location="$REGION"
gcloud auth configure-docker "$REGION-docker.pkg.dev"
```

Images will be pushed as `$REGION-docker.pkg.dev/$PROJECT_ID/streakly/streakly-api` and `.../streakly-web`.

You are now ready for **F04**. Tell Claude Code to start it; it will ask before deploying.

---

## 6. Cloud SQL instance (needed for F11)

> Cloud SQL bills for as long as the instance exists, even when idle. Create it when you reach F11, not before. Stop it when you're not using it:
> `gcloud sql instances patch streakly-db --activation-policy=NEVER` (start again with `ALWAYS`).

```bash
gcloud sql instances create streakly-db \
  --database-version=POSTGRES_16 \
  --edition=enterprise \
  --tier=db-f1-micro \
  --region="$REGION" \
  --storage-size=10GB

gcloud sql databases create streakly --instance=streakly-db
gcloud sql users create streakly --instance=streakly-db --password='<choose-a-strong-password>'
```

If `db-f1-micro` is rejected for your region or version, list allowed tiers with
`gcloud sql tiers list` and pick the smallest shared-core one.

## 7. Store the database password in Secret Manager

```bash
printf '%s' '<the-same-password>' | gcloud secrets create db-password --data-file=-
```

The agent builds the JDBC URL itself in F11. It looks like this (not secret):
`jdbc:postgresql:///streakly?cloudSqlInstance=<connection-name>&socketFactory=com.google.cloud.sql.postgres.SocketFactory`
Get `<connection-name>` with `gcloud sql instances describe streakly-db --format='value(connectionName)'`.

## 8. Service accounts for Cloud Run

```bash
gcloud iam service-accounts create streakly-api
gcloud iam service-accounts create streakly-web
API_SA="streakly-api@$PROJECT_ID.iam.gserviceaccount.com"

gcloud projects add-iam-policy-binding "$PROJECT_ID" \
  --member="serviceAccount:$API_SA" --role=roles/cloudsql.client
gcloud secrets add-iam-policy-binding db-password \
  --member="serviceAccount:$API_SA" --role=roles/secretmanager.secretAccessor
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

Then add these as GitHub repository variables: `GCP_PROJECT_ID`, `GCP_REGION`,
`WIF_PROVIDER`, `WIF_SERVICE_ACCOUNT`.

---

## Cleaning up when you're done

```bash
gcloud projects delete "$PROJECT_ID"
```

This removes everything, including Cloud SQL, so nothing keeps billing.
