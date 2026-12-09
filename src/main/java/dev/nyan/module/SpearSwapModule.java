package dev.nyan.module;

import dev.nyan.Config;
import dev.nyan.bot.CpvpBot;
import dev.nyan.bot.Spears;
import dev.nyan.mixin.InputAccessor;
import dev.nyan.spearmace.SpearMaceBot;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.input.Input;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Hand;
import net.minecraft.util.PlayerInput;
import java.util.ArrayList;
import java.util.List;

/**
 * Cada novo pressionamento da tecla (com o módulo ligado): pular com a Spear na mão, usá-la com o botão direito
 * (segurando por 'hold' ticks) e trocar para o item secundário (alimento, escudo ou Wind Charge). Não ataca.
 * A Spear precisa estar na hotbar; o item secundário pode estar em qualquer lugar do inventário.
 */
public class SpearSwapModule extends Module {
    private enum Step { IDLE, SELECT, JUMP, USE, HOLD, SWAP }

    private Step step = Step.IDLE;
    private int ticks, spear;
    private boolean keyWasDown, holdingUse;
    private ClientPlayerEntity owner;

    public SpearSwapModule() {
        super("spearswap", "Spear Swap", "Spear Swap", 1);
        keybind = true;
        number("item", "Item secundário", "Secondary item", 0, 0, Integer.MAX_VALUE, 1);   // id do item; 0 = Auto
        number("slot", "Slot p/ item (inv.)", "Slot for inv. item", 9, 1, 9, 1);
        number("delay", "Usar após pulo (ticks)", "Use after jump (ticks)", 2, 1, 10, 1);
        number("hold", "Segurar uso (ticks)", "Hold use (ticks)", 20, 1, 60, 1);
    }

    // ---- escolha do item secundário ----

    private static boolean eligible(ItemStack st) {
        return !st.isEmpty() && (st.get(DataComponentTypes.FOOD) != null || st.isOf(Items.SHIELD) || st.isOf(Items.WIND_CHARGE));
    }

    /** Itens elegíveis presentes na hotbar e no inventário, sem repetir. */
    private static List<Item> available(ClientPlayerEntity p) {
        List<Item> list = new ArrayList<>();
        if (p != null) for (int i = 0; i < 36; i++) {
            ItemStack st = p.getInventory().getStack(i);
            if (eligible(st) && !list.contains(st.getItem())) list.add(st.getItem());
        }
        return list;
    }

    private Item chosen() {
        int id = get("item");
        return id == 0 ? null : Registries.ITEM.get(id);
    }

    /** As setas da GUI percorrem "Auto" e os itens elegíveis do inventário atual. */
    @Override
    public void change(Setting s, int direction) {
        if (!s.key().equals("item")) { super.change(s, direction); return; }
        List<Item> list = available(MinecraftClient.getInstance().player);
        int current = chosen() == null ? 0 : list.indexOf(chosen()) + 1;    // 0 = Auto (ou item que acabou)
        int next = Math.floorMod(current + direction, list.size() + 1);
        Config.get().values.put(id + ".item", next == 0 ? 0 : Registries.ITEM.getRawId(list.get(next - 1)));
    }

    @Override
    public String display(Setting s) {
        if (!s.key().equals("item")) return super.display(s);
        return chosen() == null ? "Auto" : new ItemStack(chosen()).getName().getString();
    }

    /** Slot do inventário (0..35) do item secundário, hotbar primeiro; -1 se não houver. Auto = primeiro elegível. */
    private int findSecondary(ClientPlayerEntity p) {
        Item want = chosen();
        for (int i = 0; i < 36; i++) {
            ItemStack st = p.getInventory().getStack(i);
            if (eligible(st) && (want == null || st.isOf(want))) return i;
        }
        return -1;
    }

    private static boolean isSpearStack(ItemStack st) { return !st.isOf(Items.MACE) && Spears.isSpear(st); }

    private static int findSpear(ClientPlayerEntity p) {
        int held = p.getInventory().getSelectedSlot();
        if (isSpearStack(p.getInventory().getStack(held))) return held;
        for (int i = 0; i < 9; i++) if (isSpearStack(p.getInventory().getStack(i))) return i;
        return -1;
    }

    // ---- tecla ----

    private static boolean blocked(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        return p == null || mc.world == null || mc.currentScreen != null || !p.isAlive() || p.isSpectator()
                || CpvpBot.controlling() || SpearMaceBot.controlling();
    }

    /**
     * Chamado todo tick. Dispara só na borda de descida: a repetição do teclado com a tecla segurada também alimenta
     * wasPressed(), por isso é preciso que ela tenha sido solta antes de valer de novo.
     */
    public void pollKey(MinecraftClient mc) {
        if (key == null) return;
        boolean clicked = false;
        while (key.wasPressed()) clicked = true;
        boolean down = key.isPressed();
        if ((clicked || down) && !keyWasDown && mc.currentScreen == null) start(mc);
        keyWasDown = down;
    }

    private void start(MinecraftClient mc) {
        if (!enabled()) { say("ligue o módulo na GUI"); return; }
        if (step != Step.IDLE || blocked(mc)) return;                  // sequência em andamento: ignora
        ClientPlayerEntity p = mc.player;
        if (!p.isOnGround()) { say("precisa estar no chão"); return; }
        if (p.isUsingItem()) return;
        if (mc.options.getUseToggled().getValue()) { say("mude 'Usar' para Segurar nos controles"); return; }
        spear = findSpear(p);
        if (spear < 0) { say("sem lança na hotbar"); return; }
        if (findSecondary(p) < 0) { say("item secundário não está no inventário"); return; }
        owner = p;
        next(Step.SELECT);
    }

    private void next(Step s) { step = s; ticks = 0; }

    private static void say(String text) { Modules.NOTIFICATIONS.push("Spear Swap: " + text); }

    // ---- sequência ----

    /** Solta o botão direito que a macro está segurando. */
    private void release(MinecraftClient mc) {
        if (!holdingUse) return;
        holdingUse = false;
        mc.options.useKey.setPressed(false);
        if (mc.player != null && mc.interactionManager != null && mc.player.isUsingItem())
            mc.interactionManager.stopUsingItem(mc.player);
    }

    private void abort(MinecraftClient mc) {
        release(mc);
        step = Step.IDLE;
    }

    @Override
    public void toggle() { super.toggle(); abort(MinecraftClient.getInstance()); }

    /** Fim de KeyboardInput.tick: um tick de pulo, preservando o resto da entrada do jogador. */
    void applyJump(Input in) {
        if (step != Step.JUMP || !enabled()) return;
        PlayerInput k = in.playerInput;
        ((InputAccessor) in).nyan$setPlayerInput(
                new PlayerInput(k.forward(), k.backward(), k.left(), k.right(), true, k.sneak(), k.sprint()));
        next(Step.USE);
    }

    @Override
    public void tick(MinecraftClient mc) {
        if (step == Step.IDLE) return;
        if (blocked(mc) || mc.player != owner) { abort(mc); return; }
        ClientPlayerEntity p = mc.player;
        ticks++;
        // o jogador trocou de item no meio: encerra sem mexer na hotbar
        if ((step == Step.JUMP || step == Step.USE || step == Step.HOLD)
                && (p.getInventory().getSelectedSlot() != spear || !isSpearStack(p.getMainHandStack()))) {
            abort(mc);
            return;
        }
        switch (step) {
            case SELECT -> {
                p.getInventory().setSelectedSlot(spear);
                next(Step.JUMP);
            }
            case JUMP -> { if (ticks > 5) step = Step.IDLE; }          // a entrada não foi consumida
            case USE -> {
                if (ticks < get("delay")) return;
                holdingUse = true;
                mc.options.useKey.setPressed(true);                     // sem isso o jogo solta o item no tick seguinte
                mc.interactionManager.interactItem(p, Hand.MAIN_HAND);
                next(Step.HOLD);
            }
            case HOLD -> {
                mc.options.useKey.setPressed(true);
                if (ticks >= get("hold")) {
                    release(mc);
                    next(Step.SWAP);
                }
            }
            case SWAP -> {
                swapToSecondary(mc, p);
                step = Step.IDLE;
            }
            default -> {}
        }
    }

    /** Hotbar: só seleciona. Inventário: troca com o slot configurado (o que estava lá vai para o inventário). */
    private void swapToSecondary(MinecraftClient mc, ClientPlayerEntity p) {
        int from = findSecondary(p);
        if (from < 0) { say("item secundário acabou"); return; }
        if (from >= 9) {
            if (p.currentScreenHandler != p.playerScreenHandler) return;
            int to = get("slot") - 1;
            if (to == spear) to = (to + 8) % 9;                          // nunca desloca a lança
            // no playerScreenHandler, os slots 9..35 têm o mesmo índice do inventário
            mc.interactionManager.clickSlot(p.playerScreenHandler.syncId, from, to, SlotActionType.SWAP, p);
            from = to;
        }
        p.getInventory().setSelectedSlot(from);
    }
}
