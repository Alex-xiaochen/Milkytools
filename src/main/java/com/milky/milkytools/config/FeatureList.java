package com.milky.milkytools.config;

import fi.dy.masa.malilib.config.IConfigBase;
import fi.dy.masa.malilib.config.options.ConfigBooleanHotkeyed;
import fi.dy.masa.malilib.gui.GuiConfigsBase.ConfigOptionWrapper;
import fi.dy.masa.malilib.gui.button.ButtonGeneric;
import fi.dy.masa.malilib.gui.widgets.WidgetConfigOption;
import fi.dy.masa.malilib.gui.widgets.WidgetListConfigOptions;
//? if >=26.4.1 {
/*import fi.dy.masa.malilib.gui.widgets.WidgetLabel;*/
//?}

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

final class FeatureList extends WidgetListConfigOptions {
    private static final int BUTTON_SPACE = 22;
    private static final int PARAMETER_INDENT = BUTTON_SPACE + 14;
    private final Set<ConfigBooleanHotkeyed> expanded = new HashSet<>();
    private final Set<ConfigBooleanHotkeyed> searchExpanded = new HashSet<>();
    private String lastFilter = "";

    FeatureList(int x, int y, int width, int height, int configWidth, ConfigUi screen) {
        super(x, y, width, height, configWidth,
                //? if <26.4 {
                0.0F,
                //?}
                false, screen);
    }

    @Override
    protected void addNonFilteredContents(Collection<ConfigOptionWrapper> entries) {
        addGroups(entries, "");
    }

    @Override
    protected void addFilteredContents(Collection<ConfigOptionWrapper> entries) {
        addGroups(entries, getFilterText());
    }

    private void addGroups(Collection<ConfigOptionWrapper> entries, String filter) {
        // 搜索命中隐藏的参数时临时展开。清空搜索后恢复原来的展开状态。
        boolean searching = !filter.isEmpty();
        boolean newSearch = searching && !filter.equals(lastFilter);
        if (!filter.equals(lastFilter)) {
            searchExpanded.clear();
            lastFilter = filter;
        }
        Set<ConfigBooleanHotkeyed> groups = searching ? searchExpanded : expanded;
        for (ConfigOptionWrapper entry : entries) {
            boolean matches = !searching || entryMatchesFilter(entry, filter);
            if (matches) {
                listContents.add(entry);
            }
            if (!(entry.getConfig() instanceof ConfigBooleanHotkeyed toggle)
                    || (!searching && !groups.contains(toggle))) {
                continue;
            }
            List<Parameter> parameters = Configs.FEATURES.get(toggle).stream()
                    .map(Parameter::new)
                    .filter(param -> matches || entryMatchesFilter(param, filter))
                    .toList();
            if (parameters.isEmpty()) continue;
            if (!matches) {
                listContents.add(entry);
            }
            if (newSearch && !groups.contains(otherTrajectory(toggle))) {
                groups.add(toggle);
            }
            if (groups.contains(toggle)) {
                listContents.addAll(parameters);
            }
        }
    }

    // 两个轨迹共用一个颜色值，避免同时创建两个可编辑的文本框。
    private static ConfigBooleanHotkeyed otherTrajectory(ConfigBooleanHotkeyed toggle) {
        if (toggle == Configs.PEARL_TRAJECTORY) return Configs.ARROW_TRAJECTORY;
        if (toggle == Configs.ARROW_TRAJECTORY) return Configs.PEARL_TRAJECTORY;
        return null;
    }

    private Set<ConfigBooleanHotkeyed> openGroups() {
        return hasFilter() ? searchExpanded : expanded;
    }

    private void toggleGroup(ConfigBooleanHotkeyed toggle) {
        Set<ConfigBooleanHotkeyed> groups = openGroups();
        boolean opening = !groups.remove(toggle);
        if (opening) {
            groups.remove(otherTrajectory(toggle));
            groups.add(toggle);
        }
        int visible = Math.max(1, (browserHeight - browserPaddingY - browserEntriesOffsetY) / browserEntryHeight);
        int top = scrollBar.getValue();
        refreshEntries();
        // 尽量显示整组参数。组太长时保留开关，折叠时补齐列表底部。
        if (opening) {
            int index = 0;
            while (index < listContents.size() && listContents.get(index).getConfig() != toggle) {
                index++;
            }
            int end = index + 1;
            while (end < listContents.size() && listContents.get(end) instanceof Parameter) {
                end++;
            }
            top = Math.min(index, Math.max(top, end - visible));
        }
        top = Math.max(0, Math.min(top, listContents.size() - visible));
        if (top != scrollBar.getValue()) {
            scrollBar.setValue(top);
            reCreateListEntryWidgets();
        }
    }

    @Override
    protected void reCreateListEntryWidgets() {
        // 重建时由 MaLiLib 提交当前输入并为新行重新注册热键监听器。
        parent.clearOptions();
        super.reCreateListEntryWidgets();
    }

    @Override
    public int getMaxNameLengthWrapped(List<ConfigOptionWrapper> entries) {
        // 预留整页的名称宽度，开合时保持开关、快捷键和重置按钮对齐。
        int width = 0;
        for (ConfigOptionWrapper entry : parent.getConfigs()) {
            IConfigBase config = entry.getConfig();
            width = Math.max(width, indent(entry) + getStringWidth(config.getConfigGuiDisplayName()));
            if (config instanceof ConfigBooleanHotkeyed toggle) {
                for (IConfigBase param : Configs.FEATURES.get(toggle)) {
                    width = Math.max(width, PARAMETER_INDENT + getStringWidth(parameterName(param)));
                }
            }
        }
        return width;
    }

    private static String parameterName(IConfigBase config) {
        String name = config.getConfigGuiDisplayName();
        return name.substring(name.indexOf(' ') + 1);
    }

    private static int indent(ConfigOptionWrapper entry) {
        if (entry instanceof Parameter) return PARAMETER_INDENT;
        return entry.getConfig() instanceof ConfigBooleanHotkeyed ? BUTTON_SPACE : 0;
    }

    @Override
    protected WidgetConfigOption createListEntryWidget(int x, int y, int index, boolean odd, ConfigOptionWrapper entry) {
        int controlsWidth = Math.min(configWidth, Math.max(110, browserEntryWidth - maxLabelWidth - 54));
        return new FeatureRow(x, y, index, entry, controlsWidth);
    }

    private static final class Parameter extends ConfigOptionWrapper {
        Parameter(IConfigBase config) {
            super(config);
        }
    }

    private final class FeatureRow extends WidgetConfigOption {
        FeatureRow(int x, int y, int index, ConfigOptionWrapper entry, int controlsWidth) {
            super(x, y, browserEntryWidth, browserEntryHeight, maxLabelWidth, controlsWidth,
                    entry, index, FeatureList.this.parent, FeatureList.this);
            if (entry instanceof Parameter) {
                super.addLabel(x + BUTTON_SPACE, y + 8, 10, 8, 0xFF80C7D9, "└");
            } else if (entry.getConfig() instanceof ConfigBooleanHotkeyed toggle
                    && !Configs.FEATURES.get(toggle).isEmpty()) {
                boolean open = openGroups().contains(toggle);
                String hint = (open ? "收起" : "展开") + toggle.getConfigGuiDisplayName() + "的参数";
                ButtonGeneric button = new ButtonGeneric(x + 1, y + 2, 18, 18, open ? "−" : "+", hint);
                addButton(button, (base, mouseButton) -> {
                    toggleGroup(toggle);
                    //? if >=26.4 {
                    /*return true;*/
                    //?}
                });
            }
        }

        @Override
        protected void addConfigOption(int x, int y, int labelWidth, int width, IConfigBase config) {
            int offset = indent(wrapper);
            super.addConfigOption(x + offset, y, labelWidth - offset, width, config);
        }

        @Override
        //? if >=26.4.1 {
        /*protected WidgetLabel addLabel(int x, int y, int width, int height, int color, String... lines) {
            if (wrapper instanceof Parameter) {
                return super.addLabel(x, y, width, height, 0xFFB8DCE8, parameterName(wrapper.getConfig()));
            }
            return super.addLabel(x, y, width, height, color, lines);
        }*/
        //?} else {
        protected void addLabel(int x, int y, int width, int height, int color, String... lines) {
            if (wrapper instanceof Parameter) {
                super.addLabel(x, y, width, height, 0xFFB8DCE8, parameterName(wrapper.getConfig()));
            } else {
                super.addLabel(x, y, width, height, color, lines);
            }
        }
        //?}
    }
}
