# Data Sources

## Stations: Radio Browser
Free, open, community-run. Docs: https://api.radio-browser.info/

Client rules:
1. Resolve `all.api.radio-browser.info`, shuffle servers, fail over.
2. Send `User-Agent: Radio/<version>`.
3. When playback starts, call `/json/url/{stationuuid}`.

| Use | Endpoint |
|---|---|
| Top in country | `/json/stations/bycountrycodeexact/{code}?order=clickcount&reverse=true&hidebroken=true` |
| Search | `/json/stations/search?name=&tag=&language=&hidebroken=true&limit=50` |
| Filters | `/json/countries`, `/json/languages`, `/json/tags` |

Store `stationuuid` as the ID. Missing logo → generated letter avatar.

## Podcasts (P2)
Apple iTunes Search API for discovery, RSS for episodes. No API key; read Apple’s terms and rate limits before building.
