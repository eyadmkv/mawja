import math
import os

# The app's own icon geometry, copied path for path from core/ui/src/main/res/drawable.
STAR_PATH = 'm 12 2 3 6.5 7 1 -5 5 1.5 7.5 -6.5 -3.5 -6.5 3.5 1.5 -7.5 L 2 9.5 l 7 -1 z'
# core/ui/src/main/res/drawable/ic_timer.xml, the icon the app already ships for the sleep timer
TIMER_PATHS = (
    'M12,3.5a8.5,8.5 0,1 0,0.001 0zM12,5.5a6.5,6.5 0,1 1,-0.001 0z',
    'M11.1,8h1.8v4.6l3.2,1.9 -0.9,1.5 -4.1,-2.4z',
    'M9,1.5h6v1.8h-6z',
)


# core/ui/src/main/res/drawable/ic_pause.xml
PAUSE = ('<path d="M6,3 h2 a1.5,1.5 0 0 1 1.5,1.5 v15 a1.5,1.5 0 0 1 -1.5,1.5 h-2 '
         'a1.5,1.5 0 0 1 -1.5,-1.5 v-15 a1.5,1.5 0 0 1 1.5,-1.5 Z"/>'
         '<path d="M16,3 h2 a1.5,1.5 0 0 1 1.5,1.5 v15 a1.5,1.5 0 0 1 -1.5,1.5 h-2 '
         'a1.5,1.5 0 0 1 -1.5,-1.5 v-15 a1.5,1.5 0 0 1 1.5,-1.5 Z"/>')


def star(filled, colour):
    """Subscribed and not subscribed differ by shape, not only by colour."""
    if filled:
        return ('<svg width="24" height="24" viewBox="0 0 24 24" fill="currentColor" '
                'style="color:%s"><path d="%s"/></svg>' % (colour, STAR_PATH))
    return ('<svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" '
            'stroke-width="2" stroke-linejoin="round" style="color:%s"><path d="%s"/></svg>'
            % (colour, STAR_PATH))


def skip(seconds, clockwise):
    """A circular arrow with the amount inside, in the app's line style.

    The glyph is not mirrored in RTL: the right-hand control goes back and its arrow curls
    anticlockwise, the left-hand one goes forward and curls clockwise, so the number and the
    direction always agree. Only the positions swap.
    """
    cx, cy, r = 12.0, 12.5, 7.6
    circ = 2 * math.pi * r
    gap_deg = 96.0
    dash = circ * (360 - gap_deg) / 360
    rotate = -(90 + gap_deg / 2)
    end_deg = -90 - gap_deg / 2 if not clockwise else -90 + gap_deg / 2
    a = math.radians(end_deg)
    px, py = cx + r * math.cos(a), cy + r * math.sin(a)
    tx, ty = (math.sin(a), -math.cos(a)) if clockwise else (-math.sin(a), math.cos(a))
    nx, ny = -ty, tx
    tip = (px + 3.4 * tx, py + 3.4 * ty)
    b1 = (px + 2.7 * nx, py + 2.7 * ny)
    b2 = (px - 2.7 * nx, py - 2.7 * ny)
    tri = 'M%.2f %.2f L%.2f %.2f L%.2f %.2f Z' % (tip[0], tip[1], b1[0], b1[1], b2[0], b2[1])
    return ('<svg width="34" height="34" viewBox="0 0 24 24" fill="none" stroke="currentColor" '
            'stroke-width="2" stroke-linecap="round">'
            '<circle cx="%.1f" cy="%.1f" r="%.1f" stroke-dasharray="%.2f %.2f" '
            'transform="rotate(%.1f %.1f %.1f)"/>'
            '<path d="%s" fill="currentColor" stroke="none"/></svg>'
            % (cx, cy, r, dash, circ - dash, rotate, cx, cy, tri))


ICONS = {
    'search': '<svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round"><circle cx="10" cy="10" r="6"/><path d="m 14.5 14.5 6 6"/></svg>',
    'back': '<svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round" style="transform:scaleX(-1)"><path d="M20 12 L4 12"/><path d="M10 6 L4 12 L10 18"/></svg>',
    'chevron': '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><path d="M5 9 L12 16 L19 9"/></svg>',
    'more': '<svg width="24" height="24" viewBox="0 0 24 24" fill="currentColor"><circle cx="12" cy="4.5" r="1.75"/><circle cx="12" cy="12" r="1.75"/><circle cx="12" cy="19.5" r="1.75"/></svg>',
    'play': '<svg width="20" height="20" viewBox="0 0 24 24" fill="currentColor"><path d="M 6.5 3 q -2 -1 -2 2 v 14 q 0 3 2.5 1.5 l 13.5 -8 q 2 -1 0 -2.5 z"/></svg>',
    'pause': '<svg width="20" height="20" viewBox="0 0 24 24" fill="currentColor">%s</svg>' % PAUSE,
    'pause_big': '<svg width="34" height="34" viewBox="0 0 24 24" fill="currentColor">%s</svg>' % PAUSE,
    'share': '<svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><circle cx="5" cy="12" r="2.5"/><circle cx="18.5" cy="4.5" r="2.5"/><circle cx="18.5" cy="19.5" r="2.5"/><path d="m 7.5 10.5 8.5 -4.5"/><path d="m 7.5 13.5 8.5 4.5"/></svg>',
    'check': '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><path d="M5,12.5 L10,17.5 L19,7"/></svg>',
    'timer': '<svg width="20" height="20" viewBox="0 0 24 24" fill="currentColor">%s</svg>' % ''.join(
        '<path d="%s"/>' % p for p in TIMER_PATHS
    ),
    # ic_home, ic_search_radio and ic_wave, path for path
    'home': '<svg width="24" height="24" viewBox="0 0 24 24" fill="currentColor"><path d="M 2.5 10.5 12 2.5 l 9.5 8 v 10.5 H 14.5 V 14 H 9.5 v 7 H 2.5 z"/></svg>',
    'explore': '<svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><path d="M3.5,9.5 a6,6 0 1 0 12,0 a6,6 0 1 0 -12,0 Z"/><path d="m 14 14 6 6 M 9.5 6 v 7 M 6 9.5 h 7"/></svg>',
    'wave': '<svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round"><path d="M 2 12.5 c 3 0 3 -7 6 -7 s 3 13 6 13 3 -10 6 -10 2.5 4 3 4"/></svg>',
    'heart': '<svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linejoin="round"><path d="M 12 21 3.5 12.5 C -1 6 6.5 1 12 7 17.5 1 25 6 20.5 12.5 z"/></svg>',
    'mic': '<svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><path d="M12,2 h0 a3.5,3.5 0 0 1 3.5,3.5 v6 a3.5,3.5 0 0 1 -3.5,3.5 h-0 a3.5,3.5 0 0 1 -3.5,-3.5 v-6 a3.5,3.5 0 0 1 3.5,-3.5 Z"/><path d="M 5 11 v 1.5 a 7 7 0 0 0 14 0 v -1.5 M 12 19.5 v 3 M 8.5 22.5 h 7"/></svg>',
    'replay15': skip(15, clockwise=False),
    'forward30': skip(30, clockwise=True),
    'status': '''<div class="icons">
      <svg width="13" height="13" viewBox="0 0 24 24" fill="currentColor"><rect x="2" y="15" width="3.5" height="6" rx="1"/><rect x="7.5" y="11" width="3.5" height="10" rx="1"/><rect x="13" y="7" width="3.5" height="14" rx="1"/><rect x="18.5" y="3" width="3.5" height="18" rx="1"/></svg>
      <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round"><path d="M2.5 8.5a14 14 0 0 1 19 0"/><path d="M6 12a9 9 0 0 1 12 0"/><path d="M9.5 15.5a4.5 4.5 0 0 1 5 0"/><circle cx="12" cy="19" r="1.2" fill="currentColor" stroke="none"/></svg>
      <svg width="22" height="12" viewBox="0 0 26 12" fill="none"><rect x="0.75" y="0.75" width="21" height="10.5" rx="2.5" stroke="currentColor" stroke-width="1.5"/><rect x="2.5" y="2.5" width="15" height="7" rx="1.5" fill="currentColor"/><path d="M23.5 4.2 v3.6" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"/></svg>
    </div>'''
}

SAVED = '#5E5791'
UNSAVED = '#47464F'

# The bottom bar as the podcast screens see it: Home, Favourites, Podcasts. Explore joins as a
# fourth item with its own screen, in gen_explore.py. Every glyph is one the app already draws.
TABS = [
    ('الرئيسية', 'home'),
    ('المفضلة', 'heart'),
    ('بودكاست', 'mic'),
]


def statusbar():
    return '<div class="statusbar">%s<div>9:41</div></div>' % ICONS['status']


def navbar(tabs=TABS, selected='mic'):
    items = []
    for label, icon in tabs:
        on = icon == selected
        items.append('''
      <div class="navitem">
        <div class="navpill%s">%s</div>
        <div class="navlabel%s">%s</div>
      </div>''' % (' on' if on else '', ICONS[icon], ' on' if on else '', label))
    return '\n  <div class="nav">%s\n  </div>' % ''.join(items)


def wave(n=18):
    heights = [6, 11, 8, 14, 5, 10, 13, 7, 12, 4, 9, 14, 6, 11, 8, 13, 5, 10]
    return '<div class="wave">%s</div>' % ''.join(
        '<span style="height:%dpx"></span>' % heights[i % len(heights)] for i in range(n))


def bar(title, art, playing=True):
    glyph = ICONS['pause'] if playing else ICONS['play']
    cls = 'play' if playing else 'play idle'
    return '''
  <div class="bar-wrap">
    <div class="bar">
      <img class="art" src="%s" alt="">
      <div class="texts">
        <div class="t">%s</div>
        %s
      </div>
      <div class="%s">%s</div>
    </div>
  </div>''' % (art, title, wave(), cls, glyph)


SHOWS = [
    ('الدحيح', 'Global Digital Media', 'art/show0.jpg', True),
    ('فنجان مع عبدالرحمن أبومالح', 'ثمانية', 'art/show1.jpg', True),
    ('بودكاست أبجورة', 'أبجورة', 'art/show2.jpg', False),
    ('جناية', 'Mics مايكس', 'art/show3.jpg', False),
    ('ألف ليلة وليلة', 'Sowt Media | صوت', 'art/show6.jpg', False),
    ('دوباميكافين', 'DUPAMICAFFEINE', 'art/show4.jpg', False),
    ('نور - السيرة النبوية', 'Mustafa Hosny', 'art/noorelsiraelna.jpg', False),
]


def row(name, sub, art, saved):
    return '''
    <div class="row">
      <img class="art" src="%s" alt="">
      <div class="texts">
        <div class="name">%s</div>
        <div class="sub">%s</div>
      </div>
      <div class="icon-btn">%s</div>
      <div class="icon-btn" style="color:%s; margin-left:-8px">%s</div>
    </div>''' % (art, name, sub, star(saved, SAVED if saved else UNSAVED), UNSAVED, ICONS['more'])


screen1 = '''<!DOCTYPE html>
<html lang="ar" dir="rtl"><head><meta charset="utf-8"><link rel="stylesheet" href="style.css"><title>Mawja podcasts</title></head>
<body><div class="screen">
  %s

  <div class="header">
    <div class="title">بودكاست</div>
    <div class="spacer"></div>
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
</div></body></html>''' % (statusbar(), ICONS['search'], ICONS['chevron'],
                            ''.join(row(*s) for s in SHOWS), bar('الدحيح', 'art/show0.jpg', True),
                            navbar())

EPISODES = [
    ('لماذا تخلّى علماء الإسلام عن عروبتهم', '5 أبريل · 2:13:05', 'eq'),
    ('لماذا خلق العباسيون فتنة خلق القرآن', '1 مارس · 1:52:10', 'play'),
    ('كيف نجعل القرآن أسلوب حياة', '18 فبراير · 2:09:59', 'play'),
    ('اعرف كيف تخسر وزنك ومتى تكمم', '15 فبراير · 2:44:29', 'play'),
    ('التاريخ الظالم لبدو مصر', '8 فبراير · 1:56:58', 'play'),
]


def ep_row(title, meta, control):
    if control == 'eq':
        inner = '<div class="eq"><span style="height:7px"></span><span style="height:15px"></span><span style="height:11px"></span></div>'
        style = 'background:transparent'
    else:
        inner = ICONS['play']
        style = ''
    return '''
    <div class="ep">
      <div class="texts">
        <div class="t">%s</div>
        <div class="meta">%s</div>
      </div>
      <div class="control" style="%s">%s</div>
    </div>''' % (title, meta, style, inner)


screen2 = '''<!DOCTYPE html>
<html lang="ar" dir="rtl"><head><meta charset="utf-8"><link rel="stylesheet" href="style.css"><title>Mawja show</title></head>
<body><div class="screen">
  %s

  <div class="header">
    <div class="icon-btn">%s</div>
    <div class="spacer"></div>
    <div class="icon-btn" style="color:#47464F">%s</div>
  </div>

  <div class="hero">
    <img class="art" src="art/finjan.jpg" alt="">
    <div class="texts">
      <div class="name">فنجان مع عبدالرحمن أبومالح</div>
      <div class="sub">ثمانية</div>
      <div class="count">364 حلقة</div>
    </div>
  </div>

  <div class="actions">
    <div class="tonal">%s متابَع</div>
  </div>

  <div class="section">
    <div class="label">الحلقات</div>
    <div class="sort">الأحدث أولًا %s</div>
  </div>

  <div class="eps">%s
  </div>
%s
%s
</div></body></html>''' % (statusbar(), ICONS['back'], ICONS['share'], ICONS['check'],
                            ICONS['chevron'], ''.join(ep_row(*e) for e in EPISODES),
                            bar('لماذا تخلّى علماء الإسلام عن عروبتهم', 'art/finjan.jpg', True),
                            navbar())

# The seek state is one consistent story: 42:10 played of a 2:13:05 episode (7985 s), so 1:30:55
# remains and the handle sits at 31.7% of the track, measured from the start, which in RTL is the
# right-hand edge.
ELAPSED = '42:10'
REMAINING = '-1:30:55'
PROGRESS = 31.7
# The sleep timer is running, so its control shows the time left instead of the moon.
SLEEP_LEFT = '29:14'

screen3 = '''<!DOCTYPE html>
<html lang="ar" dir="rtl"><head><meta charset="utf-8"><link rel="stylesheet" href="style.css"><title>Mawja episode</title></head>
<body><div class="screen">
  %s

  <div class="header">
    <div class="icon-btn">%s</div>
    <div class="spacer"></div>
    <div class="icon-btn" style="color:#47464F">%s</div>
  </div>

  <img class="np-art" src="art/finjan.jpg" alt="">
  <div class="np-show">فنجان مع عبدالرحمن أبومالح</div>
  <div class="np-title">لماذا تخلّى علماء الإسلام عن عروبتهم</div>

  <div class="slider">
    <div class="track"></div>
    <div class="fill" style="width:%.1f%%"></div>
    <div class="thumb" style="right:%.1f%%"></div>
  </div>
  <div class="times"><div>%s</div><div><span dir="ltr">%s</span></div></div>

  <div class="controls">
    <div class="skip">%s<div class="n">15</div></div>
    <div class="play big">%s</div>
    <div class="skip">%s<div class="n">30</div></div>
  </div>

  <div class="secondary">
    <div class="speed"><span dir="ltr">1.25×</span></div>
    <div class="sleep on"><span dir="ltr">%s</span></div>
    <div class="round" style="color:#5E5791">%s</div>
    <div class="round">%s</div>
  </div>
</div></body></html>''' % (statusbar(), ICONS['chevron'], ICONS['share'], PROGRESS, PROGRESS,
                            ELAPSED, REMAINING, ICONS['replay15'], ICONS['pause_big'],
                            ICONS['forward30'], SLEEP_LEFT, star(True, SAVED), ICONS['share'])

HERE = os.path.dirname(os.path.abspath(__file__))


def main():
    for name, html in (('screen1.html', screen1), ('screen2.html', screen2), ('screen3.html', screen3)):
        with open(os.path.join(HERE, name), 'w', encoding='utf-8') as out:
            out.write(html)
    print('written: screen1.html screen2.html screen3.html')


if __name__ == '__main__':
    main()
