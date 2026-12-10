package com.hetun.hetuncommands.home;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import com.hetun.hetuncommands.back.BackPoint;

/**
 * 一个传送点：位置（维度 + 精确坐标 + 朝向）+ 可选描述。
 */
public record Home(BackPoint point, String description) {
	public static final Codec<Home> CODEC = RecordCodecBuilder.create(
		instance -> instance.group(
			BackPoint.CODEC.fieldOf("point").forGetter(Home::point),
			Codec.STRING.optionalFieldOf("description", "").forGetter(Home::description)
		).apply(instance, Home::new)
	);
}
