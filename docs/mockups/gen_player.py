"""The podcast episode player: Now Playing, Details and Transcript, and the transcript itself.

The transcript text is real. It is the publisher's own file for Mr Cairo عراب الجن, an Egyptian
show whose feed carries `podcast:transcript` pointing at a Spotify-hosted SRT with Arabic cues and
timings. Nothing here is invented, and nothing here needs a key or a service: the file is hosted by
the publisher and the app only downloads and renders it.

    python3 gen_player.py
    google-chrome --headless=old --window-size=412,915 --force-device-scale-factor=2 \
        --screenshot=screen6.png screen6.html
"""
import json
import os

from gen_mockups import ICONS, SAVED, UNSAVED, statusbar, star

# Two chevrons the app draws for the episode arrows, in the same line style as ic_chevron_down.
ICONS['chevron_right'] = (
    '<svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" '
    'stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round">'
    '<path d="M9 5 L16 12 L9 19"/></svg>'
)
ICONS['chevron_left'] = (
    '<svg width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" '
    'stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round">'
    '<path d="M15 5 L8 12 L15 19"/></svg>'
)

HERE = os.path.dirname(os.path.abspath(__file__))

SHOW = 'Mr Cairo عراب الجن'
EPISODE = 'سيفار مدينة الجن بالجزائر… ضابط دخل الفخ ومفيش طريق للخروج!'

# 42:10 into a 1:02:00 episode, the same story the seek bar tells.
ELAPSED = '42:10'
REMAINING = '-19:50'
PROGRESS = 68.0

# The cue the audio is inside when the screen is drawn: the sixth one, 00:00:38 in.
CURRENT = 5


def cues():
    path = '/tmp/tr/cues.json'
    if os.path.exists(path):
        with open(path, encoding='utf-8') as source:
            return json.load(source)
    # The render script is only ever run where the probe ran; without it the frame still draws.
    return []


def segmented(active):
    labels = [('الاستماع', 'listen'), ('التفاصيل', 'details'), ('النص', 'text')]
    return '<div class="segmented">%s</div>' % ''.join(
        '<div class="seg%s">%s</div>' % (' on' if key == active else '', label) for label, key in labels
    )


def position():
    """3 of 11, with the arrows that walk the show. Podcasts have an order; live radio does not."""
    return '''
  <div class="position">
    <div class="arrow">%s</div>
    <div class="count">3 من 11</div>
    <div class="arrow">%s</div>
  </div>''' % (ICONS['chevron_left'], ICONS['chevron_right'])


def group(speed='1.25×', sleep=None, saved=False, accent=None):
    """The app's ButtonGroup: one tonal pill holding the controls that are not transport."""
    items = ['<div class="item"><span dir="ltr">%s</span></div>' % speed]
    if sleep:
        items.append('<div class="item accent">%s<span dir="ltr">%s</span></div>' % (ICONS['timer'], sleep))
    else:
        items.append('<div class="item">%s</div>' % ICONS['timer'])
    saved_colour = accent or SAVED
    items.append('<div class="item" style="color:%s">%s</div>'
                 % (saved_colour if saved else UNSAVED, star(saved, saved_colour if saved else UNSAVED)))
    items.append('<div class="item">%s</div>' % ICONS['share'])
    return '<div class="group">%s</div>' % ''.join(items)


def scrubber():
    return '''
  <div class="slider">
    <div class="track"></div>
    <div class="fill" style="width:%.1f%%"></div>
    <div class="thumb" style="right:%.1f%%"></div>
  </div>
  <div class="times"><div>%s</div><div><span dir="ltr">%s</span></div></div>''' % (
        PROGRESS, PROGRESS, ELAPSED, REMAINING,
    )


def transport():
    return '''
  <div class="controls">
    <div class="skip">%s<div class="n">15</div></div>
    <div class="play big">%s</div>
    <div class="skip">%s<div class="n">30</div></div>
  </div>''' % (ICONS['replay15'], ICONS['pause_big'], ICONS['forward30'])


def header(transcript=False):
    """Back on the reading side, and the two controls that live in the top bar: share, and search
    where there is something to search."""
    right = ICONS['back']
    left = ICONS['search'] if transcript else ICONS['share']
    return '''
  <div class="header">
    <div class="icon-btn">%s</div>
    <div class="spacer"></div>
    <div class="icon-btn" style="color:#47464F">%s</div>
  </div>''' % (right, left)


screen6 = '''<!DOCTYPE html>
<html lang="ar" dir="rtl"><head><meta charset="utf-8"><link rel="stylesheet" href="style.css"><title>Mawja episode</title></head>
<body><div class="screen">
  %s
  %s

  <img class="np-art" src="art/mrcairo.jpg" alt="">
  <div class="np-show">%s</div>
  <div class="np-title">%s</div>

  %s
  %s
  %s
  %s
  %s
</div></body></html>''' % (
    statusbar(), header(transcript=False), SHOW, EPISODE,
    segmented('listen'), position(), scrubber(), transport(), group(saved=True),
)

LINES = cues()


def transcript_lines():
    rows = []
    for index, (stamp, text) in enumerate(LINES):
        cls = 'now' if index == CURRENT else ('past' if index < CURRENT else '')
        rows.append('<div class="line %s">%s</div>' % (cls, text))
    return ''.join(rows)


screen7 = '''<!DOCTYPE html>
<html lang="ar" dir="rtl"><head><meta charset="utf-8"><link rel="stylesheet" href="style.css"><title>Mawja transcript</title></head>
<body><div class="screen">
  %s
  %s

  <div class="np-show" style="margin-top:6px">%s</div>
  <div class="np-title" style="font-size:20px;line-height:28px;margin-top:2px">%s</div>

  %s

  <div class="transcript clipped">%s</div>

  <div class="mini">
    %s
    %s
  </div>
  %s
</div></body></html>''' % (
    statusbar(), header(transcript=True), SHOW, EPISODE,
    segmented('text'), transcript_lines(), scrubber(), transport(), group(saved=True),
)


def dark(html):
    """The same frame on the dark palette, with the surface derived from the episode's artwork."""
    # The star is drawn with the palette's own accent in dark, not the light scheme's primary.
    html = html.replace('style="color:#5E5791"', 'style="color:#C7BFFF"')
    return (html
            .replace('<link rel="stylesheet" href="style.css">',
                     '<link rel="stylesheet" href="style.css"><link rel="stylesheet" href="style-dark.css">')
            .replace('<body><div class="screen">', '<body class="dark"><div class="screen">'))


def main():
    for name, html in (('screen6.html', screen6), ('screen7.html', screen7),
                       ('screen8.html', dark(screen6)), ('screen9.html', dark(screen7))):
        with open(os.path.join(HERE, name), 'w', encoding='utf-8') as out:
            out.write(html)
    print('written: screen6.html screen7.html')


if __name__ == '__main__':
    main()
