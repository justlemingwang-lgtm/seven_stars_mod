package com.example.examplemod.qi;

import com.example.examplemod.Config;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;

public class QiData implements IQiData {
    private int currentQi = Config.getMaxQiDefaultInt();
    private boolean golden, steel, fruit;
    private int maxQi = Config.getMaxQiDefaultInt();

    @Override
    public int getQi() {
        return currentQi;
    }

    @Override
    public int getMaxQi() {
        long equipped = steel ? maxQi * 6L / 5 : maxQi;
        if (fruit) equipped = equipped * 6L / 5;
        return (int) Math.min(Integer.MAX_VALUE, golden ? equipped + equipped / 2 : equipped);
    }

    @Override public boolean setFruit(boolean active) {
        if (fruit == active) return false;
        fruit = active;
        setQi(currentQi);
        return true;
    }

    @Override public boolean setSteel(boolean active) {
        if (steel == active) return false;
        steel = active;
        setQi(currentQi);
        return true;
    }

    @Override
    public boolean setGolden(boolean active) {
        if (golden == active) return false;
        golden = active;
        setQi(currentQi);
        return true;
    }

    @Override
    public void setQi(int value) {
        currentQi = Mth.clamp(value, 0, getMaxQi());
    }

    @Override
    public void setMaxQi(int value) {
        maxQi = Math.max(1, value);
        setQi(currentQi);
    }

    @Override
    public int addQi(int amount) {
        int before = currentQi;
        setQi(currentQi + Math.max(0, amount));
        return currentQi - before;
    }

    @Override
    public boolean consumeQi(int amount) {
        if (amount <= 0) {
            return true;
        }
        if (currentQi < amount) {
            return false;
        }
        setQi(currentQi - amount);
        return true;
    }

    @Override
    public int drainQi(int amount) {
        int before = currentQi;
        setQi(currentQi - Math.max(0, amount));
        return before - currentQi;
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("currentQi", currentQi);
        tag.putInt("maxQi", maxQi);
        tag.putBoolean("golden", golden);
        tag.putBoolean("steel", steel);
        tag.putBoolean("fruit", fruit);
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        maxQi = Math.max(1, tag.getInt("maxQi"));
        if (!tag.contains("maxQi")) {
            maxQi = Config.getMaxQiDefaultInt();
        }
        golden = tag.getBoolean("golden");
        steel = tag.getBoolean("steel");
        fruit = tag.getBoolean("fruit");
        setQi(tag.contains("currentQi") ? tag.getInt("currentQi") : maxQi);
    }
}
