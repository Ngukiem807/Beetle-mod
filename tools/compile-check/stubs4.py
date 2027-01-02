# Giả lập cho Giai đoạn 4 phần 3 (chạy sau stubs3.py). Chữ ký theo 1.20.1 / Mojang mappings, Forge 47, Fabric API 0.92.
import pathlib, re
root = pathlib.Path(__file__).resolve().parent / 'out'
def path(fq): p, n = fq.rsplit('.', 1); return root / p.replace('.', '/') / (n + '.java')
def add(fq, member):
    f = path(fq); s = f.read_text(); i = s.rstrip().rfind('}'); f.write_text(s[:i] + ' ' + member + s[i:])
def new(fq, body, imports=""):
    f = path(fq); f.parent.mkdir(parents=True, exist_ok=True)
    f.write_text("package " + fq.rsplit('.', 1)[0] + ";\n" + imports + body + "\n")
def need(fq, name, member):
    if not re.search(r'\b' + name + r'\b', path(fq).read_text()): add(fq, member)

M = 'net.minecraft.'
item = 'import net.minecraft.world.item.*;\n'
new(M + 'network.FriendlyByteBuf', '''public class FriendlyByteBuf{public FriendlyByteBuf writeBoolean(boolean b){return this;} public boolean readBoolean(){return true;}
 public FriendlyByteBuf writeUtf(String s){return this;} public String readUtf(){return "";} public FriendlyByteBuf writeVarInt(int i){return this;} public int readVarInt(){return 0;}
 public FriendlyByteBuf writeItem(net.minecraft.world.item.ItemStack s){return this;} public net.minecraft.world.item.ItemStack readItem(){return null;}}''')
new(M + 'client.gui.components.toasts.Toast', '''public interface Toast{ enum Visibility{SHOW,HIDE}
 Visibility render(net.minecraft.client.gui.GuiGraphics g,ToastComponent c,long t); default Object getToken(){return null;} default int width(){return 160;} default int height(){return 32;}}''')
new(M + 'client.gui.components.toasts.ToastComponent', 'public class ToastComponent{public void addToast(Toast t){} public <T extends Toast> T getToast(Class<? extends T> c,Object token){return null;}}')
need(M + 'client.Minecraft', 'getToasts', 'public net.minecraft.client.gui.components.toasts.ToastComponent getToasts(){return null;}')
need(M + 'client.gui.GuiGraphics', 'renderItem', 'public void renderItem(net.minecraft.world.item.ItemStack s,int x,int y){}')

new(M + 'world.item.Tier', 'public interface Tier{int getUses(); float getSpeed(); float getAttackDamageBonus(); int getLevel(); int getEnchantmentValue(); net.minecraft.world.item.crafting.Ingredient getRepairIngredient();}')
new(M + 'world.item.SwordItem', 'public class SwordItem extends Item{public SwordItem(Tier t,int d,float s,Item.Properties p){super(p);}}')
new(M + 'world.item.ArmorMaterial', '''public interface ArmorMaterial{int getDurabilityForType(ArmorItem.Type t); int getDefenseForType(ArmorItem.Type t); int getEnchantmentValue(); net.minecraft.sounds.SoundEvent getEquipSound();
 net.minecraft.world.item.crafting.Ingredient getRepairIngredient(); String getName(); float getToughness(); float getKnockbackResistance();}''')
new(M + 'world.item.ArmorItem', 'public class ArmorItem extends Item{public enum Type{HELMET,CHESTPLATE,LEGGINGS,BOOTS} public ArmorItem(ArmorMaterial m,Type t,Item.Properties p){super(p);}}')
new(M + 'world.item.crafting.Ingredient', 'public class Ingredient{public static Ingredient of(net.minecraft.world.level.ItemLike... i){return null;} public net.minecraft.world.item.ItemStack[] getItems(){return null;}}')
new(M + 'world.item.crafting.RecipeType', 'public interface RecipeType<T>{RecipeType<Object> STONECUTTING=null, SMELTING=null;}')
new(M + 'world.item.crafting.ShapedRecipe', '''public abstract class ShapedRecipe implements Recipe<net.minecraft.world.Container>{public int getWidth(){return 3;}}''')
need(M + 'world.item.crafting.Recipe', 'getResultItem', '''net.minecraft.world.item.ItemStack getResultItem(net.minecraft.core.RegistryAccess a); default net.minecraft.core.NonNullList<Ingredient> getIngredients(){return null;} default RecipeType<?> getType(){return null;}''')
# các lớp giả lập công thức sẵn có phải cài getResultItem
for f in (root / 'net/minecraft/world/item/crafting').glob('*.java'):
    s = f.read_text()
    if re.search(r'class \w+[^{]*implements[^{]*\b(Recipe|CraftingRecipe)\b', s) and 'getResultItem' not in s and 'abstract class' not in s:
        add(M + 'world.item.crafting.' + f.stem, 'public net.minecraft.world.item.ItemStack getResultItem(net.minecraft.core.RegistryAccess a){return null;}')
rm = M + 'world.item.crafting.RecipeManager'
if not path(rm).exists(): new(rm, 'public class RecipeManager{}')
need(rm, 'getRecipes', 'public java.util.Collection<Recipe<?>> getRecipes(){return null;}')
need(M + 'world.level.Level', 'getRecipeManager', 'public net.minecraft.world.item.crafting.RecipeManager getRecipeManager(){return null;}')
need(M + 'world.level.Level', 'registryAccess', 'public net.minecraft.core.RegistryAccess registryAccess(){return null;}')

new(M + 'world.level.block.CampfireBlock', 'public class CampfireBlock extends Block{public static final net.minecraft.world.level.block.state.properties.BooleanProperty LIT=null; public CampfireBlock(){super(null);}}')
es = M + 'world.entity.EquipmentSlot'
if not path(es).exists(): new(es, 'public enum EquipmentSlot{MAINHAND,OFFHAND,FEET,LEGS,CHEST,HEAD}')
need(M + 'world.entity.LivingEntity', 'getItemBySlot', 'public net.minecraft.world.item.ItemStack getItemBySlot(EquipmentSlot s){return null;}')
need(M + 'world.entity.LivingEntity', 'addEffect', 'public boolean addEffect(net.minecraft.world.effect.MobEffectInstance e){return true;}')
for n in ('MOVEMENT_SPEED', 'MOVEMENT_SLOWDOWN', 'DAMAGE_RESISTANCE', 'JUMP', 'FIRE_RESISTANCE', 'INVISIBILITY',
          'NIGHT_VISION', 'LUCK', 'SLOW_FALLING'):
    need(M + 'world.effect.MobEffects', n, f'public static final MobEffect {n}=null;')
for n in ('SPRUCE_LOG', 'BIRCH_LOG', 'JUNGLE_LOG', 'ACACIA_LOG', 'DARK_OAK_LOG', 'MANGROVE_LOG', 'CHERRY_LOG', 'SUGAR_CANE', 'FLINT'):
    need(M + 'world.item.Items', n, f'public static final Item {n}=null;')
for n in ('WALL_TORCH', 'SEA_LANTERN', 'LANTERN'):
    need(M + 'world.level.block.Blocks', n, f'public static final Block {n}=null;')
for n in ('ARMOR_EQUIP_TURTLE', 'BREWING_STAND_BREW'):
    need(M + 'sounds.SoundEvents', n, f'public static final SoundEvent {n}=null;')
reg = path(M + 'core.Registry'); s = reg.read_text()
if 'getKey(' not in s:
    add(M + 'core.Registry', 'default net.minecraft.resources.ResourceLocation getKey(T v){return null;} default T get(net.minecraft.resources.ResourceLocation r){return null;}')
rl = M + 'resources.ResourceLocation'
need(rl, 'getPath', 'public String getPath(){return "";}')

# ---------- mạng ----------
new('net.minecraftforge.network.NetworkRegistry', '''public class NetworkRegistry{public static net.minecraftforge.network.simple.SimpleChannel newSimpleChannel(net.minecraft.resources.ResourceLocation n,
 java.util.function.Supplier<String> v,java.util.function.Predicate<String> c,java.util.function.Predicate<String> s){return null;}}''')
new('net.minecraftforge.network.NetworkEvent', 'public class NetworkEvent{public static class Context{public java.util.concurrent.CompletableFuture<Void> enqueueWork(Runnable r){return null;} public void setPacketHandled(boolean b){}}}')
new('net.minecraftforge.network.PacketDistributor', '''public class PacketDistributor<T>{public static final PacketDistributor<net.minecraft.server.level.ServerPlayer> PLAYER=null;
 public PacketTarget with(java.util.function.Supplier<T> s){return null;} public static class PacketTarget{}}''')
new('net.minecraftforge.network.simple.SimpleChannel', '''public class SimpleChannel{public <M> void registerMessage(int i,Class<M> c,java.util.function.BiConsumer<M,net.minecraft.network.FriendlyByteBuf> e,
 java.util.function.Function<net.minecraft.network.FriendlyByteBuf,M> d,java.util.function.BiConsumer<M,java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context>> h){}
 public <M> void send(net.minecraftforge.network.PacketDistributor.PacketTarget t,M m){}}''')
new('net.minecraftforge.fml.DistExecutor', 'public class DistExecutor{public static void unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist d,java.util.function.Supplier<Runnable> r){}}')
new('net.fabricmc.fabric.api.networking.v1.PacketByteBufs', 'public class PacketByteBufs{public static net.minecraft.network.FriendlyByteBuf create(){return null;}}')
new('net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking', 'public class ServerPlayNetworking{public static void send(net.minecraft.server.level.ServerPlayer p,net.minecraft.resources.ResourceLocation id,net.minecraft.network.FriendlyByteBuf b){}}')
new('net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking', '''public class ClientPlayNetworking{public interface PlayChannelHandler{void receive(net.minecraft.client.Minecraft c,Object handler,net.minecraft.network.FriendlyByteBuf b,Object sender);}
 public static boolean registerGlobalReceiver(net.minecraft.resources.ResourceLocation id,PlayChannelHandler h){return true;}}''')
need(M + 'client.Minecraft', 'execute', 'public void execute(Runnable r){}')
need(M + 'world.level.block.state.BlockState', 'isCollisionShapeFullBlock', 'public boolean isCollisionShapeFullBlock(net.minecraft.world.level.BlockGetter l,net.minecraft.core.BlockPos p){return true;}')
need(M + 'world.entity.LivingEntity', 'getMaxHealth', 'public float getMaxHealth(){return 20;}')
need(M + 'world.entity.Entity', 'fireImmune', 'public boolean fireImmune(){return false;}')
# CustomRecipe thật trả về ItemStack.EMPTY
add(M + 'world.item.crafting.CustomRecipe', 'public net.minecraft.world.item.ItemStack getResultItem(net.minecraft.core.RegistryAccess a){return null;}')
