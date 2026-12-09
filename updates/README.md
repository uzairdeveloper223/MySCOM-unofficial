# Update feed

The app looks for a `latest.json` in this order:

1. `https://github.com/uzairdeveloper223/MySCOM-unofficial/releases/latest/download/latest.json`
2. `https://raw.githubusercontent.com/uzairdeveloper223/MySCOM-unofficial/main/updates/latest.json`
3. `https://api.github.com/repos/uzairdeveloper223/MySCOM-unofficial/releases/latest`

The first URL is a release asset. It follows the newest published release, so it
stays correct without a commit. The copy in this folder is a fallback and should
match the current release.

## Fields

| Field | Type | Notes |
|---|---|---|
| `versionName` | string | Shown in the dialog |
| `versionCode` | int | Compared with `BuildConfig.VERSION_CODE` |
| `apkUrl` | string | Direct APK asset URL |
| `releaseUrl` | string | Release page for the notes link |
| `notes` | string | Short text, cut to 1200 characters in the app |
| `publishedAt` | string | ISO 8601 |
| `mandatory` | bool | Reserved for a blocking update |
| `sha256` | string or null | Shown in a later build |
| `channel` | string | `signed`, `debug-preview` or `source` |

`versionCode` decides everything. It has to keep increasing. The release
workflow sets it from the GitHub run number and uploads a new `latest.json` with
each release.

An update only means "open the APK URL". Android shows the install prompt. The
app does not download or install silently.
