package com.hetun.hetuncommands.client;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

import com.hetun.hetuncommands.client.gui.HetunConfigScreen;

/**
 * ModMenu 集成入口。
 * <p>
 * 这个类放在<b>客户端源集</b>里，并且 {@code fabric.mod.json} 只把它登记在 {@code modmenu} 入口点下：
 * 专用服务器上 ModMenu 不存在、也不会去读这个入口点，因此不会加载到任何客户端类，
 * 模组"服务器装、原版客户端用"的前提不受影响。
 */
public class HetunCommandsModMenu implements ModMenuApi {
	@Override
	public ConfigScreenFactory<?> getModConfigScreenFactory() {
		return HetunConfigScreen::new;
	}
}
