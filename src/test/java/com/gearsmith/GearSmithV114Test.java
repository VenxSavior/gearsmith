package com.gearsmith;
import net.runelite.api.Skill;
import net.runelite.api.Quest;
import org.junit.Test;
import static org.junit.Assert.*;
public class GearSmithV114Test
{
    private GearSmithEquipmentCatalog.Entry entry(int id)
    {
        return GearSmithEquipmentCatalog.ITEMS.stream().filter(e->e.itemId==id).findFirst().orElseThrow();
    }

    @Test public void requirements()
    {
        assertEquals(Skill.DEFENCE,entry(2653).requiredSkill);
        assertEquals(40,entry(2653).requiredLevel);
        assertEquals(Quest.DRAGON_SLAYER_I,entry(2653).requiredQuest);
        assertFalse(entry(2653).members);
        assertEquals(Skill.PRAYER,entry(10452).requiredSkill);
        assertEquals(Skill.MAGIC,entry(10452).secondarySkill);
        assertEquals(40,entry(10452).secondaryLevel);
        assertEquals(Skill.STRENGTH,entry(21646).secondarySkill);
        assertEquals(50,entry(21646).secondaryLevel);
        assertTrue(GearSmithActivityRewards.GOALS.containsKey(1052));
        assertTrue(GearSmithActivityRewards.GOALS.containsKey(6106));
    }

    @Test public void thirdAgeExcluded()
    {
        assertTrue(GearSmithRestrictedGear.excludedByPolicy(12424,null));
        assertTrue(GearSmithRestrictedGear.excludedByPolicy(999999,"Third Age new item"));
        assertTrue(GearSmithRestrictedGear.excludedByPolicy(999999,"3rd Age new item"));
        assertFalse(GearSmithRestrictedGear.excludedByPolicy(1333,"Rune scimitar"));
        assertFalse(GearSmithEquipmentCatalog.ITEMS.stream().anyMatch(e->GearSmithRestrictedGear.excludedByPolicy(e.itemId,null)));
    }

    @Test public void restrictedAndSpecialist()
    {
        assertTrue(GearSmithRestrictedGear.blocked(26237,"Zaryte bow"));
        assertTrue(GearSmithRestrictedGear.blocked(33038,"The dogsword"));
        assertTrue(GearSmithRestrictedGear.blocked(33172,"Avernic treads (max)"));
        assertFalse(GearSmithRestrictedGear.blocked(1333,"Rune scimitar"));
        assertTrue(GearSmithRestrictedGear.unsupportedWorld("SEASONAL"));
        assertFalse(GearSmithRestrictedGear.unsupportedWorld("PVP"));
        assertTrue(GearSmithExpansion.advisory(2415));
        assertTrue(GearSmithExpansion.specialAmmo(33601));
        assertTrue(GearSmithV17Gear.advisory(777));
        assertFalse(GearSmithEquipmentCatalog.ITEMS.stream().anyMatch(e->GearSmithRestrictedGear.blocked(e.itemId,null)));
    }
}
