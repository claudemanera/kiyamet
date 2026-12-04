package com.kiyamet.client;

import com.kiyamet.Kiyamet;
import com.kiyamet.vehicle.PaintPalette;
import com.kiyamet.vehicle.VehicleEntity;
import com.kiyamet.vehicle.VehicleKind;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.constant.dataticket.DataTicket;
import software.bernie.geckolib.renderer.base.GeoRenderState;
import software.bernie.geckolib.renderer.base.RenderPassInfo;
import software.bernie.geckolib.renderer.layer.builtin.TextureLayerGeoLayer;

/**
 * 2.3: vehicles with paint. When a car has been repainted, its paint mask (only the painted panels, in white)
 * is drawn over the factory paint, tinted with the new colour - glass, tyres, lights and trim keep their colours.
 */
public class VehicleRenderer<R extends LivingEntityRenderState & GeoRenderState> extends SimpleGeoRenderer<VehicleEntity, R> {
    static final DataTicket<Integer> PAINT = DataTicket.create("kiyamet_paint", Integer.class);

    public VehicleRenderer(EntityRendererProvider.Context ctx, VehicleKind kind) {
        super(ctx, kind.id, kind.scale);
        if (kind.paintable()) withRenderLayer(r -> new PaintLayer<>(r, Kiyamet.id("textures/entity/" + kind.id + "_paint.png")));
    }

    @Override
    public void extractRenderState(VehicleEntity e, R state, float partial) {
        super.extractRenderState(e, state, partial);
        state.addGeckolibData(PAINT, e.paint());
    }

    static class PaintLayer<R extends GeoRenderState> extends TextureLayerGeoLayer<VehicleEntity, Void, R> {
        PaintLayer(software.bernie.geckolib.renderer.base.GeoRenderer<VehicleEntity, Void, R> r, Identifier mask) { super(r, mask); }

        @Override
        public void submitRenderTask(RenderPassInfo<R> pass, SubmitNodeCollector collector) {
            int p = pass.renderState().getOrDefaultGeckolibData(PAINT, 0);
            if (p <= 0 || p >= PaintPalette.COLORS.length) return;
            Integer old = pass.renderState().getOrDefaultGeckolibData(DataTickets.RENDER_COLOR, -1);
            pass.renderState().addGeckolibData(DataTickets.RENDER_COLOR, 0xFF000000 | PaintPalette.COLORS[p].rgb());
            super.submitRenderTask(pass, collector);
            pass.renderState().addGeckolibData(DataTickets.RENDER_COLOR, old);
        }
    }
}
