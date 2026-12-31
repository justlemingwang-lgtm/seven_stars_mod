/* Offline study models. Local +Y is up when the old streets are right side up.
   The viewer rolls the second scene by half a turn, including its inhabitants. */
'use strict';
const StudyModels=(()=>{
const {abs,sin,cos,floor,round,ceil,min,max,hypot}=Math;
const palette={
  // Material, pixel pattern. 1 masonry, 2 boards, 3 timber, 4 tiles, 5 leaves, 6 lit.
  ochre:[0xbc6d42],dust:[0xd39158],mud:[0x9e5340],rust:[0xa04b3c],clay:[0xe3a563],
  chip:[0x95614c],path:[0xefbc73],stone:[0x898695,1],dark:[0x4c4858,1],brick:[0x706f7e,1],
  trim:[0xc4b6a1,1],soot:[0x3f3845],chalk:[0xddd3b5,1],char:[0x362833,3],
  oak:[0x855238,3],spruce:[0x523344,3],plank:[0xc48450,2],deck:[0xe3a665,2],
  brass:[0xe99d39],gold:[0xffce51],iron:[0x463b46],red:[0xcd3934],fray:[0x902637],
  linen:[0xffe8b8],fire:[0xffa33c,6],glow:[0xffdb78,6],glass:[0x6599ab,4],
  tile:[0x317482,4],ridge:[0x23485d,4],copper:[0x7ab7a0,4],scarlet:[0xb94740,4],
  eave:[0x732a43,4],plum:[0x684768,4],wood:[0x764038,2],petal:[0xffa0ba,5],
  blush:[0xf6759d,5],leaf:[0x60924d,5],teal:[0x35706a,5],bud:[0xbcdc68,5],
  grey:[0x67627b],bedrock:[0x443e5e],granite:[0x8d8294],calcite:[0xb4aaaa],
  soil:[0x825344],grass:[0x82ad53,5],moss:[0x466c48,5],bark:[0x533347,3],
  vine:[0x60863b],straw:[0xdfa749],field:[0x82513b,2],aqua:[0x50c9d6],skin:[0xb97859],
  sky:[0x77d2d8],slate:[0x2a3449],purple:[0x75426c],cobalt:[0x325779],white:[0xffefd1],
};
const ids=Object.fromEntries(Object.keys(palette).map((k,i)=>[k,i+1]));
const mats=[[],...Object.values(palette)];
function hash(x,y,z){
  let a=Math.imul(x,374761393)+Math.imul(y,668265263)+Math.imul(z,987643211)|0;
  a=Math.imul(a^(a>>>13),1274126177);return ((a^(a>>>16))>>>0)/4294967296;
}
// Integer blocks support digging and face culling. Small cuboids detail the joinery.
function newSite(){
  const blocks=new Uint8Array(128**3),detail=[],lights=[];
  const key=(x,y,z)=>(x+64)+((z+64)<<7)+((y+64)<<14);
  function put(x,y,z,m){
    if(x<-63||x>62||y<-63||y>62||z<-63||z>62) throw Error('Outside model');
    if(m && !ids[m])throw Error('Missing material '+m);
    blocks[key(x,y,z)]=ids[m]||0;
  }
  function fill(x,y,z,w,h,d,m){
    for(let i=0;i<w;i++)for(let j=0;j<h;j++)for(let u=0;u<d;u++)put(x+i,y+j,z+u,m);
  }
  // The integer block at (0,0,0) spans [0,1) on each axis.
  function box(x,y,z,w,h,d,m){
    if(!ids[m] || min(w,h,d)<=0)throw Error('Invalid cuboid '+m);
    detail.push([x,y,z,w,h,d,ids[m]]);
  }
  function light(x,y,z,range=3.5){lights.push([x,y,z,range])}
  function mesh(){
    // X,Y,Z, albedo, light, U,V and material. Quads are indexed.
    let data=new Float32Array(40*65536),offset=0;
    const [X,Y,Z]=[1,16384,128];
    const dirs=[
      [0,1,Y,Z,.89],[0,-1,Y,Z,.72],[1,1,Z,X,1.13],
      [1,-1,Z,X,.62],[2,1,X,Y,1],[2,-1,X,Y,.74]
    ];
    function face(x,y,z,w,h,d,material,dir,origin=-1){
      const [a,sign,bu,bv,shade]=dirs[dir], b=(a+1)%3, c=(a+2)%3;
      const p=[x,y,z],size=[w,h,d], e=size[b], f=size[c];
      if(sign>0)p[a]+=size[a];
      const [rgb,pattern=0]=mats[material];
      const lightFace=pattern===6;
      let brightness=shade*(.92+.15*hash(floor(x*2),floor(y*2),floor(z*2)));
      // Sample the skyline for cast shadows. Adjacent solids darken corners separately.
      if(origin>=0 && !lightFace && sign>0){
        let occlusion=0;
        for(let k=1;k<=13;k++){
          if(blocks[origin+round(.55*k)+k*Y+round(.38*k)*Z]){occlusion=.29-(k-1)*.012;break}
        }
        brightness*=1-occlusion;
      }
      let hot=0;
      if(!lightFace)for(let i=0;i<lights.length;i++){
        const [lx,ly,lz,r]=lights[i],dx=lx-x-w*.5,dy=ly-y-h*.5,dz=lz-z-d*.5;
        if(abs(dx)>r||abs(dy)>r||abs(dz)>r)continue;
        hot=max(hot,1-(dx*dx+dy*dy+dz*dz)/(r*r));
      }
      if(offset+40>data.length){const larger=new Float32Array(data.length*2);larger.set(data);data=larger}
      for(let i=0;i<4;i++){
        const u=(i===1||i===2),v=i>1;
        let t=brightness;
        if(origin>=0){
          const m=u?bu:-bu,n=v?bv:-bv,one=!!blocks[origin+m],two=!!blocks[origin+n];
          t*=1-(one && two ? .36 : .115*(+one + +two + +!!blocks[origin+m+n]));
        }
        const r=(rgb>>16)/255,g=(rgb>>8&255)/255,blue=(rgb&255)/255;
        data[offset++]=p[0]+(b===0&&u?e:0)+(c===0&&v?f:0);
        data[offset++]=p[1]+(b===1&&u?e:0)+(c===1&&v?f:0);
        data[offset++]=p[2]+(b===2&&u?e:0)+(c===2&&v?f:0);
        data[offset++]=r+.30*hot;data[offset++]=g+.11*hot;data[offset++]=blue;
        data[offset++]=lightFace?1.06:t;
        // On X faces the natural U axis points along Y. Swap it for horizontal courses.
        data[offset++]=a===0?(v?f:0):(u?e:0);
        data[offset++]=a===0?(u?e:0):(v?f:0);
        data[offset++]=pattern;
      }
    }
    const step=[X,-X,Y,-Y,Z,-Z];
    for(let i=0;i<blocks.length;i++)if(blocks[i]){
      const x=(i&127)-64,z=(i>>7&127)-64,y=(i>>14)-64;
      for(let j=0;j<6;j++){
        const next=i+step[j];
        if(!blocks[next])face(x,y,z,1,1,1,blocks[i],j,next);
      }
    }
    for(const item of detail)for(let j=0;j<6;j++)face(...item,j);
    const verts=data.slice(0,offset),index=new Uint32Array(offset/40*6);
    for(let i=0,j=0;i<index.length;i+=6,j+=4){
      index[i]=j;index[i+1]=j+1;index[i+2]=j+2;index[i+3]=j;index[i+4]=j+2;index[i+5]=j+3;
    }
    return {verts,index};
  }
  function lamp(x,y,z){
    box(x-.23,y,z-.23,.46,.64,.46,'glow');box(x-.29,y-.06,z-.29,.58,.13,.58,'iron');
    box(x-.30,y+.6,z-.30,.6,.14,.6,'iron');light(x,y+.37,z,3.5);
  }
  function crate(x,y,z,kind='plank'){
    box(x+.03,y,z+.03,.94,.94,.94,kind);
    for(const b of [.12,.75])box(x+b,y-.01,z+.01,.12,.97,.98,'iron');
    box(x+.39,y+.35,z+.97,.22,.29,.05,'gold');
  }
  function post(x,y,z,h,m='oak'){box(x+.29,y,z+.29,.42,h,.42,m)}
  function flag(x,y,z,torn=false){
    post(x,y,z,6,'spruce');
    box(x+.37,y+5.88,z+.36,.26,.58,.28,'brass');
    for(let i=0;i<5;i++){
      const n=torn?[4,4,3,1,2][i]:i===4?3:4;
      const t=y+5.83-n*.78-(i>=2?.26:0),u=x+.58+i*.79,v=z+.45+.24*sin(i*1.8);
      box(u,t,v,.8,n*.78,.18,i===4?'fray':'red');
      if(i>0&&i<4)box(u+.14,y+4.32-(i===2?.88:.36),v+.18,.45,i===2?1.44:.46,.055,'gold');
    }
  }
  function person(x,y,z,m='cobalt',s=1,down=false){
    const part=(dx,dy,dz,w,h,d,color)=>box(x+dx*s,y+(down?-dy-h:dy)*s,z+dz*s,w*s,h*s,d*s,color);
    for(const a of [-.31,.03])part(a,0,-.18,.28,.59,.35,'slate');
    part(-.36,.44,-.25,.72,.95,.5,m);part(-.47,.82,.18,.94,.3,.28,'oak');
    part(-.34,1.35,-.3,.68,.69,.6,'skin');part(-.08,1.43,.26,.16,.29,.17,'chip');
    for(const u of [-.23,.11])part(u,1.70,.3,.12,.09,.05,'teal');
    if(down){
      part(-.36,1.84,-.33,.72,.24,.66,'char');part(-.36,1.44,-.36,.72,.48,.3,'char');
      part(-.36,1.67,.19,.17,.24,.13,'char');part(-.36,1.24,-.28,.72,.14,.59,'brass');
    }else{
      part(-.48,1.94,-.48,.96,.15,.96,'straw');part(-.29,2.08,-.3,.58,.16,.6,'plank');
    }
  }
  function sediment(x,y,z,m){if(!blocks[key(x,y,z)])put(x,y,z,m)}
  return {put,fill,box,mesh,lamp,light,crate,flag,post,person,sediment};
}
function stone(x,y,z){
  const k=hash(x,y,z);return k<.14?'brick':k>.92?'trim':'stone';
}
function wallMaterial(x,y,z,h){return h===0?'dark':h===3?'chalk':stone(x,y,z)}
function camp(ruin,buried=true){
  const site=newSite(),{put,fill,box,mesh,flag,lamp,crate,post,person}=site;
  // The entire fort uses one datum. A separate pass lays sediment into the
  // remaining air. No structural coordinate depends on the present-day grade.
  const floorY=0,foot=floorY+1;
  function ground(x,z){
    if(!ruin)return 0;
    const outside=max(0,abs(x)-34,z-17,-21-z);
    const roughness=sin(x*.51+z*.25)*.59+cos(z*.63-x*.45)*.81+.45*hash(x,z,3);
    const toe=-floor(outside*.92+min(1,outside*.27)*roughness);
    // An eroded hollow in front of the vault. The keep itself has not moved.
    const cut=max(0,6-max(0,abs(x-22)-5)-max(0,16-z)*2-max(0,z-26));
    const base=min(toe,-cut);
    const oldRock=round(-.29*x-.07*z-1+.4*cos(x/3+z/6));
    return min(0,max(base,oldRock));
  }
  function deposit(x,z){
    if(!ruin||!buried)return 0;
    const gateDrift=3.8*Math.exp(-(((x+4)/8)**2+((z-17)/8)**2));
    const surge=2.2*Math.exp(-(((x+24)/11)**2+((z+12)/7)**2));
    return max(0,round(-.296*x-.074*z+1.25+gateDrift+surge+
       .94*sin(x*.22+z*.09)+.51*cos(z*.45-x*.06)+.22*sin(.87*x+.78*z)));
  }
  function surface(x,z){return deposit(x,z)||ground(x,z)}
  function inside(x,z){
    return abs(x/52)**4+abs(z/33)**4<=1+.073*sin(x*.43)+.055*cos(z*.49)+hash(x,0,z)*.05;
  }
  for(let x=-54;x<=54;x++)for(let z=-36;z<38;z++){
    if(!inside(x,z))continue;
    const top=ground(x,z),bottom=min(top-6,-9+round(.73*sin(x/4)+.81*sin(z/4)+min(0,top*.38)));
    for(let y=bottom;y<=top;y++){
      const k=hash(x,y,z);
      let m=y===top?(k<.2?'ochre':k>.91?'clay':'dust'):y<top-5?'mud':y===top-4?'clay':'ochre';
      if(y===0){
        if(abs(z-5)<2||abs(x)<2)m='path';
        if(abs(x)<32 && z>=13&&z<=14)m=k>.55?'brick':'stone';
      }
      put(x,y,z,m);
    }
  }
  function segment(x,z,axis,h){
    for(let i=0;i<3;i++){
      const u=x+(axis?i:0),v=z+(axis?0:i);
      for(let j=0;j<h;j++)put(u,foot+j,v,wallMaterial(u,foot+j,v,j));
      if(h===8&&i!==1&&(axis?z:x)%3!==0)put(u,foot+h,v,'trim');
    }
  }
  for(let x=-33;x<=33;x++)for(const z of [-21,15]){
    if(abs(x)<=6&&z>0)continue;
    let h=8;
    if(ruin){
      if(z>0&&x>=-19&&x<=-14)h=max(2,round(abs(x+16)*1.78+hash(x,5,z)*3));
      if(z>0&&x>10&&x<23)h=max(0,floor(abs(x-16)*1.09+hash(x,4,z)*2.7));
      if(z>0&&x>=23&&x<28)h=x===24?7:8;
      if(z<0&&x>-5)h=max(0,round(3+1.8*sin(x*.5)+hash(x,7,z)*3));
      if(z<0&&x>=9&&x<16)continue;
    }
    segment(x,z,false,h);
  }
  for(let z=-20;z<=16;z++)for(const x of [-34,32]){
    const h=ruin&&x>0&&z<6?max(0,floor(abs(z+6)*.59+hash(z,6,x)*1.9)):8;
    segment(x,z,true,h);
  }
  function tower(cx,cz,mode){
    const b=foot;
    for(let i=-4;i<=4;i++)for(let j=-4;j<=4;j++){
      const x=cx+i,z=cz+j,side=max(abs(i),abs(j));
      let h=16;
      if(mode===1)h=min(16,round(9+hash(x,0,z)*3+(i<0?2:0)+(j<0?2:0)));
      if(mode===2)h=round(3+hash(x,0,z)*4+(i<-1?4:0)+(j<-1?3:0));
      for(let u=-5;u<h;u++){
        if(u>0&&side<3&&u!==7&&u!==14)continue;
        if((abs(i)===2&&abs(j)>=3||abs(j)===2&&abs(i)>=3)&&(u===10||u===11||u===5||u===6))continue;
        put(x,b+u,z,side<3&&u>0?'plank':u===8||u===14?'trim':side===4&&abs(i)===abs(j)?'brick':wallMaterial(x,b+u,z,u));
      }
    }
    if(mode===0){
      for(let i=-5;i<=5;i++)for(let j=-5;j<=5;j++){
        if(max(abs(i),abs(j))!==5)continue;
        if(ruin && cx<0 && i>=1 && j>=1)continue;
        put(cx+i,b+14,cz+j,'dark');put(cx+i,b+15,cz+j,'trim');
        if((i+j)&1 && (!ruin||hash(cx+i,5,j)>.21))put(cx+i,b+16,cz+j,'stone');
      }
      flag(cx-2,b+16,cz,ruin);
      box(cx-1,b+7,cz+5,3,7,.2,'fray');box(cx-.72,b+8,cz+5.22,2.44,6,.05,'red');
      box(cx+.19,b+9.2,cz+5.3,.62,3.85,.14,'gold');box(cx-.42,b+10.92,cz+5.28,1.84,.65,.12,'gold');
    }
  }
  tower(-33,16,0);tower(-33,-20,ruin?1:0);
  tower(33,16,0);tower(33,-20,ruin?2:0);
  for(let x=-6;x<=6;x++){
    const h=abs(x);
    for(let y=foot;y<=11;y++){
      if(h<=3 && y<8-max(0,h-1))continue;
      if(ruin&&x>0&&x<5&&y>5+floor(hash(x,4,3)*3))continue;
      const material=y===11||y===4||y===8-max(0,h-1)?'trim':stone(x,y,16);
      fill(x,y,14,1,1,5,material);
    }
    if(abs(x)%3&&(!ruin||x<=0||x>=5))put(x,12,18,'brick');
  }
  lamp(-4.5,5,19.45);if(!ruin)lamp(5.5,5,19.45);
  flag(-5,12,16,ruin);
  // A dry storey under the old parade ground. Hidden unless the gully opens up.
  for(let x=15;x<=29;x++)for(let z=8;z<=17;z++){
    put(x,-6,z,'brick');put(x,0,z,'dark');
    for(let y=-5;y<=-1;y++){
      const edge=x===15||x===29||z===8;
      const dist=min(abs(x-19),abs(x-25));
      const arch=z>=16&&(dist>1||y===-1||y===-2&&dist===1);
      const sealed=z>=16&&!ruin;
      put(x,y,z,edge||arch||sealed?y===-1||y===-2&&dist===1?'trim':'brick':null);
    }
  }
  // A narrow access stair reaches the yard behind the rampart.
  for(let n=0;n<6;n++)for(let x=21;x<=22;x++){
    put(x,n-5,15-n,'plank');
    for(let y=n-4;y<=0;y++)put(x,y,15-n,null);
  }
  if(ruin){
    for(let x=9;x<15;x++)for(let z=15;z<=17;z++)
      for(let y=ground(x,z)+1;y<=0;y++)put(x,y,z,'brick');
    lamp(19.5,-3.1,14.65);lamp(25.5,-3.1,14.65);
    for(let x of [16,18,20,24,26,28])crate(x,-5,12);
    for(let x=15;x<=30;x++)for(let z=18;z<26;z++){
      if(ground(x,z)>-1)continue;
      if((x-18)%6===0||x===20||x===26)put(x,-6,z,'trim');
    }
    for(let i=0;i<104;i++){
      const x=round(2+hash(i,6,4)*29),z=round(12+hash(i,8,8)*15);
      if((x<7&&z<19)||(x>16&&x<28&&z>=15)||z>=15&&z<=17)continue;
      const d=.37+.63*hash(i,3,3);
      box(x,surface(x,z)+1,z,d,d*.86,d,i%6===0?'chalk':'brick');
    }
    for(let i=0;i<7;i++){
      const x=9+i,z=19+floor(i/3);
      put(x,surface(x,z)+1,z,'stone');put(x,surface(x,z+1)+1,z+1,'chalk');
      if(i%3)put(x,surface(x,z+2)+1,z+2,'brick');
    }
  }
  function barrack(x,z,w,broken){
    const b=foot;
    for(let i=-w;i<=w;i++)for(let j=-4;j<=4;j++){
      const xx=x+i,zz=z+j;

      put(xx,b,zz,'plank');
      if(abs(i)!==w&&abs(j)!==4)continue;
      const h=broken ? (x===0?max(1,round(abs(i)*.92+hash(i,j,3)*2)):i>0?max(1,6-i+round(hash(i,j,3)*3)):6):6;
      for(let k=1;k<=h;k++){
        if(i===0&&j===4&&k<4)continue;
        const frame=i%4===0||abs(i)===w||k===5;
        const win=!frame&&abs(i)%4===2&&(k===3||k===4);
        put(xx,b+k,zz,frame?'oak':win?(broken?'soot':'glow'):k<3?'stone':x===0?'plank':'linen');
      }
    }
    for(let j=-5;j<=5;j++)for(let i=-w-1;i<=w+1;i++){
      if(broken && (x===0?i<6+sin(j)*1.5:i>1+sin(j)*1.5))continue;
      const top=b+7+floor((5-abs(j))*.8);
      if(abs(i)===w)for(let y=b+7;y<top;y++)put(x+i,y,z+j,'plank');
      put(x+i,top,z+j,abs(j)===5||j===0?'ridge':'tile');
    }
    if(broken && x===0){
      fill(x-w,b+6,z-4,1,3,9,'char');
      for(let a=-6;a<=4;a++){
        const roof=b+1+round((a+6)*.35);
        for(let j=-3;j<1;j++)if(hash(a,j,11)>.18)put(x+a,roof,z+j,'ridge');
        if(a%4===0)fill(x+a,b+1,z+1,1,3,1,'oak');
      }
      for(let i=0;i<8;i++)crate(x-4+i,b+1,z+3,i%3?'wood':'plank');
      for(let i=0;i<6;i++)fill(x-7+i,b+1,z-3+i,1,1,2,'char');
    }else{
      if(broken)for(let i=1;i<w;i+=3){
        box(x+i,b+3,z-4,.5,.48,8,'char');
        for(let j=0;j<3;j++)fill(x+i,b+1,z+j,2,1,1,j===0?'linen':'red');
      }
      if(x<0)for(let j of [-2,1]){
        fill(x-5,b+1,z+j,3,1,1,'red');
        put(x-6,b+1,z+j,'linen');
      }
      lamp(x+.51,b+4,z+5.35);
    }
    for(let j=0;j<4;j++){
      const y=b-j,zz=z+5+j;
      if(floorY<y)fill(x-1,y,zz,3,1,1,'plank');
    }
    crate(x-w+1,b+1,z+5);
  }
  barrack(-20,-9,7,ruin);barrack(0,-10,8,ruin);barrack(21,-9,7,false);
  for(let i=0;i<3;i++){
    const x=-16+12*i,z=3,t=foot;
    post(x,t,z,3.1);box(x-.8,t+1.8,z+.3,2.6,.36,.44,'oak');
    box(x-.1,t+1,z,1.2,1.24,1,'fray');box(x,t+2.24,z,1,1,1,'straw');
  }
  for(let i=0;i<4;i++)crate(23+i,foot,5);
  flag(-27,foot,1,ruin);
  if(ruin){
    for(let j=0;j<22;j++){
      const x=-21+floor(hash(1,j,6)*10),z=-3+floor(hash(j,7,4)*9);
      if(z>1&&hash(j,1,0)>.32)continue;
      box(x+.22,surface(x,z)+1,z,.64,.22,.73,j%3?'tile':'ridge');
    }
    for(let [x,z] of [[-12,18],[-11,18],[-10,18],[3,19],[26,18],[27,18],[30,21],[32,21],[36,21]]){
      const y=x>28?15:9;
      for(let j=0;j<1+floor(4*hash(x,z,2));j++){
        box(x+.21,y-j,z,.5,.88,.097,j%2?'moss':'vine');
        if(j%2===0)box(x+.66,y-j+.2,z,.27,.2,.13,'straw');
      }
    }
  }

  // Infill is restricted to empty voxels, leaving two roofed pockets for excavation.
  for(let x=-54;x<=54;x++)for(let z=-36;z<38;z++){
    if(!inside(x,z))continue;
    const top=surface(x,z);
    for(let y=foot;y<=top;y++){
      if(x>=-26&&x<=-22&&z>=-12&&z<=-6&&y>=2&&y<=6)continue;
      if(x>=-35&&x<=-31&&z>=14&&z<=18&&y>=2&&y<=7)continue;
      const k=hash(x,y,z);
      const m=y===top?k<.15?'path':k<.36?'clay':'dust':y===top-1?'dust':y<top-3?'mud':'ochre';
      site.sediment(x,y,z,m);
    }
    if((abs(x)>39||abs(z)>26||top>=6&&x<-11)&&hash(x,4,z)<.067){
      const k=hash(x,3,z);
      if(k>.81)site.sediment(x,top+1,z,'ochre');
      else for(let i=0;i<3;i++)box(x+.14+i*.3,top+1,z+.3+hash(i,x,z)*.4,.12,.34+hash(x,i,z)*.54,.12,i===1?'straw':'oak');
    }
  }
  person(5,surface(5,20)+1,20.4);
  return mesh();
}
function village(withWalkway=true){
  const site=newSite(),{put,fill,box,mesh,post,person,lamp,crate,light}=site;
  const street=x=>abs(x)<=3?0:round(-.326*x);
  const land=(x,z)=>street(x)+(z>=10?0:round(sin(z*.31)*.44+cos(x*.2+z*.34)*.39));
  for(let x=-46;x<=46;x++)for(let z=-22;z<=22;z++){
    const r=abs(x/45)**5+abs(z/20)**4;
    if(r>1+.1*sin(x*.4)+.08*cos(z*.9)+hash(x,11,z)*.08)continue;
    const t=land(x,z),d=round(7+1.2*cos(z*.2)+sin(x*.22+z*.3)-r*3+hash(x,2,z));
    for(let y=t-d;y<=t;y++){
      let m=y===t?'moss':y===t-d?'grass':y===t-d+1?'soil':
        y>t-3?'grey':y===t-4?'calcite':'granite';
      if(y===t && (abs(z-12)<2||abs(z+2)<2||abs(x+8)<2||abs(x-8)<2))m=hash(x,y,z)<.25?'trim':'path';
      if(y===t && abs(x)<7 && z>=6 && z<=14)m=hash(x,y,z)<.35?'brick':'trim';
      put(x,y,z,m);
    }
    if(z>15&&abs(x)>32&&hash(x,9,z)<.37){
      const n=hash(x,9,z+1);
      fill(x,t+1,z,1,ceil(n*n*4),1,n<.55?'leaf':'teal');
      if(n>.82)put(x,t+5,z,'petal');
    }
    if(z>12&&hash(x,1,z)<.19)box(x+.24,t-d-.77,z+.3,.6,.79,.51,'leaf');
    if(z>18&&abs(x)>6&&hash(x,3,z)<.26){
      const h=1+floor(hash(x,6,z)*3);
      box(x+.23,t+1,z+.23,.34,h,.34,'vine');
      if(h===3)box(x+.17,t+h+.75,z+.17,.48,.48,.48,'gold');
    }
  }
  function tree(x,z,n,kind){
    const t=land(x,z),sign=x>0?1:-1;
    fill(x,t,z,1,n,1,'bark');
    for(let a=0;a<4;a++){
      const q=(a===0?0:a%2===1?1:-1)*sign,r=a===1?-1:a===2?2:0;
      const h=t+n-(a===0?0:a===1?2:3);
      fill(x+q,h-2,z+round(r/2),1,2,1,'bark');
      for(let i=-3;i<=3;i++)for(let j=-3;j<=3;j++)for(let k=-1;k<=1;k++){
        if(i*i+j*j+4*k*k>8+4*hash(x+i,z+j,k))continue;
        const b=hash(x+i,a*k,z+j);
        put(x+q*2+i,h+k,z+r+j,kind===1?(b>.72?'blush':'petal'):kind===2?(b>.43?'teal':'moss'):b>.53?'leaf':'bud');
      }
    }
  }
  tree(-38,10,10,1);tree(37,9,12,2);tree(27,-12,13,1);tree(-4,-13,11,2);
  tree(-21,-15,12,0);tree(39,-7,8,1);tree(9,2,6,1);
  function support(x,z,rx,rz){
    const b=street(x)+1;
    for(let i=-rx;i<=rx;i++)for(let j=-rz;j<=rz;j++){
      const xx=x+i,zz=z+j;
      for(let y=land(xx,zz)+1;y<b;y++)put(xx,y,zz,'brick');
      for(let y=b+1;y<=land(xx,zz);y++)put(xx,y,zz,null);
      put(xx,b,zz,abs(i)===rx||abs(j)===rz?'oak':'plank');
    }
    return b+1;
  }
  function gable(x,y,z,w,d,color,border){
    for(let i=-w-1;i<=w+1;i++){
      const h=w+1-abs(i);
      if(abs(i)<=w){
        for(let a=0;a<h;a++)for(const face of [-d,d]){
          put(x+i,y+a,z+face,i===0||a===0?'oak':'linen');
        }
      }
      for(let j=-d-1;j<=d+1;j++){
        put(x+i,y+h,z+j,i===0||h===0||abs(j)>d?border:color);
        if(i)box(x+i+(i>0?0:.5),y+h+1,z+j,.5,.5,1,color);
      }
    }
    box(x-.5,y+w+1.86,z+d+2,2,.36,.4,'brass');
  }
  function cottage(x,z,w,d,red=false,storey=false){
    const b=support(x,z,w,d),h=storey?9:6;
    for(let k=0;k<h;k++){
      for(let i=-w;i<=w;i++)for(let j=-d;j<=d;j++){
        if(abs(i)!==w&&abs(j)!==d)continue;
        const post=abs(i)===w&&abs(j)===d;
        const win=(abs(i)===w&&abs(j)===1||abs(j)===d&&abs(i)===w-2)&&[2,3,6,7].includes(k);
        let m=post||k===h-1||k===4?'oak':win?'glow':k===0?'trim':'linen';
        if(j===d && i===0&&k<3)m='wood';
        put(x+i,b+k,z+j,m);
      }
    }
    const front=z+d+1;
    for(const sign of [-1,1]){
      const X=x+sign*(w-2);
      for(const k of storey?[2,6]:[2]){
        for(const e of [-1,1])box(X+e*.78+.24,b+k,front,.52,2,.17,red?'eave':'tile');
        box(X-.3,b+k-.24,front,1.6,.24,.41,'oak');
        box(X,b+k+.88,front,1,.1,.11,'spruce');
        box(X+.44,b+k,front,.12,2,.11,'spruce');
      }
      box(x+.5+.94*sign,b,front,.24,3.35,.37,'oak');
      if(storey){
        box(x+sign*(w-1)+.44,b+4.99,front+.96,.2,1.18,.2,'spruce');
      }
    }
    if(storey){
      box(x-w,b+4.27,front,w*2+1,.73,1.5,'plank');box(x-w,b+6,front+1.12,w*2+1,.18,.19,'oak');
    }
    box(x-1,b+3.1,front,3,.4,1.22,'plank');
    box(x+.67,b+1.05,front,.19,.28,.16,'brass');
    lamp(x+1.85,b+2.63,front+.39);
    gable(x,b+h,z,w,d,red?'scarlet':'tile',red?'eave':'ridge');
    fill(x+w-1,b+h,z-d+1,1,w+2,1,'brick');
    put(x+w-1,b+h+w+2,z-d+1,'trim');
    if(z>0)for(let u=z+d+1;u<11;u++){
      put(x,u===z+d+1?b-1:street(x),u,'plank');
    }
    if(red)crate(x-w+1,b,front);
  }
  cottage(-29,4,4,4,false,true);cottage(-15,5,5,4,true);
  cottage(-29,-8,4,3,true);cottage(-14,-8,4,3,false,true);
  cottage(17,5,4,4,false);cottage(29,3,4,4,true,true);cottage(11,-9,5,4,true,true);
  // A roofed belfry reads clearly from across the chasm.
  const b=support(0,4,4,4);
  for(let u=-4;u<=4;u++)for(let v=-4;v<=4;v++){
    const edge=max(abs(u),abs(v));
    if(edge===4){
      for(let k=0;k<10;k++){
        const door=(abs(u)<=1&&v===4&&k<=4);
        if(!door)put(u,b+k,4+v,abs(u)===4&&abs(v)===4?'brick':
          abs(u)===2&&k>=4&&k<=7?'glow':k%4===0?'trim':'stone');
      }
    }
  }
  for(let k=0;k<=4;k++)fill(-5+k,b+10+k,4-5+k,11-2*k,1,11-2*k,k===0?'ridge':'tile');
  fill(-3,b+11,1,7,1,7,'plank');
  // Open the four bell windows below the spire.
  fill(-3,b+12,1,7,5,7,null);
  for(let i of [-3,3])for(let j of [-3,3])fill(i,b+12,4+j,1,6,1,'oak');
  fill(-4,b+17,0,9,1,9,'wood');
  for(let k=0;k<=4;k++)fill(-5+k,b+18+k,4-5+k,11-2*k,1,11-2*k,k===0?'ridge':'tile');
  fill(0,b+23,4,1,2,1,'brass');
  box(.33,b+25,4.33,.33,2,.33,'gold');
  box(-1,b+16,3,3,1,3,'oak');box(-.64,b+13.6,3.41,2.3,2.57,2.24,'brass');
  box(-1,b+13.1,3.03,3,.59,3,'gold');box(.07,b+12.35,4.06,.86,.85,.86,'brass');
  light(.5,b+14.5,6.2,4.5);
  for(const i of [-3,3])lamp(i+.5,b+3.6,9.4);
  // Well, awnings, village lamps, and people are built in the village coordinate system.
  const wy=support(24,11,2,2);
  for(let i=-2;i<=2;i++)for(let j=-2;j<=2;j++)put(24+i,wy,11+j,max(abs(i),abs(j))===2?'trim':'aqua');
  for(const i of [-2,2])post(24+i,wy+1,11,3.6);
  for(let i=-2;i<=2;i++)fill(24+i,wy+4+floor((2-abs(i))/2),9,1,1,5,'wood');
  function stall(x,z,m){
    const h=street(x)+2;
    for(const j of [0,2])for(const i of [-2,2])post(x+i,h-1,z+j,4);
    for(let i=-2;i<=2;i++){
      box(x+i,h+2.8,z-.1,1,.38,3.5,i%2?'linen':m);
      box(x+i,h+2.4,z+3.14,1,.5,.27,i%2?'linen':m);
    }
    box(x-2,h,z+1,5,.46,1.6,'plank');crate(x+1,h+.47,z+1,'straw');
  }
  stall(-7,9,'red');stall(8,9,'tile');
  for(let x of [-24,-10,4,18,32]){
    const y=street(x)+1;post(x,y,14,3.8);box(x+.24,y+3.48,14.32,1.8,.32,.36,'oak');lamp(x+1.77,y+2.8,14.52);
  }
  for(const x of [-26,-12,-4,-1,10,21,30])person(x+.5,street(x)+1,12.8,x===-1?'cobalt':'purple');
  // Ordinary gravity acts on every addition made by visitors. A pale catwalk
  // runs outside the old eaves. At trade landings the two faces are level.
  if(withWalkway){
    for(let x=-31;x<=32;x++){
      const y=street(x)+5;
      const wide=abs(x-1)<4||abs(x-24)<3||abs(x+16)<3;
      box(x,y,wide?13.7:15.7,1,.48,wide?4.4:2.4,'deck');
      if(x<32 && street(x+1)<street(x)){
        box(x+.93,y-.52,15.7,.14,.52,2.4,'oak');
        box(x+.89,y-2.1,17.87,.18,1.15,.24,'oak');
        box(x+.5,y-.5,15.7,.43,.5,2.16,'plank');
      }
      box(x,y+.4,17.95,1,.3,.24,'oak');
      box(x,y-1.1,17.9,1,.16,.17,'oak');
      if(x%2===0)box(x+.26,y-1,17.88,.16,1,.2,'oak');
      if((x%8===0&&x!==0)||x===-3||x===3){
        box(x+.4,y-6,17.65,.16,6,.17,'iron');box(x+.38,y-6,15.8,.18,6,.17,'iron');
        box(x+.21,y+.47,15.32,.54,.37,3.15,'spruce');lamp(x+.46,y+.92,18.16);
      }
    }
    person(1.4,street(1)+5,14.75,'red',1,true);
    for(let i=0;i<9;i++)box(31,street(31)+4.34-i*.77,15.4,1.6,.17,.29,'deck');
    for(const x of [31,32.44])box(x,street(31)-2,15.4,.16,7.36,.25,'oak');
  }
  return mesh();
}
return {camp,village};
})();
