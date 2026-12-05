"""Export the Android vector to the README SVG without duplicating the artwork."""
from pathlib import Path
import xml.etree.ElementTree as ET

root = Path(__file__).resolve().parents[1]
android = '{http://schemas.android.com/apk/res/android}'
vector = ET.parse(root / 'app/src/main/res/drawable/ic_mark.xml').getroot()
colors = {c.attrib['name']: c.text for c in ET.parse(root / 'app/src/main/res/values/colors.xml').getroot()}

def color(value):
    value = colors[value[7:]] if value.startswith('@color/') else value
    if len(value) == 9 and value.startswith('#'):
        return '#' + value[3:], str(int(value[1:3], 16) / 255)
    return value, None

defs = ['<linearGradient id="bg" x2="1" y2="1"><stop stop-color="#243154"/><stop offset=".5" stop-color="#101A33"/><stop offset="1" stop-color="#080D1B"/></linearGradient>']
paths = []
mapping = {'fillColor': 'fill', 'strokeColor': 'stroke', 'strokeWidth': 'stroke-width', 'strokeAlpha': 'stroke-opacity', 'fillAlpha': 'fill-opacity', 'strokeLineCap': 'stroke-linecap'}
for index, path in enumerate(vector.iter('path')):
    attrs = {'d': path.attrib[android + 'pathData'], 'fill': 'none'}
    for key, dest in mapping.items():
        if android + key in path.attrib:
            value = path.attrib[android + key]
            if key.endswith('Color'):
                value, opacity = color(value)
                if opacity is not None:
                    attrs[dest + '-opacity'] = opacity
            attrs[dest] = value
    for attr in path:
        gradient = attr[0]
        radial = gradient.get(android + 'type') == 'radial'
        name = f'g{index}'
        gattrs = {'id': name, 'gradientUnits': 'userSpaceOnUse'}
        fields = {'centerX': 'cx', 'centerY': 'cy', 'gradientRadius': 'r'} if radial else {'startX': 'x1', 'startY': 'y1', 'endX': 'x2', 'endY': 'y2'}
        for key, dest in fields.items():
            gattrs[dest] = gradient.get(android + key, '0')
        element = ET.Element('radialGradient' if radial else 'linearGradient', gattrs)
        stops = [(s.get(android + 'offset'), s.get(android + 'color')) for s in gradient]
        if not stops:
            stops = [('0', gradient.get(android + 'startColor')), ('1', gradient.get(android + 'endColor'))]
        for offset, value in stops:
            value, opacity = color(value)
            stop = ET.SubElement(element, 'stop', {'offset': offset, 'stop-color': value})
            if opacity is not None:
                stop.set('stop-opacity', opacity)
        defs.append(ET.tostring(element, encoding='unicode'))
        attrs['stroke' if attr.get('name') == 'android:strokeColor' else 'fill'] = f'url(#{name})'
    paths.append(ET.tostring(ET.Element('path', attrs), encoding='unicode'))
group = vector.find('group')
transform = ''
if group is not None:
    px, py = group.get(android + 'pivotX', '0'), group.get(android + 'pivotY', '0')
    sx, sy = group.get(android + 'scaleX', '1'), group.get(android + 'scaleY', '1')
    transform = f'translate({px} {py}) scale({sx} {sy}) translate(-{px} -{py})'
svg = '<svg xmlns="http://www.w3.org/2000/svg" width="512" height="512" viewBox="0 0 108 108">\n<defs>' + ''.join(defs) + '</defs>\n<rect width="108" height="108" rx="25" fill="url(#bg)"/>\n' + f'<g transform="{transform}">' + '\n'.join(paths) + '</g>\n</svg>\n'
(root / 'docs/icon.svg').write_text(svg, encoding='utf-8')
