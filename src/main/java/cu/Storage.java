package cu;

import net.minecraft.block.Block;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraftforge.common.capabilities.Capability;
import static net.minecraftforge.items.CapabilityItemHandler.ITEM_HANDLER_CAPABILITY;
import static net.minecraftforge.energy.CapabilityEnergy.ENERGY;
import static net.minecraftforge.fluids.capability.CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY;
import net.minecraftforge.fluids.FluidStack;

public class Storage extends TileEntity implements ITickable,Link.Node {
    final Link link=new Link(this);
    public Link link(){return link;}
    private Channels.Channel preview,last;
    private int revision=-1;
    int viewers;
    float lid,previous;
    Channels.Channel channel(){
        if(world!=null&&!world.isRemote)return Channels.server().get(link.key());
        if(preview==null)preview=new Channels("preview").new Channel();
        return preview;
    }
    boolean supplies(Capability<?> cap){
        Block b=getBlockType();
        if(b instanceof Device.Chest)return cap==ITEM_HANDLER_CAPABILITY;
        if(b instanceof Device.Tank)return cap==FLUID_HANDLER_CAPABILITY;
        return b instanceof Device&&cap==ENERGY;
    }
    public boolean hasCapability(Capability<?> cap,EnumFacing side){return supplies(cap)||super.hasCapability(cap,side);}
    public <T>T getCapability(Capability<T> cap,EnumFacing side){
        if(!supplies(cap))return super.getCapability(cap,side);
        Channels.Channel c=channel();
        if(cap==ITEM_HANDLER_CAPABILITY)return ITEM_HANDLER_CAPABILITY.cast(c.inventory);
        if(cap==ENERGY)return ENERGY.cast(c.cell);
        return FLUID_HANDLER_CAPABILITY.cast(c.tank);
    }
    public void update(){
        if(world.isRemote){previous=lid;lid=Math.max(0,Math.min(1,lid+(viewers>0?.1f:-.1f)));return;}
        if(getBlockType() instanceof Device.Chest)return;
        Channels.Channel c=channel();
        if(c!=last||revision!=c.revision){
            last=c;revision=c.revision;world.notifyBlockUpdate(pos,world.getBlockState(pos),world.getBlockState(pos),2);
        }
    }
    public boolean receiveClientEvent(int id,int n){if(id!=1)return super.receiveClientEvent(id,n);viewers=n;return true;}
    void opened(int delta){
        if(world.isRemote||isInvalid())return;
        viewers=Math.max(0,viewers+delta);world.addBlockEvent(pos,getBlockType(),1,viewers);
        if(viewers==(delta>0?1:0))world.playSound(null,pos,delta>0?net.minecraft.init.SoundEvents.BLOCK_CHEST_OPEN:net.minecraft.init.SoundEvents.BLOCK_CHEST_CLOSE,SoundCategory.BLOCKS,.5f,1);
    }
    public NBTTagCompound writeToNBT(NBTTagCompound t){return link.write(super.writeToNBT(t));}
    public void readFromNBT(NBTTagCompound t){super.readFromNBT(t);link.read(t);}
    public NBTTagCompound getUpdateTag(){
        NBTTagCompound t=writeToNBT(new NBTTagCompound());t.setInteger("Users",viewers);
        if(getBlockType() instanceof Device.Tank)t.setTag("Fluid",channel().tank.writeToNBT(new NBTTagCompound()));
        else if(!(getBlockType() instanceof Device.Chest))t.setInteger("Energy",channel().cell.getEnergyStored());
        return t;
    }
    public void handleUpdateTag(NBTTagCompound t){
        readFromNBT(t);viewers=t.getInteger("Users");
        if(world!=null&&world.isRemote){channel().cell.load(t.getInteger("Energy"));channel().tank.setFluid(FluidStack.loadFluidStackFromNBT(t.getCompoundTag("Fluid")));}
    }
    public SPacketUpdateTileEntity getUpdatePacket(){return new SPacketUpdateTileEntity(pos,0,getUpdateTag());}
    public void onDataPacket(NetworkManager n,SPacketUpdateTileEntity p){handleUpdateTag(p.getNbtCompound());}
}


