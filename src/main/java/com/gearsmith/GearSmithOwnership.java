package com.gearsmith;

import java.util.HashMap;
import java.util.Map;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;

/** Immutable, local snapshot. No bank data is retained after closing the bank. */
final class GearSmithOwnership
{
    private final Map<Integer, Long> inventory;
    private final Map<Integer, Long> bank;
    private final Map<Integer, Long> worn;
    private final boolean inventoryChecked;
    private final boolean bankChecked;

    GearSmithOwnership(ItemContainer inventory, ItemContainer bank, ItemContainer worn)
    {
        this.inventory = quantities(inventory);
        this.bank = quantities(bank);
        this.worn = quantities(worn);
        inventoryChecked = inventory != null;
        bankChecked = bank != null;
    }

    private static Map<Integer, Long> quantities(ItemContainer container)
    {
        Map<Integer, Long> result = new HashMap<>();
        if (container != null)
        {
            for (Item item : container.getItems())
            {
                if (item != null && item.getId() > 0 && item.getQuantity() > 0)
                {
                    result.merge(item.getId(), (long) item.getQuantity(), Long::sum);
                }
            }
        }
        return Map.copyOf(result);
    }

    String source(int id, int amount)
    {
        long i = inventory.getOrDefault(id, 0L);
        long b = bank.getOrDefault(id, 0L);
        long w = worn.getOrDefault(id, 0L);
        if (i >= amount) return "Inventory";
        if (b >= amount) return "Open bank";
        if (w >= amount) return "Equipped";
        if (i + b + w >= amount) return "Checked item containers combined";
        return null;
    }

    String summary()
    {
        return "Ownership: " + (inventoryChecked ? "Inventory checked" : "Inventory unavailable")
                + "; " + (bankChecked ? "open bank checked" : "bank not checked (open it and Analyze)")
                + ". Exact item IDs only. Items not seen may still be owned elsewhere.";
    }
}
