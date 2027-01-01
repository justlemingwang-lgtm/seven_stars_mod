package com.example.examplemod.disorder;

import com.example.examplemod.entity.SkillEffectEntity;
import com.example.examplemod.skill.Skill;
import com.example.examplemod.stage2.QiDamageRules;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.Vec3;
import top.theillusivec4.curios.api.type.capability.ICurioItem;
import java.util.List;

public final class FourfoldArmor extends Item implements ICurioItem {
    public static final String ID="fourfold_armor";
    private static final String MODE="SevenStarsArmorMode",UNTIL="SevenStarsWardEnd",WARD="SevenStarsWard";
    public FourfoldArmor(){super(new Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC));}
    @Override public void onUnequip(top.theillusivec4.curios.api.SlotContext slot,ItemStack next,ItemStack old){
        if(slot.entity() instanceof ServerPlayer p&&QiDamageRules.SLOT.equals(slot.identifier()))stop(p);
    }
    public static boolean wears(Player p){return p!=null&&QiDamageRules.wears(p,DisorderCombat.ARMOR.get());}
    private static boolean enabled(Player p){
        return wears(p)&&!com.example.examplemod.stage3.ArmorDisableManager.isArmorDisabled(p)
                &&!com.example.examplemod.stage2.SkillDisableManager.isSkillDisabled(p,ID);
    }
    public static Form form(Player p){return Form.values()[p.getPersistentData().getInt(MODE)&3];}
    public static void cycle(ServerPlayer p){
        if(!enabled(p)||!p.isAlive()||p.isSpectator()||com.example.examplemod.qi.QiManager.collapsed(p))return;
        var next=Form.values()[(form(p).ordinal()+1)&3];
        p.getPersistentData().putInt(MODE,next.ordinal());
        p.displayClientMessage(next.displayName(),true);
        p.playSound(SoundEvents.ARMOR_EQUIP_NETHERITE,.8f,.95f+next.ordinal()*.11f);
    }
    public static void stop(Player p){p.getPersistentData().remove(UNTIL);}
    public static boolean active(Player p,Form f){
        var n=p.getPersistentData();
        return n.getLong(UNTIL)>p.level().getGameTime()&&n.getInt(WARD)==f.ordinal()&&enabled(p);
    }
    public enum Form implements Skill {
        HELM(18,70), BELL(38,320), SPIN(30,240), BOOT(42,160);
        private final int cost,cd;
        Form(int cost,int cd){this.cost=cost;this.cd=cd;}
        public String id(){return ID;}
        public Component displayName(){return Component.translatable("skill.sevenstars.armor_"+ordinal());}
        public Component description(){return displayName();}
        public ItemStack icon(){return new ItemStack(DisorderCombat.ARMOR.get());}
        public List<ItemStack> unlockCost(){return List.of();}
        public int cooldownTicks(){return cd;}
        public int qiCost(){return cost;}
        public boolean canCast(ServerPlayer p){return enabled(p);}
        public boolean cast(ServerPlayer p){
            var pos=p.getEyePosition();
            if(this==HELM){
                Rift.show(p,Rift.Kind.HELM,pos,pos.add(p.getLookAngle().scale(16)),20);
            }else if(this==BOOT){
                var hit=SkillEffectEntity.trace(p,pos,pos.add(p.getLookAngle().scale(20)),.55);
                Vec3 at=hit instanceof net.minecraft.world.phys.EntityHitResult e?e.getEntity().position():hit.getLocation();
                Rift.show(p,Rift.Kind.BOOT,at,at,24);
            }else{
                int ticks=this==BELL?35:60;
                var n=p.getPersistentData();
                n.putLong(UNTIL,p.level().getGameTime()+ticks);n.putInt(WARD,ordinal());
                Rift.show(p,this==BELL?Rift.Kind.BELL:Rift.Kind.SPIN,p.position(),p.position(),ticks);
            }
            p.playSound(SoundEvents.ANVIL_USE,.55f,1.35f);
            return true;
        }
    }
}
