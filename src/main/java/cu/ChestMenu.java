package cu;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.*;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.IGuiHandler;
import net.minecraftforge.fml.relauncher.*;
import net.minecraftforge.items.SlotItemHandler;

public class ChestMenu implements IGuiHandler {
    public Object getServerGuiElement(int id,EntityPlayer p,World w,int x,int y,int z){
        BlockPos pos=new BlockPos(x,y,z);
        if(!(w.getBlockState(pos).getBlock() instanceof Device.Chest)||!(w.getTileEntity(pos) instanceof Storage))return null;
        return new Menu((Storage)w.getTileEntity(pos),p);
    }
    @SideOnly(Side.CLIENT) public Object getClientGuiElement(int id,EntityPlayer p,World w,int x,int y,int z){
        Menu menu=(Menu)getServerGuiElement(id,p,w,x,y,z);return menu==null?null:new Client.Screen(menu);
    }
    static class Menu extends Container {
        final Storage tile;final String key;
        Menu(Storage t,EntityPlayer p){
            tile=t;key=t.link.key();t.opened(1);
            for(int i=0;i<27;i++)addSlotToContainer(new SlotItemHandler(t.channel().inventory,i,8+18*(i%9),18+18*(i/9)){
                public void onSlotChanged(){super.onSlotChanged();if(!tile.getWorld().isRemote)Channels.server().markDirty();}
            });
            for(int i=0;i<27;i++)addSlotToContainer(new Slot(p.inventory,9+i,8+18*(i%9),90+18*(i/9)));
            for(int i=0;i<9;i++)addSlotToContainer(new Slot(p.inventory,i,8+18*i,148));
        }
        public void onContainerClosed(EntityPlayer p){super.onContainerClosed(p);tile.opened(-1);}
        public boolean canInteractWith(EntityPlayer p){return !tile.isInvalid()&&tile.getDistanceSq(p.posX,p.posY,p.posZ)<=64&&key.equals(tile.link.key());}
        public ItemStack transferStackInSlot(EntityPlayer p,int i){
            Slot slot=getSlot(i);ItemStack stack=slot.getStack(),copy=stack.copy();
            if(stack.isEmpty()||!(i<27?mergeItemStack(stack,27,63,true):mergeItemStack(stack,0,27,false)))return ItemStack.EMPTY;
            if(stack.isEmpty())slot.putStack(ItemStack.EMPTY);else slot.onSlotChanged();slot.onTake(p,stack);return copy;
        }
    }
}
