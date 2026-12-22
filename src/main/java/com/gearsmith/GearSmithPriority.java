package com.gearsmith;

import net.runelite.client.game.ItemEquipmentStats;

/** Explicit stat objectives, not a DPS or encounter model. */
public enum GearSmithPriority
{
    BALANCED("Balanced"), OFFENSIVE("Offensive bonuses"), DEFENSIVE("Defensive bonuses"), PRAYER("Prayer bonuses");

    private final String label;
    GearSmithPriority(String label) { this.label = label; }

    @Override public String toString() { return label; }

    double score(ItemEquipmentStats from, ItemEquipmentStats to, GearSmithCombatStyle style)
    {
        return score(from, to, style, false);
    }

    double score(ItemEquipmentStats from, ItemEquipmentStats to, GearSmithCombatStyle style, boolean atlatl)
    {
        switch (this)
        {
            case OFFENSIVE:
                int attack = style.attack(to) - style.attack(from);
                double power = GearSmithUpgradeEngine.power(to, style, atlatl) - GearSmithUpgradeEngine.power(from, style, atlatl);
                return attack < 0 || power < 0 ? -1 : attack + power;
            case DEFENSIVE:
                int stab = to.getDstab() - from.getDstab();
                int slash = to.getDslash() - from.getDslash();
                int crush = to.getDcrush() - from.getDcrush();
                int magic = to.getDmagic() - from.getDmagic();
                int ranged = to.getDrange() - from.getDrange();
                // Never trade individual defensive bonuses against one another.
                return Math.min(Math.min(stab,slash),Math.min(Math.min(crush,magic),ranged)) < 0
                        ? -1 : (stab+slash+crush+magic+ranged)/5.0;
            case PRAYER:
                return to.getPrayer() - from.getPrayer();
            default:
                throw new IllegalStateException("Balanced uses original engine scoring");
        }
    }
}
