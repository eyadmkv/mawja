"""Download the station logos the Explore mockup uses, from the app's own directory.

The artwork belongs to the stations, not to this repo, so it is not committed. Run this before
rendering the Explore screens:

    python3 fetch_station_art.py && google-chrome --headless=new --window-size=412,915 \
        --force-device-scale-factor=2 --screenshot=screen4.png screen4.html

A station the directory has no logo for keeps no file here, which is the point: the mockup then
draws the app's own fallback mark, exactly as StationArtwork does at runtime.
"""
import json
import os
import urllib.parse
import urllib.request

UA = 'Mawja/0.4 (mockups)'
BASE = 'https://de1.api.radio-browser.info/json'

# the stations the Explore screens list, in the order they appear
STATIONS = [
    ('Nogoum FM', 'station_nogoum.png'),
    ('إذاعة القرآن الكريم من القاهرة', 'station_quran.jpg'),
    ('OM Kalthom', 'station_omkalthom.jpg'),
    ('Arab Mix Drama', 'station_drama.png'),
    ('Radio 9090 90.9', 'station_9090.png'),
    ('Radio Aswat', 'station_aswat.png'),
    ('sham fm', 'station_sham.png'),
]


def get(url):
    req = urllib.request.Request(url, headers={'User-Agent': UA})
    with urllib.request.urlopen(req, timeout=60) as r:
        return r.read()


def find(name):
    query = urllib.parse.quote(name)
    rows = json.loads(get(BASE + '/stations/search?name=%s&hidebroken=true&limit=10' % query))
    exact = [r for r in rows if r['name'].strip() == name and r.get('favicon')]
    return (exact or [r for r in rows if r.get('favicon')] or [None])[0]


def main():
    os.makedirs('art', exist_ok=True)
    for name, filename in STATIONS:
        station = find(name)
        if station is None:
            print('%-32s no logo, the mockup draws the fallback mark' % name)
            continue
        try:
            blob = get(station['favicon'])
        except Exception as error:
            print('%-32s logo failed (%s), fallback mark' % (name, error.__class__.__name__))
            continue
        path = os.path.join('art', filename)
        with open(path, 'wb') as out:
            out.write(blob)
        print('%-32s %s  %d bytes' % (name, path, len(blob)))


if __name__ == '__main__':
    main()
