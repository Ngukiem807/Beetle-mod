# Bổ sung giả lập cho mã mới (chạy sau stubs.py và stubs2.py). Chữ ký theo 1.20.1 / Mojang mappings.
import pathlib
root = pathlib.Path(__file__).resolve().parent / 'out'
def path(fq): p, n = fq.rsplit('.', 1); return root / p.replace('.', '/') / (n + '.java')
def add(fq, member):
    f = path(fq); s = f.read_text(); i = s.rstrip().rfind('}'); f.write_text(s[:i] + ' ' + member + s[i:])
def new(fq, body, imports=""):
    f = path(fq); f.parent.mkdir(parents=True, exist_ok=True)
    f.write_text("package " + fq.rsplit('.', 1)[0] + ";\n" + imports + body + "\n")

new('net.minecraft.world.level.GameRules', 'public class GameRules{public static class Key<T>{} public static class BooleanValue{} public static final Key<BooleanValue> RULE_DOMOBSPAWNING=null; public boolean getBoolean(Key<BooleanValue> k){return true;}}')
add('net.minecraft.world.level.Level', 'public net.minecraft.world.level.GameRules getGameRules(){return null;} public net.minecraft.world.DifficultyInstance getCurrentDifficultyAt(net.minecraft.core.BlockPos p){return null;}')
add('net.minecraft.world.phys.AABB', 'public AABB inflate(double x,double y,double z){return this;}')
add('net.minecraft.core.Direction', 'public static Direction from2DDataValue(int i){return null;}')
add('net.minecraft.world.entity.Mob', 'public boolean requiresCustomPersistence(){return false;}')
add('net.minecraft.world.level.Level', 'public <T extends net.minecraft.world.entity.Entity> java.util.List<T> getEntitiesOfClass(Class<T> c,net.minecraft.world.phys.AABB b){return null;}')

# ---------- Giai đoạn 4 phần 2 ----------
add('net.minecraft.world.level.GameRules', 'public static final Key<BooleanValue> RULE_MOBGRIEFING=null;')
add('net.minecraft.sounds.SoundEvents', 'public static final SoundEvent BOTTLE_FILL=null,AXE_STRIP=null,GRAVEL_BREAK=null;')
add('net.minecraft.world.level.block.state.BlockBehaviour', 'public boolean canSurvive(net.minecraft.world.level.block.state.BlockState s,net.minecraft.world.level.LevelReader l,net.minecraft.core.BlockPos p){return true;}')
