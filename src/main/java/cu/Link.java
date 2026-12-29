package cu;

import com.cogwork.cogworkbridge.registry.AllItems;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.*;
import java.util.UUID;
import com.cogwork.cogworkbridge.content.equipment.clipboard.*;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.LeftClickBlock;

@Mod.EventBusSubscriber(modid=CU.ID)
public final class Link {
    interface Node { Link link(); }
    final TileEntity tile;
    final ItemStack[] slots={ItemStack.EMPTY,ItemStack.EMPTY};
    UUID owner;
    String name="",cached;
    Link(TileEntity t){tile=t;}
    static String frequency(ItemStack i){
        if(i.isEmpty())return "-";
        int color=i.hasTagCompound()?i.getTagCompound().getCompoundTag("display").getInteger("color"):0;
        return i.getItem().getRegistryName()+"/"+i.getMetadata()+"/"+color;
    }
    String key(){if(cached==null)cached=owner+"|"+frequency(slots[0])+"|"+frequency(slots[1]);return cached;}
    NBTTagCompound write(NBTTagCompound t){
        if(owner!=null){t.setUniqueId("Owner",owner);t.setString("OwnerName",name);}
        for(int i=0;i<2;i++)t.setTag("Frequency"+i,slots[i].writeToNBT(new NBTTagCompound()));
        return t;
    }
    void read(NBTTagCompound t){
        owner=t.hasUniqueId("Owner")?t.getUniqueId("Owner"):null;name=t.getString("OwnerName");cached=null;
        for(int i=0;i<2;i++)slots[i]=new ItemStack(t.getCompoundTag("Frequency"+i));
    }
    void changed(){
        cached=null;tile.markDirty();World w=tile.getWorld();BlockPos p=tile.getPos();
        if(tile instanceof Gear.Transmitter)((Gear.Transmitter)tile).refreshKinetics();
        IBlockState s=w.getBlockState(p);w.notifyBlockUpdate(p,s,s,3);w.notifyNeighborsOfStateChange(p,s.getBlock(),false);
    }
    void claim(EntityPlayer player){owner=player==null?null:player.getUniqueID();name=player==null?"":player.getName();changed();}
    static void place(World w,BlockPos p,EntityLivingBase e){
        if(!w.isRemote&&e instanceof EntityPlayer&&w.getTileEntity(p) instanceof Node)((Node)w.getTileEntity(p)).link().claim((EntityPlayer)e);
    }
    static EnumFacing panel(IBlockState s){
        if(s.getBlock() instanceof Device.Tank)return EnumFacing.UP;
        return s.getValue(s.getBlock() instanceof Gear.Motor?Gear.FACE:Gear.FRONT).getOpposite();
    }
    static Vec3d center(IBlockState s,int i){
        EnumFacing f=panel(s);boolean chest=s.getBlock() instanceof Device.Chest;
        double u=(i==0?-2.5:i==1?2.5:0)/16.,v=((chest?-.5:2.5)-(i==2?5:0))/16.;
        if(f.getAxis()==EnumFacing.Axis.Y)return new Vec3d(.5+v,f==EnumFacing.UP?1:0,.5+u*f.getYOffset());
        double depth=chest?.4375:.5;
        return new Vec3d(.5+depth*f.getXOffset()+u*f.getZOffset(),.5+v,.5+depth*f.getZOffset()-u*f.getXOffset());
    }
    static int hit(IBlockState s,Vec3d local){for(int i=0;i<3;i++)if(center(s,i).distanceTo(local)<.15)return i;return -1;}
    @SubscribeEvent(priority=EventPriority.HIGHEST) public static void paste(LeftClickBlock e){
        EntityPlayer player=e.getEntityPlayer();ItemStack stack=player.getHeldItemMainhand();World w=e.getWorld();
        if(!(stack.getItem() instanceof ClipboardItem)||player.isSneaking()||player.isSpectator()||!player.capabilities.allowEdit)return;
        if(!(w.getTileEntity(e.getPos()) instanceof Node)||!w.isBlockModifiable(player,e.getPos())||!player.canPlayerEdit(e.getPos(),e.getFace(),stack))return;
        Link link=((Node)w.getTileEntity(e.getPos())).link();e.setCanceled(true);
        if(w.isRemote||link.owner!=null&&!link.owner.equals(player.getUniqueID()))return;
        NBTTagCompound data=ClipboardData.fromItem(stack).getCompoundTag("CUFrequencies");
        if(!data.hasKey("Frequency0",10)||!data.hasKey("Frequency1",10))return;
        link.read(data);link.claim(data.getBoolean("Owned")?player:null);
        player.sendStatusMessage(new TextComponentTranslation("cogworkbridge.clipboard.pasted"),true);
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST) public static void click(RightClickBlock event){
        World w=event.getWorld();BlockPos p=event.getPos();IBlockState s=w.getBlockState(p);Block b=s.getBlock();
        EntityPlayer player=event.getEntityPlayer();ItemStack held=event.getItemStack();
        if(!CU.ID.equals(b.getRegistryName().getNamespace())||player.isSpectator()||!player.capabilities.allowEdit||!w.isBlockModifiable(player,p)||!player.canPlayerEdit(p,event.getFace(),held))return;
        if(held.getItem()==AllItems.WRENCH&&player.isSneaking()&&(b instanceof Gear||b instanceof Device||b instanceof Connected||b instanceof Scaffold||b instanceof net.minecraft.block.BlockPane||b instanceof net.minecraft.block.BlockLadder)){
            if(!w.isRemote){
                if(net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.world.BlockEvent.BreakEvent(w,p,s,player))){
                    event.setCanceled(true);event.setCancellationResult(EnumActionResult.FAIL);return;
                }
                if(xy177.farmersfuturedelight.api.WaterloggedBlockApi.restoreFluid(w,p,s,3)&&!player.isCreative())
                    net.minecraftforge.items.ItemHandlerHelper.giveItemToPlayer(player,new ItemStack(b));
            }
        }else if(held.getItem()==AllItems.WRENCH&&!player.isSneaking()&&(b instanceof Gear||b instanceof Device)){
            if(!w.isRemote){
                if(b instanceof Gear.Elbow)s=b.getStateFromMeta((b.getMetaFromState(s)+4)&15);
                else if(b instanceof Device.Tank)s=s.cycleProperty(Device.Tank.CLOSED);
                else if(b instanceof Gear.Motor)s=s.withProperty(Gear.FACE,s.getValue(Gear.FACE).rotateAround(event.getFace().getAxis()));
                else if(b instanceof Device)s=s.withRotation(Rotation.CLOCKWISE_90);
                w.setBlockState(p,s,3);
            }
        }else{
            if(!(w.getTileEntity(p) instanceof Node)||held.getItem()==AllItems.WRENCH)return;
            Link l=((Node)w.getTileEntity(p)).link();
            if(l.owner!=null&&!l.owner.equals(player.getUniqueID()))return;
            if(held.getItem() instanceof ClipboardItem&&!player.isSneaking()){
                if(!w.isRemote){
                    NBTTagCompound data=ClipboardData.fromItem(held),settings=new NBTTagCompound();
                    for(int i=0;i<2;i++)settings.setTag("Frequency"+i,l.slots[i].writeToNBT(new NBTTagCompound()));
                    settings.setBoolean("Owned",l.owner!=null);data.setTag("CUFrequencies",settings);ClipboardData.toItem(held,data);
                    player.inventory.markDirty();player.sendStatusMessage(new TextComponentTranslation("cogworkbridge.clipboard.copied"),true);
                }
            }else{
                if(player.isSneaking()||event.getHitVec()==null)return;
                int slot=hit(s,event.getHitVec().subtract(p.getX(),p.getY(),p.getZ()));if(slot<0)return;
                if(!w.isRemote){
                    if(slot==2)l.claim(l.owner==null?player:null);
                    else{l.slots[slot]=held.copy();if(!held.isEmpty())l.slots[slot].setCount(1);l.changed();}
                    w.playSound(null,p,net.minecraft.init.SoundEvents.ENTITY_ITEMFRAME_ADD_ITEM,SoundCategory.BLOCKS,.25f,.1f);
                }
            }
        }
        event.setCanceled(true);event.setCancellationResult(EnumActionResult.SUCCESS);
    }
}
