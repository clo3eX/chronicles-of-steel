package com.chroniclesofsteel.data;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.ArrayList;
import java.util.List;

public record ChronicleEvent(
        long day,
        String translationKey,
        List<String> args,
        String dimensionId
) {
    private static final String PREFIX_TRANSLATABLE = "t:";
    private static final String PREFIX_LITERAL = "l:";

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

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        tag.putLong("Day", day);
        tag.putString("Key", translationKey);
        tag.putString("Dimension", dimensionId);
        ListTag argList = new ListTag();
        for (String arg : args) {
            argList.add(StringTag.valueOf(arg));
        }
        tag.put("Args", argList);
        return tag;
    }

    public static ChronicleEvent fromTag(CompoundTag tag) {
        long day = tag.getLong("Day");
        String key = tag.getString("Key");
        if (key.isBlank()) {
            key = "chronicle.event.forged";
        }
        String dimension = tag.getString("Dimension");
        if (dimension.isBlank()) {
            dimension = "minecraft:overworld";
        }
        ListTag argList = tag.getList("Args", Tag.TAG_STRING);
        List<String> parsedArgs = new ArrayList<>(argList.size());
        for (int i = 0; i < argList.size(); i++) {
            parsedArgs.add(argList.getString(i));
        }
        return new ChronicleEvent(day, key, parsedArgs, dimension);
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
