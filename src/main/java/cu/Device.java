package cu;
import xy177.farmersfuturedelight.api.*;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.properties.IProperty;
import net.minecraftforge.common.property.ExtendedBlockState;

import net.minecraft.block.*;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.*;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.*;
import net.minecraftforge.fluids.FluidUtil;
import static cu.Gear.FRONT;

public class Device extends Block implements ITileEntityProvider {
    Device(){super(Material.IRON);setHardness(30);setResistance(1000);}
    public TileEntity createNewTileEntity(World w,int m){return new Storage();}
    protected BlockStateContainer createBlockState(){return new BlockStateContainer(this,FRONT);}
    public int getMetaFromState(IBlockState s){return s.getValue(FRONT).getHorizontalIndex();}
    public IBlockState getStateFromMeta(int m){return getDefaultState().withProperty(FRONT,EnumFacing.byHorizontalIndex(m));}
    public IBlockState withRotation(IBlockState s,Rotation r){return this instanceof Tank?s:s.withProperty(FRONT,r.rotate(s.getValue(FRONT)));}
    public IBlockState withMirror(IBlockState s,Mirror m){return this instanceof Tank?s:s.withProperty(FRONT,m.mirror(s.getValue(FRONT)));}
    public IBlockState getStateForPlacement(World w,BlockPos p,EnumFacing face,float x,float y,float z,int m,EntityLivingBase e){
        return this instanceof Tank?getDefaultState():getDefaultState().withProperty(FRONT,e.getHorizontalFacing().getOpposite());
    }
    public void onBlockPlacedBy(World w,BlockPos p,IBlockState s,EntityLivingBase e,ItemStack i){if(this instanceof Chest||this instanceof Tank)Link.place(w,p,e);}
    public boolean isOpaqueCube(IBlockState s){return false;}
    public boolean isFullCube(IBlockState s){return false;}
    public BlockRenderLayer getRenderLayer(){return BlockRenderLayer.CUTOUT_MIPPED;}
    public boolean eventReceived(IBlockState s,World w,BlockPos p,int id,int v){TileEntity t=w.getTileEntity(p);return t!=null&&t.receiveClientEvent(id,v);}
    static class Chest extends Device implements IWaterloggableBlock {
        static final PropertyBool WET=PropertyBool.create("waterlogged");
        Chest(){setDefaultState(getDefaultState().withProperty(WET,false));WaterloggedBlockApi.registerRenderedBlock(this);}
        protected BlockStateContainer createBlockState(){return new ExtendedBlockState(this,new IProperty[]{FRONT,WET},WaterloggedBlockApi.extendedProperties());}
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

        public AxisAlignedBB getBoundingBox(IBlockState s,IBlockAccess w,BlockPos p){return new AxisAlignedBB(.0625,0,.0625,.9375,.875,.9375);}
        public boolean onBlockActivated(World w,BlockPos p,IBlockState s,EntityPlayer e,EnumHand hand,EnumFacing f,float x,float y,float z){
            if(!w.isRemote)e.openGui(CU.instance,0,w,p.getX(),p.getY(),p.getZ());return true;
        }
        public int getMetaFromState(IBlockState s){return super.getMetaFromState(s)|(s.getValue(WET)?8:0);}
        public IBlockState getStateFromMeta(int m){return super.getStateFromMeta(m&3).withProperty(WET,(m&8)!=0);}
        public IBlockState getStateForPlacement(World w,BlockPos p,EnumFacing f,float x,float y,float z,int m,EntityLivingBase e){
            return super.getStateForPlacement(w,p,f,x,y,z,m,e).withProperty(WET,WaterloggedBlockApi.isWaterSource(w,p));
        }
    }
    static class Tank extends Device {
        static final PropertyBool CLOSED=PropertyBool.create("closed");
        Tank(){setDefaultState(getStateFromMeta(0));}
        protected BlockStateContainer createBlockState(){return new BlockStateContainer(this,CLOSED);}
        public int getMetaFromState(IBlockState s){return s.getValue(CLOSED)?1:0;}
        public IBlockState getStateFromMeta(int m){return getDefaultState().withProperty(CLOSED,(m&1)!=0);}
        public boolean onBlockActivated(World w,BlockPos p,IBlockState s,EntityPlayer e,EnumHand hand,EnumFacing f,float x,float y,float z){
            return e.isCreative()&&!e.getHeldItem(hand).isEmpty()&&(w.isRemote||FluidUtil.interactWithFluidHandler(e,hand,w,p,f));
        }
    }
}


