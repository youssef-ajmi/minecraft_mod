package com.example.item;

import java.util.List;
import java.util.function.Function;

import com.example.ExampleMod;

import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;

import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.component.ItemLore;

/**
 * Holds every custom item added by this mod.
 * Call ModItems.initialize() once from the mod's onInitialize() method.
 */
public class ModItems {

	// Slightly below raw Netherite stats (3.0 -> 2.5 damage) since Solar Flame Dance
	// already grants free bonus damage + ignite on top of whatever the wielder enchants it with.
	public static final Item SUN_BREATHERS_BLADE = register(
			"sun_breathers_blade",
			SunBreathersBladeItem::new,
			new Item.Properties()
					.sword(ToolMaterial.NETHERITE, 2.5F, -2.4F)
					.component(DataComponents.LORE,
							new ItemLore(
									List.of(Component.translatable("item.sunbreathersblade.sun_breathers_blade.lore"))))
	);

	/**
	 * Helper method that registers any item type using an id, a factory and some properties.
	 */
	public static <T extends Item> T register(String name, Function<Item.Properties, T> itemFactory, Item.Properties settings) {
		ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(ExampleMod.MOD_ID, name));
		T item = itemFactory.apply(settings.setId(itemKey));
		Registry.register(BuiltInRegistries.ITEM, itemKey, item);
		return item;
	}

	public static void initialize() {
		ExampleMod.LOGGER.info("Registering items for " + ExampleMod.MOD_ID);

		// Add the sword to the "Combat" tab in the creative inventory.
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT)
				.register(creativeTab -> creativeTab.accept(SUN_BREATHERS_BLADE));
	}
}