"""Download the show artwork the mockups use, from Apple's Egyptian top chart.

The artwork belongs to the shows, not to this repo, so it is not committed. Run this before
rendering the mockups:

    python3 fetch_art.py && google-chrome --headless=new --window-size=412,915 \
        --force-device-scale-factor=2 --screenshot=screen1.png screen1.html
"""
import json
import os
import re
import urllib.request

UA = 'Mawja/0.3 (mockups)'
CHART = 'https://rss.applemarketingtools.com/api/v2/eg/podcasts/top/100/podcasts.json'

# the shows the mockups show, in the order the screens list them
SHOWS = [
    ('الدحيح', 'art/show0.jpg'),
    ('فنجان مع عبدالرحمن أبومالح', 'art/show1.jpg'),
    ('بودكاست أبجورة', 'art/show2.jpg'),
    ('جناية', 'art/show3.jpg'),
    ('1001 Nights', 'art/show6.jpg'),
    ('DUPAMICAFFEINE', 'art/show4.jpg'),
    ('Noor - ElSira ElNabwyah', 'art/noorelsiraelna.jpg'),
    ('Men Only', 'art/show5.jpg'),
]


def get(url):
    req = urllib.request.Request(url, headers={'User-Agent': UA})
    with urllib.request.urlopen(req, timeout=40) as r:
        return r.read()


def main():
    os.makedirs('art', exist_ok=True)
    chart = json.loads(get(CHART))['feed']['results']
    for name, path in SHOWS:
        match = next((r for r in chart if name in r['name']), None)
        if not match:
            print('not in the chart right now:', name)
            continue
        url = re.sub(r'\d+x\d+bb\.\w+$', '200x200bb.jpg', match['artworkUrl100'])
        with open(path, 'wb') as f:
            f.write(get(url))
        print('saved', path, 'from', match['name'])

    # فنجان's own artwork comes from its feed, the way the app will take it
    feed = get('https://files.hosting.thmanyah.com/podcasts/89/1713955813943-768/rss-feed.rss').decode('utf-8', 'replace')
    image = re.search(r'<itunes:image href="([^"]+)"', feed[:feed.find('<item')])
    if image:
        with open('art/finjan.jpg', 'wb') as f:
            f.write(get(image.group(1)))
        print('saved art/finjan.jpg from the feed')


if __name__ == '__main__':
    main()
