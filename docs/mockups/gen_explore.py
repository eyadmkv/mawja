"""The Explore screen, drawn from the same design system as the podcast mockups.

Two frames: the screen itself, and the station sheet a long press opens. The bar here carries four
items because this mockup is the fourth tab arriving with its own screen; the podcast screens ship
with three until then.

    python3 fetch_station_art.py && python3 gen_explore.py
    google-chrome --headless=new --window-size=412,915 --force-device-scale-factor=2 \
        --screenshot=screen4.png screen4.html
    google-chrome --headless=new --window-size=412,915 --force-device-scale-factor=2 \
        --screenshot=screen5.png screen5.html
"""
import os

from gen_mockups import ICONS, bar, statusbar, navbar

HERE = os.path.dirname(os.path.abspath(__file__))

# Home, Explore, Favourites, Podcasts: the bar once Explore has a screen to open.
TABS_EXPLORE = [
    ('الرئيسية', 'home'),
    ('استكشف', 'explore'),
    ('المفضلة', 'heart'),
    ('بودكاست', 'mic'),
]

# Real rows from the directory, in the order it returns them for Arabic-language stations sorted by
# click count. A station with no usable logo keeps None, and the row draws the app's own fallback
# mark; OM Kalthom's artwork is wider than 1.25, so it is letterboxed the way StationArtwork does it.
STATIONS = [
    ('Nogoum FM', 'MP3 · 128 kbps · EG', 'art/station_nogoum.png', False, False),
    ('إذاعة القرآن الكريم من القاهرة', 'MP3 · EG', None, False, False),
    ('OM Kalthom', 'MP3 · 128 kbps · EG', 'art/station_omkalthom.jpg', True, True),
    ('Arab Mix Drama', 'MP3 · 128 kbps · EG', 'art/station_drama.png', False, False),
    ('Radio Nasaem راديو نسائم', 'MP3 · 96 kbps · SY', 'art/station_nasaem.png', False, False),
    ('Radio Aswat', 'MP3 · 128 kbps · MA', 'art/station_aswat.png', False, False),
    ('Mosaique FM', 'MP3 · 90 kbps · TN', None, False, False),
    ('Radio Hits 88.2 Cairo', 'MP3 · 128 kbps · EG', None, True, False),
]


def art_tile(art, wordmark):
    if art is None:
        return '<div class="tile-fallback">%s</div>' % ICONS['wave']
    return '<img class="art%s" src="%s" alt="">' % (' wordmark' if wordmark else '', art)


def station_row(name, meta, art, saved, wordmark):
    """The station row's anatomy from StationListItem: artwork, name, what the directory knows, the
    star and the overflow. The star's shape carries the state, not its colour alone."""
    from gen_mockups import SAVED, UNSAVED, star

    return '''
    <div class="row">
      %s
      <div class="texts">
        <div class="name">%s</div>
        <div class="sub">%s</div>
      </div>
      <div class="icon-btn">%s</div>
      <div class="icon-btn" style="color:%s; margin-left:-8px">%s</div>
    </div>''' % (art_tile(art, wordmark), name, meta,
                 star(saved, SAVED if saved else UNSAVED), UNSAVED, ICONS['more'])


def picker_chip(label, value, on):
    return ('<div class="chip picker%s">%s: %s<div class="chev">%s</div></div>'
            % (' on' if on else '', label, value, ICONS['chevron']))


HEAD = '''<!DOCTYPE html>
<html lang="ar" dir="rtl"><head><meta charset="utf-8"><link rel="stylesheet" href="style.css"><title>Mawja explore</title></head>
<body><div class="screen">
  %s

  <div class="header">
    <div class="title">استكشف</div>
    <div class="spacer"></div>
    <div class="icon-btn" style="color:#47464F">%s</div>
  </div>

  <div class="chips">
    %s
    %s
    %s
  </div>

  <div class="section">
    <div class="label">المحطات</div>
    <div class="pill sm">الأكثر استماعًا %s</div>
  </div>

  <div class="list">%s
  </div>''' % (statusbar(), ICONS['search'],
              picker_chip('النوع', 'الكل', False),
              picker_chip('اللغة', 'العربية', True),
              picker_chip('البلد', 'الكل', False),
              ICONS['chevron'],
              ''.join(station_row(*s) for s in STATIONS))

BAR_AND_NAV = '%s\n%s' % (bar('الدحيح', 'art/show0.jpg', True), navbar(TABS_EXPLORE, 'explore'))
CLOSE = '\n</div></body></html>'

# The sheet a long press opens. Play, favourite and share are the three actions the app can already
# perform; report is a quiet row because the app has no report glyph yet.
SHEET = '''
  <div class="scrim"></div>
  <div class="sheet">
    <div class="handle"></div>
    <div class="sheet-head">
      <img class="art" src="art/station_nogoum.png" alt="">
      <div class="texts">
        <div class="name">Nogoum FM</div>
        <div class="meta">MP3 · 128 kbps · EG</div>
      </div>
    </div>
    <div class="action"><div class="ic">%s</div>تشغيل</div>
    <div class="action"><div class="ic">%s</div>أضف إلى المفضلة</div>
    <div class="action"><div class="ic">%s</div>مشاركة</div>
    <div class="divider"></div>
    <div class="action quiet">إبلاغ عن المحطة</div>
  </div>''' % (ICONS['play'], ICONS['heart'], ICONS['share'])


def main():
    screen4 = HEAD + '\n' + BAR_AND_NAV + CLOSE
    # the sheet is painted last, so the scrim dims the bar and the nav behind it
    screen5 = HEAD + '\n' + BAR_AND_NAV + SHEET + CLOSE
    for name, html in (('screen4.html', screen4), ('screen5.html', screen5)):
        with open(os.path.join(HERE, name), 'w', encoding='utf-8') as out:
            out.write(html)
    print('written: screen4.html screen5.html')


if __name__ == '__main__':
    main()
