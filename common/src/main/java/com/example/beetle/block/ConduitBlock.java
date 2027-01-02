package com.example.beetle.block;

import com.example.beetle.power.Wire;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

/** Tường luồn dây âm: dẫn điện như dây, có thể nguỵ trang giống bất kỳ khối đặc nào. */
public class ConduitBlock extends BeetleBlock implements Wire {
    public ConduitBlock(Properties props) { super(props, ConduitBlockEntity::new); }

    /** LOOK = 1: đang nguỵ trang, để renderer vẽ khối được chọn. */
    @Override
    public RenderShape getRenderShape(BlockState state) {
        return state.getValue(LOOK) == 1 ? RenderShape.INVISIBLE : RenderShape.MODEL;
    }
}
