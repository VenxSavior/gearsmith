package com.gearsmith;

import net.runelite.client.game.ItemEquipmentStats;

public enum GearSmithCombatStyle
{
    STAB("Melee / Stab", "Stab", "Melee strength"),
    SLASH("Melee / Slash", "Slash", "Melee strength"),
    CRUSH("Melee / Crush", "Crush", "Melee strength"),
    RANGED("Ranged", "Ranged attack", "Ranged strength"),
    MAGIC("Magic", "Magic attack", "Magic damage");

    private final String label;
    private final String attackLabel;
    private final String powerLabel;

    GearSmithCombatStyle(String label, String attackLabel, String powerLabel)
    {
        this.label = label;
        this.attackLabel = attackLabel;
        this.powerLabel = powerLabel;
    }

    public boolean isMelee()
    {
        return this == STAB || this == SLASH || this == CRUSH;
    }

    public String attackLabel()
    {
        return attackLabel;
    }

    public String powerLabel()
    {
        return powerLabel;
    }

    public int attack(ItemEquipmentStats stats)
    {
        switch (this)
        {
            case STAB: return stats.getAstab();
            case SLASH: return stats.getAslash();
            case CRUSH: return stats.getAcrush();
            case RANGED: return stats.getArange();
            case MAGIC: return stats.getAmagic();
            default: throw new IllegalStateException("Unknown style");
        }
    }

    public double power(ItemEquipmentStats stats)
    {
        if (this == MAGIC)
        {
            return stats.getMdmg();
        }
        return this == RANGED ? stats.getRstr() : stats.getStr();
    }

    public int styleDefence(ItemEquipmentStats stats)
    {
        return this == MAGIC ? stats.getDmagic() : stats.getDrange();
    }

    @Override
    public String toString()
    {
        return label;
    }
}
