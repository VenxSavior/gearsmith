package com.gearsmith;

import net.runelite.client.config.ConfigManager;

/** Non-account-specific UI preferences in the active RuneLite config profile. */
final class GearSmithPreferences
{
    static final String GROUP = "gearsmith", KEY = "analysisPreferences";
    final long budget;
    final GearSmithCombatStyle style;
    final boolean preserveSets;

    GearSmithPreferences(long budget, GearSmithCombatStyle style, boolean preserveSets)
    {
        if (budget < 0 || style == null) throw new IllegalArgumentException("Invalid preferences");
        this.budget = budget;
        this.style = style;
        this.preserveSets = preserveSets;
    }

    static GearSmithPreferences defaults()
    {
        return new GearSmithPreferences(Long.MAX_VALUE, GearSmithCombatStyle.SLASH, true);
    }

    static GearSmithPreferences decode(String value)
    {
        if (value == null) return defaults();
        try
        {
            String[] parts = value.split(":", -1);
            if (parts.length != 4 || !parts[0].equals("1") ||
                !(parts[3].equals("true") || parts[3].equals("false"))) return defaults();
            return new GearSmithPreferences(Long.parseLong(parts[1]),
                    GearSmithCombatStyle.valueOf(parts[2]), Boolean.parseBoolean(parts[3]));
        }
        catch (IllegalArgumentException ex)
        {
            return defaults();
        }
    }

    String encode() { return "1:" + budget + ":" + style.name() + ":" + preserveSets; }

    static GearSmithPreferences load(ConfigManager config)
    {
        return decode(config.getConfiguration(GROUP, KEY));
    }

    void save(ConfigManager config)
    {
        if (!encode().equals(config.getConfiguration(GROUP, KEY)))
            config.setConfiguration(GROUP, KEY, encode());
    }

    static long parseBudget(String text)
    {
        String input = text.trim();
        if (input.isEmpty()) return Long.MAX_VALUE;
        if (!input.matches("[0-9]+|[0-9]{1,3}(,[0-9]{3})+"))
            throw new NumberFormatException("Use a nonnegative whole GP amount");
        return Long.parseLong(input.replace(",", ""));
    }
}
