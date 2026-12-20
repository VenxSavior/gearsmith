package com.gearsmith;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Locale;
import java.util.Map;
import java.util.HashMap;
import net.runelite.client.util.AsyncBufferedImage;

import javax.inject.Inject;
import javax.swing.SwingUtilities;

import lombok.extern.slf4j.Slf4j;

import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.EquipmentInventorySlot;

import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.api.widgets.Widget;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.ItemContainerChanged;

import net.runelite.client.callback.ClientThread;
import net.runelite.client.eventbus.Subscribe;

import net.runelite.client.game.ItemManager;
import net.runelite.client.game.ItemStats;
import net.runelite.client.game.ItemEquipmentStats;

import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;

import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;

@Slf4j
@PluginDescriptor(
                name = "GearSmith",
                description = "Forge your path to better gear.",
                tags = {"gear", "equipment", "upgrades", "calculator"}
)
public class GearSmithPlugin extends Plugin
{
        // RuneLite dependencies
        @Inject
        private ClientToolbar clientToolbar;

        @Inject
        private Client client;

        @Inject
        private ClientThread clientThread;

        @Inject
        private ItemManager itemManager;

        // Plugin state
        private NavigationButton navigationButton;

        private volatile GearSmithPanel panel;
        private boolean refreshPending;
        private boolean lastBankOpen;
        private boolean waitingForEquipment = true;

        private volatile AnalysisOptions options =
                        new AnalysisOptions(Long.MAX_VALUE, GearSmithCombatStyle.SLASH, true);

        private static final class AnalysisOptions
        {
                final long budget;
                final GearSmithCombatStyle style;
                final boolean preserveSets;

                AnalysisOptions(long budget, GearSmithCombatStyle style, boolean preserveSets)
                {
                        this.budget = budget;
                        this.style = style;
                        this.preserveSets = preserveSets;
                }
        }

        // Plugin startup
        @Override
        protected void startUp()
        {
                options = new AnalysisOptions(Long.MAX_VALUE, GearSmithCombatStyle.SLASH, true);

                panel = new GearSmithPanel((value, style, preserveSets) ->
                {
                        options = new AnalysisOptions(value, style, preserveSets);

                        clientThread.invokeLater(
                                        this::refreshEquipment
                        );
                });

                navigationButton = NavigationButton.builder()
                                .tooltip("GearSmith")
                                .icon(createIcon())
                                .priority(10)
                                .panel(panel)
                                .build();

                clientToolbar.addNavigation(navigationButton);

                clientThread.invokeLater(this::refreshEquipment);

                log.info("GearSmith started successfully.");
        }

        // Plugin shutdown
        @Override
        protected void shutDown()
        {
                panel = null;

                if (navigationButton != null)
                {
                        clientToolbar.removeNavigation(navigationButton);
                        navigationButton = null;
                }

                log.info("GearSmith stopped successfully.");
        }

        // Detect login and logout
        @Subscribe
        public void onGameStateChanged(GameStateChanged event)
        {
                clientThread.invokeLater(this::refreshEquipment);
        }

        // Detect equipped item changes
        @Subscribe
        public void onItemContainerChanged(
                        ItemContainerChanged event)
        {
                int id = event.getContainerId();
                if (id == InventoryID.WORN || id == InventoryID.INV || id == InventoryID.BANK)
                {
                        refreshPending = true;
                }
        }

        private boolean bankOpen()
        {
                Widget items = client.getWidget(InterfaceID.Bankmain.ITEMS);
                return items != null && !items.isHidden();
        }

        // Coalesce container changes; closing the bank invalidates its snapshot.
        @Subscribe
        public void onGameTick(GameTick event)
        {
                if (client.getGameState() != GameState.LOGGED_IN)
                {
                        refreshPending = false;
                        lastBankOpen = false;
                        waitingForEquipment = true;
                        return;
                }
                boolean open = bankOpen();
                // If login fired before WORN was available, retry once data
                // appears, even when no equipment-container event was observed.
                boolean equipmentReady = waitingForEquipment &&
                        client.getItemContainer(InventoryID.WORN) != null;
                if (refreshPending || open != lastBankOpen || equipmentReady)
                {
                        refreshPending = false;
                        lastBankOpen = open;
                        refreshEquipment();
                }
        }

        // Read equipment and generate recommendations
        private void refreshEquipment()
        {
                GearSmithPanel target = panel;

                if (target == null)
                {
                        return;
                }

                if (client.getGameState() != GameState.LOGGED_IN)
                {
                        waitingForEquipment = true;
                        updatePanel(
                                        target,
                                        "Waiting for player login..."
                        );

                        return;
                }

                ItemContainer equipment =
                                client.getItemContainer(InventoryID.WORN);

                if (equipment == null)
                {
                        waitingForEquipment = true;
                        updatePanel(
                                        target,
                                        "Waiting for equipment data..."
                        );

                        return;
                }

                waitingForEquipment = false;
                StringBuilder result = new StringBuilder();

                long totalValue = 0;
                int unknownPrices = 0;

                // Supported equipment slots
                EquipmentInventorySlot[] slots =
                                {
                                                EquipmentInventorySlot.HEAD,
                                                EquipmentInventorySlot.CAPE,
                                                EquipmentInventorySlot.AMULET,
                                                EquipmentInventorySlot.WEAPON,
                                                EquipmentInventorySlot.BODY,
                                                EquipmentInventorySlot.SHIELD,
                                                EquipmentInventorySlot.LEGS,
                                                EquipmentInventorySlot.GLOVES,
                                                EquipmentInventorySlot.BOOTS,
                                                EquipmentInventorySlot.RING,
                                                EquipmentInventorySlot.AMMO
                                };

                // Read equipped items
                for (EquipmentInventorySlot slot : slots)
                {
                        Item item =
                                        equipment.getItem(slot.getSlotIdx());

                        String slotName =
                                        slot.name().toLowerCase(Locale.ROOT);

                        result.append(slotName).append(": ");

                        // Handle empty equipment slots
                        if (item == null || item.getId() <= 0)
                        {
                                result.append("Empty\n\n");
                                continue;
                        }

                        int itemId = item.getId();

                        String itemName = itemManager
                                        .getItemComposition(itemId)
                                        .getName();

                        long price =
                                        itemManager.getItemPrice(itemId);

                        result.append(itemName).append("\n");

                        // Retrieve estimated item value
                        if (price > 0)
                        {
                                totalValue += price * item.getQuantity();

                                result.append("Value: ")
                                                .append(
                                                                String.format(
                                                                                Locale.US,
                                                                                "%,d",
                                                                                price
                                                                )
                                                )
                                                .append(" GP each\n");
                        }
                        else
                        {
                                unknownPrices++;

                                result.append("Value: Unavailable\n");
                        }

                        // Retrieve item equipment bonuses
                        ItemStats stats =
                                        itemManager.getItemStats(itemId);

                        if (stats != null &&
                                        stats.getEquipment() != null)
                        {
                                ItemEquipmentStats bonuses =
                                                stats.getEquipment();

                                // Melee attack bonuses
                                result.append("Attack: ")
                                                .append("Stab ")
                                                .append(bonuses.getAstab())
                                                .append(" | Slash ")
                                                .append(bonuses.getAslash())
                                                .append(" | Crush ")
                                                .append(bonuses.getAcrush())
                                                .append("\n");

                                // Magic and ranged attack bonuses
                                result.append("Magic: ")
                                                .append(bonuses.getAmagic())
                                                .append(" | Ranged: ")
                                                .append(bonuses.getArange())
                                                .append("\n");

                                // Melee defence bonuses
                                result.append("Defence: ")
                                                .append("Stab ")
                                                .append(bonuses.getDstab())
                                                .append(" | Slash ")
                                                .append(bonuses.getDslash())
                                                .append(" | Crush ")
                                                .append(bonuses.getDcrush())
                                                .append("\n");

                                // Magic and ranged defence
                                result.append("Magic Def: ")
                                                .append(bonuses.getDmagic())
                                                .append(" | Ranged Def: ")
                                                .append(bonuses.getDrange())
                                                .append("\n");

                                // Strength and prayer
                                result.append("Strength: ")
                                                .append(bonuses.getStr())
                                                .append(" | Prayer: ")
                                                .append(bonuses.getPrayer())
                                                .append("\n");

                                // Ranged strength and magic damage
                                result.append("Ranged Str: ")
                                                .append(bonuses.getRstr())
                                                .append(" | Magic Dmg: ")
                                                .append(bonuses.getMdmg())
                                                .append("\n");
                        }
                        else
                        {
                                result.append("Stats unavailable\n");
                        }

                        result.append("\n");
                }

                // Total equipment valuation
                result.insert(
                                0,
                                "Estimated equipment value: "
                                                + String.format(Locale.US, "%,d", totalValue)
                                                + " GP\n"
                                                + "Slots without prices: "
                                                + unknownPrices
                                                + "\n\n"
                );

                // Capture the currently logged-in player profile
                GearSmithPlayerProfile profile =
                                GearSmithPlayerProfile.capture(client);

                // Initialize account-aware recommendation engine
                GearSmithUpgradeEngine upgradeEngine =
                                new GearSmithUpgradeEngine(
                                                profile,
                                                itemManager,
                                                new GearSmithOwnership(
                                                        client.getItemContainer(InventoryID.INV),
                                                        bankOpen() ? client.getItemContainer(InventoryID.BANK) : null,
                                                        equipment)
                                );

                // Generate recommendations across equipment slots
                AnalysisOptions selected = options;
                GearSmithAnalysis recommendations =
                                upgradeEngine.analyzeEquipment(
                                                equipment,
                                                selected.budget,
                                                selected.style,
                                                selected.preserveSets
                                );

                // Request item sprites on the client thread. Swing mutations
                // are dispatched separately, after the immutable plan is ready.
                Map<Integer, AsyncBufferedImage> sprites = new HashMap<>();
                for (GearSmithAnalysis.Card card : recommendations.upgrades)
                {
                        requestSprite(sprites, card.currentId);
                        requestSprite(sprites, card.itemId);
                }
                for (GearSmithAnalysis.Goal goal : recommendations.goals)
                {
                        requestSprite(sprites, goal.itemId);
                }
                String gearText = result.toString();
                String playerText = profile.toDisplayText();
                SwingUtilities.invokeLater(() ->
                {
                        if (panel == target)
                        {
                                target.setAnalysis(recommendations, sprites, gearText, playerText);
                        }
                });
        }

        private void requestSprite(Map<Integer, AsyncBufferedImage> sprites, int itemId)
        {
                if (itemId > 0 && !sprites.containsKey(itemId))
                {
                        sprites.put(itemId, itemManager.getImage(itemId));
                }
        }

        // Update all tabs with a common status message
        private void updatePanel(
                        GearSmithPanel target,
                        String message)
        {
                updatePanel(
                                target,
                                message,
                                message,
                                message
                );
        }

        // Update individual tabs on the Swing thread
        private void updatePanel(
                        GearSmithPanel target,
                        String upgrades,
                        String equipment,
                        String player)
        {
                SwingUtilities.invokeLater(() ->
                {
                        if (panel == target)
                        {
                                target.setAnalysis(
                                                upgrades,
                                                equipment,
                                                player
                                );
                        }
                });
        }

        // Create temporary GearSmith anvil icon
        private BufferedImage createIcon()
        {
                BufferedImage image = new BufferedImage(
                                16,
                                16,
                                BufferedImage.TYPE_INT_ARGB
                );

                Graphics2D graphics = image.createGraphics();

                try
                {
                        graphics.setColor(
                                        new Color(217, 174, 96)
                        );

                        graphics.fillRect(1, 3, 14, 3);
                        graphics.fillRect(4, 6, 8, 3);
                        graphics.fillRect(6, 9, 4, 4);
                        graphics.fillRect(3, 13, 10, 2);
                }
                finally
                {
                        graphics.dispose();
                }

                return image;
        }
}
