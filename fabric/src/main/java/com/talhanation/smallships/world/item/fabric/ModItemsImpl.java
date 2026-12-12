package com.talhanation.smallships.world.item.fabric;

import com.talhanation.smallships.SmallShipsMod;
import com.talhanation.smallships.config.SmallShipsConfig;
import com.talhanation.smallships.world.entity.ship.*;
import com.talhanation.smallships.world.item.*;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

@SuppressWarnings({"CodeBlock2Expr", "UnstableApiUsage"})
public class ModItemsImpl {
    private static final Map<String, Item> entries = new HashMap<>();

    public static Item getItem(String id) {
        return entries.get(id);
    }

    static {
        if (SmallShipsConfig.Common.smallshipsItemGroupEnable.get()) {
            //CUSTOM CREATIVE MENU TAB
            ResourceKey<CreativeModeTab> creativeModeTab = ResourceKey.create(Registries.CREATIVE_MODE_TAB, Identifier.fromNamespaceAndPath(SmallShipsMod.MOD_ID, "creative_mode_tab"));

            CreativeModeTab customCreativeModeTab = FabricCreativeModeTab.builder()
                    .title(Component.translatable(creativeModeTab.identifier().toString().replace(":", ".")))
                    .icon(() -> new ItemStack(ModItems.CANNON))
                    .displayItems((itemDisplayParameters, output) -> itemDisplayParameters.holders()
                            .lookup(Registries.ITEM)
                            .ifPresent(registryLookup -> registryLookup.listElementIds()
                                    .filter(itemResourceKey -> SmallShipsMod.MOD_ID.equals(itemResourceKey.identifier().getNamespace()))
                                    .forEach(itemResourceKey -> output.accept(BuiltInRegistries.ITEM.getOrThrow(itemResourceKey).value()))
                            ))
                    .build();

            Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, creativeModeTab, customCreativeModeTab);
        } else {
            //VANILLA CREATIVE MENU TAB
            CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COLORED_BLOCKS).register(entries -> {
                entries.insertBefore(Items.WHITE_BANNER, ModItems.SAIL);
            });

            CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.COMBAT).register(entries -> {
                entries.insertAfter(Items.CROSSBOW, ModItems.CANNON, ModItems.CANNON_BALL);
            });

            CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(entries -> {
                List<Item> shipItems = new ArrayList<>();
                for (Ship.Type type : Ship.Type.values()) {
                    shipItems.add(ModItems.COG_ITEMS.get(type));
                    shipItems.add(ModItems.BRIGG_ITEMS.get(type));
                    shipItems.add(ModItems.GALLEY_ITEMS.get(type));
                    shipItems.add(ModItems.DRAKKAR_ITEMS.get(type));
                }
                entries.insertBefore(Items.RAIL, shipItems.toArray(Item[]::new));
            });
        }

        register("sail", SailItem::new, new Item.Properties().stacksTo(16));

        register("cannon", CannonItem::new, new Item.Properties().stacksTo(1));
        register("cannon_ball", CannonBallItem::new, new Item.Properties().stacksTo(16));

        for (Ship.Type type: Ship.Type.values()) {
            String name = type.getName().replaceAll("[^a-z0-9_.-]", "_");
            register(name + "_" + CogEntity.ID, (prop) -> new CogItem(Ship.Type.byName(name), prop), new Item.Properties().stacksTo(1));
            register(name + "_" + BriggEntity.ID, (prop) -> new BriggItem(Ship.Type.byName(name), prop), new Item.Properties().stacksTo(1));
            register(name + "_" + GalleyEntity.ID, (prop) -> new GalleyItem(Ship.Type.byName(name), prop), new Item.Properties().stacksTo(1));
            register(name + "_" + DrakkarEntity.ID, (prop) -> new DrakkarItem(Ship.Type.byName(name), prop), new Item.Properties().stacksTo(1));
        }
    }

    private static void register(String id, Function<Item.Properties, Item> factory, Item.Properties properties) {
        ResourceKey<Item> rk = ResourceKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(SmallShipsMod.MOD_ID, id));
        Item item = factory.apply(properties.setId(rk));
        entries.put(id, Registry.register(BuiltInRegistries.ITEM, rk, item));
    }
}
