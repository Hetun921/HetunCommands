package com.hetun.hetuncommands.back;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/**
 * 一个可以返回的地点：维度 + 精确坐标 + 朝向。
 */
public record BackPoint(ResourceKey<Level> dimension, double x, double y, double z, float yRot, float xRot) {
	public static final Codec<BackPoint> CODEC = RecordCodecBuilder.create(
		instance -> instance.group(
			Level.RESOURCE_KEY_CODEC.fieldOf("dimension").forGetter(BackPoint::dimension),
			Codec.DOUBLE.fieldOf("x").forGetter(BackPoint::x),
			Codec.DOUBLE.fieldOf("y").forGetter(BackPoint::y),
			Codec.DOUBLE.fieldOf("z").forGetter(BackPoint::z),
			Codec.FLOAT.fieldOf("yaw").forGetter(BackPoint::yRot),
			Codec.FLOAT.fieldOf("pitch").forGetter(BackPoint::xRot)
		).apply(instance, BackPoint::new)
	);
}
