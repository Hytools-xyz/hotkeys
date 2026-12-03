package xyz.hytools.hotkeys.config;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;
import xyz.hytools.hotkeys.shortcut.ShortcutRules;

import javax.annotation.Nonnull;

/**
 * Plugin settings loaded from {@code config.json} in the plugin data directory.
 */
public final class HotkeysConfig {

    @Nonnull
    public static final BuilderCodec<HotkeysConfig> CODEC = BuilderCodec.builder(HotkeysConfig.class, HotkeysConfig::new)
        .append(new KeyedCodec<>("Debug", Codec.BOOLEAN),
            (config, value) -> config.debug = value,
            config -> config.debug).add()
        .append(new KeyedCodec<>("ChordMillis", Codec.INTEGER),
            (config, value) -> config.chordMillis = clamp(value.intValue()),
            config -> Integer.valueOf(config.chordMillis)).add()
        .build();

    private boolean debug;
    private int chordMillis = ShortcutRules.CHORD_DEFAULT_MILLIS;

    public boolean isDebug() {
        return debug;
    }

    public int chordMillis() {
        return chordMillis;
    }

    public void setChordMillis(final int value) {
        chordMillis = clamp(value);
    }

    private static int clamp(final int value) {
        return Math.min(ShortcutRules.CHORD_MAX_MILLIS, Math.max(ShortcutRules.CHORD_MIN_MILLIS, value));
    }
}
