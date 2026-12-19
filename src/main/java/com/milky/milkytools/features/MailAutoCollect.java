package com.milky.milkytools.features;

import com.milky.milkytools.config.Configs;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Carpet Org Addition 快递自动取货。
 * <p>
 * Carpet Org Addition 的快递系统会在聊天栏发送带可点击命令的提示，点击后执行
 * {@code /<命令> collect <单号>}（默认命令名为 {@code mail}，服务端可在配置中改名）。
 * 这里监听系统聊天消息，收集其中指向接收快递的可点击命令并记录单号，然后：
 * <ul>
 *   <li>自动取货：开启开关后，只要背包至少有一个空位，就按间隔逐个发送取货命令；</li>
 *   <li>手动自动取货：按下快捷键后，立即逐个发送当前已发现的所有待取快递。</li>
 * </ul>
 * 纯客户端操作：只负责发送原版命令，实际校验与发包均由服务端 Carpet Org Addition 处理。
 */
public final class MailAutoCollect {
    private static final Minecraft CLIENT = Minecraft.getInstance();

    /** 自动模式下两次取货命令的间隔（tick），留出服务端处理与物品栏同步的时间。 */
    private static final int AUTO_COLLECT_INTERVAL = 10;
    /** 手动模式下连续发送取货命令的间隔（tick）。 */
    private static final int MANUAL_COLLECT_INTERVAL = 2;

    /** 已发现的待取快递：单号 -> Carpet Org Addition 快递命令的根名称（允许服务端自定义命令名）。 */
    private static final Map<Integer, String> PENDING = new LinkedHashMap<>();
    /** 手动取货待发送的单号队列。 */
    private static final List<Integer> MANUAL_QUEUE = new ArrayList<>();

    private static ClientPacketListener lastConnection;
    private static int autoCooldown;
    private static int manualCooldown;

    private MailAutoCollect() {
    }

    /** 由客户端系统消息事件调用：解析消息中指向接收快递的可点击命令。 */
    public static void onIncomingMessage(Component message) {
        if (message == null) {
            return;
        }
        // 消息事件不保证在客户端主线程触发，统一切回客户端线程再改状态。
        CLIENT.execute(() -> processIncomingMessage(message));
    }

    private static void processIncomingMessage(Component message) {
        for (Component segment : flatten(message)) {
            Style style = segment.getStyle();
            if (style.getClickEvent() instanceof ClickEvent.RunCommand runCommand) {
                registerCollectCommand(runCommand.command());
            }
        }
    }

    /** 若命令形如 {@code /<命令> collect <单号>}，则把该单号记为待取快递。 */
    private static void registerCollectCommand(String rawCommand) {
        if (rawCommand == null) {
            return;
        }
        String command = rawCommand.startsWith("/") ? rawCommand.substring(1) : rawCommand;
        String[] parts = command.trim().split("\\s+");
        if (parts.length != 3 || !"collect".equals(parts[1])) {
            return;
        }
        int id;
        try {
            id = Integer.parseInt(parts[2]);
        } catch (NumberFormatException e) {
            return;
        }
        if (id <= 0) {
            return;
        }
        PENDING.put(id, parts[0]);
    }

    /** 手动自动取货热键：把当前所有待取快递加入发送队列（真实发送在客户端 tick 中逐个进行）。 */
    public static void requestManualCollect() {
        for (Integer id : PENDING.keySet()) {
            if (!MANUAL_QUEUE.contains(id)) {
                MANUAL_QUEUE.add(id);
            }
        }
    }

    /** 由 malilib 客户端 tick 回调调用。 */
    public static void onClientTick() {
        LocalPlayer player = CLIENT.player;
        ClientPacketListener connection = player == null ? null : player.connection;
        if (connection == null) {
            if (lastConnection != null) {
                clearState();
                lastConnection = null;
            }
            return;
        }
        if (connection != lastConnection) {
            // 换了连接（重进世界/服务器），旧连接上发现的快递单号可能已失效。
            clearState();
            lastConnection = connection;
        }

        if (autoCooldown > 0) {
            autoCooldown--;
        }
        if (manualCooldown > 0) {
            manualCooldown--;
        }

        // 手动模式优先，且不检查背包空位（容量由服务端判定）。
        if (manualCooldown == 0 && !MANUAL_QUEUE.isEmpty()) {
            while (!MANUAL_QUEUE.isEmpty()) {
                int id = MANUAL_QUEUE.remove(0);
                String root = PENDING.remove(id);
                if (root == null) {
                    // 已被自动模式取走或连接重置清空。
                    continue;
                }
                sendCollect(connection, root, id);
                manualCooldown = MANUAL_COLLECT_INTERVAL;
                return;
            }
        }

        if (autoCooldown == 0
                && Configs.MAIL_AUTO_COLLECT_ENABLED.getBooleanValue()
                && !PENDING.isEmpty()
                && hasInventorySpace(player)) {
            Integer id = PENDING.keySet().iterator().next();
            String root = PENDING.remove(id);
            if (root != null) {
                sendCollect(connection, root, id);
                autoCooldown = AUTO_COLLECT_INTERVAL;
            }
        }
    }

    /** 背包至少有一个空位（与服务端 {@code Inventory.add} 使用的 36 个主物品栏槽一致）。 */
    private static boolean hasInventorySpace(LocalPlayer player) {
        return player.getInventory().getFreeSlot() != -1;
    }

    private static void sendCollect(ClientPacketListener connection, String rootCommand, int id) {
        // 不带前导斜杠：sendCommand 需要的是命令本体。
        connection.sendCommand(rootCommand + " collect " + id);
    }

    private static void clearState() {
        PENDING.clear();
        MANUAL_QUEUE.clear();
        autoCooldown = 0;
        manualCooldown = 0;
    }

    /** 把组件树展开为带样式的叶子组件；26.4 移除了 {@code Component#toFlatList}。 */
    private static List<Component> flatten(Component component) {
        //? if >=26.4 {
        /*List<Component> segments = new ArrayList<>();
        component.visitUnbounded((style, text) -> {
            if (!text.isEmpty()) {
                segments.add(Component.literal(text).withStyle(style));
            }
            return Optional.empty();
        }, Style.EMPTY);
        return segments;*/
        //?} else {
        return component.toFlatList();
        //?}
    }
}
