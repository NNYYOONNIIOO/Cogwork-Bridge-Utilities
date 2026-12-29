package cu;

import com.cogwork.cogworkbridge.content.fluids.FluidTankTileEntity;
import net.minecraft.nbt.*;
import net.minecraft.world.World;
import net.minecraft.world.storage.*;
import net.minecraftforge.energy.EnergyStorage;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.fml.common.FMLCommonHandler;
import java.util.*;

/** One save per server, not one per dimension or per loaded device. */
public class Channels extends WorldSavedData {
    static final String ID="cogwork_bridge_utilities_channels";
    final Map<String,Channel> data=new HashMap<>();
    public Channels(String name){super(name);}
    static Channels server(){
        World overworld=FMLCommonHandler.instance().getMinecraftServerInstance().getWorld(0);
        MapStorage map=overworld.getMapStorage();
        Channels saved=(Channels)map.getOrLoadData(Channels.class,ID);
        if(saved==null){saved=new Channels(ID);map.setData(ID,saved);}
        return saved;
    }
    Channel get(String key){return data.computeIfAbsent(key,k->new Channel());}
    class Channel {
        int revision;
        void changed(){revision++;markDirty();}
        final ItemStackHandler inventory=new ItemStackHandler(27){
            protected void onContentsChanged(int slot){markDirty();}
        };
        final FluidTank tank=new FluidTank(FluidTankTileEntity.capacityPerBlock()){
            protected void onContentsChanged(){changed();}
        };
        final Cell cell=new Cell();
        class Cell extends EnergyStorage {
            Cell(){super(32000,4096,4096);}
            void load(int n){energy=Math.max(0,Math.min(capacity,n));}
            public int receiveEnergy(int max,boolean simulate){int n=super.receiveEnergy(Math.max(0,max),simulate);if(n>0&&!simulate)changed();return n;}
            public int extractEnergy(int max,boolean simulate){int n=super.extractEnergy(Math.max(0,max),simulate);if(n>0&&!simulate)changed();return n;}
        }
    }
    public NBTTagCompound writeToNBT(NBTTagCompound root){
        NBTTagList list=new NBTTagList();
        data.forEach((key,c)->{
            NBTTagCompound items=c.inventory.serializeNBT();
            if(c.cell.getEnergyStored()==0&&c.tank.getFluidAmount()==0&&items.getTagList("Items",10).isEmpty())return;
            NBTTagCompound t=new NBTTagCompound();t.setString("Key",key);
            t.setTag("Items",items);t.setTag("Tank",c.tank.writeToNBT(new NBTTagCompound()));
            t.setInteger("Energy",c.cell.getEnergyStored());list.appendTag(t);
        });
        root.setTag("Channels",list);return root;
    }
    public void readFromNBT(NBTTagCompound root){
        data.clear();NBTTagList list=root.getTagList("Channels",10);
        for(int i=0;i<list.tagCount();i++){
            NBTTagCompound t=list.getCompoundTagAt(i); Channel c=get(t.getString("Key"));
            c.inventory.deserializeNBT(t.getCompoundTag("Items"));c.tank.readFromNBT(t.getCompoundTag("Tank"));c.cell.load(t.getInteger("Energy"));
        }
    }
}
