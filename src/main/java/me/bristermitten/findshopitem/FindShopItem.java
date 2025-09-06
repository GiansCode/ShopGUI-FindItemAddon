package me.bristermitten.findshopitem;

import com.earth2me.essentials.Essentials;
import com.google.common.collect.Lists;
import net.brcdev.shopgui.ShopGuiPlusApi;
import net.brcdev.shopgui.exception.player.PlayerDataNotLoadedException;
import net.brcdev.shopgui.shop.Shop;
import net.brcdev.shopgui.shop.ShopManager;
import net.brcdev.shopgui.shop.item.ShopItem;
import net.ess3.api.TranslatableException;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.StringUtil;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

public final class FindShopItem extends JavaPlugin implements CommandExecutor {
    private @Nullable Essentials essentials;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        if (Bukkit.getPluginManager().isPluginEnabled("Essentials")) {
            essentials = Bukkit.getPluginManager().getPlugin("Essentials") instanceof Essentials essentialsPlugin
                    ? essentialsPlugin : null;

            if (essentials != null) {
                getComponentLogger().info("<green>Hooked into Essentials for item lookups</green>");
            }
        }

        Objects.requireNonNull(getCommand("findshopitem")).setExecutor(this);
        Objects.requireNonNull(getCommand("findshopitem")).setTabCompleter(this);
        reloadConfig();
    }


    @Override
    public @Nullable List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            List<String> completions;
            if (essentials != null) {
                completions = new ArrayList<>(essentials.getItemDb().listNames());
            } else {
                completions = Arrays.stream(Material.values())
                        .map(Material::name)
                        .map(String::toLowerCase)
                        .toList();
            }
            return StringUtil.copyPartialMatches(args[args.length - 1], completions, Lists.newArrayList());
        }
        return null;
    }


    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendRichMessage(
                    getConfig().getString("not-player", "This command can only be run by a player")
            );
            return true;
        }
        if (args.length == 0) {
            return false;
        }

        var item = args[0];
        ItemStack itemStack;
        if (essentials != null) {
            try {
                itemStack = essentials.getItemDb().get(item, 1);
            } catch (TranslatableException e) {
                // this usually means we couldn't find the item
                sender.sendRichMessage(
                        getConfig().getString("unknown-item", "Unknown item")
                                .replace("{item}", item)
                );
                return true;
            } catch (Exception e) {
                sender.sendRichMessage(
                        getConfig().getString("error-lookup", "Error looking up item: {item}")
                                .replace("{item}", item)
                );
                getSLF4JLogger().info("Error looking up item: {}", item, e);
                return true;
            }
        } else {
            Material material = Material.matchMaterial(item);
            if (material == null) {
                sender.sendRichMessage(
                        getConfig().getString("unknown-item", "Unknown item")
                                .replace("{item}", item)
                );
                return true;
            } else {
                itemStack = new ItemStack(material, 1);
            }
        }


        ShopItem shopItem = ShopGuiPlusApi.getItemStackShopItem(player, itemStack);

        Shop shop = shopItem != null ? shopItem.getShop() : null;
        if (shop == null) {
            sender.sendRichMessage(
                    getConfig().getString("no-shop", "This item is not in any shop, sorry")
                            .replace("{item}", item)
            );
            return true;
        }

        try {
            ShopGuiPlusApi.openShop(player, shop.getId(), shopItem.getPage());
        } catch (PlayerDataNotLoadedException e) {
            throw new RuntimeException(e);
        }
        return true;


    }
}
