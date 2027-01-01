package com.example.examplemod.client;

import com.example.examplemod.disorder.*;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.model.VillagerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.layers.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.EntityRenderersEvent;
import static com.example.examplemod.client.WarformModel.*;
import static com.example.examplemod.disorder.Rift.Kind.*;
import static java.lang.Math.*;

final class DisorderRenderers {
    static void register(EntityRenderersEvent.RegisterRenderers event){
        event.registerEntityRenderer(DisorderCombat.SENTINEL.get(),Armor::new);
        event.registerEntityRenderer(DisorderCombat.FLAME.get(),Armor::new);
        event.registerEntityRenderer(DisorderCombat.ECHO.get(),Armor::new);
        event.registerEntityRenderer(DisorderCombat.RIFT.get(),Spell::new);
        event.registerEntityRenderer(InvertedMerchant.TYPE.get(),Merchant::new);
    }
    private static final class Merchant extends MobRenderer<InvertedMerchant,VillagerModel<InvertedMerchant>> {
        private static final ResourceLocation BASE=ResourceLocation.fromNamespaceAndPath("minecraft","textures/entity/villager/villager.png");
        Merchant(EntityRendererProvider.Context c){
            super(c,new VillagerModel<>(c.bakeLayer(ModelLayers.VILLAGER)),.5f);
            addLayer(new VillagerProfessionLayer<>(this,c.getResourceManager(),"villager"));
            addLayer(new CrossedArmsItemLayer<>(this,c.getItemInHandRenderer()));
        }
        @Override public ResourceLocation getTextureLocation(InvertedMerchant merchant){return BASE;}
        @Override protected void scale(InvertedMerchant e,PoseStack pose,float partial){pose.scale(.9375f,.9375f,.9375f);}
        @Override protected void setupRotations(InvertedMerchant trader,PoseStack pose,float age,float yaw,float partial){
            super.setupRotations(trader,pose,age,yaw,partial);
            if(!isEntityUpsideDown(trader)){
                pose.translate(0,trader.getBbHeight()+.05F,0);
                pose.mulPose(com.mojang.math.Axis.ZP.rotationDegrees(180));
            }
        }
    }
    private static final int AQUA=0x58efd8,GOLD=0xffbc50,ICE=0xcaefff,EMBER=0xff5235,VIOLET=0xb68bff;
    private static final class Armor extends EntityRenderer<Warform> {
        Armor(EntityRendererProvider.Context c){super(c);shadowRadius=.57f;}
        @Override public ResourceLocation getTextureLocation(Warform m){return RiftMesh.TEXTURE;}
        @Override public void render(Warform mob,float yaw,float partial,PoseStack stack,MultiBufferSource source,int light){
            super.render(mob,yaw,partial,stack,source,light);
            boolean echo=mob.echo();
            int ambient=LightTexture.pack(max(mob.fire()||echo?14:10,LightTexture.block(light)),LightTexture.sky(light));
            RiftMesh m=new RiftMesh(stack,source,ambient,mob.hurtTime>0,echo?.68f:1f);
            m.push();
            m.turn(-Mth.rotLerp(partial,mob.yBodyRotO,mob.yBodyRot));
            new WarformModel(m,mob.fire(),echo,mob.tickCount).body(mob,partial);
            m.pop();
        }
    }
    static void bell(RiftMesh m,double scale,int t){
        m.push();m.scale(scale);m.turn(t*2);
        m.band(.16,1.94,.083,24,GOLD,1);
        m.band(.38,1.8,.051,24,0xfff19c,.95);
        m.band(2.58,1.5,.057,20,GOLD,.91);
        m.band(3.26,.83,.092,16,GOLD,1);
        m.band(3.5,.46,.08,10,0xffeda9,.94);
        for(int i=0;i<12;i++){
            m.at(0,1.46,1.67);m.pitch(-6);
            m.glow(GOLD,0,0,0,.059,2.27,.07,.68);
            m.glow(0xffd178,0,0,-.024,.844,2.22,.031,.115);
            m.roll(45);
            m.glow(0xffe5a2,0,0,.082,.155,.155,.061,.95);m.pop();
            m.at(0,2.916,1.169);m.pitch(-44);
            m.glow(GOLD,0,0,0,.059,.91,.056,.74);
            m.glow(0xffd178,0,0,-.029,.623,.893,.038,.135);m.pop();
            m.turn(30);
        }
        m.pop();
    }
    static void spikes(RiftMesh m,double y,double radius,int t,int tint){
        m.push();m.turn(t*21);
        for(int i=0;i<10;i++){
            m.at(0,y+.18*sin(i*PI/5),radius*.76);m.turn(43);
            m.block(1,0x9770a8,0,0,0,.23,.19,.68);
            m.glow(tint,0,.073,.132,.14,.07,.7,1);
            m.glow(0xfedfa1,0,0,.48,.092,.095,.29,.97);
            m.pop();m.turn(36);
        }
        m.band(y-.28,radius*.7,.044,24,tint,.67);
        m.pop();
    }
    static void arc(RiftMesh m,Vec3 a,Vec3 b,int seed,double width,int color,double opacity){
        Vec3 d=b.subtract(a),prior=a;
        int steps=max(3,min(26,(int)(d.length()*2.3)));
        for(int i=1;i<=steps;i++){
            double u=(double)i/steps,spread=min(.57,d.length()*.127)*sin(PI*u);
            var end=a.add(d.scale(u)).add(sin(i*29+seed)*spread,sin(i*7+seed)*spread*.36,cos(i*5+seed)*spread);
            Vec3 line=end.subtract(prior);
            m.at(prior.x,prior.y,prior.z);m.face(line);
            m.glow(color,0,0,line.length()/2,width*2.52,width*2.52,line.length()+width,opacity*.39);
            m.glow(0xf2fcff,0,0,line.length()/2,width,width,line.length()+width,opacity);
            m.pop();prior=end;
        }
    }
    private static void lightning(RiftMesh m,Rift r,double t){
        int tick=(int)t;
        double u=t-(r.life-7),height=max(1,r.to.y-r.from.y);
        m.push();m.turn(2*t);
        m.band(.035,2.15,.074,24,VIOLET,.96);
        m.band(.067,max(.13,-2.15*u/(r.life-7)),.047,18,ICE,.91);
        for(int i=0;i<6;i++){
            m.glow(AQUA,0,.07,1.79,.099,.088,.49,.87);
            m.glow(ICE,0,.19,1.92,.063,.32,.075,.71);
            m.turn(60);
        }
        m.pop();
        if(u<0){
            m.glow(0xa39dfc,0,height*.5,0,.042,height,.042,.42);
            for(int k=0;k<5;k++){
                double h=(1-(t*1.2+3*k)%15/15)*height;
                m.glow(0xeafaff,sin(k*4)*.28,h,cos(k*4)*.28,.081,.29,.081,.87);
            }
        }else{
            double fade=1-u/7;
            int seed=r.getId()+tick/2;
            arc(m,Vec3.ZERO,new Vec3(0,height,0),seed,.164,VIOLET,fade);
            for(int k=0;k<4;k++){
                double angle=k*PI*.5+seed;
                var end=new Vec3(cos(angle)*2,.055,sin(angle)*2);
                arc(m,new Vec3(0,min(height,2.8+k),0),end,seed+k,.072,AQUA,fade);
            }
            m.band(.12,1+u*.34,.126,16,ICE,fade);
            m.glow(0x8ba4ff,0,1,0,1.2,2,1.2,.46*fade);
        }
    }
    private static final class Spell extends EntityRenderer<Rift> {
        Spell(EntityRendererProvider.Context c){super(c);}
        @Override public ResourceLocation getTextureLocation(Rift m){return RiftMesh.TEXTURE;}
        @Override public void render(Rift r,float yaw,float partial,PoseStack stack,MultiBufferSource source,int light){
            if(r.kind==null||r.life<=0)return;
            double t=r.tickCount+partial;
            var m=new RiftMesh(stack,source,LightTexture.FULL_BRIGHT,false,(float)min(1,max(0,r.life-t+1)));
            var position=r.path(t);
            if((r.kind==BELL||r.kind==SPIN)&&r.owner()!=null)position=r.owner().getPosition(partial);
            Vec3 offset=position.subtract(r.getPosition(partial));
            m.at(offset.x,offset.y,offset.z);
            var dir=r.to.subtract(r.from);
            var model=new WarformModel(m,false,false,r.tickCount);
            switch(r.kind){
                case BOLT -> lightning(m,r,t);
                case WAKE -> {
                    m.turn(toDegrees(atan2(dir.x,dir.z)));
                    double u=t/r.life;
                    for(int s:new int[]{-1,1}){
                        for(int i=0;i<3;i++){
                            m.glow(i==0?ICE:AQUA,s*(.42+i*.15+u*.46),.14+i*.41+u*.16,-.43,
                                    .051,.083,1.63-i*.26,.8*(1-u));
                        }
                    }
                    if(r.owner() instanceof Warform boss&&boss.storm())
                        arc(m,new Vec3(-.83,.14,0),new Vec3(.84,1.42,-.8),r.getId(),.062,VIOLET,1-u);
                }
                case HELM -> {
                    trail(m,r,t,position,AQUA);
                    m.turn(23*t);m.roll(16*sin(t*.57));model.piece(0);
                    m.band(.02,.714,.063,11,AQUA,.8);
                }
                case BOOT -> {
                    double u=t-r.life+5;
                    m.turn(t*1.6);m.band(.067,2.9,.071,24,u>=0?ICE:EMBER,.93);
                    m.band(.118,.53+2.3*mix(t,0,r.life-5),.042,20,AQUA,.84);
                    m.at(0,.977+5.78*(1-mix(u,-8,0)),0);
                    m.scale(2.66*mix(t,0,6)*(1-.85*mix(u,2,5)));model.boot();m.pop();
                    if(u>=0)m.band(.29,1.7+u*.42,.183,18,ICE,1-u/6);
                }
                case BELL -> bell(m,.69,r.tickCount);
                case SPIN -> spikes(m,.86,1.32,r.tickCount,VIOLET);
                case CINDER,GLASS,CURSE -> {
                    int outer=r.kind==CURSE?EMBER:r.kind==GLASS?VIOLET:GOLD;
                    int inside=r.kind==GLASS?ICE:0xfff8b8;
                    trail(m,r,t,position,outer);
                    m.face(dir);m.roll(13*t);
                    m.scale((r.kind==CURSE?1.6:1)*(.45+.55*mix(t,0,9)));
                    m.glow(inside,0,0,0,.318,.318,.538,1);
                    m.glow(outer,0,0,0,.477,.477,.416,.63);
                    for(int i=0;i<4;i++){
                        m.glow(outer,0,.21,-.102,.115,.124,.61,1);m.roll(90);
                    }
                    if(t<9)m.glow(inside,0,0,.85,.046,.046,1.29,.58);
                }
                case WARNING -> {
                    m.face(dir);
                    for(double k=.41;k<dir.length();k+=.62){
                        m.glow(EMBER,0,0,k,.228,.061,.46,.75);
                        for(int sign:new int[]{-1,1})m.glow(GOLD,sign*.93,0,k,.087,.052,.5,.85);
                    }
                }
                case JET,RETURN -> beam(m,r.kind==JET,dir,t/r.life,r.tickCount);
                case CUT -> {
                    m.turn(toDegrees(atan2(dir.x,dir.z)));
                    m.roll(18);int color=r.owner() instanceof Warform w&&w.fire()?EMBER:AQUA;
                    double u=t/r.life;
                    m.turn(-97+115*u);
                    for(int i=0;i<16;i++){
                        m.glow(color,0,0,3.92,.56,.109,.67,(1-u)*(.18+.051*i));
                        m.glow(ICE,0,0,4.24,.547,.078,.077,1-u*.94);m.turn(7);
                    }
                }
                default -> {
                    int i=r.kind.index();
                    double charge=19+4*i;
                    if(t>=9&&t<charge){
                        m.push();m.turn(180+90*i);
                        for(int k=0;k<10;k++)m.glow(GOLD,0,-.709,.8*k,.19,.055,.595,.57);
                        m.pop();
                    }
                    if(t>=charge&&t<charge+10)trail(m,r,t,position,AQUA);
                    m.turn(180+90*i+360*mix(t,0,10));m.scale(1.12-.27*mix(t,charge+9,42));
                    model.piece(i);
                }
            }
            m.pop();
        }

        private void trail(RiftMesh m,Rift r,double t,Vec3 position,int color){
            for(int i=1;i<=4&&i<t;i++){
                var p=r.path(t-i*.61).subtract(position);
                if(p.lengthSqr()<.006)continue;
                double w=(5-i)*(r.kind.barrage()?.053:.109);
                m.glow(color,p.x,p.y,p.z,w,w,w,.66-.119*i);
            }
        }
        private void beam(RiftMesh m,boolean jet,Vec3 dir,double u,int tick){
            m.face(dir);
            double length=dir.length(),w=jet?.142:.078;
            int color=jet?0xff7742:VIOLET;
            m.glow(jet?0xffefad:ICE,0,0,length*.5,w,w,length,.87*(1-u*.73));
            for(double z=.31;z<length;z+=.389){
                double angle=z*1.6+tick*.54;
                m.at(cos(angle)*w,sin(angle)*w,z);m.roll(toDegrees(angle));
                m.glow(color,0,0,0,w*1.56,w*1.56,.473,.94-u*.66);
                if(jet){
                    m.veil(7+((int)(z*2)+tick)%4,z%1.7<.91?VIOLET:EMBER,.61,.62,1-u*.49);
                    m.glow(0xffbd66,w*2,.21,0,.058,.095,.09,.91-u*.77);
                }
                m.pop();
            }
            m.roll(u*160);m.glow(color,0,0,length,.37,.37,.337,1-u*.55);
        }
    }
}
