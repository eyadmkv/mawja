ICONS = {
    'search': '<svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round"><circle cx="10" cy="10" r="6"/><path d="m 14.5 14.5 6 6"/></svg>',
    'back': '<svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round" style="transform:scaleX(-1)"><path d="M20 12 L4 12"/><path d="M10 6 L4 12 L10 18"/></svg>',
    'chevron': '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><path d="M5 9 L12 16 L19 9"/></svg>',
    'star': '<svg width="24" height="24" viewBox="0 0 24 24" fill="currentColor"><path d="m 12 2 3 6.5 7 1 -5 5 1.5 7.5 -6.5 -3.5 -6.5 3.5 1.5 -7.5 L 2 9.5 l 7 -1 z"/></svg>',
    'more': '<svg width="24" height="24" viewBox="0 0 24 24" fill="currentColor"><circle cx="12" cy="4.5" r="1.75"/><circle cx="12" cy="12" r="1.75"/><circle cx="12" cy="19.5" r="1.75"/></svg>',
    'play': '<svg width="20" height="20" viewBox="0 0 24 24" fill="currentColor"><path d="M 6.5 3 q -2 -1 -2 2 v 14 q 0 3 2.5 1.5 l 13.5 -8 q 2 -1 0 -2.5 z"/></svg>',
    'play_big': '<svg width="34" height="34" viewBox="0 0 24 24" fill="currentColor"><path d="M 6.5 3 q -2 -1 -2 2 v 14 q 0 3 2.5 1.5 l 13.5 -8 q 2 -1 0 -2.5 z"/></svg>',
    'pause': '<svg width="20" height="20" viewBox="0 0 24 24" fill="currentColor"><rect x="4.5" y="3" width="5" height="18" rx="1.5"/><rect x="14.5" y="3" width="5" height="18" rx="1.5"/></svg>',
    'pause_big': '<svg width="34" height="34" viewBox="0 0 24 24" fill="currentColor"><rect x="4.5" y="3" width="5" height="18" rx="1.5"/><rect x="14.5" y="3" width="5" height="18" rx="1.5"/></svg>',
    'share': '<svg width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><circle cx="5" cy="12" r="2.5"/><circle cx="18.5" cy="4.5" r="2.5"/><circle cx="18.5" cy="19.5" r="2.5"/><path d="m 7.5 10.5 8.5 -4.5"/><path d="m 7.5 13.5 8.5 4.5"/></svg>',
    'check': '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><path d="M4 12.5 9.5 18 20 6.5"/></svg>',
    'plus': '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round"><path d="M12 4.5 V19.5"/><path d="M4.5 12 H19.5"/></svg>',
    'replay15': '<svg width="34" height="34" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><circle cx="12" cy="12.5" r="7.6" stroke-dasharray="36.4 11.4" transform="rotate(-105 12 12.5)"/><path d="M10.2 2.4 L13.8 2.4 L12 5.8 Z" fill="currentColor" stroke="none"/></svg>',
    'forward30': '<svg style="transform:scaleX(-1)" width="34" height="34" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><circle cx="12" cy="12.5" r="7.6" stroke-dasharray="36.4 11.4" transform="rotate(-105 12 12.5)"/><path d="M10.2 2.4 L13.8 2.4 L12 5.8 Z" fill="currentColor" stroke="none"/></svg>',
    'status': '''<div class="icons">
      <svg width="13" height="13" viewBox="0 0 24 24" fill="currentColor"><rect x="2" y="15" width="3.5" height="6" rx="1"/><rect x="7.5" y="11" width="3.5" height="10" rx="1"/><rect x="13" y="7" width="3.5" height="14" rx="1"/><rect x="18.5" y="3" width="3.5" height="18" rx="1"/></svg>
      <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round"><path d="M2.5 8.5a14 14 0 0 1 19 0"/><path d="M6 12a9 9 0 0 1 12 0"/><path d="M9.5 15.5a4.5 4.5 0 0 1 5 0"/><circle cx="12" cy="19" r="1.2" fill="currentColor" stroke="none"/></svg>
      <svg width="22" height="12" viewBox="0 0 26 12" fill="none"><rect x="0.75" y="0.75" width="21" height="10.5" rx="2.5" stroke="currentColor" stroke-width="1.5"/><rect x="2.5" y="2.5" width="15" height="7" rx="1.5" fill="currentColor"/><path d="M23.5 4.2 v3.6" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"/></svg>
    </div>'''
}


def statusbar():
    return '<div class="statusbar">%s<div>9:41</div></div>' % ICONS['status']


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
    ('Men Only للرجال فقط', 'طارق سكيك، منذر الهريني', 'art/show5.jpg', False),
]


def row(name, sub, art, saved):
    star = ICONS['star'].replace('fill="currentColor"', 'fill="currentColor" style="color:%s"' % ('#5E5791' if saved else '#47464F'))
    return '''
    <div class="row">
      <img class="art" src="%s" alt="">
      <div class="texts">
        <div class="name">%s</div>
        <div class="sub">%s</div>
      </div>
      <div class="icon-btn" style="color:%s">%s</div>
      <div class="icon-btn" style="color:#47464F; margin-left:-8px">%s</div>
    </div>''' % (art, name, sub, '#5E5791' if saved else '#47464F', star, ICONS['more'])


screen1 = '''<!DOCTYPE html>
<html lang="ar" dir="rtl"><head><meta charset="utf-8"><link rel="stylesheet" href="style.css"><title>Mawja podcasts</title></head>
<body><div class="screen">
  %s

  <div class="header">
    <div class="icon-btn">%s</div>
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
</div></body></html>''' % (statusbar(), ICONS['back'], ICONS['search'], ICONS['chevron'],
                            ''.join(row(*s) for s in SHOWS), bar('الدحيح', 'art/show0.jpg', True))

EPISODES = [
    ('لماذا تخلّى علماء الإسلام عن عروبتهم', '5 أبريل · 2:13:05', 'eq'),
    ('لماذا خلق العباسيون فتنة خلق القرآن', '1 مارس · 1:52:10', 'play'),
    ('كيف نجعل القرآن أسلوب حياة', '18 فبراير · 2:09:59', 'play'),
    ('اعرف كيف تخسر وزنك ومتى تكمم', '15 فبراير · 2:44:29', 'play'),
    ('التاريخ الظالم لبدو مصر', '8 فبراير · 1:56:58', 'play'),
    ('نهاية العالم الذي نعرفه', '1 فبراير · 2:21:57', 'play'),
    ('سياسي صعيدي في الغرب', '4 يناير · 2:31:21', 'play'),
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
</div></body></html>''' % (statusbar(), ICONS['back'], ICONS['share'], ICONS['check'],
                            ICONS['chevron'], ''.join(ep_row(*e) for e in EPISODES),
                            bar('لماذا تخلّى علماء الإسلام عن عروبتهم', 'art/finjan.jpg', True))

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
    <div class="fill"></div>
    <div class="thumb"></div>
  </div>
  <div class="times"><div>12:40</div><div><span dir="ltr">-2:00:25</span></div></div>

  <div class="controls">
    <div class="skip">%s<div class="n">15</div></div>
    <div class="play big">%s</div>
    <div class="skip">%s<div class="n">30</div></div>
  </div>

  <div class="secondary">
    <div class="speed"><span dir="ltr">1.25×</span></div>
    <div class="round" style="color:#5E5791">%s</div>
    <div class="round">%s</div>
  </div>
</div></body></html>''' % (statusbar(), ICONS['chevron'], ICONS['share'], ICONS['replay15'],
                            ICONS['pause_big'], ICONS['forward30'], ICONS['star'], ICONS['share'])

open('./screen1.html', 'w').write(screen1)
open('./screen2.html', 'w').write(screen2)
open('./screen3.html', 'w').write(screen3)
print('written')
