package com.gearsmith;

import java.util.HashSet;
import java.util.Set;
import net.runelite.api.EquipmentInventorySlot;
import net.runelite.api.Skill;

/** Standalone catalog smoke test: run main from IntelliJ's test source tree. */
public final class GearSmithCatalogValidationTest
{
    private static void require(boolean condition, String message)
    {
        if (!condition) throw new AssertionError(message);
    }

    private static void invalid(String row)
    {
        try
        {
            GearSmithEquipmentCatalog.parseEntry(row);
        }
        catch (IllegalArgumentException expected)
        {
            return;
        }
        throw new AssertionError("Malformed catalog row accepted: " + row);
    }

    public static void main(String[] args)
    {
        Set<Integer> ids = new HashSet<>();
        for (GearSmithEquipmentCatalog.Entry e : GearSmithEquipmentCatalog.ITEMS)
        {
            require(ids.add(e.itemId), "Duplicate ID: " + e.itemId);
            require(e.itemId > 0 && e.tier > 0 && !e.styles.isEmpty(), "Invalid row: " + e.itemId);
        }
        require(!ids.isEmpty(), "Empty catalog");
        GearSmithEquipmentCatalog.Entry sample = GearSmithEquipmentCatalog.parseEntry(
                "22269,SHIELD,RANGED,20,true,,20,,,,,RANGED,,DEFENCE,10");
        require(sample.slot == EquipmentInventorySlot.SHIELD && sample.requiredSkill == Skill.RANGED &&
                sample.requiredLevel == 20 && sample.secondarySkill == Skill.DEFENCE &&
                sample.secondaryLevel == 10, "Sample parsed incorrectly");
        invalid("22269,SHIELD");
        invalid("0,SHIELD,RANGED,20,true,,20,,,,,RANGED,,DEFENCE,10");
        invalid("22269,SHIELD,RANGED,100,true,,20,,,,,RANGED,,DEFENCE,10");
        invalid("22269,SHIELD,RANGED,20,maybe,,20,,,,,RANGED,,DEFENCE,10");
        invalid("22269,SHIELD,RANGED,20,true,,20,,,,,RANGED,SWORD,DEFENCE,10");
        invalid("22269,SHIELD,RANGED,20,true,,20,,,,,RANGED,,RANGED,10");
        invalid("22269,SHIELD,RANGED,20,true,,20,,,,,WRONG_STYLE,,DEFENCE,10");
        invalid("22269,SHIELD,RANGED,20,true,,20,WESTERN,,,,RANGED,,DEFENCE,10");
        invalid("22269,SHIELD,RANGED,20,true,,20,,,0,,RANGED,,DEFENCE,10");
        org.slf4j.LoggerFactory.getLogger(GearSmithCatalogValidationTest.class).info("PASS: {} catalog rows plus malformed-row checks.", ids.size());
    }
}
