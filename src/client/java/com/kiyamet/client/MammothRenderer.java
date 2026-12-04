package com.kiyamet.client;

import com.kiyamet.sea.Mammoth;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import software.bernie.geckolib.constant.dataticket.DataTicket;
import software.bernie.geckolib.renderer.base.BoneSnapshots;
import software.bernie.geckolib.renderer.base.GeoRenderState;
import software.bernie.geckolib.renderer.base.RenderPassInfo;

/** 2.4: the mammoth shows its saddle and its packs only when it has them */
public class MammothRenderer<R extends LivingEntityRenderState & GeoRenderState> extends SimpleGeoRenderer<Mammoth, R> {
    static final DataTicket<Boolean> SADDLE = DataTicket.create("kiyamet_saddle", Boolean.class), CHEST = DataTicket.create("kiyamet_chest", Boolean.class);

    public MammothRenderer(EntityRendererProvider.Context ctx) { super(ctx, "mammoth", 1.0f); this.shadowRadius = 1.6f; }

    @Override
    public void extractRenderState(Mammoth e, R state, float partial) {
        super.extractRenderState(e, state, partial);
        state.addGeckolibData(SADDLE, e.isSaddled());
        state.addGeckolibData(CHEST, e.hasChest());
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<R> pass, BoneSnapshots bones) {
        super.adjustModelBonesForRender(pass, bones);
        boolean s = pass.renderState().getOrDefaultGeckolibData(SADDLE, false), c = pass.renderState().getOrDefaultGeckolibData(CHEST, false);
        bones.ifPresent("saddle", b -> b.skipRender(!s));
        bones.ifPresent("packs", b -> b.skipRender(!c));
    }
}
