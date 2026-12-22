package com.gearsmith;

import net.runelite.client.config.ConfigManager;

/** Non-account-specific UI preferences in the active RuneLite config profile. */
final class GearSmithPreferences
{
    static final String GROUP = "gearsmith", KEY = "analysisPreferences";
    final long budget;
    final GearSmithCombatStyle style;
    final boolean preserveSets;
    final boolean nextTier;
    final GearSmithPriority priority;

    GearSmithPreferences(long budget, GearSmithCombatStyle style, boolean preserveSets)
    {
        this(budget, style, preserveSets, false);
    }

    GearSmithPreferences(long budget, GearSmithCombatStyle style, boolean preserveSets, boolean nextTier)
    {
        this(budget, style, preserveSets, nextTier, GearSmithPriority.BALANCED);
    }

    GearSmithPreferences(long budget, GearSmithCombatStyle style, boolean preserveSets, boolean nextTier,
                         GearSmithPriority priority)
    {
        if (budget < 0 || style == null || priority == null) throw new IllegalArgumentException("Invalid preferences");
        this.budget = budget;
        this.style = style;
        this.preserveSets = preserveSets;
        this.nextTier = nextTier;
        this.priority = priority;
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
            boolean legacy = parts.length == 4 && parts[0].equals("1");
            boolean current = parts.length == 5 && parts[0].equals("2");
            boolean v3 = parts.length == 6 && parts[0].equals("3");
            if ((!legacy && !current && !v3) || !validBoolean(parts[3]) ||
                    ((current || v3) && !validBoolean(parts[4]))) return defaults();
            return new GearSmithPreferences(Long.parseLong(parts[1]),
                    GearSmithCombatStyle.valueOf(parts[2]), Boolean.parseBoolean(parts[3]), (current || v3) && Boolean.parseBoolean(parts[4]),
                    v3 ? GearSmithPriority.valueOf(parts[5]) : GearSmithPriority.BALANCED);
        }
        catch (IllegalArgumentException ex)
        {
            return defaults();
        }
    }

    private static boolean validBoolean(String value) { return value.equals("true") || value.equals("false"); }

    String encode() { return "3:" + budget + ":" + style.name() + ":" + preserveSets + ":" + nextTier + ":" + priority.name(); }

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
