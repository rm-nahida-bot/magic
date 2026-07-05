package io.nahida.magic.api;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class SpellRegistry {
    private static final SpellRegistry INSTANCE = new SpellRegistry();
    private final Map<String, Spell> spells = new LinkedHashMap<>();

    public static SpellRegistry get() { return INSTANCE; }

    public void register(Spell spell) {
        spells.put(spell.id(), spell);
    }

    public Spell get(String id) { return spells.get(id); }
    public List<Spell> all() { return Collections.unmodifiableList(new ArrayList<>(spells.values())); }
    public int size() { return spells.size(); }

    public String ids() {
        StringBuilder sb = new StringBuilder();
        for (Spell s : spells.values()) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(s.id());
        }
        return sb.toString();
    }

    public void clear() { spells.clear(); }
}
