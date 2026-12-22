package com.gearsmith;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import java.util.Map;
import java.util.HashMap;
import java.util.concurrent.atomic.AtomicLong;
import net.runelite.client.util.AsyncBufferedImage;

import javax.imageio.ImageIO;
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
import net.runelite.client.config.ConfigManager;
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

        @Inject
        private ConfigManager configManager;

        // Plugin state
        private NavigationButton navigationButton;

        private volatile GearSmithPanel panel;
        private boolean refreshPending;
        private boolean lastBankOpen;
        private boolean waitingForEquipment = true;
        private static final int PROGRESS_INTERVAL = 10;
        private static final int PRICE_INTERVAL = 120;
        private int priceTicks;
        private GearSmithOwnership lastOwnership;
        private GearSmithPreferences lastAnalyzedOptions;
        private boolean analysisReady;
        private final AtomicLong requests = new AtomicLong();
        private int progressTicks;
        private int dataRetries;
        private boolean incompleteCatalogData;
        private GearSmithPlayerProfile lastProfile;
        private volatile long generation;
        private volatile Object lifecycle = new Object();

        private volatile GearSmithPreferences options = GearSmithPreferences.defaults();

        // Plugin startup
        @Override
        protected void startUp()
        {
                options = GearSmithPreferences.load(configManager);
                refreshPending = false;
                lastBankOpen = false;
                waitingForEquipment = true;
                progressTicks = 0;
                dataRetries = 0;
                incompleteCatalogData = false;
                lastProfile = null;
                lastOwnership = null;
                lastAnalyzedOptions = null;
                analysisReady = false;
                priceTicks = 0;
                generation++;
                final Object session = new Object();
                lifecycle = session;

                panel = new GearSmithPanel((value, style, preserveSets, nextTier, priority) ->
                {
                        if (lifecycle != session) return;
                        GearSmithPreferences selected = new GearSmithPreferences(value, style, preserveSets, nextTier, priority);
                        options = selected;
                        selected.save(configManager);

                        scheduleRefresh();
                }, options);

                navigationButton = NavigationButton.builder()
                                .tooltip("GearSmith")
                                .icon(createIcon())
                                .priority(10)
                                .panel(panel)
                                .build();

                clientToolbar.addNavigation(navigationButton);

                scheduleRefresh();

                log.info("GearSmith started successfully.");
        }

        // Plugin shutdown
        @Override
        protected void shutDown()
        {
                lifecycle = new Object();
                generation++;
                panel = null;
                lastProfile = null;
                lastOwnership = null;
                lastAnalyzedOptions = null;
                analysisReady = false;
                priceTicks = 0;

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
                generation++;
                lastProfile = null;
                lastOwnership = null;
                lastAnalyzedOptions = null;
                analysisReady = false;
                priceTicks = 0;
                progressTicks = 0;
                dataRetries = 0;
                incompleteCatalogData = false;
                if (client.getGameState() != GameState.LOGGED_IN)
                {
                        clearAccount();
                }
                else
                {
                        scheduleRefresh();
                }
        }

        // Only execute queued work belonging to the current panel and game session.
        private void scheduleRefresh()
        {
                GearSmithPanel target = panel;
                long requestedGeneration = generation;
                if (target == null) return;
                long request = requests.incrementAndGet();
                clientThread.invokeLater(() ->
                {
                        if (panel == target && generation == requestedGeneration && requests.get() == request)
                        {
                                refreshPending = false;
                                dataRetries = 0;
                                refreshEquipment(true);
                        }
                });
        }

        private void clearAccount()
        {
                refreshPending = false;
                lastBankOpen = false;
                waitingForEquipment = true;
                lastProfile = null;
                lastOwnership = null;
                lastAnalyzedOptions = null;
                analysisReady = false;
                priceTicks = 0;
                progressTicks = 0;
                dataRetries = 0;
                incompleteCatalogData = false;
                GearSmithPanel target = panel;
                if (target != null) updatePanel(target, "Waiting for player login...");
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
                        // Defensive fallback if a state-change notification was missed.
                        if (!waitingForEquipment || lastProfile != null)
                        {
                                generation++;
                                clearAccount();
                        }
                        return;
                }
                boolean open = bankOpen();
                boolean refreshPrices = ++priceTicks >= PRICE_INTERVAL;
                // Forget the previous open-bank snapshot before any new work.
                if (lastBankOpen && !open) lastOwnership = null;
                // If login fired before WORN was available, retry once data
                // appears, even when no equipment-container event was observed.
                boolean equipmentReady = waitingForEquipment &&
                        client.getItemContainer(InventoryID.WORN) != null;
                if (refreshPending || open != lastBankOpen || equipmentReady)
                {
                        refreshPending = false;
                        lastBankOpen = open;
                        refreshEquipment(refreshPrices || equipmentReady);
                }
                else if (refreshPrices)
                {
                        refreshEquipment(true);
                }
                else if (++progressTicks >= PROGRESS_INTERVAL)
                {
                        progressTicks = 0;
                        // Compare real levels, quest and diary flags. No optimizer on unchanged progress.
                        if (client.getLocalPlayer() != null)
                        {
                                try
                                {
                                        GearSmithPlayerProfile current = GearSmithPlayerProfile.capture(client);
                                        if (!current.sameProgress(lastProfile)) refreshEquipment(false);
                                        else if (incompleteCatalogData && dataRetries < 2)
                                        {
                                                dataRetries++;
                                                refreshEquipment(true);
                                        }
                                }
                                catch (RuntimeException exception)
                                {
                                        log.warn("Unable to check GearSmith progression.", exception);
                                }
                        }
                }
        }

        // Read equipment and generate recommendations
        private void refreshEquipment(boolean force)
        {
                GearSmithPanel target = panel;
                try
                {
                        analyzeEquipment(force);
                }
                catch (RuntimeException exception)
                {
                        analysisReady = false;
                        lastOwnership = null;
                        priceTicks = 0;
                        log.warn("GearSmith analysis failed.", exception);
                        if (target != null && panel == target)
                                updatePanel(target, "Analysis unavailable. Click Analyze to retry.");
                }
        }

        private void analyzeEquipment(boolean force)
        {
                GearSmithPanel target = panel;

                if (target == null)
                {
                        return;
                }

                if (client.getGameState() != GameState.LOGGED_IN)
                {
                        waitingForEquipment = true;
                        analysisReady = false;
                        lastOwnership = null;
                        updatePanel(
                                        target,
                                        "Waiting for player login..."
                        );

                        return;
                }

                if (client.getLocalPlayer() == null || client.getLocalPlayer().getName() == null
                        || client.getLocalPlayer().getName().trim().isEmpty()
                        || client.getAccountType() == null)
                {
                        waitingForEquipment = true;
                        analysisReady = false;
                        lastOwnership = null;
                        updatePanel(target, "Waiting for player data...");
                        return;
                }

                final long requestGeneration = generation;
                ItemContainer equipment =
                                client.getItemContainer(InventoryID.WORN);

                if (equipment == null)
                {
                        waitingForEquipment = true;
                        analysisReady = false;
                        lastOwnership = null;
                        updatePanel(
                                        target,
                                        "Waiting for equipment data..."
                        );

                        return;
                }

                waitingForEquipment = false;
                progressTicks = 0;
                GearSmithPlayerProfile profile = GearSmithPlayerProfile.capture(client);
                boolean open = bankOpen();
                GearSmithOwnership snapshot = new GearSmithOwnership(
                        client.getItemContainer(InventoryID.INV),
                        open ? client.getItemContainer(InventoryID.BANK) : null, equipment);
                GearSmithPreferences selected = options;
                if (!force && analysisReady && lastAnalyzedOptions == selected &&
                        profile.sameProgress(lastProfile) && snapshot.sameContents(lastOwnership))
                        return;
                lastBankOpen = open;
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

                GearSmithUpgradeEngine upgradeEngine =
                        new GearSmithUpgradeEngine(profile, itemManager, snapshot);

                GearSmithAnalysis recommendations =
                                upgradeEngine.analyzeEquipment(
                                                equipment,
                                                selected.budget,
                                                selected.style,
                                                selected.preserveSets,
                                                selected.nextTier,
                                                selected.priority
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
                // Only a successfully computed result becomes a reusable snapshot.
                lastOwnership = snapshot;
                lastProfile = profile;
                lastAnalyzedOptions = selected;
                analysisReady = true;
                priceTicks = 0;
                incompleteCatalogData = upgradeEngine.hasUnavailableCatalogData();
                String gearText = result.toString();
                String playerText = profile.toDisplayText();
                SwingUtilities.invokeLater(() ->
                {
                        if (panel == target && generation == requestGeneration && options == selected)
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
                final long statusGeneration = generation;
                SwingUtilities.invokeLater(() ->
                {
                        if (panel == target && generation == statusGeneration)
                        {
                                target.setAnalysis(
                                                upgrades,
                                                equipment,
                                                player
                                );
                        }
                });
        }

        // Load the bundled GearSmith sidebar icon.
        private BufferedImage createIcon()
        {
                try (InputStream stream =
                                getClass().getResourceAsStream("/com/gearsmith/icon.png"))
                {
                        if (stream != null)
                        {
                                BufferedImage original = ImageIO.read(stream);
                                if (original != null)
                                {
                                        BufferedImage icon = new BufferedImage(
                                                        16, 16, BufferedImage.TYPE_INT_ARGB);
                                        Graphics2D graphics = icon.createGraphics();
                                        try
                                        {
                                                graphics.setRenderingHint(
                                                                RenderingHints.KEY_INTERPOLATION,
                                                                RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                                                graphics.drawImage(original, 0, 0, 16, 16, null);
                                        }
                                        finally
                                        {
                                                graphics.dispose();
                                        }
                                        return icon;
                                }
                        }
                }
                catch (IOException exception)
                {
                        log.warn("Unable to load GearSmith icon.", exception);
                }

                log.warn("GearSmith icon unavailable. Using fallback.");
                BufferedImage fallback = new BufferedImage(
                                16, 16, BufferedImage.TYPE_INT_ARGB);
                Graphics2D graphics = fallback.createGraphics();
                try
                {
                        graphics.setColor(new Color(217, 174, 96));
                        graphics.fillRect(1, 3, 14, 3);
                        graphics.fillRect(4, 6, 8, 3);
                        graphics.fillRect(6, 9, 4, 4);
                        graphics.fillRect(3, 13, 10, 2);
                }
                finally
                {
                        graphics.dispose();
                }
                return fallback;
        }
}
