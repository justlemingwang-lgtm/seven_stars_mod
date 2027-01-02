package com.example.examplemod.client.gui;

import com.example.examplemod.client.gui.CodexLibrary.Article;
import com.example.examplemod.client.gui.CodexLibrary.Hit;
import com.example.examplemod.client.gui.CodexPages.Diagram;
import com.example.examplemod.client.gui.CodexPages.Page;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.util.FormattedCharSequence;
import org.lwjgl.glfw.GLFW;

import java.util.*;

public class SevenStarsCodexScreen extends Screen {
    private static final int INK=0x39291e, FAINT=0x755638, TEAL=0x145952, PAPER=0xfff4e6c5,
            RULE=0xffc7ab77, FOIL=0xffefcb75, RUBY=0x8a372b;
    private record Mark(int group,String id,int page,int scroll,String query) {}
    private record Target(int x,int y,int w,int h,Runnable click) {
        boolean has(double u,double v){return u>=x&&u<x+w&&v>=y&&v<y+h;}
    }
    private final List<Target> targets=new ArrayList<>();
    private record TextRow(int y,FormattedCharSequence line) {}
    private final List<TextRow> textRows=new ArrayList<>();
    private final List<Integer> starts=new ArrayList<>();
    private final Map<Integer,List<Article>> references=new HashMap<>();
    private final Map<String,Integer> shortcuts=new LinkedHashMap<>();
    private final Deque<Mark> history=new ArrayDeque<>();
    private CodexLibrary library;
    private CodexPages flow;
    private List<Hit> rows=List.of();
    private List<Page> pages=List.of();
    private Article current;
    private EditBox search;
    private int left,top,right,bottom,split,bodyX,bodyWidth,bodyTop,listY;
    private int rowHeight;
    private boolean compact;
    private float scaleX,scaleY;
    private int group=-1,page,scroll,mx,my;
    private boolean restoring;
    private Component tooltip;
    private ItemStack stackTip;
    private static final String[] CATEGORIES={"方块物品","生物","群系","多方块","维度","法术","结构"};

    public SevenStarsCodexScreen(){super(Component.translatable("screen.sevenstars.codex"));}
    @Override protected void init(){
        Mark saved=mark();
        // Lay out a half-screen book in local coordinates. Keep glyphs on whole physical pixels
        // whenever the display has room, independently of the player's GUI scale.
        var window=minecraft.getWindow();
        double px=window.getWidth()*.5, py=window.getHeight()*.5;
        double fit=Math.min(px/320,py/180);
        double pixels=Math.max(2,Math.floor(Math.min(px/420,py/234)));
        if(pixels>fit)pixels=fit<1?fit:Math.floor(fit);
        if(pixels<=0)pixels=1;
        right=Math.max(320,(int)Math.round(px/pixels));
        bottom=Math.max(180,(int)Math.round(py/pixels));
        compact=bottom<225;
        rowHeight=compact?18:22;
        scaleX=width*.5f/right;scaleY=height*.5f/bottom;
        split=Mth.clamp(right/3,108,184);
        bodyX=split+12;bodyWidth=right-14-bodyX;
        search=addRenderableWidget(new EditBox(font,left+17,0,split-left-39,12,Component.literal("检索秘典")));
        search.setBordered(false);
        search.setMaxLength(60);search.setTextColor(INK);
        search.setResponder(q->{
            if(restoring)return;
            scroll=0;
            filter();
            if(!rows.isEmpty())choose(rows.get(0));
            else {current=null;pages=List.of();}
        });
        rebuild(saved);
    }
    public void refreshUnlocks(){if(search!=null)rebuild(mark());}
    private void rebuild(Mark saved){
        if(minecraft.level==null)return;
        library=new CodexLibrary(minecraft.level);
        restore(saved);
    }
    private Mark mark(){
        return new Mark(group,current==null?"":current.id(),page,scroll,search==null?"":search.getValue());
    }
    private void remember(){
        if(history.size()>=64)history.removeLast();
        history.push(mark());
    }
    private void restore(Mark state){
        group=state.group;
        search.visible=group>=0;
        restoring=true;search.setValue(state.query);restoring=false;
        setFocused(null);search.setFocused(false);
        targets.clear();textRows.clear();current=null;pages=List.of();page=0;
        if(group<0)return;
        bodyTop=compact?(group>=5?45:26):(group>=5?55:33);
        search.setY(bodyTop+6);
        listY=bodyTop+(compact?20:24);
        flow=new CodexPages(font,minecraft.level,bodyWidth,bottom-bodyTop-(compact?59:78),library);
        filter();
        Article a=library.articles.get(state.id);
        if(a!=null)open(a,state.page);
        else if(!rows.isEmpty())choose(rows.get(0));
        scroll=Mth.clamp(state.scroll,0,maxScroll());
        if(state.query.isEmpty()&&a!=null)reveal();
    }
    private void filter(){rows=library.results(group,search.getValue());}
    private void enter(int index){
        if(index==group&&search.getValue().isBlank())return;
        remember();restore(new Mark(index,"",0,0,""));
    }
    private void back(){
        if(!history.isEmpty())restore(history.pop());
        else if(group>=0)restore(new Mark(-1,"",0,0,""));
        else onClose();
    }
    private void open(Article article,int number){
        current=article;pages=flow.build(article);
        page=Mth.clamp(number,0,pages.size()-1);
        shortcuts.clear();starts.clear();references.clear();
        for(int i=0;i<pages.size();i++){
            if(pages.get(i).continuation())continue;
            starts.add(i);
            if(i==0)continue;
            String leaf=article.leaves().get(pages.get(i).part());
            if(leaf.startsWith("skill:")||leaf.endsWith("|招式"))shortcuts.putIfAbsent("招式",i);
            else if(leaf.startsWith("craft:")||leaf.startsWith("write:"))shortcuts.putIfAbsent("配方",i);
            else if(leaf.startsWith("layer:"))shortcuts.putIfAbsent("图示",i);
            else if(leaf.endsWith("|器具"))shortcuts.putIfAbsent("器具",i);
        }
        targets.clear();textRows.clear();
    }
    private void jump(int to){
        if(to==page)return;
        remember();
        turn(to-page);
    }
    private void choose(Hit h){
        open(h.article(),0);
        for(int i=0;i<pages.size();i++)if(pages.get(i).part()==h.part()){page=i;break;}
    }
    private void follow(String id){
        var entry=library.articles.get(id);
        if(entry==null||current==entry)return;
        remember();restore(new Mark(entry.group(),id,0,0,""));
    }
    private int capacity(){return Math.max(1,(bottom-(compact?23:27)-listY)/rowHeight);}
    private int maxScroll(){return Math.max(0,rows.size()-capacity());}
    private void reveal(){
        for(int i=0;i<rows.size();i++)if(rows.get(i).article()==current){
            scroll=Mth.clamp(scroll,Math.max(0,i-capacity()+1),i);break;
        }
    }
    private void turn(int delta){
        if(pages.isEmpty())return;
        page=Mth.clamp(page+delta,0,pages.size()-1);
        targets.clear();textRows.clear();
    }
    private boolean hit(int x,int y,int w,int h,Runnable action){
        var t=new Target(x,y,w,h,action);
        targets.add(t);return t.has(mx,my);
    }
    private String fit(String text,int w){
        return font.width(text)<=w?text:font.plainSubstrByWidth(text,Math.max(0,w-font.width("…")))+"…";
    }
    private void label(GuiGraphics g,String s,int x,int y,int color){
        g.drawString(font,s,x,y,color,false);
    }
    private void center(GuiGraphics g,String s,int x,int y,int w,int color){
        String clipped=fit(s,w);
        label(g,clipped,x-font.width(clipped)/2,y,color);
    }
    private void rule(GuiGraphics g,int x,int y,int end){
        g.fill(x,y,end,y+1,RULE);g.fill(x,y+1,end,y+2,0xfffdf2d8);
    }
    private void gem(GuiGraphics g,int x,int y,int color){
        g.fill(x-1,y-3,x+1,y+3,color);
        g.fill(x-3,y-1,x+3,y+1,color);
        g.fill(x-2,y-2,x+2,y+2,color);
    }
    private void item(GuiGraphics g,ItemStack s,int x,int y,float size){
        if(s.isEmpty())return;
        g.pose().pushPose();g.pose().translate(x,y,0);g.pose().scale(size,size,1);
        g.renderItem(s,0,0);g.pose().popPose();
    }
    private void paper(GuiGraphics g){
        // Offset page edges, a stitched spine and chased brass corner guards.
        g.fill(left+2,top+3,right+2,bottom+3,0x77000000);
        g.fill(left+2,top,right-2,bottom,0xff372019);g.fill(left,top+2,right,bottom-2,0xff372019);
        g.fill(left+2,top+2,right-2,bottom-2,0xff724231);
        g.fill(left+4,top+4,right-4,bottom-4,0xffbc915a);
        g.fill(left+5,top+4,right-5,bottom-6,0xfffaefcf);
        g.fill(left+6,top+5,split,bottom-7,0xffeddbb4);
        g.fill(split,top+5,right-6,bottom-7,PAPER);
        int start=group<0?top+5:bodyTop-1;
        for(int i=0;i<5;i++){
            int alpha=(5-i)*7<<24;
            g.fill(split-1-i,start,split+2+i,bottom-7,alpha|0x744626);
        }
        for(int y=start+6;y<bottom-13;y+=15)g.fill(split-1,y,split+1,y+5,0xff9b7346);
        for(int x:new int[]{left+5,right-6})for(int y:new int[]{top+5,bottom-6}){
            gem(g,x,y,0xffaa6d32);g.fill(x-1,y-1,x+1,y+1,FOIL);
        }
    }
    private void home(GuiGraphics g){
        int mid=(left+split)/2,cy=(top+bottom)/2,w=split-left-25;
        center(g,"七 星 秘 典",mid,cy-(compact?76:85),w,FAINT);
        rule(g,mid-w/2,cy-(compact?62:68),mid+w/2);
        for(int i=0;i<7;i++){
            double theta=(i/7.0)*Math.PI*2;
            gem(g,mid+(int)(Math.sin(theta)*37),cy-21+(int)(Math.cos(theta)*35),0xffba8a42);
        }
        item(g,CodexLibrary.icon("seven_stars_codex"),mid-24,cy-45,3);
        center(g,"卷首",mid,cy+26,w,INK);
        boolean over=hit(mid-w/2,cy+48,w,27,()->enter(5));
        g.fill(mid-w/2,cy+48,mid+w/2,cy+75,over?0xff237269:0xff194d47);
        center(g,"万象图鉴  ›",mid,cy+57,w-4,FOIL);
        int rh=(bottom-top-47)/5;
        label(g,"卷目",bodyX,top+14,FAINT);
        rule(g,bodyX,top+28,right-14);
        for(int i=0;i<5;i++){
            final int index=i;
            var chapter=library.groups.get(i);
            int y=top+32+i*rh;
            boolean hover=hit(bodyX,y,bodyWidth,rh,()->enter(index));
            if(hover)g.fill(bodyX,y,right-14,y+rh,0xffddc99b);
            int line=y+rh/2;
            int size=rh>=43?28:22;
            item(g,chapter.icon(),bodyX+2,line-size/2,size/16f);
            int tx=bodyX+size+9;
            label(g,"卷"+"一二三四五".charAt(i),tx,line-10,FAINT);
            label(g,chapter.title(),tx+27,line-10,hover?TEAL:INK);
            label(g,fit(chapter.era(),right-28-tx),tx,line+3,FAINT);
            label(g,"›",right-23,line-4,TEAL);
            rule(g,bodyX,y+rh-1,right-14);
        }
    }
    private void tabs(GuiGraphics g){
        int x=left+9,y=compact?5:8;
        if(hit(x,y,22,21,()->enter(-1)))tooltip=Component.literal("返回卷首");
        item(g,CodexLibrary.icon("seven_stars_codex"),x+2,y+2,1);
        int start=x+23;
        for(int i=0;i<6;i++){
            final int index=i;
            int a=start+(right-9-start)*i/6,b=start+(right-9-start)*(i+1)/6;
            boolean active=i==Math.min(5,group),hover=hit(a,y,b-a,20,()->enter(index));
            var tab=library.groups.get(i);
            if(active||hover)g.fill(a,y,b-1,y+20,active?0xff245c55:0xffdfc799);
            int off=b-a>=63?18:0;
            if(off>0)item(g,tab.icon(),a+3,y+2,1);
            center(g,tab.title(),(a+b+off)/2,y+6,b-a-off-2,active?0xffffebbe:INK);
            if(hover)tooltip=Component.literal(tab.era());
        }
        rule(g,x,y+(compact?19:21),right-9);
        if(group<5)return;
        if(compact)y-=4;
        for(int i=0;i<CATEGORIES.length;i++){
            final int category=5+i;
            int a=x+(right-9-x)*i/7,b=x+(right-9-x)*(i+1)/7;
            boolean active=group==category,hover=hit(a,y+24,b-a,19,()->enter(category));
            if(active||hover)g.fill(a,y+24,b-1,y+43,0xffddc99f);
            center(g,CATEGORIES[i],(a+b)/2,y+29,b-a-1,active?TEAL:INK);
            if(active)g.fill(a+2,y+41,b-3,y+43,0xff27746b);
        }
        rule(g,x,y+(compact?42:44),right-9);
    }
    private void list(GuiGraphics g){
        int x=left+11,end=split-9;
        g.fill(x,bodyTop+1,end,bodyTop+19,search.isFocused()?0xfffbf5df:0xfff6eacb);
        g.fill(x,bodyTop+18,end,bodyTop+19,search.isFocused()?0xff246458:RULE);
        if(search.getValue().isEmpty()&&!search.isFocused())
            label(g,fit("检索全书…",end-x-20),x+6,bodyTop+6,FAINT);
        else if(hit(end-14,bodyTop+1,14,18,()->search.setValue("")))
            tooltip=Component.literal("清空检索");
        if(!search.getValue().isEmpty())label(g,"×",end-10,bodyTop+6,RUBY);
        for(int i=0;i<capacity()&&scroll+i<rows.size();i++){
            var h=rows.get(scroll+i);
            int y=listY+i*rowHeight;
            boolean selected=h.article()==current;
            boolean hover=hit(x,y,end-x-2,rowHeight-1,()->{remember();choose(h);});
            if(selected||hover)g.fill(x,y,end-3,y+rowHeight-1,selected?0xffd3d6af:0xffe3cfa6);
            if(selected)g.fill(x,y,x+2,y+rowHeight-1,0xff286156);
            y+=compact?-2:0;
            item(g,h.article().icon(),x+4,y+2,1);
            int tag=0;
            if(!search.getValue().isBlank()){
                int groupId=h.article().group();
                String category=groupId<5?"卷"+"一二三四五".charAt(groupId):groupId==5?"物品":CATEGORIES[groupId-5];
                tag=font.width(category)+7;
                label(g,category,end-tag,y+6,FAINT);
            }
            label(g,fit(h.label(),end-x-28-tag),x+23,y+6,selected?TEAL:INK);
            if(hover)tooltip=Component.literal(library.groups.get(h.article().group()).title()+"  ›  "+h.article().title());
        }
        if(maxScroll()>0){
            int h=capacity()*rowHeight,thumb=Math.max(7,h*capacity()/rows.size());
            int y=listY+scroll*(h-thumb)/maxScroll();
            g.fill(end-2,listY,end,listY+h,0xffd6bb8b);
            g.fill(end-3,y,end,y+thumb,0xff856542);
            hit(end-3,listY,5,h,()->scroll=Mth.clamp((my-listY)*rows.size()/h-capacity()/2,0,maxScroll()));
        }
        int by=bottom-21;
        center(g,rows.isEmpty()?"换个词试试":(scroll+1)+"–"+Math.min(rows.size(),scroll+capacity())+" / "+rows.size(),(x+end)/2,by,end-x-22,FAINT);
        nav(g,"‹",x,by-3,14,scroll>0,()->scroll=Math.max(0,scroll-capacity()));
        nav(g,"›",end-14,by-3,14,scroll<maxScroll(),()->scroll=Math.min(maxScroll(),scroll+capacity()));
    }
    private void nav(GuiGraphics g,String s,int x,int y,int w,boolean enabled,Runnable action){
        boolean hover=enabled&&hit(x,y,w,15,action);
        if(hover)g.fill(x,y,x+w,y+15,0xffddc89b);
        center(g,s,x+w/2,y+3,w-1,enabled?TEAL:0xb09b78);
    }
    private void diagram(GuiGraphics g,Diagram diagram,int y){
        int count=diagram.columns();
        boolean output=!diagram.result().isEmpty();
        int legendWidth=0;
        for(var m:diagram.legend())legendWidth=Math.max(legendWidth,font.width(m.label()));
        int x=bodyX+(bodyWidth-count*18-(output?40:0)-(legendWidth>0?legendWidth+12:0))/2;
        for(int i=0;i<diagram.cells().size();i++)
            slot(g,diagram.cells().get(i),x+(i%count)*18,y+(i/count)*18);
        if(!output)return;
        int mid=y+(diagram.cells().size()>count?18:0);
        label(g,"→",x+count*18+6,mid+4,FAINT);
        slot(g,diagram.result(),x+count*18+23,mid);
        if(legendWidth>0){
            int lineY=y+(54-diagram.legend().size()*11)/2;
            int lineX=x+count*18+52;
            for(var m:diagram.legend()){
                var entry=library.articles.get(m.target());
                label(g,m.label(),lineX,lineY,entry==null?INK:TEAL);
                if(entry!=null&&hit(lineX,lineY,legendWidth,11,()->follow(entry.id())))
                    tooltip=Component.literal(entry.title());
                lineY+=11;
            }
        }
    }
    private void slot(GuiGraphics g,ItemStack stack,int x,int y){
        g.fill(x-1,y-1,x+16,y+16,0xffd9c69e);
        if(stack.isEmpty())return;
        String id="item/"+CodexLibrary.itemId(stack);
        boolean hover=hit(x,y,16,16,()->follow(id));
        if(hover){g.fill(x,y,x+16,y+16,0xffffefbd);stackTip=stack;}
        g.renderItem(stack,x,y);
        g.renderItemDecorations(font,stack,x,y);
    }
    private void read(GuiGraphics g){
        int end=right-14,mid=(bodyX+end)/2;
        if(pages.isEmpty()){
            center(g,"试试物品名或法术名",mid,(top+bottom)/2,bodyWidth,FAINT);
            return;
        }
        var leaf=pages.get(page);
        int y=bodyTop+(compact?1:3);
        item(g,current.icon(),bodyX,y,1);
        int edge=end;
        for(var jump:shortcuts.entrySet()){
            if(edge-bodyX<font.width(current.title())+56)break;
            int to=jump.getValue();
            edge-=28;
            nav(g,jump.getKey(),edge,y,26,true,()->jump(to));
        }
        String name=fit(current.title(),edge-bodyX-22);
        label(g,name,bodyX+21,y+4,TEAL);
        if(!name.equals(current.title())&&mx>=bodyX&&mx<edge&&my>=y&&my<y+16)tooltip=Component.literal(current.title());
        rule(g,bodyX,y+(compact?17:19),end);
        y+=compact?21:25;
        String heading=leaf.diagram()==null&&leaf.heading().equals(current.title())?
                (current.group()==5?"图鉴":current.group()==10?"施法效果":"正文"):leaf.heading();
        if(leaf.continuation())heading+=" · 续";
        boolean single=compact&&!leaf.subheading().isEmpty()&&leaf.diagram()!=null;
        if(single)heading=heading.equals(current.title())?leaf.subheading():heading+"  "+leaf.subheading();
        String h=fit(heading,bodyWidth);
        label(g,h,bodyX,y,RUBY);
        if(!h.equals(heading)&&mx>=bodyX&&my>=y&&my<y+11)tooltip=Component.literal(heading);
        y+=compact?11:15;
        if(!single&&!leaf.subheading().isEmpty()){
            label(g,fit(leaf.subheading(),bodyWidth),bodyX,y,FAINT);
            y+=15;
        }
        if(leaf.diagram()!=null){
            diagram(g,leaf.diagram(),y+1);
            y+=leaf.diagram().height();
        }
        for(var line:leaf.lines()){
            g.drawString(font,line,bodyX,y,INK,false);
            textRows.add(new TextRow(y,line));
            y+=CodexPages.lineHeight(line);
        }
        if(leaf.diagram()==null&&bottom-33-y>=44){
            if(current.group()<5&&page==0&&starts.size()>1)outline(g,y+7);
            else related(g,y+7);
        }
        var hovered=linkAt(mx,my);
        if(hovered!=null)tooltip=Component.literal("查阅  ›  "+hovered.title());
    }
    // Use the space below a chapter introduction for direct jumps, including later crafting pages.
    private void outline(GuiGraphics g,int y){
        int rows=Math.min(8,(bottom-33-y-16)/16);
        int cols=bodyWidth>=260?2:1;
        int cell=bodyWidth/cols;
        rule(g,bodyX,y,right-14);
        label(g,"篇内索引",bodyX,y+5,FAINT);
        for(int i=0;i<Math.min(rows*cols,starts.size()-1);i++){
            int to=starts.get(i+1);
            var topic=pages.get(to);
            String title=topic.heading()+(topic.diagram()!=null?" · 配方":"");
            int x=bodyX+i%cols*cell,row=y+17+i/cols*16;
            boolean hover=hit(x,row,cell-4,15,()->jump(to));
            if(hover){
                g.fill(x,row,x+cell-4,row+15,0xffe3cfa6);
                tooltip=Component.literal(title);
            }
            label(g,String.valueOf(to+1),x+3,row+3,FAINT);
            label(g,fit(title,cell-26),x+20,row+3,TEAL);
        }
    }
    private List<Article> references(int number){
        Set<Article> found=new LinkedHashSet<>();
        for(var line:pages.get(number).lines())line.accept((offset,style,code)->{
            if(style.getInsertion()!=null)found.add(library.articles.get(style.getInsertion()));
            return true;
        });
        return List.copyOf(found);
    }
    private void related(GuiGraphics g,int y){
        List<Article> links=references.computeIfAbsent(page,this::references);
        if(links.isEmpty())return;
        int cols=bodyWidth>=300?3:bodyWidth>=200?2:1,cell=bodyWidth/cols;
        int count=Math.min(links.size(),cols*Math.min(3,(bottom-33-y-16)/21));
        if(count==0)return;
        rule(g,bodyX,y,right-14);
        label(g,"相关词条",bodyX,y+5,FAINT);
        for(int i=0;i<count;i++){
            var a=links.get(i);
            int x=bodyX+i%cols*cell,row=y+17+i/cols*21;
            if(hit(x,row,cell-4,20,()->follow(a.id()))){
                g.fill(x,row,x+cell-4,row+20,0xffe3cfa6);
                tooltip=Component.literal(a.title());
            }
            item(g,a.icon(),x+1,row+2,1);
            label(g,fit(a.title(),cell-26),x+20,row+6,TEAL);
        }
    }
    private Article linkAt(double x,double y){
        if(x<bodyX||x>=bodyX+bodyWidth)return null;
        for(var row:textRows)if(y>=row.y-1&&y<row.y+CodexPages.LINE-1&&x<bodyX+font.width(row.line)){
            var style=font.getSplitter().componentStyleAtWidth(row.line,(int)x-bodyX);
            if(style!=null&&style.getInsertion()!=null)return library.articles.get(style.getInsertion());
        }
        return null;
    }
    private void footer(GuiGraphics g){
        int start=bodyX,end=right-13,y=bottom-(compact?22:25);
        rule(g,start,y-3,end);
        nav(g,"返回",start,y,24,true,this::back);
        if(current!=null&&pages.size()>1){
            // Jump by topic, skipping continuation pages and the recipe's explanatory text.
            int spare=bodyWidth-104;
            if(spare>=35&&starts.size()>1){
                int count=Math.min(starts.size(),Math.min(9,spare/10));
                int first=Mth.clamp(pages.get(page).part()-count/2,0,starts.size()-count);
                for(int k=0;k<count;k++){
                    int to=starts.get(first+k);
                    int x=start+28+k*10;
                    boolean hover=hit(x,y,10,15,()->jump(to));
                    boolean active=pages.get(to).part()==pages.get(page).part();
                    gem(g,x+5,y+7,active?0xff205b56:hover?0xffa05631:0xffcfac71);
                    if(hover)tooltip=Component.literal(pages.get(to).heading());
                }
            }
        }
        if(!pages.isEmpty()){
            nav(g,"◀",end-74,y,15,page>0,()->turn(-1));
            center(g,(page+1)+" / "+pages.size(),end-37,y+3,42,FAINT);
            nav(g,"▶",end-15,y,15,page+1<pages.size(),()->turn(1));
        }
    }
    @Override public void render(GuiGraphics g,int x,int y,float tick){
        renderBackground(g);
        if(library==null)return;
        mx=(int)Math.floor(localX(x));my=(int)Math.floor(localY(y));
        targets.clear();textRows.clear();tooltip=null;stackTip=null;
        g.pose().pushPose();
        g.pose().translate(width*.25f,height*.25f,0);
        g.pose().scale(scaleX,scaleY,1);
        paper(g);
        if(group<0)home(g);
        else{tabs(g);list(g);read(g);footer(g);}
        super.render(g,mx,my,tick);
        g.pose().popPose();
        if(stackTip!=null)g.renderTooltip(font,stackTip,x,y);
        else if(tooltip!=null)g.renderTooltip(font,tooltip,x,y);
    }
    private double localX(double x){return (x-width*.25)/scaleX;}
    private double localY(double y){return (y-height*.25)/scaleY;}
    @Override public boolean mouseClicked(double x,double y,int button){
        x=localX(x);y=localY(y);
        if(button==1){back();return true;}
        if(button==0){
            if(search.visible&&search.isMouseOver(x,y))return super.mouseClicked(x,y,button);
            setFocused(null);
            var link=linkAt(x,y);
            if(link!=null){follow(link.id());return true;}
            for(int i=targets.size()-1;i>=0;i--){
                Target t=targets.get(i);
                if(t.has(x,y)){t.click.run();return true;}
            }
        }
        return super.mouseClicked(x,y,button);
    }
    @Override public boolean mouseScrolled(double x,double y,double delta){
        x=localX(x);y=localY(y);
        if(group<0||x<0||x>=right||y<0||y>=bottom)return false;
        int step=-(int)Math.signum(delta);
        if(x<split)scroll=Mth.clamp(scroll+step,0,maxScroll());
        else turn(step);
        return true;
    }
    @Override public boolean keyPressed(int key,int scan,int mods){
        if(hasControlDown()&&key==GLFW.GLFW_KEY_F){
            if(group<0)enter(5);
            setFocused(search);search.moveCursorToEnd();search.setHighlightPos(0);return true;
        }
        if(search.isFocused()){
            if(key==GLFW.GLFW_KEY_ENTER||key==GLFW.GLFW_KEY_ESCAPE){setFocused(null);return true;}
        }else{
            if(key==GLFW.GLFW_KEY_RIGHT||key==GLFW.GLFW_KEY_PAGE_DOWN){turn(1);return true;}
            if(key==GLFW.GLFW_KEY_LEFT||key==GLFW.GLFW_KEY_PAGE_UP){turn(-1);return true;}
            if(key==GLFW.GLFW_KEY_BACKSPACE){back();return true;}
        }
        return super.keyPressed(key,scan,mods);
    }
    @Override public boolean isPauseScreen(){return false;}
}
