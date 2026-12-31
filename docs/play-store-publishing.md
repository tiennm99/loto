# Google Play Auto-Publish Setup

How to configure GitHub secrets so pushing a `v*.*.*` tag builds a signed
AAB/APK, attaches both to a GitHub Release, and uploads the AAB to the Play
Console **closed testing track** automatically. Driven by
[`.github/workflows/android-release.yml`](../.github/workflows/android-release.yml).

The listing texts, graphics, screenshots and promo video are in
[`store/`](../store). The workflow uploads only the app bundle, so everything
in `store/` is entered in Play Console by hand.

## Prerequisites (one-time, manual)

These cannot be automated:

1. Google Play Console account ($25 one-time) at [play.google.com/console](https://play.google.com/console/signup)
2. App entry created with package name `com.miti99.loto`
3. **First AAB uploaded manually** to the Internal Testing track via the Play
   Console UI — Google requires the first upload to be manual
4. Store listing completed from [`store/`](../store), and the App content
   forms (privacy policy URL, content rating, data safety and the others). The
   privacy policy is `/privacy` on the web app:
   `https://tiennm99.github.io/loto/privacy`

## Signing secrets (required for any release build)

| Secret | Description |
|--------|-------------|
| `KEYSTORE_BASE64` | Base64 of the PKCS12 keystore file |
| `KEYSTORE_PASSWORD` | Keystore password |
| `KEY_ALIAS` | Key alias (list aliases: `keytool -list -keystore your.p12`) |
| `KEY_PASSWORD` | Key password |

Encode the keystore:

```bash
# bash / Git Bash
base64 -w0 mitiapps.p12 | gh secret set KEYSTORE_BASE64 -R tiennm99/loto
```

```powershell
# PowerShell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("C:\path\to\mitiapps.p12")) |
  gh secret set KEYSTORE_BASE64 -R tiennm99/loto
```

Set the remaining three with `gh secret set <NAME> -R tiennm99/loto` (prompts
for the value interactively, keeping it out of shell history).

## Play Store auto-publish: the 5 steps

Do this **after** the first manual AAB upload has been accepted.

How the pieces fit: the service account lives in a Google Cloud project, but
its **authority to publish comes from Play Console, not from Cloud IAM**. The
GCP side only creates an identity and a key; the Play Console side grants the
actual publishing rights. That is why the service account needs **zero IAM
roles** in the Cloud project.

### Step 1 — Create a GCP project and enable the API

1. Open [console.cloud.google.com](https://console.cloud.google.com) and sign
   in with any Google account (it does **not** have to be the Play Console
   owner account).
2. Project picker (top bar) → **New Project** → name it e.g.
   `loto-play-publishing` → **Create**. Reusing an existing project is fine.
3. **APIs & Services → Library** → search **Google Play Android Developer
   API** → **Enable**.

Or with the `gcloud` CLI:

```bash
gcloud projects create loto-play-publishing
gcloud config set project loto-play-publishing
gcloud services enable androidpublisher.googleapis.com
```

### Step 2 — Create the service account (no IAM roles)

1. **IAM & Admin → Service Accounts → Create service account**.
2. Name: e.g. `play-publisher` (email becomes
   `play-publisher@loto-play-publishing.iam.gserviceaccount.com`).
3. **"Grant this service account access to project" — skip it.** Leave the
   role empty; publishing rights come from Play Console in Step 4. Granting
   Editor/Owner here is a common mistake that only widens the blast radius if
   the key leaks.
4. **"Grant users access to this service account" — skip it** too. **Done**.

```bash
gcloud iam service-accounts create play-publisher \
  --display-name "Play Store publisher (CI)"
```

### Step 3 — Let tags of this repo act as the service account

Workload Identity Federation gives a release run short-lived access, so there
is no key to store or leak. A pool and its provider can serve several repos;
the condition lets in only tags of repos of one owner, and the binding only
this repo. Find the ids with `gh api repos/OWNER/REPO --jq '.id, .owner.id'`.

```bash
P=your-gcp-project
SA=play-publisher@$P.iam.gserviceaccount.com
OWNER_ID=your-github-owner-id
REPO_ID=your-github-repo-id
gcloud services enable iam.googleapis.com iamcredentials.googleapis.com \
  sts.googleapis.com --project=$P
gcloud iam workload-identity-pools create github --project=$P --location=global
gcloud iam workload-identity-pools providers create-oidc github \
  --project=$P --location=global --workload-identity-pool=github \
  --issuer-uri=https://token.actions.githubusercontent.com \
  --attribute-mapping="google.subject=assertion.sub,attribute.repository_id=assertion.repository_id" \
  --attribute-condition="assertion.repository_owner_id == '$OWNER_ID' && assertion.ref_type == 'tag'"
N=$(gcloud projects describe $P --format='value(projectNumber)')
gcloud iam service-accounts add-iam-policy-binding $SA --project=$P \
  --role=roles/iam.workloadIdentityUser \
  --member="principalSet://iam.googleapis.com/projects/$N/locations/global/workloadIdentityPools/github/attribute.repository_id/$REPO_ID"
gcloud iam workload-identity-pools providers describe github --project=$P \
  --location=global --workload-identity-pool=github --format='value(name)'
```

The last command prints the name of the provider for Step 5. The email of the
service account is in `android-release.yml`.

### Step 4 — Add the service account to Play Console

Done in Play Console by the **account owner** (or an admin who can manage
users):

1. Copy the service-account **email** from Step 2.
2. [play.google.com/console](https://play.google.com/console) → **Users and
   permissions** → **Invite new users**.
3. Paste the service-account email. No invitation email is sent for service
   accounts — access activates as soon as you save.
4. Under **App permissions** tab → **Add app** → select **Lo To
   (`com.miti99.loto`)** — scope access to this one app instead of
   account-wide permissions.
5. Tick exactly these two permissions:
   - **View app information and download bulk reports (read-only)** — the
     API needs it to read the app's edit state
   - **Release apps to testing tracks** — enough for the workflow's
     `tracks: alpha` upload
   Leave everything else (production releases, store presence, financial
   data, user management) unchecked. If you later automate production rollout
   (`tracks: production`), come back and add **Release to production, exclude
   devices, and use Play App Signing**.
6. **Invite user → Send invite**.

Propagation is usually instant, but the very first API call can take up to
~24 h after the account's first-ever manual upload; if the workflow fails
with a 401/403 right after setup, wait and re-run before changing anything.

### Step 5 — Name the provider in the repo

Set the repository variable `PLAY_IDENTITY_PROVIDER` (it is not a secret):

```bash
gh variable set PLAY_IDENTITY_PROVIDER -R tiennm99/loto \
  --body projects/NUMBER/locations/global/workloadIdentityPools/github/providers/github
```

The workflow is gated on this variable: if it is missing, the Play upload
is skipped and the run still produces a GitHub Release. This means tags
work before Play setup is finished.

## Cutting a release

1. Bump **both** values in `android/app/build.gradle.kts` — Play rejects
   duplicate `versionCode`s (the release workflow also fails fast if the
   tag's `versionCode` is not higher than the previous release tag's):

   ```kotlin
   versionCode = 10         // must increase every release
   versionName = "0.3.0"    // should match the tag
   ```

2. Commit, push, tag:

   ```bash
   git add android/app/build.gradle.kts
   git commit -m "chore(android): bump version to 0.3.0 (versionCode 10)"
   git push origin main
   git tag v0.3.0
   git push origin v0.3.0
   ```

3. Watch and verify:

   ```bash
   gh run list -R tiennm99/loto --workflow android-release.yml --limit 1
   gh run watch <run-id> -R tiennm99/loto --exit-status
   gh release view v0.3.0 -R tiennm99/loto
   ```

The workflow sends no release notes to Play. Add them in Play Console from
`store/listing/<locale>/release-notes.txt` when preparing a release there.

Promotion beyond closed testing (open → production) stays manual in the Play
Console UI, or change `tracks:` in `android-release.yml` to automate further.

## Closed testing → production access

`com.miti99.loto` ships from a personal developer account created after
13 Nov 2023, so Play gates production behind a closed test. Organization
accounts and personal accounts older than that date are exempt.

The gate, verbatim from Play Console Help: **at least 12 testers opted in
to your closed test, continuously, for the 14 days preceding the
application.**

What counts:

- The [official page](https://support.google.com/googleplay/android-developer/answer/14151465)
  counts testers who are opted in to the closed test. An invitation alone is
  not an opt-in. The page sets no rule about installing the build or about
  emulators, but it does expect testers to use the app.
- The 14 days must be unbroken. A tester who opts out mid-window stops
  counting, and re-opting in restarts their 14-day clock. 12 is the floor,
  not a safe target. Recruit spares.
- Weak tester engagement is a reason Play gives for asking for more testing.
  The form asks whether testers used all features and how their
  usage compared to expected production behaviour, plus a summary of
  their feedback. Collect that feedback as the test runs; it is painful
  to reconstruct afterwards.

Review of the production application usually takes 7 days or less.

The first production release goes to every user in the chosen countries at
once. [Staged rollouts](https://support.google.com/googleplay/android-developer/answer/6346149)
work only for later updates.

**CI publishes straight to the closed test.** `android-release.yml`
uploads to `tracks: alpha`, so every tagged release reaches the testers
whose opt-ins count toward the 14-day window. This matters because
internal testing is a separate track that does **not** count toward the
requirement — only a closed test does.

An unknown track id fails the upload step with `Track(s) "..." could not
be found. Available tracks are: [...]` rather than publishing somewhere
unintended, so a typo here is loud, not silent.

## Troubleshooting

- **Play upload fails with duplicate versionCode** — `versionCode` in
  `android/app/build.gradle.kts` was not bumped before tagging (the
  workflow's guard step should have caught this before the build).
- **Play upload step skipped** — the variable `PLAY_IDENTITY_PROVIDER` is not
  set (check `gh variable list -R tiennm99/loto`), or was set after the run
  started.
- **Sign-in to Google Cloud fails** — the run was not started by a tag, or
  the repo id in the binding of Step 3 is not the one of this repo. A new
  pool or binding can take a few minutes to work.
- **Play upload fails with 401/403** — either the service account was not
  invited in Play Console (Step 4), the app was not added under its App
  permissions, or the Play Developer API access has not finished propagating
  (can take up to ~24 h after the first-ever manual upload). Verify the
  invite, wait, then re-run the job.
- **First upload rejected** — Google requires the very first AAB to be
  uploaded manually through the Play Console UI; the API can only publish
  after that.

**Never commit** `*.jks`, `*.keystore`, `*.p12`, service-account JSON, or `.env`.
