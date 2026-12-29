package cu;

import com.cogwork.cogworkbridge.content.contraptions.glue.client.SuperGlueOutlineRenderer;

import com.cogwork.cogworkbridge.client.render.RotatingModelRenderer;
import com.cogwork.cogworkbridge.registry.*;
import com.cogwork.cogworkbridge.kinetic.KineticTileEntity;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.block.model.*;
import net.minecraft.client.renderer.texture.*;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.resources.I18n;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraftforge.client.event.*;
import net.minecraftforge.client.model.*;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import static net.minecraft.client.renderer.GlStateManager.*;

@Mod.EventBusSubscriber(modid=CU.ID,value=Side.CLIENT)
public class Client {
    static Minecraft mc(){return Minecraft.getMinecraft();}
    static IBakedModel lid,dial;
    @SubscribeEvent public static void models(ModelRegistryEvent e){
        for(String n:new String[]{"void_motor","void_chest"}){
            ModelLoader.setCustomStateMapper(CU.blocks.get(n),new net.minecraft.client.renderer.block.statemap.StateMap.Builder().ignore(n.equals("void_motor")?Gear.Motor.WET:Device.Chest.WET).build());
        }
        CU.items.forEach((n,i)->ModelLoader.setCustomModelResourceLocation(i,0,new ModelResourceLocation(CU.id(n),"inventory")));
        ClientRegistry.bindTileEntitySpecialRenderer(Storage.class,new StorageRenderer());
        ClientRegistry.bindTileEntitySpecialRenderer(Gear.Tile.class,new Rotary<Gear.Tile>());
        ClientRegistry.bindTileEntitySpecialRenderer(Gear.Transmitter.class,new Rotary<Gear.Transmitter>());
    }
    static IBakedModel part(String name){
        IModel m=ModelLoaderRegistry.getModelOrLogError(CU.id("block/"+name),"Cogwork Bridge Utilities: "+name);
        return m.bake(m.getDefaultState(),DefaultVertexFormats.BLOCK,ModelLoader.defaultTextureGetter());
    }
    @SubscribeEvent public static void bake(ModelBakeEvent e){lid=part("void_chest/lid");dial=part("void_battery/dial");}
    static class Screen extends GuiContainer {
        Screen(ChestMenu.Menu m){super(m);ySize=172;}
        public void drawScreen(int x,int y,float t){drawDefaultBackground();super.drawScreen(x,y,t);renderHoveredToolTip(x,y);}
        protected void drawGuiContainerBackgroundLayer(float t,int x,int y){
            color(1,1,1,1);mc.getTextureManager().bindTexture(CU.id("textures/gui/void_chest.png"));
            drawTexturedModalRect(guiLeft,guiTop,0,0,xSize,ySize);
        }
        protected void drawGuiContainerForegroundLayer(int x,int y){
            fontRenderer.drawString(I18n.format("tile.cogwork_bridge_utilities.void_chest.name"),8,7,0xE1FCF9);
            fontRenderer.drawString(I18n.format("container.inventory"),8,78,0x404040);
        }
    }
    @SubscribeEvent public static void hover(RenderGameOverlayEvent.Post e){
        Minecraft mc=mc();
        if(e.getType()!=RenderGameOverlayEvent.ElementType.ALL || mc.currentScreen!=null || mc.gameSettings.hideGUI
                || mc.world==null || mc.player==null || mc.player.isSpectator())return;
        RayTraceResult hit=mc.objectMouseOver;
        if(hit==null || hit.typeOfHit!=RayTraceResult.Type.BLOCK)return;
        BlockPos p=hit.getBlockPos();
        TileEntity t=mc.world.getTileEntity(p);
        if(!(t instanceof Link.Node))return;
        Link link=((Link.Node)t).link();
        IBlockState state=mc.world.getBlockState(p);
        int slot=Link.hit(state,hit.hitVec.subtract(p.getX(),p.getY(),p.getZ()));
        int center=e.getResolution().getScaledWidth()/2;
        if(slot>=0){
            String label,action;
            if(slot==2){
                label=I18n.format(CU.ID+".logistics.owner");
                action=CU.ID+".logistics.void.click_to_"+(link.owner==null?"set":"remove")+"_owner";
            }else{
                label=I18n.format(CU.ID+".frequency."+slot);
                action=CU.ID+".frequency."+(link.slots[slot].isEmpty()?"set":"replace");
            }
            boolean editable=link.owner==null || link.owner.equals(mc.player.getUniqueID());
            int y=e.getResolution().getScaledHeight()-75-(editable?24:12);
            mc.ingameGUI.drawCenteredString(mc.fontRenderer,label,center,y,0xFBDC7D);
            if(editable)mc.ingameGUI.drawCenteredString(mc.fontRenderer,I18n.format(action),center,y+12,0xFFFFFF);
        }
        if(!(t instanceof Storage)||mc.player.inventory.armorInventory.get(3).getItem()!=AllItems.GOGGLES)return;
        Channels.Channel c=((Storage)t).channel();
        java.util.List<String> lines=new java.util.ArrayList<>();
        if(state.getBlock() instanceof Device.Tank){
            FluidStack fluid=c.tank.getFluid();
            lines.add((fluid==null?"":fluid.getLocalizedName()+" ")+c.tank.getFluidAmount()+" / "+c.tank.getCapacity()+" mB");
        }else if(!(state.getBlock() instanceof Device.Chest)){
            lines.add(I18n.format(CU.ID+".tooltip.void_battery.header"));
            lines.add(I18n.format(CU.ID+".tooltip.void_battery.energy")+": "+c.cell.getEnergyStored()+" / 32000 FE");
        }
        com.cogwork.cogworkbridge.client.CreateOverlayTooltip.draw(lines,e.getResolution(),center+16,
                e.getResolution().getScaledHeight()/2+16,ItemStack.EMPTY);
    }
    // Two scrolling vanilla portal layers, clipped to the recess in each housing.
    static void portal(EnumFacing face,double width,double depth){
        pushMatrix();translate(.5,.5,.5);
        if(face.getAxis().isHorizontal())rotate(-face.getHorizontalAngle(),0,1,0);
        else rotate(face==EnumFacing.UP?-90:90,1,0,0);
        translate(0,0,depth-.5);double r=width*.5;
        disableLighting();enableCull();enableBlend();
        for(int pass=0;pass<2;pass++){
            mc().getTextureManager().bindTexture(new ResourceLocation(pass==0?"textures/environment/end_sky.png":"textures/entity/end_portal.png"));
            blendFunc(SourceFactor.SRC_ALPHA,pass==0?DestFactor.ONE_MINUS_SRC_ALPHA:DestFactor.ONE);
            if(pass==0)color(.19f,.24f,.36f,1);else color(.31f,.94f,.88f,.86f);
            double offset=(Minecraft.getSystemTime()%60000L)/60000.0*(pass+1);
            BufferBuilder b=Tessellator.getInstance().getBuffer();b.begin(7,DefaultVertexFormats.POSITION_TEX);
            b.pos(-r,-r,0).tex(0,offset).endVertex();b.pos(r,-r,0).tex(width,offset).endVertex();
            b.pos(r,r,0).tex(width,offset+width).endVertex();b.pos(-r,r,0).tex(0,offset+width).endVertex();
            Tessellator.getInstance().draw();translate(0,0,.0001);
        }
        blendFunc(SourceFactor.SRC_ALPHA,DestFactor.ONE_MINUS_SRC_ALPHA);disableBlend();enableLighting();enableCull();color(1,1,1,1);
        mc().getTextureManager().bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);popMatrix();
    }
    @SubscribeEvent public static void outline(DrawBlockHighlightEvent event){
        RayTraceResult hit=event.getTarget();
        if(hit==null||hit.typeOfHit!=RayTraceResult.Type.BLOCK||mc().currentScreen!=null||mc().gameSettings.hideGUI)return;
        BlockPos p=hit.getBlockPos();
        if(!(mc().world.getTileEntity(p) instanceof Link.Node))return;
        IBlockState s=mc().world.getBlockState(p);
        int slot=Link.hit(s,hit.hitVec.subtract(p.getX(),p.getY(),p.getZ()));
        Vec3d cam=event.getPlayer().getPositionEyes(event.getPartialTicks()).subtract(0,event.getPlayer().getEyeHeight(),0);
        EnumFacing f=Link.panel(s);
        // Match Cogwork Bridge's creative motor: solid geometry, not driver-dependent GL lines.
        for(int i=0;i<3;i++){
            Vec3d v=Link.center(s,i).add(new Vec3d(p)).subtract(cam).add(new Vec3d(f.getDirectionVec()).scale(.035));
            double x=f.getXOffset()==0?.13:.001,y=f.getYOffset()==0?.13:.001,z=f.getZOffset()==0?.13:.001;
            AxisAlignedBB frame=new AxisAlignedBB(v.x-x,v.y-y,v.z-z,v.x+x,v.y+y,v.z+z);
            float shade=i==slot?1F:.65F;
            SuperGlueOutlineRenderer.renderFrame(frame,shade,shade,shade,1F,i==slot?1F/24F:1F/32F);
        }
        if(slot>=0)event.setCanceled(true);
    }
    static void panel(Link l,IBlockState s){
        EnumFacing f=Link.panel(s);
        for(int i=0;i<3;i++){
            ItemStack stack;
            if(i==2){if(l.owner==null)continue;stack=new ItemStack(Items.SKULL,1,3);NBTTagCompound tag=new NBTTagCompound();tag.setString("SkullOwner",l.name);stack.setTagCompound(tag);}
            else stack=l.slots[i];
            if(stack.isEmpty())continue;
            Vec3d v=Link.center(s,i).add(new Vec3d(f.getDirectionVec()).scale(.055));
            pushMatrix();translate(v.x,v.y,v.z);
            if(f.getAxis().isHorizontal())rotate(-f.getHorizontalAngle(),0,1,0);
            else{rotate(90,0,1,0);rotate(f==EnumFacing.UP?-90:90,1,0,0);}
            if(i==2)rotate(180,0,1,0);
            scale(.235,.235,.235);mc().getRenderItem().renderItem(stack,ItemCameraTransforms.TransformType.FIXED);popMatrix();
        }
    }
    static class Rotary<T extends KineticTileEntity> extends TileEntitySpecialRenderer<T>{
        public void render(T t,double x,double y,double z,float pt,int destroy,float alpha){
            IBlockState s=t.getContraptionRenderState()!=null?t.getContraptionRenderState():t.getWorld().getBlockState(t.getPos());
            if(!(s.getBlock() instanceof Gear))return;
            Gear g=(Gear)s.getBlock();pushMatrix();translate(x,y,z);
            float angle=RotatingModelRenderer.kineticAngle(t,pt);
            for(EnumFacing f:EnumFacing.VALUES)if(g.hasShaftTowards(t.getWorld(),t.getPos(),s,f)){
                IBlockState shaft=AllBlocks.CREATIVE_MOTOR_ROTOR.getDefaultState().withProperty(RenderPartBlock.FACING,f);
                RotatingModelRenderer.renderRotated(t.getWorld(),t.getPos(),shaft,f.getAxis(),(float)(angle*g.shaftPortModifier(t.getWorld(),t.getPos(),s,f)));
            }
            if(t instanceof Link.Node){portal(s.getValue(Gear.FACE),.375,.876);panel(((Link.Node)t).link(),s);}popMatrix();
        }
    }
    static class StorageRenderer extends TileEntitySpecialRenderer<Storage>{
        public void render(Storage t,double x,double y,double z,float pt,int destroy,float alpha){
            IBlockState s=t.getWorld().getBlockState(t.getPos());if(!(s.getBlock() instanceof Device))return;
            pushMatrix();translate(x,y,z);bindTexture(TextureMap.LOCATION_BLOCKS_TEXTURE);color(1,1,1,1);
            if(s.getBlock() instanceof Device.Tank){if(!s.getValue(Device.Tank.CLOSED)){
                for(EnumFacing f:EnumFacing.VALUES)portal(f,.75,f.getAxis()==EnumFacing.Axis.Y?.251:.124);
                fluid(t.channel());
            }}
            else{
                pushMatrix();translate(.5,0,.5);rotate(180-s.getValue(Gear.FRONT).getHorizontalAngle(),0,1,0);translate(-.5,0,-.5);
                boolean chest=s.getBlock() instanceof Device.Chest;
                if(chest){
                    float open=t.previous+pt*(t.lid-t.previous);
                    translate(0,.625,.9375);rotate(135*open,1,0,0);translate(0,-.625,-.9375);
                }else{
                    translate(.5,.375,-.125);rotate(180f*t.channel().cell.getEnergyStored()/32000,0,0,1);
                }
                mc().getBlockRendererDispatcher().getBlockModelRenderer().renderModelBrightnessColor(chest?lid:dial,1,1,1,1);
                popMatrix();
            }
            if(s.getBlock() instanceof Device.Chest&&t.lid>0)portal(EnumFacing.UP,.625,.626);
            panel(t.link,s);popMatrix();
        }
        void fluid(Channels.Channel c){
            FluidStack f=c.tank.getFluid();if(f==null||f.amount<=0)return;
            TextureAtlasSprite sprite=mc().getTextureMapBlocks().getAtlasSprite(f.getFluid().getStill(f).toString());
            int col=f.getFluid().getColor(f);double lo=.25,hi=lo+.5*f.amount/c.tank.getCapacity();
            if(f.getFluid().isGaseous(f)){lo=1-hi;hi=.75;}
            disableCull();enableBlend();blendFunc(SourceFactor.SRC_ALPHA,DestFactor.ONE_MINUS_SRC_ALPHA);
            color(((col>>16)&255)/255f,((col>>8)&255)/255f,(col&255)/255f,((col>>>24)&255)/255f);
            BufferBuilder b=Tessellator.getInstance().getBuffer();b.begin(7,DefaultVertexFormats.POSITION_TEX);
            int[][] faces={{0,1,3,2},{4,5,7,6},{0,1,5,4},{2,3,7,6},{0,2,6,4},{1,3,7,5}};
            for(int[] face:faces)for(int i=0;i<4;i++){
                int k=face[i];b.pos((k&1)==0?.125:.875,(k&2)==0?lo:hi,(k&4)==0?.125:.875).tex(i==0||i==3?sprite.getMinU():sprite.getMaxU(),i<2?sprite.getMaxV():sprite.getMinV()).endVertex();
            }
            Tessellator.getInstance().draw();color(1,1,1,1);disableBlend();enableCull();
        }
    }
}
