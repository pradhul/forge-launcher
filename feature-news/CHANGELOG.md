# Forge News

Versioned independently of the launcher. Current: **1.0.1** (`BuildConfig.NEWS_VERSION`).

## 1.0.1

Export `NewsEntry.SettingsPage` so launcher settings can open Sources & topics without the full News app.

## 1.0.0

Swipe-right News page: RSS/Atom feeds, topic chips, offline cache, and an in-app reader.

- **Feeds:** The Hindu, Indian Express, Times of India, Manorama (Google News `site:manoramaonline.com`; no first-party RSS), Mathrubhumi, Hacker News, The Verge. Defaults on: The Hindu, Indian Express, Manorama, Mathrubhumi, Hacker News.
- **Topics:** All / India / Kerala / Tech / MMA / Markets plus user keyword chips (Google News RSS search). Mute words hide matching stories.
- **Reader:** Device-side HTML extraction (headline, byline, paragraphs, subheads, images). Short/failed extracts open the original in a Custom Tab. Share sheet and “Open original”.
- **Cache:** Feed items and article bodies on disk. Refresh on open if older than 30 minutes, pull-to-refresh, WorkManager every ~2 hours on network.
