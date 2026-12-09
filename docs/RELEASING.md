# Releasing

Releases are built by `.github/workflows/release.yml` when a `v*` tag is pushed.

## Signing key

The APK must always be signed with the same key, otherwise Android refuses to
install an update over the previous version ("package appears to be invalid" or
`INSTALL_FAILED_UPDATE_INCOMPATIBLE`).

The key lives outside this repository:

| File | Purpose |
|---|---|
| `~/keystores/myscom-release.jks` | the release keystore |
| `~/keystores/myscom-release.properties` | store/key passwords and alias |

**Back both files up somewhere safe.** Without them you cannot ship an update
that installs over an existing one; users would have to uninstall first. If the
key leaks, move to a new application id — do not reuse it.

Certificate SHA-256:
`41:21:5C:CD:59:45:58:3A:33:09:D5:C7:2B:63:4D:1C:A4:D2:09:65:D1:62:6B:AC:0F:4A:A7:28:A5:1B:A7:E1`

### Repository secrets

Four secrets are set on the repository and read by the workflow:

| Secret | Value |
|---|---|
| `KEYSTORE_BASE64` | `base64 -w0 myscom-release.jks` |
| `KEYSTORE_PASSWORD` | the keystore password |
| `KEY_ALIAS` | `myscom` |
| `KEY_PASSWORD` | the key password |

Set or rotate them with the GitHub CLI, piping the value in so it never lands in
shell history:

```bash
export GH_TOKEN=$(gh auth token)
REPO=uzairdeveloper223/MySCOM-unofficial

base64 -w0 ~/keystores/myscom-release.jks \
  | gh secret set KEYSTORE_BASE64 --repo "$REPO"

gh secret set KEYSTORE_PASSWORD --repo "$REPO" \
  < <(grep '^storePassword=' ~/keystores/myscom-release.properties | cut -d= -f2-)

gh secret set KEY_PASSWORD --repo "$REPO" \
  < <(grep '^keyPassword=' ~/keystores/myscom-release.properties | cut -d= -f2-)

printf 'myscom' | gh secret set KEY_ALIAS --repo "$REPO"
```

With `KEYSTORE_BASE64` present the workflow builds `assembleRelease` and
publishes a `signed` APK. Without it, it falls back to `assembleDebug` and marks
the release `debug-preview` — that build is fine for a fresh install but is not
what you want to hand out.

## Version numbers

`versionName` comes from the tag (`v1.2.3` becomes `1.2.3`). `versionCode` is
derived from it as `major * 10000 + minor * 100 + patch`, so `1.0.0` is `10000`
and `1.0.1` is `10001`. Do not go back to the workflow run number: it restarts
at 1 and the in-app updater would see every release as older than the installed
app.

## Cutting a release

```bash
git tag -a v1.0.1 -m "MySCOM 1.0.1"     # write real notes in the tag body
git push origin v1.0.1
```

The workflow publishes the APK, its `.sha256` and `latest.json`, and marks it the
latest release. `updates/latest.json` in the repo is the fallback the in-app
updater reads if the release asset is unreachable, so bump it in the same commit
as the version.

Verify what shipped:

```bash
gh release view v1.0.1
curl -sL .../releases/download/v1.0.1/latest.json
apksigner verify --print-certs MySCOM-1.0.1.apk
```

`apksigner` should print `CN=Uzair Mughal, OU=MySCOM` and the fingerprint above.
A `CN=Android Debug` signer means the secrets were missing.
