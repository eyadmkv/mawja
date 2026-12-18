"""Every podcast screen in dark, drawn from the shipped Compose source.

The phone runs dark and these screens have never been seen on it. This renders them the way the
project has always rendered: the app's own tokens, its own icon paths, its own type scale and the
real artwork, laid out to match the Compose in feature/podcasts.

    python3 gen_dark.py
    for n in 1 2 3 4 5 6; do
      google-chrome --headless=old --window-size=412,915 --force-device-scale-factor=2 \
        --screenshot=dark$n.png screen-dark$n.html
    done
"""
import os

from gen_mockups import ICONS, SAVED, UNSAVED, SHOWS, bar, navbar, row, star, statusbar
from gen_player import dark, screen6, screen7

HERE = os.path.dirname(os.path.abspath(__file__))

# ic_download, path for path from core/ui/src/main/res/drawable/ic_download.xml
ICONS['download'] = (
    '<svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" '
    'stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round">'
    '<path d="M12 3.5 V15"/><path d="M7 10.5 L12 15.5 L17 10.5"/><path d="M4.5 19.5 H19.5"/></svg>'
)
ICONS['trash'] = (
    '<svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" '
    'stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round">'
    '<path d="M4 6.5 H20"/><path d="M9 6.5 V4 H15 V6.5"/>'
    '<path d="M6.5 6.5 L7.5 20 H16.5 L17.5 6.5"/></svg>'
)

DARK_EXTRA = '''
/* the download control: one fixed 48dp slot in every state, so a row never moves */
.dl { width: 48px; height: 48px; display: grid; place-items: center; flex: none; color: var(--on-surface-variant); }
.dl.done { color: var(--primary); }
.dl .ring { width: 20px; height: 20px; border-radius: 50%; border: 2.5px solid var(--outline-variant); border-top-color: var(--primary); }
/* the downloads list: one row per episode on the phone */
.dl-row { display: flex; align-items: center; gap: 12px; height: 70px; background: var(--surface-low); border-radius: 16px; padding: 0 4px 0 12px; margin-bottom: 4px; }
.dl-row .texts { flex: 1; min-width: 0; }
.dl-row .t { font-size: 16px; line-height: 26px; font-weight: 500; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.dl-row .meta { font-size: 14px; line-height: 22px; color: var(--on-surface-variant); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.total { font-size: 12px; line-height: 18px; color: var(--on-surface-variant); }
/* the subscribe pill clears the 48dp floor */
.tonal { height: 48px; border-radius: 24px; }
'''

PODCASTS = 'بودكاست'
SHOW = 'فنجان مع عبدالرحمن أبومالح'
PUBLISHER = 'ثمانية'

EPISODES = [
    ('لماذا تخلّى علماء الإسلام عن عروبتهم', '5 أبريل · 2:13:05', 'playing'),
    ('لماذا خلق العباسيون فتنة خلق القرآن', '1 مارس · 1:52:10', 'downloaded'),
    ('كيف نجعل القرآن أسلوب حياة', '18 فبراير · 2:09:59', 'downloading'),
    ('اعرف كيف تخسر وزنك ومتى تكمم', '15 فبراير · 2:44:29', 'idle'),
    ('التاريخ الظالم لبدو مصر', '8 فبراير · 1:56:58', 'idle'),
]


def download_control(state):
    if state == 'downloaded':
        return '<div class="dl done">%s</div>' % ICONS['check']
    if state == 'downloading':
        return '<div class="dl"><div class="ring"></div></div>'
    return '<div class="dl">%s</div>' % ICONS['download']


def dark_ep_row(title, meta, state):
    """The shipped row: container one step up, the playing row a step above that."""
    bg = 'var(--surface-high)' if state == 'playing' else 'var(--surface-low)'
    lead = ''
    if state == 'playing':
        lead = ('<div class="eq" style="margin-bottom:10px">'
                '<span style="height:7px"></span><span style="height:15px"></span>'
                '<span style="height:11px"></span></div>')
    return '''
    <div class="ep" style="background:%s; align-items:center">
      <div class="texts">
        <div class="t">%s</div>
        <div class="meta">%s</div>
      </div>
      %s%s
    </div>''' % (bg, title, meta, lead, download_control(state))


def head(title, transcript=False, downloads=False):
    """Back on the reading side, the screen's own name, and the one action it carries."""
    if downloads:
        return '''
  <div class="header">
    <div class="icon-btn">%s</div>
    <div class="title">%s</div>
    <div class="spacer"></div>
    <div class="total">3.4 MB</div>
  </div>''' % (ICONS['back'], title)
    if transcript:
        return '''
  <div class="header">
    <div class="icon-btn">%s</div>
    <div class="spacer"></div>
    <div class="icon-btn" style="color:#C9C5D0">%s</div>
  </div>''' % (ICONS['back'], ICONS['search'])
    return '''
  <div class="header">
    <div class="icon-btn">%s</div>
    <div class="spacer"></div>
    <div class="icon-btn" style="color:#C9C5D0">%s</div>
  </div>''' % (ICONS['back'], ICONS['share'])


# ---- 1. the browse screen ------------------------------------------------------------------
browse = '''<!DOCTYPE html>
<html lang="ar" dir="rtl"><head><meta charset="utf-8"><link rel="stylesheet" href="style.css"><link rel="stylesheet" href="style-dark.css"><style>%s</style><title>Mawja podcasts dark</title></head>
<body class="dark"><div class="screen">
  %s

  <div class="header">
    <div class="title">%s</div>
    <div class="spacer"></div>
    <div class="icon-btn" style="color:#C9C5D0">%s</div>
  </div>

  <div class="search">%s<div class="placeholder">ابحث عن بودكاست</div></div>

  <div class="chips">
    <div class="chip on">الأكثر استماعًا</div>
    <div class="chip">تعليم</div>
    <div class="chip">كوميديا</div>
    <div class="chip">أخبار</div>
    <div class="chip">مجتمع</div>
  </div>

  <div class="section">
    <div class="label">الأكثر استماعًا في مصر</div>
    <div class="pill">مصر %s</div>
  </div>

  <div class="list">%s
  </div>
%s
%s
</div></body></html>''' % (DARK_EXTRA, statusbar(), PODCASTS, ICONS['download'], ICONS['search'],
                            ICONS['chevron'], ''.join(row(*s) for s in SHOWS),
                            bar('الدحيح', 'art/show0.jpg', True), navbar())

# ---- 2. the show page ----------------------------------------------------------------------
show = '''<!DOCTYPE html>
<html lang="ar" dir="rtl"><head><meta charset="utf-8"><link rel="stylesheet" href="style.css"><link rel="stylesheet" href="style-dark.css"><style>%s</style><title>Mawja show dark</title></head>
<body class="dark"><div class="screen">
  %s
  %s

  <div class="hero">
    <img class="art" src="art/finjan.jpg" alt="">
    <div class="texts">
      <div class="name">%s</div>
      <div class="sub">%s</div>
      <div class="count">364 حلقة</div>
    </div>
  </div>

  <div class="actions">
    <div class="tonal">%s متابَع</div>
  </div>

  <div class="section">
    <div class="label">الحلقات</div>
  </div>

  <div class="eps">%s
  </div>
%s
%s
</div></body></html>''' % (DARK_EXTRA, statusbar(), head(None), SHOW, PUBLISHER, ICONS['check'],
                            ''.join(dark_ep_row(*e) for e in EPISODES),
                            bar('لماذا تخلّى علماء الإسلام عن عروبتهم', 'art/finjan.jpg', True),
                            navbar())

# ---- 5. the downloads list -----------------------------------------------------------------
DOWNLOADS = [
    ('لماذا خلق العباسيون فتنة خلق القرآن', 'فنجان مع عبدالرحمن أبومالح · 62.4 MB'),
    ('سيفار مدينة الجن بالجزائر', 'Mr Cairo عراب الجن · 48.1 MB'),
    ('الحلقة 42: الاقتصاد كما يحدث', 'الدحيح · 71.9 MB'),
]


def dl_row(title, meta):
    return '''
    <div class="dl-row">
      <div class="texts">
        <div class="t">%s</div>
        <div class="meta">%s</div>
      </div>
      <div class="dl">%s</div>
    </div>''' % (title, meta, ICONS['trash'])


downloads = '''<!DOCTYPE html>
<html lang="ar" dir="rtl"><head><meta charset="utf-8"><link rel="stylesheet" href="style.css"><link rel="stylesheet" href="style-dark.css"><style>%s</style><title>Mawja downloads dark</title></head>
<body class="dark"><div class="screen">
  %s
  %s

  <div class="list">%s
  </div>
%s
</div></body></html>''' % (DARK_EXTRA, statusbar(), head('التنزيلات', downloads=True),
                            ''.join(dl_row(*d) for d in DOWNLOADS), navbar())

# ---- 6. the episode sheet, over the show page ----------------------------------------------
def sheet_row(icon, label, accent=False):
    colour = 'style="color:var(--primary)"' if accent else ''
    return '''
    <div class="action" %s><div class="ic">%s</div><div>%s</div></div>''' % (colour, icon, label)


sheet = '''<!DOCTYPE html>
<html lang="ar" dir="rtl"><head><meta charset="utf-8"><link rel="stylesheet" href="style.css"><link rel="stylesheet" href="style-dark.css"><style>%s</style><title>Mawja episode sheet dark</title></head>
<body class="dark"><div class="screen">
  %s
  %s

  <div class="hero">
    <img class="art" src="art/finjan.jpg" alt="">
    <div class="texts">
      <div class="name">%s</div>
      <div class="sub">%s</div>
      <div class="count">364 حلقة</div>
    </div>
  </div>

  <div class="actions">
    <div class="tonal">%s متابَع</div>
  </div>

  <div class="section"><div class="label">الحلقات</div></div>

  <div class="eps">%s
  </div>

  <div class="scrim"></div>
  <div class="sheet">
    <div class="handle"></div>
    <div class="sheet-head">
      <img class="art" src="art/finjan.jpg" alt="">
      <div>
        <div class="name">لماذا خلق العباسيون فتنة خلق القرآن</div>
        <div class="meta">فنجان مع عبدالرحمن أبومالح</div>
      </div>
    </div>
    %s
    %s
    %s
  </div>
</div></body></html>''' % (
    DARK_EXTRA, statusbar(), head(None), SHOW, PUBLISHER, ICONS['check'],
    ''.join(dark_ep_row(*e) for e in EPISODES[:2]),
    sheet_row(ICONS['play'], 'تشغيل', accent=True),
    sheet_row(ICONS['download'], 'نزّل الحلقة'),
    sheet_row(ICONS['share'], 'شارك الحلقة'),
)


def main():
    # The player and the transcript already know how to draw themselves; they only need the dark
    # palette, so the same frames serve and no second copy of them can drift.
    for name, html in (
        ('screen-dark1.html', browse),
        ('screen-dark2.html', show),
        ('screen-dark3.html', dark(screen6)),
        ('screen-dark4.html', dark(screen7)),
        ('screen-dark5.html', downloads),
        ('screen-dark6.html', sheet),
    ):
        with open(os.path.join(HERE, name), 'w', encoding='utf-8') as out:
            out.write(html)
    print('written: screen-dark1..6.html')


if __name__ == '__main__':
    main()
