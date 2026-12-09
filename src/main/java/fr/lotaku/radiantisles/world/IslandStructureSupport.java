package fr.lotaku.radiantisles.world;

import net.minecraft.world.level.levelgen.structure.StructureStart;

/** Checks the actual footprint and height of every proposed vanilla piece before accepting a start. */
final class IslandStructureSupport {
    static boolean overlaps(StructureStart start, Iterable<StructureStart> existing) {
        for (var other : existing) {
            if (!other.isValid() || !start.getBoundingBox().intersects(other.getBoundingBox())) continue;
            for (var piece : start.getPieces()) for (var previous : other.getPieces()) {
                if (piece.getBoundingBox().intersects(previous.getBoundingBox())) return true;
            }
        }
        return false;
    }

    static String rejection(StructureStart start, String id, IslandField.Index index) {
        String path = id.substring(id.indexOf(':') + 1);
        boolean buried = path.startsWith("mineshaft") || path.equals("stronghold")
                || path.equals("ancient_city") || path.equals("trial_chambers") || path.contains("buried_treasure");
        boolean marine = path.contains("shipwreck") || path.contains("ocean_ruin") || path.contains("monument")
                || path.equals("swamp_hut") || path.equals("ruined_portal_ocean");
        if(start.getStructure().step()==net.minecraft.world.level.levelgen.GenerationStep.Decoration.SURFACE_STRUCTURES){
            for(var piece:start.getPieces()){
                var b=piece.getBoundingBox();
                for(int x=b.minX();x<=b.maxX();x+=2)for(int z=b.minZ();z<=b.maxZ();z+=2)
                    for(var c:index.columns(x,z))
                        if(c.bottomY()>b.minY() && c.bottomY()<=b.maxY())return "overhead_rock";
            }
        }
        if(id.equals("minecraft:mansion"))return mansionFoundation(start,index);
        boolean vanillaVillage = id.startsWith("minecraft:village_");
        boolean village = vanillaVillage || java.util.Arrays.stream(path.split("/")).anyMatch(seg -> seg.startsWith("village_"));
        if (vanillaVillage) {
            if (homes(start) < 2) return "fewer_than_two_homes";
        }
        if(path.equals("stronghold") || path.equals("trial_chambers") || path.startsWith("mineshaft")){
            var pos=start.getChunkPos();
            var host=index.columns(pos.getMiddleBlockX(),pos.getMiddleBlockZ()).stream()
                .filter(c->c.island().size().ordinal()>=(path.equals("stronghold")?IslandGeometry.IslandSize.IMMENSE:IslandGeometry.IslandSize.LARGE).ordinal())
                .max(java.util.Comparator.comparingInt(c->c.island().radiusX()*c.island().radiusZ())).orElse(null);
            if(host==null)return "no_buried_host";
            int lo=Integer.MIN_VALUE,hi=Integer.MAX_VALUE;
            for(var piece:start.getPieces()){var b=piece.getBoundingBox();
                for(int x=b.minX();x<=b.maxX();x++)for(int z=b.minZ();z<=b.maxZ();z++){
                    var col=index.columnOn(host.island(),x,z); if(col==null)return "outside_buried_host";
                    lo=Math.max(lo,col.bottomY()+3-b.minY()); hi=Math.min(hi,col.groundY()-4-b.maxY());
                    if(lo>hi)return "insufficient_rock";
                }}
            int dy=path.equals("stronghold")?lo+(hi-lo)/2:Math.clamp(0,lo,hi);
            for(var piece:start.getPieces())piece.move(0,dy,0);
            return null;
        }
        int total = 0, supported = 0, covered=0;
        boolean trail=path.equals("trail_ruins");
        for (var piece : start.getPieces()) {
            var box = piece.getBoundingBox();
            if(village && piece instanceof net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece pool){
                var deck=VillageDeck.plan(index,pool);
                if(!deck.valid())return "village_span";
                if(!deck.planks().isEmpty()){supported++;total++;continue;}
            }
            int nx = Math.clamp(box.getXSpan(), 1, 7), nz = Math.clamp(box.getZSpan(), 1, 7);
            int localSupported = 0;
            for (int i = 0; i < nx; i++) for (int j = 0; j < nz; j++) {
                int x = box.minX() + i * (box.getXSpan()-1) / Math.max(1, nx-1);
                int z = box.minZ() + j * (box.getZSpan()-1) / Math.max(1, nz-1);
                if(trail) {
                    int roof=Integer.MIN_VALUE;
                    for(var c:index.columns(x,z)) if(c.bottomY()+3<=box.minY() && c.groundY()>=box.minY())
                        roof=Math.max(roof,Math.min(c.groundY(),box.maxY()));
                    if(roof==Integer.MIN_VALUE)return "trail_exposed_base";
                    if(roof>=box.maxY()-1)covered++;
                    localSupported++;continue;
                }
                if (covers(index, x, z, box.minY(), box.maxY(), buried, marine)) localSupported++;
                else if (buried) return "buried";
            }
            if (localSupported * 2 < nx * nz) return "unsupported";
            if (buried) {
                for (int x = box.minX(); x <= box.maxX(); x++) for (int z = box.minZ(); z <= box.maxZ(); z++) {
                    if (!covers(index, x, z, box.minY(), box.maxY(), true, false)) return "buried";
                }
            }
            supported += localSupported;
            total += nx * nz;
        }
        if(trail && covered*4<total*3)return "trail_exposed_roof";
        return total > 0 && supported >= total * 0.68 ? null : "unsupported";
    }

    private static String mansionFoundation(StructureStart start, IslandField.Index index) {
        int floor=start.getPieces().stream().mapToInt(p->p.getBoundingBox().minY()).min().orElse(Integer.MIN_VALUE);
        var chunk=start.getChunkPos();
        var host=index.columns(chunk.getMiddleBlockX(),chunk.getMiddleBlockZ()).stream()
            .filter(c->c.island().size().ordinal()>=IslandGeometry.IslandSize.IMMENSE.ordinal()
                && c.groundY()>=floor-8 && c.groundY()<=floor+10)
            .min(java.util.Comparator.comparingInt(c->Math.abs(c.groundY()-floor))).orElse(null);
        if(host==null)return "mansion_no_host";
        // Testing upper room boxes against the ground rejected sound mansions.
        // Require a continuous shallow foundation under the actual lowest layer.
        for(var piece:start.getPieces()){
            var box=piece.getBoundingBox();
            if(box.minY()>floor+3)continue;
            for(int x=box.minX();x<=box.maxX();x++)for(int z=box.minZ();z<=box.maxZ();z++){
                var c=index.columnOn(host.island(),x,z);
                if(c==null || c.topY()>c.groundY() || c.groundY()<floor-8 || c.groundY()>floor+10)
                    return "mansion_unsupported_ground";
            }
        }
        return null;
    }

    private static boolean covers(IslandField.Index index, int x, int z, int bottom, int top,
                                  boolean buried, boolean marine) {
        for (var column : index.columns(x, z)) {
            if (buried ? column.bottomY() < bottom && column.groundY() > top
                    : (marine || column.topY() <= column.groundY() + 1)
                      && column.groundY() >= bottom - 8 && column.groundY() <= top + 12) return true;
        }
        return false;
    }

    static int homes(StructureStart start){
            int homes = 0;
            for (var piece : start.getPieces()) {
                if (piece instanceof net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece j
                        && j.getElement() instanceof net.minecraft.world.level.levelgen.structure.pools.SinglePoolElement e) {
                    var key = e.getTemplateLocation();
                    if (key != null && key.getPath().contains("/houses/") && key.getPath().contains("house")) {
                        String file = key.getPath().substring(key.getPath().lastIndexOf('/') + 1);
                        if (file.contains("house") || file.contains("cottage")) homes++;
                    }
                }
            }
            return homes;
    }

    private IslandStructureSupport() {}
}
