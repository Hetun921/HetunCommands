package com.hetun.hetuncommands.client.gui;

import java.util.function.Consumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.network.chat.Component;

import com.hetun.hetuncommands.config.HetunConfig;

/**
 * ModMenu 里的设置界面。
 * <p>
 * 直接继承原版的 {@link OptionsSubScreen}：标题栏、可滚动内容区、底部"完成"按钮都由原版处理，
 * 省掉自己对着 26.3 新的 render-state 模型画背景和布局。选项本身用普通按钮自定义文案，
 * 不引入 Cloth Config 之类的额外模组依赖。
 * <p>
 * 每次改动都立即写回 {@code config/hetuncommands.json}，所以不需要额外的"保存"按钮。
 */
public class HetunConfigScreen extends OptionsSubScreen {
	private static final int OPTION_WIDTH = 310;

	/** 与 {@code PermissionLevel.byId} 的 0～4 对应，用于按钮文案。 */
	private static final String[] LEVEL_NAMES = {"所有人", "OP", "管理员", "高级管理员", "服主"};

	public HetunConfigScreen(Screen parent) {
		super(parent, Minecraft.getInstance().options, Component.literal("HetunCommands 设置"));
	}

	@Override
	protected void addOptions() {
		HetunConfig config = HetunConfig.get();

		this.list.addHeader(Component.literal("改动会立即写入 config/hetuncommands.json；启用开关需重进世界或重启服务器后生效"));
		this.list.addBig(toggle("启用 /back", config.enableBack, value -> config.enableBack = value));
		this.list.addBig(toggle("死亡时记录返回点（/back 可回到死亡地点）", config.backRecordDeath, value -> config.backRecordDeath = value));
		this.list.addBig(toggle("启用 /home", config.enableHome, value -> config.enableHome = value));
		this.list.addBig(toggle("启用 /warp", config.enableWarp, value -> config.enableWarp = value));
		this.list.addBig(permissionLevelButton());
		this.list.addHeader(Component.literal("权限等级仅对专用服务器生效；单人存档与局域网联机不受限制"));
	}

	/** 布尔开关：按钮文字直接写明当前状态，点一下翻转并落盘。 */
	private static Button toggle(String label, boolean initial, Consumer<Boolean> setter) {
		boolean[] state = {initial};

		return Button.builder(toggleText(label, state[0]), button -> {
			state[0] = !state[0];
			button.setMessage(toggleText(label, state[0]));
			setter.accept(state[0]);
			HetunConfig.save();
		}).width(OPTION_WIDTH).build();
	}

	private static Component toggleText(String label, boolean enabled) {
		return Component.literal(label + "：" + (enabled ? "开" : "关"));
	}

	/** 权限等级：在 0～4 之间循环，点一次加一级，到顶回到 0。 */
	private static Button permissionLevelButton() {
		int[] level = {HetunConfig.clampLevel(HetunConfig.get().warpPermissionLevel)};

		return Button.builder(levelText(level[0]), button -> {
			level[0] = (level[0] + 1) % (HetunConfig.MAX_PERMISSION_LEVEL + 1);
			button.setMessage(levelText(level[0]));
			HetunConfig.get().warpPermissionLevel = level[0];
			HetunConfig.save();
		}).width(OPTION_WIDTH).build();
	}

	private static Component levelText(int level) {
		int safe = HetunConfig.clampLevel(level);
		return Component.literal("/warp 编辑权限等级：" + safe + "（" + LEVEL_NAMES[safe] + "）");
	}
}
