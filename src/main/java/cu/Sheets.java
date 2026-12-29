package cu;

import java.util.*;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.*;
import net.minecraft.client.renderer.texture.*;
import net.minecraft.util.*;
import net.minecraftforge.client.event.*;
import net.minecraftforge.client.model.BakedModelWrapper;
import net.minecraftforge.common.property.IExtendedBlockState;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import static com.cogwork.cogworkbridge.content.decoration.ConnectedTextureData.*;

@Mod.EventBusSubscriber(modid=CU.ID,value=Side.CLIENT)
public class Sheets extends BakedModelWrapper<IBakedModel> {
    Sheets(IBakedModel m){super(m);}
    @SubscribeEvent public static void stitch(TextureStitchEvent.Pre e){
        for(String n:new String[]{"void_casing","scaffold/void_steel_scaffold","scaffold/void_steel_scaffold_inside"})e.getMap().registerSprite(CU.id("block/"+n+"_connected"));
    }
    @SubscribeEvent public static void bake(ModelBakeEvent e){
        for(ModelResourceLocation k:new ArrayList<>(e.getModelRegistry().getKeys())){
            if(!k.getNamespace().equals(CU.ID)||k.getVariant().equals("inventory"))continue;
            if(Arrays.asList("void_casing","void_steel_scaffolding","lshaped_gearbox").contains(k.getPath()))e.getModelRegistry().putObject(k,new Sheets(e.getModelRegistry().getObject(k)));
        }
    }
    public List<BakedQuad> getQuads(IBlockState state,EnumFacing side,long seed){
        List<BakedQuad> src=originalModel.getQuads(state,side,seed);
        if(!(state instanceof IExtendedBlockState)||src.isEmpty())return src;
        Long mask=((IExtendedBlockState)state).getValue(CONTEXT);if(mask==null)return src;
        List<BakedQuad> out=new ArrayList<>(src.size());
        for(BakedQuad q:src){
            TextureAtlasSprite old=q.getSprite();String name=old.getIconName();boolean horizontal=name.contains("/void_steel_scaffold");
            if(!horizontal&&!name.endsWith(":block/void_casing")&&!name.equals("create:block/andesite_casing")){out.add(q);continue;}
            TextureAtlasSprite sprite=Minecraft.getMinecraft().getTextureMapBlocks().getAtlasSprite(name+"_connected");
            int bits=(int)(mask>>>(8*q.getFace().getIndex()))&255;
            int size=horizontal?2:8,idx=horizontal?((bits&8)>0?1:0)+((bits&4)>0?2:0):index(bits);
            int[] data=q.getVertexData().clone();
            for(int i=0;i<4;i++){
                int at=i*data.length/4+4;
                double x=old.getUnInterpolatedU(Float.intBitsToFloat(data[at])),y=old.getUnInterpolatedV(Float.intBitsToFloat(data[at+1]));
                data[at]=Float.floatToRawIntBits(sprite.getInterpolatedU((16*(idx%size)+x)/size));
                data[at+1]=Float.floatToRawIntBits(sprite.getInterpolatedV((16*(idx/size)+y)/size));
            }
            out.add(new BakedQuad(data,q.getTintIndex(),q.getFace(),sprite,q.shouldApplyDiffuseLighting(),q.getFormat()));
        }
        return out;
    }
    // Omnidirectional atlas layout adapted from Cogwork Bridge (MIT; LICENSE).
    static int index(int bits){
        boolean u=(bits&UP)!=0,d=(bits&DOWN)!=0,l=(bits&LEFT)!=0,r=(bits&RIGHT)!=0;
        boolean tl=(bits&TOP_LEFT)!=0,tr=(bits&TOP_RIGHT)!=0,bl=(bits&BOTTOM_LEFT)!=0,br=(bits&BOTTOM_RIGHT)!=0;
        int x = (u ? 1 : 0) + (d ? 2 : 0), y = (l ? 1 : 0) + (r ? 2 : 0);
        int borders = (u ? 0 : 1) + (d ? 0 : 1) + (l ? 0 : 1) + (r ? 0 : 1);
        if (borders == 0) {
            x += (tr ? 1 : 0) + (tl ? 2 : 0);
            y += (br ? 2 : 0) + (bl ? 1 : 0);
        } else if (borders == 1) {
            if (!r && (tl || bl)) { y = 4; x = -1 + (bl ? 1 : 0) + (tl ? 2 : 0); }
            if (!l && (tr || br)) { y = 5; x = -1 + (br ? 1 : 0) + (tr ? 2 : 0); }
            if (!d && (tl || tr)) { y = 6; x = -1 + (tl ? 1 : 0) + (tr ? 2 : 0); }
            if (!u && (bl || br)) { y = 7; x = -1 + (bl ? 1 : 0) + (br ? 2 : 0); }
        } else if (borders == 2 && (u && l && tl || d && l && bl || u && r && tr || d && r && br)) x += 3;
        return x + 8 * y;
    }
}
