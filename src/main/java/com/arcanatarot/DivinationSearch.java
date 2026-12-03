package com.arcanatarot;

import com.mojang.datafixers.util.Pair;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.*;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.*;
import net.minecraft.world.level.levelgen.structure.Structure;
import java.util.*;

public final class DivinationSearch {
    public record Result(BlockPos pos, Component name, boolean exactY) {}
    /** Incremental search over LOADED ore chunks only, collecting multiple distinct hidden blocks. */
    public static final class OreTask {
        private record Section(LevelChunk chunk,LevelChunkSection section,int y) {}
        private final ServerLevel level;
        private final BlockPos origin;
        private final TagKey<net.minecraft.world.level.block.Block> tag;
        private final List<Section> sections=new ArrayList<>();
        private final int radius;
        private final List<Long> previous;
        private final Set<Long> visited;
        private final List<BlockPos> fresh=new ArrayList<>(),seen=new ArrayList<>();
        private int sectionIndex,blockIndex;
        public OreTask(ServerLevel level,BlockPos origin,int mode,int radius,List<Long> previous) {
            this.level=level;this.origin=origin;this.radius=radius;this.previous=List.copyOf(previous);this.visited=new HashSet<>(previous);
            tag=mode==1?BlockTags.IRON_ORES:mode==2?BlockTags.GOLD_ORES:BlockTags.DIAMOND_ORES;
            int minX=(origin.getX()-radius)>>4,maxX=(origin.getX()+radius)>>4;
            int minZ=(origin.getZ()-radius)>>4,maxZ=(origin.getZ()+radius)>>4;
            for(int cx=minX;cx<=maxX;cx++)for(int cz=minZ;cz<=maxZ;cz++) {
                LevelChunk chunk=level.getChunkSource().getChunkNow(cx,cz);
                if(chunk==null)continue;
                LevelChunkSection[] all=chunk.getSections();
                for(int i=0;i<all.length;i++)if(!all[i].hasOnlyAir()&&all[i].maybeHas(s->s.is(tag)))
                    sections.add(new Section(chunk,all[i],level.getSectionYFromSectionIndex(i)<<4));
            }
        }
        public boolean step() {
            long deadline=System.nanoTime()+2_000_000L;
            int budget=16384;
            while(sectionIndex<sections.size()&&budget-->0) {
                Section section=sections.get(sectionIndex);
                if(level.getChunkSource().getChunkNow(section.chunk().getPos().x,section.chunk().getPos().z)!=section.chunk()) {
                    sectionIndex++;blockIndex=0;continue;
                }
                int index=blockIndex++,x=index&15,z=(index>>4)&15,y=(index>>8)&15;
                BlockState state=section.section().getBlockState(x,y,z);
                if(state.is(tag)) {
                    BlockPos pos=new BlockPos(section.chunk().getPos().getMinBlockX()+x,section.y()+y,section.chunk().getPos().getMinBlockZ()+z);
                    double dx=pos.getX()-origin.getX(),dz=pos.getZ()-origin.getZ();
                    if(dx*dx+dz*dz<=radius*radius&&buried(pos)){
                        if(visited.contains(pos.asLong()))seen.add(pos);
                        else fresh.add(pos);
                    }
                }
                if(blockIndex==4096){sectionIndex++;blockIndex=0;}
                if((budget&255)==0&&System.nanoTime()>=deadline)break;
            }
            return sectionIndex>=sections.size();
        }
        private boolean buried(BlockPos pos) {
            for(Direction direction:Direction.values()) {
                BlockPos n=pos.relative(direction);
                LevelChunk chunk=level.getChunkSource().getChunkNow(n.getX()>>4,n.getZ()>>4);
                if(chunk==null||chunk.getBlockState(n).isAir())return false;
            }
            return level.getWorldBorder().isWithinBounds(pos);
        }
        public Result result() {
            // Select among the near candidates with a randomized tie-breaker. Never repeat while any fresh ore exists.
            fresh.removeIf(pos->{LevelChunk ch=level.getChunkSource().getChunkNow(pos.getX()>>4,pos.getZ()>>4);return ch==null||!ch.getBlockState(pos).is(tag);});
            List<BlockPos> pool=!fresh.isEmpty()?fresh:seen;
            if(pool==seen)seen.removeIf(pos->{LevelChunk ch=level.getChunkSource().getChunkNow(pos.getX()>>4,pos.getZ()>>4);return ch==null||!ch.getBlockState(pos).is(tag);});
            if(pool.isEmpty())return null;
            pool.sort(Comparator.comparingDouble(origin::distSqr));
            List<BlockPos> closest=pool.subList(0,Math.min(pool.size(),!fresh.isEmpty()?32:pool.size()));
            BlockPos selected=DivinationHistory.choose(closest,previous,p->p,new Random(level.random.nextLong()));
            LevelChunk chunk=level.getChunkSource().getChunkNow(selected.getX()>>4,selected.getZ()>>4);
            return new Result(selected,chunk.getBlockState(selected).getBlock().getName(),true);
        }
    }
    /** Searches structure types separately across ticks so different types can compete fairly. */
    public static final class StructureTask {
        private final ServerLevel level;private final BlockPos origin;
        private final List<Long> previous;
        private final List<Result> candidates=new ArrayList<>();
        private final List<Holder<Structure>> types=new ArrayList<>();
        private final List<BlockPos> origins=new ArrayList<>();
        private int index;
        public StructureTask(ServerLevel level,BlockPos origin,List<Long> previous){
            this.level=level;this.origin=origin;this.previous=List.copyOf(previous);
            // A dungeon spawner is not a worldgen Structure. Include all already loaded rooms.
            for(int x=-4;x<=4;x++)for(int z=-4;z<=4;z++){
                LevelChunk chunk=level.getChunkSource().getChunkNow((origin.getX()>>4)+x,(origin.getZ()>>4)+z);
                if(chunk==null)continue;
                for(var entry:chunk.getBlockEntities().entrySet())if(entry.getValue() instanceof SpawnerBlockEntity&&level.getWorldBorder().isWithinBounds(entry.getKey()))
                    add(new Result(entry.getKey(),Component.translatable("structure.arcanatarot.monster_room"),true));
            }
            String dimension=level.dimension()==net.minecraft.world.level.Level.NETHER?"nether":level.dimension()==net.minecraft.world.level.Level.END?"end":"overworld";
            TagKey<Structure> tag=TagKey.create(Registries.STRUCTURE,ArcanaTarot.id("divinable_"+dimension));
            level.registryAccess().registryOrThrow(Registries.STRUCTURE).getTag(tag).ifPresent(set->set.forEach(types::add));
            Collections.shuffle(types,new Random(level.random.nextLong()));
            // Also search around the original table. Offset origins allow different instances of the same type to be found.
            origins.add(origin);
            origins.add(origin.offset(384,0,0));origins.add(origin.offset(-384,0,0));
            origins.add(origin.offset(0,0,384));origins.add(origin.offset(0,0,-384));
        }
        private void add(Result result){
            if(candidates.stream().noneMatch(c->c.pos().equals(result.pos())))candidates.add(result);
        }
        public boolean step(){
            if(types.isEmpty())return true;
            // One potentially expensive vanilla lookup per tick. If a few different
            // types have been considered and a fresh target exists, avoid scanning
            // every offset and burdening the server needlessly.
            if(index>=Math.min(types.size(),6) && candidates.stream().anyMatch(c->!previous.contains(c.pos().asLong())))return true;
            if(index<types.size()*origins.size()){
                Holder<Structure> type=types.get(index%types.size());
                BlockPos from=origins.get(index/types.size());index++;
                Pair<BlockPos,Holder<Structure>> found=level.getChunkSource().getGenerator().findNearestMapStructure(level,HolderSet.direct(type),from,16,false);
                if(found!=null&&level.getWorldBorder().isWithinBounds(found.getFirst())){
                    String name=found.getSecond().unwrapKey().map(k->k.location().getPath()).orElse("unknown");
                    add(new Result(found.getFirst(),Component.translatable("structure.arcanatarot."+name),false));
                }
            }
            return index>=types.size()*origins.size();
        }
        public Result result(){return DivinationHistory.choose(candidates,previous,Result::pos,new Random(level.random.nextLong()));}
    }
    private DivinationSearch() {}
}
