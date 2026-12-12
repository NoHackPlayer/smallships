package com.talhanation.smallships.client.option;

import com.mojang.blaze3d.platform.InputConstants;
import com.talhanation.smallships.SmallShipsMod;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

public class ModGameOptions {
    public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(SmallShipsMod.MOD_ID, "smallships"));

    public static final KeyMapping SAIL_KEY = new KeyMapping("key.smallships.ship_sail", InputConstants.Type.KEYBOARD, InputConstants.KEY_R, CATEGORY);
    public static final KeyMapping ENTER_CANNON_BARREL_KEY = new KeyMapping("key.smallships.cannon_barrel_enter", InputConstants.Type.KEYBOARD, InputConstants.KEY_F, CATEGORY);
}
