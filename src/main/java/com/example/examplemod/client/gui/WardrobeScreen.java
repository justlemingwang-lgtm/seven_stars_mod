package com.example.examplemod.client.gui;

import com.example.examplemod.disorder.WardrobeMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import static com.example.examplemod.disorder.WardrobeMenu.*;

public final class WardrobeScreen extends AbstractContainerScreen<WardrobeMenu> {
    public WardrobeScreen(WardrobeMenu menu,Inventory inventory,Component title){
        super(menu,inventory,title);imageWidth=254;imageHeight=220;
    }
    private int hit(int mx,int my){
        for(int i=0;i<SETS;i++){
            int u=mx-leftPos-x(i)-94,v=my-topPos-y(i)+1;
            if(u>=0&&u<18&&v>=0&&v<18)return i;
        }
        return -1;
    }
    @Override public boolean mouseClicked(double mx,double my,int button){
        int choice=hit((int)mx,(int)my);
        if(button==0&&choice>=0&&menu.getCarried().isEmpty()){
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId,choice);
            return true;
        }
        return super.mouseClicked(mx,my,button);
    }
    private void arrow(GuiGraphics g,int x,int y,int sign,int color){
        g.fill(x-5,y,x+6,y+2,color);
        for(int i=1;i<4;i++)g.fill(x+(5-i)*sign-1,y-sign*i,x+(5-i)*sign+1,y+2-sign*i,color);
    }
    @Override protected void renderBg(GuiGraphics g,float delta,int mouseX,int mouseY){
        g.pose().pushPose();g.pose().translate(leftPos,topPos,0);
        g.fill(0,0,imageWidth,imageHeight,0xff171723);
        g.fill(2,2,imageWidth-2,imageHeight-2,0xffb58558);
        g.fillGradient(3,3,imageWidth-3,imageHeight-3,0xff374754,0xff242539);
        g.fill(5,5,249,17,0xff192633);
        g.fill(126,20,128,118,0xff172232);
        g.fill(7,120,247,121,0xff896848);
        for(int u:new int[]{2,248})for(int v:new int[]{2,214}){
            g.fill(u,v,u+4,v+4,0xfff5d390);g.fill(u+1,v+1,u+3,v+3,0xff896853);
        }
        int over=hit(mouseX,mouseY);
        for(int i=0;i<SETS;i++){
            int l=x(i),t=y(i);
            boolean hover=over==i;
            g.fill(l-1,t-1,l+91,t+17,hover?0xff417475:0xff253141);
            g.drawCenteredString(font,(i<9?"0":"")+(i+1),l+8,t+4,0xffe7c28d);
            int u=l+94;
            g.fill(u,t-1,u+18,t+17,hover?0xffe7d5a4:0xff618884);
            g.fill(u+1,t,u+17,t+16,hover?0xff468681:0xff294b54);
            arrow(g,u+9,t+5,1,0xffbcfff0);arrow(g,u+9,t+9,-1,0xffffd290);
        }
        for(var slot:menu.slots){
            int x=slot.x,y=slot.y;
            g.fill(x-1,y-1,x+17,y+17,0xff576270);
            g.fill(x-1,y-1,x+16,y+16,0xff101925);
            g.fill(x,y,x+16,y+16,0xff374354);
        }
        g.pose().popPose();
    }
    @Override protected void renderLabels(GuiGraphics g,int mx,int my){
        g.drawCenteredString(font,title,127,7,0xfff4cf95);
        g.drawString(font,Component.translatable("screen.sevenstars.worn"),7,125,0xffe6c089);
        g.drawString(font,playerInventoryTitle,59,125,0xffb4dedc);
    }
    @Override public void render(GuiGraphics g,int mx,int my,float dt){
        renderBackground(g);super.render(g,mx,my,dt);renderTooltip(g,mx,my);
        int over=hit(mx,my);
        if(over>=0)g.renderTooltip(font,Component.translatable("screen.sevenstars.exchange",over+1),mx,my);
    }
}
