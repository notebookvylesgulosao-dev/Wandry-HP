package dev.nyan.module;
import java.util.List;

/** Registro: para criar um módulo, adicione a classe e liste aqui. */
public final class Modules {
    public static final CrosshairModule CROSSHAIR = new CrosshairModule();
    public static final ZoomModule ZOOM = new ZoomModule();
    public static final NotificationsModule NOTIFICATIONS = new NotificationsModule();
    /** Configurações do CPvP Bot (aba Bots): tempos, câmera/movimento e estratégia. Não são módulos da aba Combat. */
    public static final List<BotSettingsModule> BOT = List.of(BotSettingsModule.timing(), BotSettingsModule.motion(), BotSettingsModule.tactics());
    /** Configurações do Spear Mace Bot (aba Bots): altura/swap, tempos, mira/tática e sobrevivência. Independentes do CPvP Bot. */
    public static final List<SpearMaceSettingsModule> SM = List.of(SpearMaceSettingsModule.height(), SpearMaceSettingsModule.timing(), SpearMaceSettingsModule.tactics(), SpearMaceSettingsModule.survival());
    /** Módulos tradicionais do cliente (abas Combat, Visuals, Movement, Misc). */
    public static final List<Module> ALL = List.of(CROSSHAIR, new ArmorHudModule(), new FpsModule(),
            new PingModule(), new IndicatorsModule(), new ToggleSprintModule(), ZOOM, NOTIFICATIONS);
}
