"""Every screen at 200% text, the accessibility floor.

The mockups are drawn at 1x with the app's own type scale, so doubling the computed font size of
every element is the closest thing to the system's font-scale setting that can be done without a
phone. Boxes keep their dp sizes on purpose: that is exactly what the system does too, which is why
text at 200% overflows fixed-height rows.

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
window.addEventListener('load', function () {
  document.querySelectorAll('*').forEach(function (el) {
    var size = parseFloat(getComputedStyle(el).fontSize);
    if (!isNaN(size)) el.style.fontSize = (size * 2) + 'px';
  });
  document.querySelectorAll('svg').forEach(function (svg) {
    svg.style.width = (svg.getBoundingClientRect().width) + 'px';
    svg.style.height = (svg.getBoundingClientRect().height) + 'px';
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
