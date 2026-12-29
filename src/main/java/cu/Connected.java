package cu;

import com.cogwork.cogworkbridge.registry.AllBlocks;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.*;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.common.property.*;
import static com.cogwork.cogworkbridge.content.decoration.ConnectedTextureData.*;
import static net.minecraft.util.EnumFacing.*;

class Connected extends Block {
    Connected(){super(Material.IRON);}
    protected BlockStateContainer createBlockState(){return states(this);}
    static BlockStateContainer states(Block b,IProperty<?>... props){return new ExtendedBlockState(b,props,new IUnlistedProperty[]{CONTEXT});}
    public IBlockState getExtendedState(IBlockState s,IBlockAccess w,BlockPos p){return capture(s,w,p);}
    static boolean matches(IBlockAccess w,BlockPos p,IBlockState s,EnumFacing face){
        IBlockState other=w.getBlockState(p);Block b=other.getBlock();
        if(s.getBlock() instanceof Gear.Elbow){
            if(b==AllBlocks.ANDESITE_CASING)return true;
            if(!(b instanceof Gear.Elbow)||((Gear)b).hasShaftTowards(null,p,other,face))return false;
        }else if(s.getBlock()!=b)return false;
        return w.getBlockState(p.offset(face)).getBlock()!=b;
    }
    static IBlockState capture(IBlockState s,IBlockAccess w,BlockPos p){
        long context=0;
        for(EnumFacing face:VALUES){
            EnumFacing up=face.getAxis().isHorizontal()?EnumFacing.UP:face==EnumFacing.DOWN?SOUTH:NORTH;
            EnumFacing right=face.getAxis().isHorizontal()?face.rotateYCCW():EAST;
            BlockPos u=p.offset(up),d=p.offset(up.getOpposite()),l=p.offset(right.getOpposite()),r=p.offset(right);
            int bits=(matches(w,u,s,face)?1:0)|(matches(w,d,s,face)?2:0)|(matches(w,l,s,face)?4:0)|(matches(w,r,s,face)?8:0);
            if((bits&5)==5&&matches(w,l.offset(up),s,face))bits|=TOP_LEFT;
            if((bits&9)==9&&matches(w,r.offset(up),s,face))bits|=TOP_RIGHT;
            if((bits&6)==6&&matches(w,l.offset(up.getOpposite()),s,face))bits|=BOTTOM_LEFT;
            if((bits&10)==10&&matches(w,r.offset(up.getOpposite()),s,face))bits|=BOTTOM_RIGHT;
            context|=(long)bits<<(8*face.getIndex());
        }
        return ((IExtendedBlockState)s).withProperty(CONTEXT,context);
    }
}
