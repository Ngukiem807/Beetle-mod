package net.minecraft.nbt;
import java.util.*;
/** Stub CHỈ dùng để chạy test ngoài game. */
public class CompoundTag {
    private final Map<String, Object> m = new HashMap<>();
    public void putUUID(String k, UUID v){m.put(k,v);} public UUID getUUID(String k){return (UUID)m.get(k);}
    public boolean hasUUID(String k){return m.containsKey(k);}
    public void putString(String k,String v){m.put(k,v);} public String getString(String k){return (String)m.getOrDefault(k,"");}
    public void putInt(String k,int v){m.put(k,v);} public int getInt(String k){return (int)m.getOrDefault(k,0);}
    public void putDouble(String k,double v){m.put(k,v);} public double getDouble(String k){return (double)m.getOrDefault(k,0d);}
    public void putBoolean(String k,boolean v){m.put(k,v);} public boolean getBoolean(String k){return (boolean)m.getOrDefault(k,false);}
    public void put(String k,CompoundTag v){m.put(k,v);} public CompoundTag getCompound(String k){return (CompoundTag)m.getOrDefault(k,new CompoundTag());}
    public boolean contains(String k){return m.containsKey(k);}
    public void remove(String k){m.remove(k);}
    public void putLong(String k,long v){m.put(k,v);}
    public long getLong(String k){Object o=m.get(k);return o==null?0:(Long)o;}
}
