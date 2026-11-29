package fr.thegostsniper.arffornia_proxy.listener;

import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.player.PlayerSettingsChangedEvent;
import com.velocitypowered.api.event.proxy.ProxyPingEvent;
import com.velocitypowered.api.network.ProtocolVersion;
import com.velocitypowered.api.proxy.server.ServerPing;
import fr.thegostsniper.arffornia_proxy.motd.LanguageMemory;
import fr.thegostsniper.arffornia_proxy.motd.MotdConfig;
import fr.thegostsniper.arffornia_proxy.motd.MotdService;

import net.kyori.adventure.text.Component;

import java.net.InetAddress;

/**
 * Replaces the server list description with the entry chosen by {@link MotdService}. Clients
 * from 1.20.3 get every language and pick their own (see {@link MotdService#renderAllLanguages});
 * the language last used from the pinging address, when known, is what a client without the
 * Arffornia mod shows, and what older clients get as plain text.
 */
public class MotdListener {

    private final MotdService motd;
    private final LanguageMemory languages;

    public MotdListener(MotdService motd, LanguageMemory languages) {
        this.motd = motd;
        this.languages = languages;
    }

    @Subscribe
    public void onPing(ProxyPingEvent event) {
        motd.reloadIfChanged();
        InetAddress address = event.getConnection().getRemoteAddress().getAddress();
        boolean remember = motd.config().map(MotdConfig::rememberLanguage).orElse(false);
        String language = remember
                ? languages.recall(address).orElseGet(() -> motd.languageFor(null))
                : motd.languageFor(null);
        Component description = event.getConnection().getProtocolVersion().noLessThan(ProtocolVersion.MINECRAFT_1_20_3)
                ? motd.renderAllLanguages(motd.today(), language)
                : motd.render(motd.today(), language);
        ServerPing ping = event.getPing().asBuilder().description(description).build();
        event.setPing(ping);
    }

    @Subscribe
    public void onSettings(PlayerSettingsChangedEvent event) {
        String language = motd.languageFor(event.getPlayerSettings().getLocale().toString());
        languages.remember(event.getPlayer().getRemoteAddress().getAddress(), language);
    }
}
