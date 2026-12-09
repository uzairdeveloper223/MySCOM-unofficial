# Website

Static landing page for MySCOM. Plain HTML, CSS and a small JavaScript file —
no build step, no frameworks, no analytics.

Published at <https://uzairdeveloper223.github.io/MySCOM-unofficial/> from the
`gh-pages` branch.

## Layout

```
site/
  index.html      the page
  styles.css      all styling, including breakpoints
  main.js         gallery switching, header shadow, footer year
  assets/
    icon.png      launcher icon
    shots/*.webp  app screenshots (1080×2304 each)
```

## Local preview

```bash
cd site
python3 -m http.server 8099
# open http://127.0.0.1:8099
```

## Publishing

The deployed branch contains exactly the contents of this folder. To refresh it
after editing:

```bash
git push origin "$(git subtree split --prefix site main):gh-pages" --force
```

Or, if you prefer an empty-history branch:

```bash
git worktree add /tmp/pages site
cd /tmp/pages
git switch --orphan gh-pages
git add -A && git commit -m "site: publish landing page"
git push origin gh-pages --force
```

## Refreshing the screenshots

Capture each tab on a device, then crop the status bar and convert:

```bash
for screen in home packages history tools settings; do
  adb shell am start -n dev.uzair.myscom/.MainActivity --es destination "$screen"
  sleep 3
  adb exec-out screencap -p > "/tmp/$screen.png"
done

python3 - <<'PY'
from PIL import Image
for name in ("home", "packages", "history", "tools", "settings"):
    image = Image.open(f"/tmp/{name}.png").convert("RGB")
    image = image.crop((0, 96, image.width, image.height))
    image.save(f"site/assets/shots/{name}.webp", "WEBP", quality=90, method=6)
PY
```
