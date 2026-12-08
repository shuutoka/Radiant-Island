import java.nio.file.*;
import net.minecraft.nbt.*;
/** Offline derivative of the validated V2 cache only. Never mirror Secret's circuitry. */
class MirrorCache {
    public static void main(String[] args)throws Exception{
        var n=NbtIo.readCompressed(Path.of(args[0]),NbtAccounter.unlimitedHeap());
        if(!n.getListOrEmpty("entities").isEmpty())throw new IllegalArgumentException("Only entity-free cache");
        int length=n.getListOrEmpty("size").getInt(2).orElseThrow();
        for(var t:n.getListOrEmpty("blocks")){var b=(CompoundTag)t;var p=b.getListOrEmpty("pos");
            p.set(2,IntTag.valueOf(length-1-p.getInt(2).orElseThrow()));}
        for(var t:n.getListOrEmpty("palette")){var p=((CompoundTag)t).getCompoundOrEmpty("properties");
            var f=p.getStringOr("facing","");if(f.equals("north")||f.equals("south"))p.putString("facing",f.equals("north")?"south":"north");
            if(p.contains("north")&&p.contains("south")){String old=p.getString("north").orElseThrow();p.putString("north",p.getString("south").orElseThrow());p.putString("south",old);}
        }
        NbtIo.writeCompressed(n,Path.of(args[1]));
    }
}
