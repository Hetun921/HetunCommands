package com.hetun.hetuncommands.mixin;

import java.util.Set;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.commands.LookAt;
import net.minecraft.server.commands.TeleportCommand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Relative;

import com.hetun.hetuncommands.back.BackPoints;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 只捕获指令（/tp、/teleport，以及 /execute ... run tp 等）产生的传送。
 * 传送门、末影珍珠不走这个方法，因此不会被记录；
 * /back 自己也不用这个方法，它由 BackCommand 主动记录（见 BackCommand#back）。
 */
@Mixin(TeleportCommand.class)
public class TeleportCommandMixin {
	@Inject(
		method = "performTeleport(Lnet/minecraft/commands/CommandSourceStack;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/server/level/ServerLevel;DDDLjava/util/Set;FFLnet/minecraft/server/commands/LookAt;)V",
		at = @At("HEAD")
	)
	private static void hetuncommands$rememberBeforeTeleport(
		CommandSourceStack source,
		Entity victim,
		ServerLevel level,
		double x,
		double y,
		double z,
		Set<Relative> relatives,
		float yRot,
		float xRot,
		LookAt lookAt,
		CallbackInfo info
	) {
		if (victim instanceof ServerPlayer player) {
			BackPoints.remember(player);
		}
	}
}
