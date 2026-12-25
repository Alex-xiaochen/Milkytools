package com.milky.milkytools.config;

import com.milky.milkytools.MilkytoolsClient;
import fi.dy.masa.malilib.gui.GuiConfigsBase;
import fi.dy.masa.malilib.gui.GuiConfigsBase.ConfigOptionWrapper;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.gui.widgets.WidgetListConfigOptions;
import fi.dy.masa.malilib.registry.Registry;
import fi.dy.masa.malilib.util.data.ModInfo;

import java.util.List;

public class ConfigUi extends GuiConfigsBase {
    private static ConfigGuiTab currentTab = ConfigGuiTab.ALL;

    public ConfigUi() {
        super(10, 50, MilkytoolsClient.MOD_ID, null, MilkytoolsClient.MOD_NAME, MilkytoolsClient.MOD_NAME);
    }

    public static void initMalilibConfig() {
        Registry.CONFIG_SCREEN.registerConfigScreenFactory(
                new ModInfo(MilkytoolsClient.MOD_ID, MilkytoolsClient.MOD_NAME, ConfigUi::new)
        );
    }

    @Override
    public void initGui() {
        super.initGui();

        int x = 10;
        int y = 26;

        for (ConfigGuiTab tab : ConfigGuiTab.values()) {
            x += this.createButton(x, y, -1, tab);
        }
    }

    private int createButton(int x, int y, int width, ConfigGuiTab tab) {
        ButtonGeneric button = new ButtonGeneric(x, y, width, 20, tab.displayName);
        button.setEnabled(ConfigUi.currentTab != tab);
        this.addButton(button, (buttonBase, mouseButton) -> {
            ConfigUi.currentTab = tab;
            this.getListWidget().resetScrollbarPosition();
            this.initGui();
            // malilib 0.31（26.4）起按钮回调改为 IButtonActionHandler#handleAction，需要返回是否已处理。
            //? if >=26.4 {
            /*return true;*/
            //?}
        });

        return button.getWidth() + 2;
    }

    @Override
    protected WidgetListConfigOptions createListWidget(int x, int y) {
        return new FeatureList(x, y, getBrowserWidth(), getBrowserHeight(), getConfigWidth(), this);
    }

    @Override
    public List<ConfigOptionWrapper> getConfigs() {
        return switch (currentTab) {
            case ALL -> ConfigOptionWrapper.createFor(Configs.TOGGLE_LIST);
            case HOTKEYS -> ConfigOptionWrapper.createFor(Configs.KEY_LIST);
            case PORTING -> ConfigOptionWrapper.createFor(Configs.PORTED_CONFIGS);
            case CARPET_HELPER -> ConfigOptionWrapper.createFor(Configs.CARPET_HELPER_CONFIGS);
        };
    }

    @Override
    protected void onSettingsChanged() {
        super.onSettingsChanged();
        Configs.INSTANCE.save();
    }

    @Override
    public void removed() {
        Configs.INSTANCE.save();
        super.removed();
    }

    private enum ConfigGuiTab {
        ALL("全部工具"),
        HOTKEYS("工具热键"),
        PORTING("移植"),
        CARPET_HELPER("Carpet辅助");

        private final String displayName;

        ConfigGuiTab(String displayName) {
            this.displayName = displayName;
        }
    }
}
