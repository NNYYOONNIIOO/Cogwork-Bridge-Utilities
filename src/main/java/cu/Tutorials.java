package cu;

import com.cogwork.cogworkbridge.registry.AllBlocks;
import com.cogwork.cogworkbridge.registry.AllItems;
import com.cogwork.cogworkbridge.kinetic.KineticBlock;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.registration.*;
import net.createmod.ponder.api.scene.*;
import net.createmod.ponder.foundation.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.resources.I18n;
import net.minecraft.init.*;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.*;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraftforge.fluids.*;
import java.io.*;
import java.util.*;
import static net.minecraft.util.EnumFacing.*;

/** Ponder Legacy accepts an in-memory schematic, avoiding modern structure/data fixers. */
public class Tutorials implements PonderPlugin {
    static final String[] IDS={"gearcube","lshaped_gearbox","void_motor","void_chest","void_tank","void_battery"};
    public static void install(){PonderIndex.addPlugin(new Tutorials());}
    public String getModId(){return CU.ID;}
    public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper){
        for(String n:IDS)helper.addStoryBoard(CU.id(n),new ResourceLocation("ponder_authoring",CU.ID+"/"+n),(s,u)->build(n,s,u));
    }
    static BlockPos pos(NBTTagCompound t,String key){NBTTagList l=t.getTagList(key,3);return new BlockPos(l.getIntAt(0),l.getIntAt(1),l.getIntAt(2));}
    static PonderSchematic load(String n){
        try(InputStream in=Tutorials.class.getResourceAsStream("/assets/cogwork_bridge_utilities/ponder/"+n+".nbt")){
            NBTTagCompound root=CompressedStreamTools.readCompressed(in);
            NBTTagList palette=root.getTagList("palette",10),blocks=root.getTagList("blocks",10);
            Map<BlockPos,IBlockState> states=new LinkedHashMap<>();Map<BlockPos,NBTTagCompound> tiles=new HashMap<>();
            for(int i=0;i<blocks.tagCount();i++){
                NBTTagCompound row=blocks.getCompoundTagAt(i),v=palette.getCompoundTagAt(row.getInteger("state")).copy();
                String id=v.getString("Name").replace("create:","cogworkbridge:").replace("white_concrete","concrete").replace("snow_block","snow").replace("andesite_belt_funnel","andesite_funnel");
                v.setString("Name",id);v.getCompoundTag("Properties").removeTag("waterlogged");
                BlockPos p=pos(row,"pos");IBlockState state=NBTUtil.readBlockState(v);states.put(p,state);
                if(id.startsWith("cogwork_bridge_utilities:")){
                    NBTTagCompound t=new NBTTagCompound();t.setString("id",id.endsWith("motor")?id:"cogwork_bridge_utilities:storage");
                    t.setInteger("x",p.getX());t.setInteger("y",p.getY());t.setInteger("z",p.getZ());owner(t,true);tiles.put(p,t);
                }
            }
            return PonderSchematic.of(pos(root,"size"),states,tiles);
        }catch(IOException ex){throw new IllegalStateException(n,ex);}
    }
    static void owner(NBTTagCompound t,boolean claim){
        if(claim){t.setUniqueId("Owner",new UUID(0,1));t.setString("OwnerName","Steve");}
        else{t.removeTag("OwnerMost");t.removeTag("OwnerLeast");t.removeTag("OwnerName");}
    }
    static void text(SceneBuilder s,String n,int i,Vec3d at){
        s.overlay().showText(65).text(I18n.format("cogwork_bridge_utilities.ponder."+n+".text_"+i)).placeNearTarget().pointAt(at);s.idle(75);
    }
    static void build(String n,SceneBuilder s,SceneBuildingUtil u){
        PonderSchematic model=load(n);s.getScene().setSchematic(model);
        s.title(n,I18n.format("cogwork_bridge_utilities.ponder."+n+".header"));s.configureBasePlate(n.equals("void_chest")?1:0,0,5);
        s.showBasePlate();s.idle(10);s.world().showSection(u.select().layersFrom(1),DOWN);s.idle(24);
        if(n.startsWith("void_")){
            List<BlockPos> machines=new ArrayList<>();model.getBlocks().forEach((p,state)->{if(state.getBlock()==CU.blocks.get(n))machines.add(p);});
            machines.sort(Comparator.comparingInt(BlockPos::getX).reversed());
            BlockPos a=machines.get(0),b=machines.get(n.equals("void_tank")?1:machines.size()-1);
            IBlockState state=model.getBlocks().get(a);
            Vec3d start=new Vec3d(a),end=new Vec3d(b),owner=start.add(Link.center(state,2));
            text(s,n,1,start.add(.5,.5,.5));s.addKeyframe();
            text(s,n,2,start.add(Link.center(state,0)));frequency(s,u,a,state);
            for(int i=3;i<=4;i++){
                boolean claim=i==4;s.overlay().showControls(owner,Pointing.UP,35).rightClick();s.idle(8);
                s.world().modifyBlockEntityNBT(u.select().position(a),TileEntity.class,t->owner(t,claim),true);text(s,n,i,owner);
            }
            text(s,n,5,owner);s.addKeyframe();frequency(s,u,b,state);
            for(BlockPos p:Arrays.asList(a,b))s.world().modifyBlockEntityNBT(u.select().position(p),TileEntity.class,t->{
                t.setInteger("Energy",26000);t.setInteger("Users",1);t.setFloat("Speed",32);t.setFloat("KineticSpeed",32);
                t.setTag("Fluid",new FluidStack(FluidRegistry.WATER,4000).writeToNBT(new NBTTagCompound()));
            },true);
            if(n.equals("void_chest"))s.world().createItemEntity(end.add(.5,1.1,.5),new Vec3d(-.08,.14,0),new ItemStack(Items.IRON_INGOT));
            text(s,n,6,end.add(.5,.5,.5));
        }else{
            boolean cube=n.equals("gearcube");BlockPos p=new BlockPos(2,cube?3:2,2);Vec3d target=new Vec3d(p).add(.5,.5,.5);
            IBlockState shaft=AllBlocks.SHAFT.getDefaultState();text(s,n,1,target);s.addKeyframe();
            if(cube){
                for(int x:new int[]{1,3}){
                    s.world().setBlock(new BlockPos(x,4,2),Blocks.AIR.getDefaultState(),false);
                    s.world().setBlock(new BlockPos(x,3,2),shaft.withProperty(KineticBlock.AXIS,Axis.X),false);
                }
                s.world().setBlock(p.up(),shaft.withProperty(KineticBlock.AXIS,Axis.Y),false);
                s.world().setBlock(p,CU.blocks.get(n).getDefaultState(),true);text(s,n,2,target);
            }else{
                s.world().setBlock(p.south(),shaft.withProperty(KineticBlock.AXIS,Axis.Z),false);
                s.world().setBlock(p.west(),shaft.withProperty(KineticBlock.AXIS,Axis.X),false);text(s,n,2,target);
                IBlockState elbow=CU.blocks.get(n).getDefaultState().withProperty(Gear.FRONT,WEST).withProperty(Gear.SECOND,WEST);
                s.world().setBlock(p,elbow,true);text(s,n,3,target);s.addKeyframe();
                s.overlay().showControls(target,Pointing.UP,40).rightClick().withItem(new ItemStack(AllItems.WRENCH));
                for(EnumFacing f:new EnumFacing[]{DOWN,EAST,UP,WEST}){s.idle(12);s.world().setBlock(p,elbow.withProperty(Gear.SECOND,f),false);}
                text(s,n,4,target);
            }
        }
        s.markAsFinished();
    }
    static void frequency(SceneBuilder s,SceneBuildingUtil u,BlockPos p,IBlockState state){
        for(int i=0;i<2;i++){
            int index=i;ItemStack stack=i==0?new ItemStack(Blocks.SAPLING):new ItemStack(Items.IRON_INGOT);
            s.overlay().showControls(new Vec3d(p).add(Link.center(state,i)),Pointing.UP,25).rightClick().withItem(stack);s.idle(8);
            s.world().modifyBlockEntityNBT(u.select().position(p),TileEntity.class,t->t.setTag("Frequency"+index,stack.writeToNBT(new NBTTagCompound())),true);s.idle(24);
        }
    }
}
