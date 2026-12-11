package com.chroniclesofsteel.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.List;

public record ChronicleEvent(
        long day,
        String translationKey,
        List<String> args,
        String dimensionId
) {
    private static final String PREFIX_TRANSLATABLE = "t:";
    private static final String PREFIX_LITERAL = "l:";

    public static final Codec<ChronicleEvent> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.LONG.optionalFieldOf("day", 0L).forGetter(ChronicleEvent::day),
            Codec.STRING.optionalFieldOf("key", "chronicle.event.forged").forGetter(ChronicleEvent::translationKey),
            Codec.STRING.listOf().optionalFieldOf("args", List.of()).forGetter(ChronicleEvent::args),
            Codec.STRING.optionalFieldOf("dimension", "minecraft:overworld").forGetter(ChronicleEvent::dimensionId)
    ).apply(instance, ChronicleEvent::new));

    public static final StreamCodec<ByteBuf, ChronicleEvent> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_LONG, ChronicleEvent::day,
            ByteBufCodecs.STRING_UTF8, ChronicleEvent::translationKey,
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), ChronicleEvent::args,
            ByteBufCodecs.STRING_UTF8, ChronicleEvent::dimensionId,
            ChronicleEvent::new
    );

    public ChronicleEvent {
        args = List.copyOf(args);
    }

    public static ChronicleEvent of(long day, String translationKey, String dimensionId, String... args) {
        return new ChronicleEvent(day, translationKey, List.of(args), dimensionId);
    }

    public static String translatableArg(String key) {
        return PREFIX_TRANSLATABLE + key;
    }

    public static String literalArg(String value) {
        return PREFIX_LITERAL + value;
    }

    public MutableComponent toDescriptionComponent() {
        Object[] resolved = new Object[args.size() + 1];
        for (int i = 0; i < args.size(); i++) {
            resolved[i] = resolveArg(args.get(i));
        }
        resolved[args.size()] = formatDimensionComponent(dimensionId);
        return Component.translatable(translationKey, resolved);
    }

    public static Component resolveArg(String encoded) {
        if (encoded.startsWith(PREFIX_TRANSLATABLE)) {
            return Component.translatable(encoded.substring(PREFIX_TRANSLATABLE.length()));
        }
        if (encoded.startsWith(PREFIX_LITERAL)) {
            return Component.literal(encoded.substring(PREFIX_LITERAL.length()));
        }
        return Component.literal(encoded);
    }

    public static MutableComponent formatDimensionComponent(String dimensionId) {
        int colon = dimensionId.indexOf(':');
        if (colon <= 0 || colon >= dimensionId.length() - 1) {
            return Component.literal(dimensionId);
        }
        String namespace = dimensionId.substring(0, colon);
        String path = dimensionId.substring(colon + 1);
        String key = "dimension." + namespace + "." + path.replace('/', '.');
        return Component.translatableWithFallback(key, toTitleCase(path));
    }

    private static String toTitleCase(String rawPath) {
        String normalized = rawPath.replace('/', ' ').replace('_', ' ').trim();
        if (normalized.isEmpty()) {
            return rawPath;
        }
        StringBuilder sb = new StringBuilder(normalized.length());
        boolean capitalizeNext = true;
        for (int i = 0; i < normalized.length(); i++) {
            char c = normalized.charAt(i);
            if (c == ' ') {
                sb.append(c);
                capitalizeNext = true;
            } else if (capitalizeNext) {
                sb.append(Character.toUpperCase(c));
                capitalizeNext = false;
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }
}
