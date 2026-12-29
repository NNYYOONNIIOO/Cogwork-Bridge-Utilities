package cu;

import com.cogwork.cogworkbridge.content.decoration.*;
import com.cogwork.cogworkbridge.content.decoration.palette.PaletteBlocks;
import com.cogwork.cogworkbridge.content.processing.UpstreamProcessingRecipes;
import com.cogwork.cogworkbridge.content.processing.UpstreamProcessingRecipes.*;
import net.minecraft.block.*;
import net.minecraft.block.material.Material;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.init.*;
import net.minecraft.item.*;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.*;
import net.minecraftforge.fml.common.event.*;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.*;
import xy177.farmersfuturedelight.api.WorkstationRecipes;
import xy177.farmersfuturedelight.common.registry.FFDItems;
import net.minecraft.item.crafting.Ingredient;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.oredict.OreDictionary;
import java.util.*;
import static java.util.Collections.*;

@Mod(modid=CU.ID,name="Cogwork Bridge Utilities",version="0.1.0",dependencies="required-after:cogworkbridge;required-after:farmers_future_delight@[1.6.0,)",acceptedMinecraftVersions="[1.12.2]")
@Mod.EventBusSubscriber(modid=CU.ID)
public class CU {
    static final String ID="cogwork_bridge_utilities";
    @Mod.Instance(ID) public static CU instance;
    static final Map<String,Block> blocks=new LinkedHashMap<>();
    static final Map<String,Item> items=new LinkedHashMap<>();
    static final CreativeTabs tab=new CreativeTabs(ID+".base") {
        public ItemStack createIcon(){return stack("void_motor");}
    };
    static ResourceLocation id(String name){return new ResourceLocation(ID,name);}
    static ItemStack stack(String name){return new ItemStack(items.get(name));}
    static void block(String name,Block block){
        block.setRegistryName(id(name)).setTranslationKey(ID+"."+name).setCreativeTab(tab);
        if(!(block instanceof Gear)||block instanceof Gear.Motor)block.setHarvestLevel("pickaxe",name.equals("void_steel_block")?3:0);
        blocks.put(name,block);
    }
    @SubscribeEvent public static void registerBlocks(RegistryEvent.Register<Block> e){
        block("gearcube",new Gear()); block("lshaped_gearbox",new Gear.Elbow());
        block("void_motor",new Gear.Motor().setHardness(30).setResistance(1000)); block("void_chest",new Device.Chest());
        block("void_tank",new Device.Tank()); block("void_battery",new Device());
        block("void_casing",new Connected().setHardness(55).setResistance(2000));
        block("void_steel_block",new Block(Material.IRON){
            public boolean isBeaconBase(net.minecraft.world.IBlockAccess w,net.minecraft.util.math.BlockPos p,net.minecraft.util.math.BlockPos beacon){return true;}
        }.setHardness(55).setResistance(2000));
        block("void_steel_ladder",new PaletteBlocks.Ladder());
        block("void_steel_scaffolding",new Scaffold());
        block("void_steel_bars",new BlockPane(Material.IRON,true){}.setHardness(5));
        for(String n:new String[]{"amethyst_tiles","small_amethyst_tiles"}) block(n,new Block(Material.ROCK).setHardness(1.5f).setResistance(6));
        blocks.values().forEach(e.getRegistry()::register);
    }
    @SubscribeEvent public static void registerItems(RegistryEvent.Register<Item> e){
        blocks.forEach((n,b)->items.put(n,b instanceof Scaffold?new MetalScaffoldingItem(b):new ItemBlock(b)));
        for(String n:new String[]{"void_steel_ingot","void_steel_sheet","polished_amethyst","graviton_tube"})
            items.put(n,new Item().setCreativeTab(tab).setTranslationKey(ID+"."+n));
        items.forEach((n,i)->e.getRegistry().register(i.setRegistryName(id(n))));
    }
    @Mod.EventHandler public void pre(FMLPreInitializationEvent e){
        GameRegistry.registerTileEntity(Gear.Tile.class,id("gearbox"));
        GameRegistry.registerTileEntity(Gear.Transmitter.class,id("void_motor"));
        GameRegistry.registerTileEntity(Storage.class,id("storage"));
        NetworkRegistry.INSTANCE.registerGuiHandler(this,new ChestMenu());
    }
    static void process(String type,List<ItemStack> in,List<ItemStack> held,String out){
        UpstreamProcessingRecipes.add(new Recipe(type,in,held,singletonList(new Output(stack(out),1)),0,false,null,id(out).toString(),null));
    }
    @Mod.EventHandler public void init(FMLInitializationEvent e){
        if(e.getSide().isClient()&&Loader.isModLoaded("ponder_legacy"))Tutorials.install();
        OreDictionary.registerOre("ingotVoidSteel",stack("void_steel_ingot"));
        OreDictionary.registerOre("plateVoidSteel",stack("void_steel_sheet"));
        OreDictionary.registerOre("blockVoidSteel",stack("void_steel_block"));
        UpstreamProcessingRecipes.add("mixing",new MixingRecipe(id("void_steel_ingot").toString(),Arrays.asList(
            singletonList(new ItemStack(FFDItems.NETHERITE_INGOT)),singletonList(new ItemStack(Items.ENDER_PEARL))),
            emptyList(),stack("void_steel_ingot"),null,1));
        process("pressing",singletonList(stack("void_steel_ingot")),emptyList(),"void_steel_sheet");
        process("sandpaper_polishing",singletonList(new ItemStack(FFDItems.AMETHYST_SHARD)),emptyList(),"polished_amethyst");
        for(String n:new String[]{"void_steel_ladder","void_steel_scaffolding","void_steel_bars","amethyst_tiles","small_amethyst_tiles"}){
            ItemStack output=stack(n);output.setCount(n.endsWith("bars")?4:2);
            Ingredient in=Ingredient.fromStacks(stack(n.contains("amethyst")?"polished_amethyst":"void_steel_ingot"));
            WorkstationRecipes.register(WorkstationRecipes.Type.STONECUTTING,id("stonecutting/"+n),singletonList(in),output,1,0f);
        }
        process("item_application",singletonList(new ItemStack(Blocks.OBSIDIAN)),singletonList(stack("void_steel_ingot")),"void_casing");
    }
}




