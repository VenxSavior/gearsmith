package com.gearsmith;

import org.junit.Test;
import static org.junit.Assert.*;

/** Development regression checks for explicit compatibility rules. */
public class GearSmithCatalogExpansionTest
{
    @Test
    public void avernicComponentGraph()
    {
        assertEquals(0, GearSmithAvernic.mask(31088));
        assertEquals(7, GearSmithAvernic.mask(31097));
        assertFalse(GearSmithAvernic.compatibleUpgrade(31091,31092));
        assertFalse(GearSmithAvernic.compatibleUpgrade(31094,31088));
        assertTrue(GearSmithAvernic.compatibleUpgrade(31091,31094));
        assertTrue(GearSmithAvernic.compatibleUpgrade(31096,31097));
    }

    @Test
    public void hunterAmmunitionFamilies()
    {
        assertTrue(GearSmithAmmoCompatibility.canFire(10156,10158));
        assertTrue(GearSmithAmmoCompatibility.canFire(10156,10159));
        assertFalse(GearSmithAmmoCompatibility.canFire(10156,28872));
        assertTrue(GearSmithAmmoCompatibility.canFire(28869,28872));
        assertTrue(GearSmithAmmoCompatibility.canFire(28869,28878));
        assertFalse(GearSmithAmmoCompatibility.canFire(28869,10159));
        assertFalse(GearSmithAmmoCompatibility.canFire(9185,28878));
    }

    @Test
    public void expandedCatalogAndSpecialists()
    {
        assertTrue(GearSmithEquipmentCatalog.ITEMS.size() >= 933);
        assertEquals(GearSmithEquipmentCatalog.ITEMS.size(),
                GearSmithEquipmentCatalog.ITEMS.stream().map(e -> e.itemId).distinct().count());
        assertTrue(GearSmithEquipmentCatalog.ITEMS.stream().anyMatch(e -> e.itemId == 31097));
        assertTrue(GearSmithExpansion.advisory(29000));
        assertTrue(GearSmithExpansion.advisory(34681));
        assertFalse(GearSmithExpansion.advisory(31097));
    }
}
