# Forge Wallpaper

Versioned independently of the launcher. Current: **1.0.0** (`BuildConfig.WALLPAPER_VERSION`).

## 1.0.0

Share a Pinterest pin or any picture to Forge and set it as wallpaper.

- Appears in the system share sheet for a single `image/*` and for `text/plain` that contains a Pinterest pin link (including `pin.it` short links). If a share includes both a picture and a link, the picture is used when it can be read; otherwise the pin is fetched.
- Fetches only the one shared pin, only when shared. HTTPS only. Host is checked on every redirect against Pinterest's own domains (`pinterest.*`, `pin.it`, `pinimg.com`). Timeouts and size limits. If Pinterest blocks the request, the error is shown — no workaround.
- Uses the largest listed picture that belongs to that pin (falls back to `og:image`). Related pins on the page are ignored.
- Full-screen preview: drag to position, pinch to zoom, cover-fit so the picture never leaves empty edges. Home / Lock / Both (Both by default). One Set wallpaper button. A short note if the current crop will look soft; it can still be set.
- Home or Both writes Forge's cached wallpaper copy (same file Bing uses) so home light/dark text still works. Lock-only does not change that copy or home text colours.
