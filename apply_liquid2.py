# Liquid glass v2 for Mochord: settings cards, account sheet, update dialog and the song menu.
# Every part is best-effort: when an anchor is missing it prints SKIPPED and the build carries on.
import re
J = 'app/src/main/java/com/music/bitchord/'
def rd(p): return open(p, encoding='utf-8').read()
def wr(p, t): open(p, 'w', encoding='utf-8').write(t)
def add_imports(t, after, lines):
    for l in lines:
        if l not in t: t = t.replace(after, after + l, 1)
    return t
def part(name, fn):
    try: print(name, 'OK' if fn() else 'already applied')
    except Exception as e: print('SKIPPED', name, '->', repr(e)[:160])

def liquid_core():  # LiquidGlass.kt: sample a backdrop passed in, plus a holder for the wallpaper-only one
    p = J + 'ui/components/LiquidGlass.kt'; t = rd(p)
    if 'backdropOverride' in t: return False
    t, n1 = re.subn(r'(surfaceTint: Color\? = null,\n)(\): Modifier \{)', r'\1    backdropOverride: Backdrop? = null,\n\2', t, count=1)
    t, n2 = re.subn(r'val backdrop = LocalAppBackdrop\.current\n(\s*val exportedBackdrop)', r'val backdrop = backdropOverride ?: LocalAppBackdrop.current\n\1', t, count=1)
    assert n1 == 1 and n2 == 1
    t += '\n/** The wallpaper alone, recorded behind the app, for glass that sits inside a page. */\nobject WallpaperBackdropHolder {\n    @Volatile var backdrop: Backdrop? = null\n}\n'
    wr(p, t); return True

def wallpaper_layer():  # MainActivity.kt: record the wallpaper into its own layer
    p = J + 'MainActivity.kt'; t = rd(p)
    if 'WallpaperBackdropHolder.backdrop = wallpaperBackdrop' in t: return False
    m = re.search(r'androidx\.compose\.ui\.res\.painterResource\((.*?)\),\s*sizeToIntrinsics', t, re.S); assert m, 'wallpaper painter'
    painter = m.group(1).strip()
    a = 'BoxWithConstraints(Modifier.fillMaxSize()) {\n                    BitChordApp('
    assert t.count(a) == 1
    new = ('val wallpaperBackdrop = rememberLayerBackdrop(onDraw = paintBackdrop)\n                WallpaperBackdropHolder.backdrop = wallpaperBackdrop\n'
           '                BoxWithConstraints(Modifier.fillMaxSize()) {\n'
           '                    Box(\n                        Modifier.fillMaxSize().layerBackdrop(wallpaperBackdrop).paint(\n'
           '                            androidx.compose.ui.res.painterResource(' + painter + '),\n'
           '                            sizeToIntrinsics = false,\n                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,\n                            alpha = 0.75f,\n                        ),\n                    )\n'
           '                    BitChordApp(')
    t = t.replace(a, new)
    t = add_imports(t, 'import com.music.bitchord.ui.components.backdrop.backdrops.layerBackdrop\n', ['import com.music.bitchord.ui.components.WallpaperBackdropHolder\n'])
    wr(p, t); return True

def settings():
    p = J + 'ui/screens/SettingsSheet.kt'; t = rd(p)
    if 'MOCHORD_LIQUID' in t: return False
    old = '            .clip(GroupShape)\n            .background(MaterialTheme.colorScheme.surfaceVariant),\n    ) {\n        content()'
    assert t.count(old) == 1
    new = ('            // MOCHORD_LIQUID\n            .then(\n                WallpaperBackdropHolder.backdrop\n'
           '                    ?.takeIf { LocalLiquidGlassEnabled.current && isGlassSupported() }\n'
           '                    ?.let { Modifier.liquidGlass(GroupShape, MaterialTheme.colorScheme.surface.copy(alpha = 0.2f), it) }\n'
           '                    ?: Modifier.lightweightLiquidGlass(GroupShape, MaterialTheme.colorScheme.surfaceVariant),\n            ),\n    ) {\n        content()')
    t = t.replace(old, new)
    t = add_imports(t, 'import com.music.bitchord.ui.components.isGlassSupported\n', [
        'import com.music.bitchord.ui.components.LocalLiquidGlassEnabled\n', 'import com.music.bitchord.ui.components.lightweightLiquidGlass\n',
        'import com.music.bitchord.ui.components.liquidGlass\n', 'import com.music.bitchord.ui.components.WallpaperBackdropHolder\n'])
    wr(p, t); return True

def dialog(path):
    def run():
        t = rd(J + path)
        if 'MOCHORD_LIQUID' in t: return False
        pat = re.compile(r'if \(reduceDynamicBlur\) \{\n(\s*)Modifier\.background\(MaterialTheme\.colorScheme\.surface\)\n(\s*)\} else \{')
        r = lambda m: ('// MOCHORD_LIQUID\n' + m.group(2) + 'if (LocalLiquidGlassEnabled.current && isGlassSupported()) {\n' + m.group(1) +
            'Modifier.liquidGlass(shape, MaterialTheme.colorScheme.surface.copy(alpha = 0.4f))\n' + m.group(2) + '} else if (reduceDynamicBlur) {\n' + m.group(1) +
            'Modifier.background(MaterialTheme.colorScheme.surface)\n' + m.group(2) + '} else {')
        n, c = pat.subn(r, t, count=1); assert c == 1
        wr(J + path, n); return True
    return run

def menu():  # IosMenu.kt: the song / context menu panel becomes liquid glass
    p = J + 'ui/components/IosMenu.kt'; t = rd(p)
    if 'MOCHORD_LIQUID' in t: return False
    a = '        colorControls(saturation = 1.8f)\n        blur(MENU_BLUR.toPx() * MENU_BACKDROP_SCALE)\n    },\n    highlight = null,'
    assert t.count(a) == 1
    t = t.replace(a, '        // MOCHORD_LIQUID\n        colorControls(saturation = 1.4f)\n        blur(3.dp.toPx() * MENU_BACKDROP_SCALE)\n'
        '        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {\n            lens(\n                refractionHeight = 22.dp.toPx() * MENU_BACKDROP_SCALE,\n'
        '                refractionAmount = 44.dp.toPx() * MENU_BACKDROP_SCALE,\n                depthEffect = true,\n                chromaticAberration = true,\n            )\n        }\n    },\n    highlight = { Highlight.Default },')
    assert 'private const val MENU_BACKDROP_SCALE = 0.25f' in t
    t = t.replace('private const val MENU_BACKDROP_SCALE = 0.25f', 'private const val MENU_BACKDROP_SCALE = 0.6f')
    t = t.replace('if (!colors.dark) 0.72f else if (plain) 0.80f else 0.60f', 'if (!colors.dark) 0.50f else if (plain) 0.60f else 0.34f')
    t = add_imports(t, 'import com.music.bitchord.ui.components.backdrop.effects.colorControls\n', [
        'import com.music.bitchord.ui.components.backdrop.effects.lens\n', 'import com.music.bitchord.ui.components.backdrop.highlight.Highlight\n', 'import android.os.Build\n'])
    wr(p, t); return True

def player_glass():  # MainActivity.kt: give the Mochord player a recorded background and liquid glass over it
    p = J + 'MainActivity.kt'; t = rd(p)
    if 'LocalMochordGlass provides' in t: return False
    pat = re.compile(r'(\n)(\s*)(CompositionLocalProvider\(\n\s*LocalOverscrollFactory provides iosOverscrollFactory,\n\s*LocalLiquidGlassEnabled provides liquidGlassEnabled,\n\s*LocalAppBackdrop provides appBackdrop,\n)')
    m = pat.search(t); assert m and len(pat.findall(t)) == 1, 'provider block'
    i = m.group(2)
    new = ('\n' + i + 'val mochordBackdrop = rememberLayerBackdrop()\n'
        + i + 'val mochordRecord = remember(mochordBackdrop) { { m: Modifier -> m.layerBackdrop(mochordBackdrop) } }\n'
        + i + 'val mochordGlass = remember<@Composable (Modifier, CornerBasedShape) -> Modifier>(mochordBackdrop) {\n'
        + i + '    { m, shape -> m.liquidGlass(shape, Color.White.copy(alpha = 0.10f), mochordBackdrop) }\n' + i + '}\n'
        + i + m.group(3) + i + '    LocalMochordRecord provides mochordRecord,\n' + i + '    LocalMochordGlass provides mochordGlass,\n')
    t = t[:m.start()] + new + t[m.end():]
    t = add_imports(t, 'import com.music.bitchord.ui.components.backdrop.backdrops.layerBackdrop\n', [
        'import com.music.bitchord.ui.player.LocalMochordGlass\n', 'import com.music.bitchord.ui.player.LocalMochordRecord\n',
        'import androidx.compose.foundation.shape.CornerBasedShape\n', 'import com.music.bitchord.ui.components.liquidGlass\n'])
    wr(p, t); return True

def player_hook():  # NowPlayingScreen.kt: pass shuffle / repeat to the Mochord player
    p = 'sharedUi/src/jvmSharedMain/kotlin/com/music/bitchord/ui/player/NowPlayingScreen.kt'; t = rd(p)
    if 'onShuffle = onToggleShuffle' in t: return False
    old = 'onPlayPause, onNext, onPrevious, onSeekFraction, onOpenMenu,\n        )'
    assert t.count(old) == 1, 'MochordPlayer call'
    wr(p, t.replace(old, 'onPlayPause, onNext, onPrevious, onSeekFraction, onOpenMenu,\n            shuffle = shuffleEnabled, repeatMode = repeatMode, onShuffle = onToggleShuffle, onRepeat = onCycleRepeat,\n        )'))
    return True

part('liquid core', liquid_core)
part('wallpaper layer', wallpaper_layer)
part('settings cards', settings)
part('account sheet', dialog('ui/components/AccountProfileSelector.kt'))
part('update dialog', dialog('ui/components/UpdateAvailableDialog.kt'))
part('song menu', menu)
part('player glass', player_glass)
part('player shuffle/repeat', player_hook)
print('Liquid glass v2 done')
