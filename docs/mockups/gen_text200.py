"""Every screen at 200% text, the accessibility floor.

The mockups are drawn at 1x with the app's own type scale, so doubling the computed font size of
every element is the closest thing to the system's font-scale setting that can be done without a
phone. Boxes keep their dp sizes on purpose: that is exactly what the system does too, which is why
text at 200% overflows fixed-height rows.

Coverage, stated so nobody over-reads these frames: there is no mockup baseline for Home, Search,
Favorites or Settings, so those four screens are not rendered here at all. What they share with the
rendered ones is the station row and the row shape, which is exactly what breaks at 200%, so the
row's behaviour is proven through Explore. Settings has no render of any kind.

    python3 gen_text200.py
    google-chrome --headless=old --window-size=412,915 --force-device-scale-factor=2 \
        --screenshot=text200-screen1.png text200-screen1.html
"""
import os

HERE = os.path.dirname(os.path.abspath(__file__))

SOURCES = [
    'screen1.html', 'screen2.html', 'screen3.html', 'screen4.html', 'screen5.html',
    'screen6.html', 'screen7.html', 'screen8.html', 'screen9.html',
    'screen-dark1.html', 'screen-dark2.html', 'screen-dark3.html', 'screen-dark4.html',
    'screen-dark5.html', 'screen-dark6.html',
]

SCRIPT = """
<script>
// The system's font scale doubles every text size and leaves every box alone. Doing the same here
// is what makes the render show the overflow a phone would show.
//
// What the app now does about it, mirrored here so the frame is honest: a row has a minimum height
// instead of a fixed one, a name may take a second line, and line boxes grow with their text
// instead of staying at the pixel height they were drawn at.
window.addEventListener('load', function () {
  document.querySelectorAll('*').forEach(function (el) {
    var size = parseFloat(getComputedStyle(el).fontSize);
    if (!isNaN(size)) el.style.fontSize = (size * 2) + 'px';
  });
  document.querySelectorAll('svg').forEach(function (svg) {
    var box = svg.getBoundingClientRect();
    svg.style.width = box.width + 'px';
    svg.style.height = box.height + 'px';
  });
  // A minimum height, not a fixed one: the same rule the Compose rows and chips now follow.
  document.querySelectorAll('.row, .ep, .dl-row, .chip, .nav, .pill, .tonal, .action, .segmented .seg, .group .item').forEach(function (el) {
    var box = el.getBoundingClientRect();
    el.style.height = 'auto';
    el.style.minHeight = box.height + 'px';
  });
  // Text that may now take a second line at large text.
  document.querySelectorAll('.row .name, .dl-row .t, .ep .t, .np-title, .hero .name').forEach(function (el) {
    el.style.whiteSpace = 'normal';
    el.style.overflow = 'visible';
    el.style.maxHeight = 'none';
  });
  // Line boxes follow their text, the way Compose's do.
  document.querySelectorAll('div, span').forEach(function (el) {
    if (el.children.length === 0) el.style.lineHeight = 'normal';
  });
});
</script>
"""


def main():
    for name in SOURCES:
        path = os.path.join(HERE, name)
        if not os.path.exists(path):
            print('missing', name)
            continue
        html = open(path, encoding='utf-8').read()
        html = html.replace('</body>', SCRIPT + '</body>')
        out = 'text200-' + name
        open(os.path.join(HERE, out), 'w', encoding='utf-8').write(html)
        print('written', out)


if __name__ == '__main__':
    main()
