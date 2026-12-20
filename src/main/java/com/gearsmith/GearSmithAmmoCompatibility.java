package com.gearsmith;

/** Compatibility for unpoisoned standard arrows and standard wooden bows. */
final class GearSmithAmmoCompatibility
{
    // Compare a useful, consistent purchase quantity, not one arrow vs one
    // permanent equipment item. This is an estimate, not a GE order.
    static final int PURCHASE_QUANTITY = 100;

    private GearSmithAmmoCompatibility() {}

    static int maxArrowTier(int bowId)
    {
        switch (bowId)
        {
            case 841: case 839: return 2; // normal
            case 843: case 845: return 3; // oak
            case 849: case 847: return 4; // willow
            case 853: case 851: return 5; // maple
            case 857: case 855: return 6; // yew
            case 861: case 859: return 7; // magic
            default: return 0;
        }
    }

    static int arrowTier(int arrowId)
    {
        switch (arrowId)
        {
            case 882: return 1; // bronze
            case 884: return 2; // iron
            case 886: return 3; // steel
            case 888: return 4; // mithril
            case 890: return 5; // adamant
            case 892: return 6; // rune
            case 21326: return 7; // amethyst
            default: return 0;
        }
    }

    static boolean canFire(int bowId, int arrowId)
    {
        int tier = arrowTier(arrowId);
        return tier > 0 && tier <= maxArrowTier(bowId);
    }
}
