# Liquid glass for the settings cards, the account switcher and the update dialog (run from the repo root, after apply_update.py).
import re
B = 'app/src/main/java/com/music/bitchord/ui/'
def edit(path, fn):
    t = open(path, encoding='utf-8').read(); n = fn(t)
    if n == t and 'MOCHORD_LIQUID' not in t: raise SystemExit('anchor not found in ' + path)
    open(path, 'w', encoding='utf-8').write(n)
def dialog(t):
    if 'MOCHORD_LIQUID' in t: return t
    p = re.compile(r'if \(reduceDynamicBlur\) \{\n(\s*)Modifier\.background\(MaterialTheme\.colorScheme\.surface\)\n(\s*)\} else \{')
    r = lambda m: ('// MOCHORD_LIQUID\n' + m.group(2) + 'if (LocalLiquidGlassEnabled.current && isGlassSupported()) {\n' + m.group(1) +
        'Modifier.liquidGlass(shape, MaterialTheme.colorScheme.surface.copy(alpha = 0.4f))\n' + m.group(2) + '} else if (reduceDynamicBlur) {\n' + m.group(1) +
        'Modifier.background(MaterialTheme.colorScheme.surface)\n' + m.group(2) + '} else {')
    return p.sub(r, t, count=1)
def settings(t):
    if 'MOCHORD_LIQUID' in t: return t
    old = '            .clip(GroupShape)\n            .background(MaterialTheme.colorScheme.surfaceVariant),\n    ) {\n        content()'
    assert t.count(old) == 1
    new = ('            // MOCHORD_LIQUID\n            .lightweightLiquidGlass(GroupShape, MaterialTheme.colorScheme.surfaceVariant)\n'
           '            .then(if (LocalLiquidGlassEnabled.current && isGlassSupported()) Modifier.background(MaterialTheme.colorScheme.surface.copy(alpha = 0.32f)) else Modifier),\n    ) {\n        content()')
    t = t.replace(old, new)
    imp = 'import com.music.bitchord.ui.components.isGlassSupported\n'
    for name in ('LocalLiquidGlassEnabled', 'lightweightLiquidGlass'):
        line = 'import com.music.bitchord.ui.components.%s\n' % name
        if line not in t: t = t.replace(imp, imp + line, 1)
    return t
edit(B + 'components/AccountProfileSelector.kt', dialog)
edit(B + 'components/UpdateAvailableDialog.kt', dialog)
edit(B + 'screens/SettingsSheet.kt', settings)
print('Liquid glass applied')
