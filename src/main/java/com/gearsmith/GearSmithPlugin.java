package com.gearsmith;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Locale;
import javax.inject.Inject;
import javax.swing.SwingUtilities;

import lombok.extern.slf4j.Slf4j;

import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.EquipmentInventorySlot;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.ItemContainerChanged;

import net.runelite.client.callback.ClientThread;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.game.ItemManager;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.game.ItemStats;
import net.runelite.client.game.ItemEquipmentStats;

@Slf4j
@PluginDescriptor(
		name = "GearSmith",
		description = "Forge your path to better gear.",
		tags = {"gear", "equipment", "upgrades", "calculator"}
)
public class GearSmithPlugin extends Plugin
{
	@Inject
	private ClientToolbar clientToolbar;

	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private ItemManager itemManager;

	private NavigationButton navigationButton;
	private volatile GearSmithPanel panel;

	@Override
	protected void startUp()
	{
		panel = new GearSmithPanel(
				() -> clientThread.invokeLater(this::refreshEquipment)
		);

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

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		clientThread.invokeLater(this::refreshEquipment);
	}

	@Subscribe
	public void onItemContainerChanged(ItemContainerChanged event)
	{
		if (event.getContainerId() == InventoryID.WORN)
		{
			refreshEquipment();
		}
	}

	private void refreshEquipment()
	{
		GearSmithPanel target = panel;

		if (target == null)
		{
			return;
		}

		if (client.getGameState() != GameState.LOGGED_IN)
		{
			updatePanel(target, "Waiting for player login...");
			return;
		}

		ItemContainer equipment =
				client.getItemContainer(InventoryID.WORN);

		if (equipment == null)
		{
			updatePanel(target, "Waiting for equipment data...");
			return;
		}

		StringBuilder result = new StringBuilder();
		long totalValue = 0;
		int unknownPrices = 0;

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

		for (EquipmentInventorySlot slot : slots)
		{
			Item item = equipment.getItem(slot.getSlotIdx());

			String slotName = slot.name()
					.toLowerCase(Locale.ROOT);

			result.append(slotName).append(": ");

			if (item == null || item.getId() <= 0)
			{
				result.append("Empty\n\n");
				continue;
			}

			int itemId = item.getId();

			String itemName = itemManager
					.getItemComposition(itemId)
					.getName();

			long price = itemManager.getItemPrice(itemId);

			result.append(itemName).append("\n");

			if (price > 0)
			{
				totalValue += price * item.getQuantity();

				result.append("Value: ")
						.append(String.format(Locale.US, "%,d", price))
						.append(" GP each\n");
			}
			else
			{
				unknownPrices++;
				result.append("Value: Unavailable\n");
			}

			ItemStats stats = itemManager.getItemStats(itemId);

			if (stats != null && stats.getEquipment() != null)
			{
				ItemEquipmentStats bonuses = stats.getEquipment();

				result.append("Attack: ")
						.append("Stab ").append(bonuses.getAstab())
						.append(" | Slash ").append(bonuses.getAslash())
						.append(" | Crush ").append(bonuses.getAcrush())
						.append("\n");

				result.append("Magic: ")
						.append(bonuses.getAmagic())
						.append(" | Ranged: ")
						.append(bonuses.getArange())
						.append("\n");

				result.append("Defence: ")
						.append("Stab ").append(bonuses.getDstab())
						.append(" | Slash ").append(bonuses.getDslash())
						.append(" | Crush ").append(bonuses.getDcrush())
						.append("\n");

				result.append("Magic Def: ")
						.append(bonuses.getDmagic())
						.append(" | Ranged Def: ")
						.append(bonuses.getDrange())
						.append("\n");

				result.append("Strength: ")
						.append(bonuses.getStr())
						.append(" | Prayer: ")
						.append(bonuses.getPrayer())
						.append("\n");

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
				new GearSmithUpgradeEngine(client, itemManager);

		Item currentWeapon = equipment.getItem(
				EquipmentInventorySlot.WEAPON.getSlotIdx()
		);

		result.insert(
				0,
				upgradeEngine.recommendWeapons(currentWeapon)
		);
		updatePanel(target, result.toString());
	}

	private void updatePanel(GearSmithPanel target, String text)
	{
		SwingUtilities.invokeLater(() ->
		{
			if (panel == target)
			{
				target.setEquipment(text);
			}
		});
	}

	private BufferedImage createIcon()
	{
		BufferedImage image = new BufferedImage(
				16, 16, BufferedImage.TYPE_INT_ARGB
		);

		Graphics2D graphics = image.createGraphics();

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

		return image;
	}
}