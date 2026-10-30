package xyz.hytools.hotkeys.config;

import com.hypixel.hytale.codec.Codec;
import com.hypixel.hytale.codec.KeyedCodec;
import com.hypixel.hytale.codec.builder.BuilderCodec;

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
        .build();

    private boolean debug;

    public boolean isDebug() {
        return debug;
    }
}
