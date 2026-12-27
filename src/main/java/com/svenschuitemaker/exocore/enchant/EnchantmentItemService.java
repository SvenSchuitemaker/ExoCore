package com.svenschuitemaker.exocore.enchant;

import com.svenschuitemaker.exocore.equipment.EquipmentEnchantment;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;

public final class EnchantmentItemService {
    public enum UtilityItem { PROTECTION_RUNE, PURIFICATION_CRYSTAL, EXTRACTOR }
    private final JavaPlugin plugin;
    private final NamespacedKey utilityKey, storedKindKey, storedEnchantKey, storedLevelKey;
    public EnchantmentItemService(JavaPlugin plugin) {
        this.plugin=plugin;
        utilityKey=new NamespacedKey(plugin,"enchant_utility");
        storedKindKey=new NamespacedKey(plugin,"stored_enchant_kind");
        storedEnchantKey=new NamespacedKey(plugin,"stored_enchant_key");
        storedLevelKey=new NamespacedKey(plugin,"stored_enchant_level");
    }
    public ItemStack createUtility(UtilityItem type,int amount){
        String base="enchantment-items."+switch(type){case PROTECTION_RUNE->"protection-rune";case PURIFICATION_CRYSTAL->"purification-crystal";case EXTRACTOR->"extractor";}+".";
        Material fallback=switch(type){case PROTECTION_RUNE->Material.ECHO_SHARD;case PURIFICATION_CRYSTAL->Material.AMETHYST_SHARD;case EXTRACTOR->Material.PRISMARINE_SHARD;};
        Material material=Material.matchMaterial(plugin.getConfig().getString(base+"material",fallback.name())); if(material==null)material=fallback;
        ItemStack item=new ItemStack(material,Math.max(1,amount)); ItemMeta meta=item.getItemMeta();
        meta.setDisplayName(color(plugin.getConfig().getString(base+"name","&d&l"+type.name())));
        meta.getPersistentDataContainer().set(utilityKey,PersistentDataType.STRING,type.name());
        List<String> lore=new ArrayList<>(); for(String line:plugin.getConfig().getStringList(base+"lore"))lore.add(color(line)); meta.setLore(lore); item.setItemMeta(meta); return item;
    }
    public UtilityItem utilityType(ItemStack item){
        if(item==null||!item.hasItemMeta())return null; String v=item.getItemMeta().getPersistentDataContainer().get(utilityKey,PersistentDataType.STRING); if(v==null)return null;
        try{return UtilityItem.valueOf(v);}catch(Exception e){return null;}
    }
    public ItemStack createStored(CustomEnchantment enchantment,int level){
        ItemStack item=new ItemStack(Material.ENCHANTED_BOOK); ItemMeta meta=item.getItemMeta();
        meta.setDisplayName(color("&d&lStored Enchantment"));
        meta.getPersistentDataContainer().set(storedKindKey,PersistentDataType.STRING,enchantment instanceof PickaxeEnchantment?"pickaxe-tree-v1":"equipment");
        meta.getPersistentDataContainer().set(storedEnchantKey,PersistentDataType.STRING,enchantment.key());
        meta.getPersistentDataContainer().set(storedLevelKey,PersistentDataType.INTEGER,Math.max(1,level));
        meta.setLore(List.of(color("&7"+enchantment.displayName()+" &d"+level),"",color("&7Apply to compatible Exo equipment.")));
        item.setItemMeta(meta); return item;
    }
    public boolean isStored(ItemStack item){return storedEnchantment(item)!=null;}
    public CustomEnchantment storedEnchantment(ItemStack item){
        if(item==null||!item.hasItemMeta())return null; var p=item.getItemMeta().getPersistentDataContainer(); String kind=p.get(storedKindKey,PersistentDataType.STRING), key=p.get(storedEnchantKey,PersistentDataType.STRING); if(kind==null||key==null)return null;
        if(kind.equals("pickaxe-tree-v1"))for(PickaxeEnchantment e:PickaxeEnchantment.values())if(e.key().equalsIgnoreCase(key))return e;
        if(kind.equals("equipment"))for(EquipmentEnchantment e:EquipmentEnchantment.values())if(e.key().equalsIgnoreCase(key))return e;
        return null;
    }
    public int storedLevel(ItemStack item){return item==null||!item.hasItemMeta()?0:item.getItemMeta().getPersistentDataContainer().getOrDefault(storedLevelKey,PersistentDataType.INTEGER,0);}
    private String color(String s){return ChatColor.translateAlternateColorCodes('&',s==null?"":s);}
}
