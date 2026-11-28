package de.maxhenkel.pipez.tests.cache;

import java.lang.reflect.*;
import java.nio.file.*;
import java.util.*;
import com.google.gson.GsonBuilder;
import net.minecraft.commands.Commands;
import net.minecraft.core.*;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.*;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.*;
import net.neoforged.neoforge.transfer.item.*;
import de.maxhenkel.pipez.blocks.ModBlocks;
import de.maxhenkel.pipez.blocks.tileentity.*;
import de.maxhenkel.pipez.blocks.tileentity.types.*;

/** Disposable loopback-only regression fixture. */
@Mod("pipez_cache_test")
public class ConnectionCacheNativeTests {
    static boolean fixed=Boolean.getBoolean("pipez.cache.expected");
    static void check(boolean ok,String label,List<String> checks){if(!ok)throw new AssertionError(label);checks.add(label);}
    static class Connection extends PipeTileEntity.Connection {
        static int distanceReads; int handlerReads;
        final FluidStacksResourceHandler fluid=new FluidStacksResourceHandler(1,10000);
        final ItemStacksResourceHandler item=new ItemStacksResourceHandler(1);
        Connection(ServerLevel level,int id,int distance){super(level,new BlockPos(id,64,0),Direction.NORTH,distance);}
        @Override public int getDistance(){distanceReads++;return super.getDistance();}
        @Override public ResourceHandler<FluidResource> getFluidHandler(){handlerReads++;return fluid;}
        @Override public ResourceHandler<ItemResource> getItemHandler(){handlerReads++;return item;}
    }
    static class Tile extends FluidPipeTileEntity {
        List<PipeTileEntity.Connection> connections=new ArrayList<>();
        ConnectionCacheNativeTests.Connection source; int sortedCalls;
        UpgradeTileEntity.Distribution distribution=UpgradeTileEntity.Distribution.NEAREST;
        Tile(ServerLevel level){super(BlockPos.ZERO,ModBlocks.FLUID_PIPE.get().defaultBlockState());setLevel(level);}
        @Override public List<PipeTileEntity.Connection> getConnections(){return connections;}
        @Override public List<PipeTileEntity.Connection> getSortedConnections(Direction d,PipeType t){sortedCalls++;return super.getSortedConnections(d,t);}
        @Override public UpgradeTileEntity.Distribution getDistribution(Direction d,PipeType t){return distribution;}
        @Override public boolean isExtracting(Direction d){return d==Direction.NORTH;}
        @Override public boolean shouldWork(Direction d,PipeType t){return true;}
        @Override public PipeTileEntity.Connection getExtractingConnection(Direction d){return source;}
    }
    static void pipez(ServerLevel level,List<String> checks,Map<String,Object> out){
        Tile t=new Tile(level);Connection a=new Connection(level,1,9),b=new Connection(level,2,2),c=new Connection(level,3,2),d=new Connection(level,4,7);
        t.connections.addAll(List.of(a,b,c,d));var type=FluidPipeType.INSTANCE;
        check(t.getSortedConnections(Direction.NORTH,type).equals(List.of(b,c,d,a)),"nearest-stable-tie-order",checks);
        Connection.distanceReads=0;t.getSortedConnections(Direction.SOUTH,ItemPipeType.INSTANCE);int reads=Connection.distanceReads;out.put("repeat_sort_distance_reads",reads);
        check(fixed?reads==0:reads>0,fixed?"unchanged-topology-does-not-resort":"baseline-reproduces-repeated-sort",checks);
        t.distribution=UpgradeTileEntity.Distribution.FURTHEST;
        check(t.getSortedConnections(Direction.NORTH,type).equals(List.of(a,d,b,c)),"furthest-stable-tie-order",checks);
        var returned=t.getSortedConnections(Direction.NORTH,type);returned.clear();
        check(t.getSortedConnections(Direction.NORTH,type).equals(List.of(a,d,b,c)),"caller-cannot-corrupt-cached-order",checks);
        t.distribution=UpgradeTileEntity.Distribution.ROUND_ROBIN;
        check(t.getSortedConnections(Direction.NORTH,type).equals(List.of(b,c,d,a)),"round-robin-order-preserved",checks);
        Collections.swap(t.connections,1,2);
        check(t.getSortedConnections(Direction.NORTH,type).equals(List.of(c,b,d,a)),"same-size-in-place-topology-reorder-invalidates",checks);
        Connection near=new Connection(level,5,1);t.connections.add(near);
        check(t.getSortedConnections(Direction.NORTH,type).getFirst()==near,"added-destination-invalidates",checks);
        t.connections.remove(near);t.connections=new ArrayList<>(List.of(a,b));
        check(t.getSortedConnections(Direction.NORTH,type).equals(List.of(b,a)),"replaced-connection-list-invalidates",checks);
        t.distribution=UpgradeTileEntity.Distribution.RANDOM;Set<String> orders=new HashSet<>();t.connections=new ArrayList<>(List.of(a,b,c,d));
        for(int i=0;i<100;i++){var shuffled=t.getSortedConnections(Direction.NORTH,type);check(new HashSet<>(shuffled).equals(new HashSet<>(t.connections)),"random-membership-"+i,checks);orders.add(shuffled.toString());}
        check(orders.size()>1,"random-distribution-remains-random",checks);
        // Exercise actual native tick and transfer paths; no mock transaction implementation.
        Tile empty=new Tile(level);empty.source=new Connection(level,6,0);Connection dest=new Connection(level,7,1);empty.connections.add(dest);
        type.tick(empty);out.put("empty_fluid_destination_visits",dest.handlerReads);check(fixed?empty.sortedCalls==0:empty.sortedCalls>0,fixed?"empty-fluid-source-skips-destinations":"baseline-empty-fluid-scans-destinations",checks);
        ItemPipeType items=new ItemPipeType(){@Override public int getSpeed(de.maxhenkel.pipez.Upgrade upgrade){return 1;}};
        empty.sortedCalls=0;items.tick(empty);check(fixed?empty.sortedCalls==0:empty.sortedCalls>0,fixed?"empty-item-source-skips-destinations":"baseline-empty-item-scans-destinations",checks);
        empty.source.fluid.set(0,FluidResource.of(Fluids.WATER),1000);type.tick(empty);
        check(empty.source.fluid.getAmountAsLong(0)+dest.fluid.getAmountAsLong(0)==1000&&dest.fluid.getAmountAsLong(0)>0,"native-fluid-transfer-conserves-resources",checks);
        // A fresh tile avoids the installed idle-backoff addon's deliberate delay
        // after the preceding empty-source case; don't change that production behavior.
        Tile filled=new Tile(level);filled.source=new Connection(level,8,0);Connection itemDest=new Connection(level,9,1);filled.connections.add(itemDest);
        filled.source.item.set(0,ItemResource.of(Items.DIAMOND),32);items.tick(filled);
        check(filled.source.item.getAmountAsLong(0)+itemDest.item.getAmountAsLong(0)==32&&itemDest.item.getAmountAsLong(0)>0,"native-item-transfer-conserves-resources",checks);
        out.put("fluid_destination",dest.fluid.getAmountAsLong(0));out.put("item_destination",itemDest.item.getAmountAsLong(0));
        // Deterministic comparison-work benchmark, independent of wall-clock scheduling.
        Tile large=new Tile(level);for(int i=0;i<512;i++)large.connections.add(new Connection(level,i,(i*173)%509));large.getSortedConnections(Direction.NORTH,type);Connection.distanceReads=0;
        for(int i=0;i<500;i++)large.getSortedConnections(Direction.NORTH,type);
        out.put("distance_reads_512_destinations_500_calls",Connection.distanceReads);
        check(fixed?Connection.distanceReads==0:Connection.distanceReads>100000,"sorting-work-regression-control",checks);
    }
    public ConnectionCacheNativeTests(){if(!Boolean.getBoolean("pipez.cache.fixture"))throw new IllegalStateException("Local QA flag required");NeoForge.EVENT_BUS.addListener(this::commands);}
    void commands(RegisterCommandsEvent e){e.getDispatcher().register(Commands.literal("pipezcacheqa").requires(s->s.getEntity()==null&&s.getServer().getLocalIp().equals("127.0.0.1")).executes(ctx->{
        Map<String,Object> out=new LinkedHashMap<>();List<String> checks=new ArrayList<>();out.put("checks",checks);out.put("fixed",fixed);
        try{check(ctx.getSource().getServer().getPlayerCount()==0,"no-real-players",checks);pipez(ctx.getSource().getServer().overworld(),checks,out);out.put("phase","passed");}
        catch(Throwable ex){out.put("phase","failed");out.put("error",ex.toString());ex.printStackTrace();}
        try{Files.writeString(Path.of("pipez-cache-test.json"),new GsonBuilder().setPrettyPrinting().create().toJson(out));}catch(Exception ex){throw new RuntimeException(ex);}
        ctx.getSource().sendSuccess(()->Component.literal("LAG_FIX_QA "+out.get("phase")),false);return 1;
    }));}
}
