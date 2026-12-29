package cu;
import xy177.farmersfuturedelight.api.*;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.IProperty;
import net.minecraftforge.common.property.ExtendedBlockState;

import com.cogwork.cogworkbridge.kinetic.*;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.*;
import net.minecraft.block.state.*;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;import net.minecraft.util.Rotation;
import net.minecraft.util.math.*;
import net.minecraft.world.*;
import java.util.*;
import static net.minecraft.util.EnumFacing.*;

public class Gear extends KineticBlock {
    static final PropertyDirection FACE=PropertyDirection.create("facing");
    static final PropertyDirection FRONT=PropertyDirection.create("facing",Plane.HORIZONTAL);
    static final EnumFacing[] SIDES={EAST,UP,WEST,DOWN};
    static final PropertyDirection SECOND=PropertyDirection.create("facing_2",Arrays.asList(SIDES));
    Gear(){super(Material.WOOD);setHardness(2);setResistance(6);}
    public boolean hasAxis(){return false;}
    public boolean isFullCube(IBlockState s){return false;}
    public boolean isOpaqueCube(IBlockState s){return false;}
    public AxisAlignedBB getBoundingBox(IBlockState s,IBlockAccess w,BlockPos p){return new AxisAlignedBB(.0625,.0625,.0625,.9375,.9375,.9375);}
    public TileEntity createNewTileEntity(World w,int m){return new Tile();}
    public boolean hasShaftTowards(World w,BlockPos p,IBlockState s,EnumFacing side){return true;}
    public double shaftPortModifier(World w,BlockPos p,IBlockState s,EnumFacing side){
        TileEntity t=w.getTileEntity(p);
        Axis input=t instanceof Tile?((Tile)t).input:Axis.Y;
        return side.getAxisDirection().getOffset()*(input==side.getAxis()?1:-1);
    }
    public static class Tile extends KineticTileEntity {
        Axis input=Axis.Y;
        protected void tickKinetics(){
            BlockPos from=KineticNetworkManager.networkFor(this).getPredecessors().get(pos);
            if(from!=null){
                BlockPos d=from.subtract(pos);
                Axis a=getFacingFromVector(d.getX(),d.getY(),d.getZ()).getAxis();
                if(a!=input){input=a;needsSync=true;markDirty();}
            }
            super.tickKinetics();
        }
        public NBTTagCompound getUpdateTag(){NBTTagCompound t=super.getUpdateTag();t.setInteger("InputAxis",input.ordinal());return t;}
        public void handleUpdateTag(NBTTagCompound t){super.handleUpdateTag(t);input=Axis.values()[Math.floorMod(t.getInteger("InputAxis"),3)];}
    }
    static class Elbow extends Gear {
        public IBlockState getExtendedState(IBlockState s,IBlockAccess w,BlockPos p){return Connected.capture(s,w,p);}
        public AxisAlignedBB getBoundingBox(IBlockState s,IBlockAccess w,BlockPos p){return FULL_BLOCK_AABB;}
        Elbow(){setDefaultState(getStateFromMeta(2));}
        protected BlockStateContainer createBlockState(){return Connected.states(this,FRONT,SECOND);}
        public int getMetaFromState(IBlockState s){return s.getValue(FRONT).getHorizontalIndex()+4*Arrays.asList(SIDES).indexOf(s.getValue(SECOND));}
        public IBlockState getStateFromMeta(int m){return getDefaultState().withProperty(FRONT,byHorizontalIndex(m&3)).withProperty(SECOND,SIDES[(m>>2)&3]);}
        public IBlockState withRotation(IBlockState s,Rotation r){return s.withProperty(FRONT,r.rotate(s.getValue(FRONT)));}
        public IBlockState withMirror(IBlockState s,Mirror m){
            EnumFacing b=s.getValue(SECOND);
            return s.withProperty(FRONT,m.mirror(s.getValue(FRONT))).withProperty(SECOND,m!=Mirror.NONE&&b.getAxis().isHorizontal()?b.getOpposite():b);
        }
        static EnumFacing second(IBlockState s){
            EnumFacing f=s.getValue(FRONT), b=s.getValue(SECOND);
            return b==EAST?f.rotateY():b==WEST?f.rotateYCCW():b;
        }
        public boolean hasShaftTowards(World w,BlockPos p,IBlockState s,EnumFacing side){return side==s.getValue(FRONT)||side==second(s);}
        public double shaftPortModifier(World w,BlockPos p,IBlockState s,EnumFacing side){return side.getAxisDirection().getOffset()*(side==s.getValue(FRONT)?1:-1);}
        boolean connects(World w,BlockPos p,EnumFacing f){
            BlockPos q=p.offset(f); IBlockState s=w.getBlockState(q);
            return s.getBlock() instanceof KineticBlock&&((KineticBlock)s.getBlock()).canConnectShaftTowards(w,q,s,f.getOpposite());
        }
        public IBlockState getStateForPlacement(World w,BlockPos p,EnumFacing face,float x,float y,float z,int m,EntityLivingBase e){
            IBlockState choice=null;
            for(EnumFacing f:HORIZONTALS) if(connects(w,p,f)){
                choice=getDefaultState().withProperty(FRONT,f);
                for(EnumFacing b:SIDES){IBlockState s=choice.withProperty(SECOND,b);if(connects(w,p,second(s)))return s;}
            }
            return choice!=null?choice:getDefaultState().withProperty(FRONT,e.isSneaking()?e.getHorizontalFacing():e.getHorizontalFacing().getOpposite());
        }
    }
    static class Motor extends Gear implements IWaterloggableBlock {
        static final PropertyBool WET=PropertyBool.create("waterlogged");
        static final Map<EnumFacing,com.cogwork.cogworkbridge.util.BlockShape> MOTOR_BOUNDS=com.cogwork.cogworkbridge.util.BlockShape.pixels(3,0,3,13,14,13).fromUp();
        Motor(){setDefaultState(getDefaultState().withProperty(WET,false));WaterloggedBlockApi.registerRenderedBlock(this);}
        protected BlockStateContainer createBlockState(){return new ExtendedBlockState(this,new IProperty[]{FACE,WET},WaterloggedBlockApi.extendedProperties());}
        public IBlockState getExtendedState(IBlockState s,IBlockAccess w,BlockPos p){return WaterloggedBlockApi.getExtendedState(s,w,p);}
        public boolean isWaterloggedState(IBlockState s){return s.getValue(WET);}
        public IBlockState setWaterloggedState(IBlockState s,boolean wet){return s.withProperty(WET,wet);}
        public Material getMaterial(IBlockState s){return isWaterloggedState(s)?Material.WATER:super.getMaterial(s);}
        public boolean canRenderInLayer(IBlockState s,BlockRenderLayer layer){return layer==getRenderLayer()||layer==BlockRenderLayer.TRANSLUCENT&&isWaterloggedState(s);}
        public void onBlockAdded(World w,BlockPos p,IBlockState s){super.onBlockAdded(w,p,s);WaterloggedBlockApi.onBlockAdded(w,p,this);}
        public void neighborChanged(IBlockState s,World w,BlockPos p,net.minecraft.block.Block b,BlockPos q){WaterloggedBlockApi.onNeighborChanged(w,p,this);}
        public void updateTick(World w,BlockPos p,IBlockState s,java.util.Random r){if(isWaterloggedState(s))WaterloggedBlockApi.updateTick(w,p,s);}
        public Vec3d modifyAcceleration(World w,BlockPos p,net.minecraft.entity.Entity e,Vec3d v){return WaterloggedBlockApi.modifyAcceleration(w,p,e,v);}
        public boolean removedByPlayer(IBlockState s,World w,BlockPos p,EntityPlayer e,boolean harvest){onBlockHarvested(w,p,s,e);return WaterloggedBlockApi.restoreFluid(w,p,s,w.isRemote?11:3);}
        public void onBlockExploded(World w,BlockPos p,Explosion x){WaterloggedBlockApi.restoreFluid(w,p,w.getBlockState(p),3);onExplosionDestroy(w,p,x);}


        public int getMetaFromState(IBlockState s){return s.getValue(FACE).getIndex()|(s.getValue(WET)?8:0);}
        public IBlockState getStateFromMeta(int m){return getDefaultState().withProperty(FACE,byIndex(m&7)).withProperty(WET,(m&8)!=0);}
        public Axis getAxis(IBlockState s){return s.getValue(FACE).getAxis();}
        public boolean hasShaftTowards(World w,BlockPos p,IBlockState s,EnumFacing side){return side==s.getValue(FACE);}
        public double shaftPortModifier(World w,BlockPos p,IBlockState s,EnumFacing side){return 1;}
        public IBlockState withRotation(IBlockState s,Rotation r){return s.withProperty(FACE,r.rotate(s.getValue(FACE)));}
        public IBlockState withMirror(IBlockState s,Mirror m){return s.withProperty(FACE,m.mirror(s.getValue(FACE)));}
        public IBlockState getStateForPlacement(World w,BlockPos p,EnumFacing face,float x,float y,float z,int m,EntityLivingBase e){
            EnumFacing f=getPreferredShaftFacing(w,p);return getDefaultState().withProperty(FACE,f==null||e.isSneaking()?getPlacementFacing(e,!e.isSneaking()):f).withProperty(WET,WaterloggedBlockApi.isWaterSource(w,p));
        }
        public AxisAlignedBB getBoundingBox(IBlockState s,IBlockAccess w,BlockPos p){return MOTOR_BOUNDS.get(s.getValue(FACE)).bounds();}
        public void onBlockPlacedBy(World w,BlockPos p,IBlockState s,EntityLivingBase e,ItemStack i){Link.place(w,p,e);}
        public TileEntity createNewTileEntity(World w,int m){return new Transmitter();}
    }
    public static class Transmitter extends KineticTileEntity implements Link.Node {
        private static final Set<Transmitter> live=Collections.newSetFromMap(new WeakHashMap<>());
        private final Link link=new Link(this);
        public Link link(){return link;}
        public void onLoad(){super.onLoad();if(!world.isRemote)live.add(this);}
        public void invalidate(){if(world!=null&&!world.isRemote)live.remove(this);super.invalidate();}
        public void onChunkUnload(){if(!world.isRemote)live.remove(this);super.onChunkUnload();}
        boolean paired(Transmitter t){return t!=this&&world==t.world&&!t.isInvalid()&&link.key().equals(t.link.key());}
        public List<NetworkParticipant> kineticNeighbours(){
            List<NetworkParticipant> list=super.kineticNeighbours();
            list.removeIf(t->t instanceof Transmitter);
            if(!world.isRemote) for(Transmitter t:live)if(paired(t))list.add(t);
            return list;
        }
        public double signTo(NetworkParticipant n){return n instanceof Transmitter?(paired((Transmitter)n)?1:0):super.signTo(n);}
        public NBTTagCompound writeToNBT(NBTTagCompound t){return link.write(super.writeToNBT(t));}
        public void readFromNBT(NBTTagCompound t){super.readFromNBT(t);link.read(t);}
        public NBTTagCompound getUpdateTag(){return link.write(super.getUpdateTag());}
        public void handleUpdateTag(NBTTagCompound t){super.handleUpdateTag(t);link.read(t);}
    }
}



