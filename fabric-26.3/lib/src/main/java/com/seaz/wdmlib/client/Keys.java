package com.seaz.wdmlib.client;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

/** Categories of the controls screen by their old name. */
public final class Keys {

    private static final String OLD_START = "key.categories.";
    private static final Map<String, KeyMapping.Category> CATEGORIES = new HashMap<>(Map.of(
            "movement", KeyMapping.Category.MOVEMENT,
            "misc", KeyMapping.Category.MISC,
            "multiplayer", KeyMapping.Category.MULTIPLAYER,
            "gameplay", KeyMapping.Category.GAMEPLAY,
            "inventory", KeyMapping.Category.INVENTORY));

    private Keys() {
    }

    /** "key.categories.mymod" becomes mymod:main, which is translated by "key.category.mymod.main". */
    public static KeyMapping.Category category(String oldName) {
        String name = oldName.startsWith(OLD_START) ? oldName.substring(OLD_START.length()) : oldName;
        return CATEGORIES.computeIfAbsent(name,
                mod -> KeyMapping.Category.register(Identifier.fromNamespaceAndPath(mod, "main")));
    }
}
