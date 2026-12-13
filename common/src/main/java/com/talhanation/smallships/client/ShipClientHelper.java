package com.talhanation.smallships.client;

import com.talhanation.smallships.config.SmallShipsConfig;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.util.Objects;

public final class ShipClientHelper {
    private ShipClientHelper() {
    }

    public static Object onAddPassenger(Entity entity, Object currentPreviousCameraType) {
        if (SmallShipsConfig.Client.shipGeneralCameraAutoThirdPerson.get()
                && Objects.equals(Minecraft.getInstance().player, entity)) {
            CameraType prev = Minecraft.getInstance().options.getCameraType();
            Minecraft.getInstance().options.setCameraType(CameraType.THIRD_PERSON_BACK);
            return prev;
        }
        return currentPreviousCameraType;
    }

    public static void onRemovePassenger(Entity entity, Object previousCameraType) {
        if (SmallShipsConfig.Client.shipGeneralCameraAutoThirdPerson.get()
                && Objects.equals(Minecraft.getInstance().player, entity)
                && previousCameraType instanceof CameraType cameraType) {
            Minecraft.getInstance().options.setCameraType(cameraType);
        }
    }

    public static Player getClientDriver(Player player) {
        Player instancePlayer = Minecraft.getInstance().player;
        return player.equals(instancePlayer) ? player : null;
    }
}
