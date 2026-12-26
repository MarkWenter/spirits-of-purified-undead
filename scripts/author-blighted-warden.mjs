// Native pixel atlas + rig authoring source for the Blighted Warden. Run with Node at the repo root.
// Blockbench faces -Z. In Java the X and Y axes are reversed. Lengths are model pixels.
import { mkdirSync, writeFileSync } from 'node:fs';
import { createHash } from 'node:crypto';
import { deflateSync } from 'node:zlib';
const dir='src/main/resources/assets/purified_undead', src='visual-assets/warden';
for(const path of [src,dir+'/models/entity',dir+'/textures/entity'])mkdirSync(path,{recursive:true});
function png(size, pixels) {
  function chunk(tag, data) {
    const b=Buffer.alloc(12+data.length); b.writeUInt32BE(data.length); b.write(tag,4);data.copy(b,8);
    let c=-1;
    for(let i=4;i<b.length-4;i++){c^=b[i];for(let j=0;j<8;j++)c=(c>>>1)^((c&1)?0xedb88320:0);}
    b.writeUInt32BE((c^-1)>>>0,b.length-4);return b;
  }
  const head=Buffer.from([0,0,0,0,0,0,0,0,8,6,0,0,0]); head.writeUInt32BE(size);head.writeUInt32BE(size,4);
  const raw=Buffer.alloc((4*size+1)*size);
  for(let i=0;i<size;i++)pixels.copy(raw,(4*size+1)*i+1,i*size*4,(i+1)*size*4);
  return Buffer.concat([Buffer.from('89504e470d0a1a0a','hex'),chunk('IHDR',head),chunk('IDAT',deflateSync(raw)),chunk('IEND',Buffer.alloc(0))]);
}
let counter=0;
function id() {
  const h=createHash('sha256').update('scarlet-choir/'+counter++).digest('hex');
  return [h.slice(0,8),h.slice(8,12),'4'+h.slice(13,16),'a'+h.slice(17,20),h.slice(20,32)].join('-');
}
const S=256, ink=Buffer.alloc(4*S*S), shine=Buffer.alloc(4*S*S);
const {max,min,round,abs,sin,cos,PI,hypot,atan2,floor}=Math;
const paint=(colors)=>colors.split(' ').map(x=>parseInt(x,16));
const skin=paint('060b16 0c1321 101e2b 112c36 153a42 1d5150 24716b 32a497 5cdcc5 b1f5d0');
const clot=paint('140a18 23111d 331725 4e202c 652d37 88424a a85859 c8796b e89b79');
const sinew=paint('1c0e1a 2d1622 421b2b 592134 7b2d40 9b4151 c25f5e d68672');
const bone=paint('281724 472733 633f43 86635d a4846d c6a382 dbc099 f3ddb7');
const red=paint('130510 340718 5c071b 8e0d24 c8192a f53130 ff7848 ffd7a3');
const web=paint('0d0a17 180e1c 281222 33172b 421d31 582338 6c3044 863a4a 9d4852');
const at=(pal,i)=>pal[min(pal.length-1,max(0,round(i)))];
function noise(x,y,k=0){
  let n=Math.imul(x+137*k,374761393)+Math.imul(y-27*k,668265263);
  n=Math.imul(n^(n>>>13),1274126177); return ((n^(n>>>16))>>>0)/4294967296;
}
function pigment(mat,face,x,y,w,h,seed) {
  const side=face==='east'||face==='west', front=face==='north', back=face==='south', top=face==='up';
  const u=(x+.5)/w,v=(y+.5)/h, edge=min(x,w-1-x,y,h-1-y),lit=top?1:face==='down'?-1:0;
  const n=noise(x,y,seed), grain=(n-.5)*1.65+(noise(x>>1,y>>1,seed)-.5)*1.2;
  const vein=abs(x-floor((.30+.24*sin(y*.34+seed))*w+sin(y*.69+seed*.7)));
  if(mat.startsWith('web')){
    if(!front&&!back)return;
    const s=mat.endsWith('R')?1:-1;
    const t=((front?1:-1)*s>0?1-u:u);
    const inside=mat.startsWith('webIn');
    const bend=sin(t*PI);
    const high=inside?.493-.43*t:.065+.35*t-.064*bend;
    const arc=inside?t*2:t*3;
    const trim=abs(sin(PI*arc));
    let low=inside?.91-.29*trim+.06*t:1-.32*trim-.40*t**3;
    if(s<0)low-=.04*sin(t*7+2);
    if(v<high||v>low-.05*noise(floor(t*w),2,seed))return;
    const a=t*29, b=v*38;
    const hole=(i,j,r)=>hypot((a-i)*1.25,b-j)<r;
    if(!inside&&(hole(6,18,2)||hole(16,23,1.9)||hole(24,18,1.3)||hole(4,30,1.5)||hole(14,12,1.3)))return;
    const f=(v-high)/(low-high);
    const ridge=sin((t*2+.06*sin(v*5))*14+3*f);
    let val=5.6-3*f+1.1*ridge+grain*.5;
    if(1-f<.08)val=1;
    if(abs(ridge)<.18&&v<low-.05)val-=1.4;
    if(abs(sin((t+.04*sin(v*6))*22+f*3))<.12&&f<.7)return at(red,3+grain);
    return at(web,val);
  }
  if(mat==='scythe'||mat==='talon'||mat==='rib'||mat==='ivory'){
    const light=mat==='scythe'?3.4:mat==='rib'?5.1:4.45;
    return at(bone,light+grain+lit+1.35*sin(u*PI)-1.3*v+(x===0?-1:0));
  }
  if(mat==='blood')return at(red,4.2+grain);
  if(mat==='nerve')return at(red,(edge===0?2:4)+grain);
  if(mat==='sonar'||mat==='tip'||mat==='branch'){
    let val=mat==='sonar'?6.3:mat==='tip'?8:3.2;
    return at(skin,val+grain+lit+.8*sin(PI*u)-1.5*v);
  }
  if(mat==='lash'||mat==='tendon'||mat==='spine'){
    if((front||back)&&vein===0&&v<.91)return at(red,4+grain);
    return at(sinew,(mat==='spine'?2:3)+2*sin(u*PI)+grain+lit-.95*v);
  }
  if(mat.startsWith('orb')||mat==='cyst'||mat==='swell'){
    const k=mat==='cyst'?-1:mat==='swell'?.8:0;
    const a=(u-.5)*2,b=(v-.5)*2, radius=hypot(a,b);
    const fold=sin(atan2(b,a)*4+radius*4+seed);
    const eye=mat.startsWith('orb')&&(front||back||mat==='orbSide'&&side);
    if(eye){
      const X=x-floor(w/2),Y=y-floor(h/2),r=abs(X)*1.35+abs(Y)*.92;
      const ring=hypot(X*1.25,Y);
      const iris=w>=7 ? 2 : 1.3;
      if(ring<=iris) {
        if(X===0&&Y===-1)return red[6];
        return red[X===0?5:Y>=0?3:4];
      }
      if(ring<iris+1.35)return red[0];
      if(ring<iris+2&&Y>0)return clot[6];
    }
    return at(clot,6+k+lit-radius*2.55-b*.95+grain*.83+fold*.55-(edge===0?.75:0));
  }
  const base=3.25+lit+grain*.9+(1-v)*.7-(edge===0?.62:0);
  if(mat==='head'&&front){
    // Sightless brow with a hollow, broken lower jaw.
    const dx=abs(x-7.5), rim=6+floor(dx*dx*.088);
    if(y>=rim && y<15 && dx<7) {
      if(y===rim||y===14&&dx<6)return at(bone,3+grain);
      if(y===rim+1&&x%3===1||y===13&&x%4<2)return at(bone,5+grain);
      if(y===12&&dx<3)return at(clot,2+grain);
      if(y===11&&x>=5&&x<9)return at(red,1+grain);
      return 0x070811;
    }
    if(x>11&&abs(x-15+floor(y*.54))<=1)return at(red,2+grain);
    if(y<=3&&n>.78)return skin[6];
    if(x>=11&&y<3&&n>.45)return red[3];
    return at(skin,base-(y>3?1:0));
  }
  if(mat==='chest'&&front){
    const a=abs(x-8.5),b=y-9,dist=hypot(a,b*.77);
    if(dist<5.6) {
      if(b===-1&&a===.5)return skin[1];
      if(a<=1.5&&abs(b)<3)return at(skin,abs(b)<1?9:7);
      if(b===3&&a<1.5)return skin[8];
      if(dist<3.2)return at(skin,5+grain);
      if(dist<4.4&&n>.6)return at(skin,7+grain);
      return skin[0];
    }
    if(abs(a-6)<.98&&y>1&&y<16)return at(bone,5+grain);
  }
  if(mat==='forearm'&&v>.81&&x%3===1)return at(bone,3+grain);
  if(mat==='leg'&&v>.77)return at(skin,1.6+grain);
  const line=vein===0||(vein===1&&sin(y*.59+seed)<.15);
  if(line&&(mat!=='head'||x>w/2)&&v<.88)return at(red,vein===0?3.8+grain:.7);
  if((vein===1||vein===2)&&y%5<3)return at(clot,1+grain);
  if(n>.913&&v<.8)return at(skin,6.2+grain);
  return at(skin,base);
}

const joints=[], byName=new Map(), uvList=new Map(), elements=[];
const zero=[0,0,0],sub=(a,b)=>a.map((v,i)=>v-b[i]),add=(a,b)=>a.map((v,i)=>v+b[i]);
const half=a=>a.map(x=>x/2);
function joint(name,parent,origin,rotation=zero) {
  if(byName.has(name))throw Error(name);
  const node={name,parent,origin,rotation,boxes:[],uuid:id()};
  joints.push(node);byName.set(name,node);return node;
}
function box(node,mat,center,size,variant=0){
  if (size.some(n=>n<1||!Number.isInteger(n))) throw Error(node.name+" invalid box");
  const from=sub(center,half(size)),to=add(center,half(size));
  const key=[mat,...size,variant].join('/');
  if(!uvList.has(key)){
    const [w,h,d]=size;
    uvList.set(key,{mat,w,h,d,W:2*(w+d),H:d+h,seed:uvList.size+1});
  }
  const o={from,to,uv:uvList.get(key),mat,uuid:id()};
  node.boxes.push(o);elements.push({...o,node});
}
function rod(parent,name,mat,A,B,width,depth=width){
  // Model bars point along local +Y.
  const [x,y,z]=sub(B,A),len=hypot(x,y,z);
  const j=joint(name,parent,A,[atan2(z,hypot(x,y))*180/PI,0,-atan2(x,y)*180/PI]);
  box(j,mat,add(A,[0,len/2,0]),[width,round(len+.55),depth]);
  return j;
}
function cluster(parent,name,center,r,tilt,eye='orb'){
  const j=joint(name,parent,center,tilt);
  box(j,eye,center,[r-1,r,r],name.length%3);
  box(j,'cyst',center,[r+1,r-2,r-2]);
  box(j,'swell',add(center,[0,.15,0]),[r-2,r+1,max(1,r-3)]);
  if(r>=7){
    const fold=joint(name+'_fold',j,center,[0,0,38]);
    box(fold,'cyst',center,[round(r*.83),round(r*.80),r-1]);
  }
  return j;
}
const root=joint('bone',null,zero);
const body=joint('body',root,[0,21,0]);
box(body,'chest',[0,23.5,1.5],[18,21,11]);
const head=joint('head',body,[0,34,0]);
box(head,'head',[0,42,0],[16,16,10]);
box(head,'branch',[0,34.7,-3.8],[13,2,4]);
cluster(head,'temple',[7,44,1],6,[-13,15,18]);
cluster(head,'temple_seed',[5.5,47.6,1],3,[6,-11,-8],'swell');
cluster(head,'brow_sore',[6.7,48.1,-3.8],4,[-14,-11,-20]);
cluster(body,'hump',[1,33,7],10,[16,14,-11],'orbSide');
cluster(body,'vertebra',[1,24,7],8,[0,22,17]);
cluster(body,'haunch',[-3,17,6],6,[11,2,6],'cyst');
cluster(body,'heart_scab',[-6,19,-4],5,[-6,14,7]);
for(const s of [1,-1]) {
  const R=s===1,p=R?'right':'left',point=(x,y,z)=>[x*s,y,z];
  function bar(parent,label,mat,a,b,w,d){return rod(parent,p+'_'+label,mat,point(...a),point(...b),w,d)}
  const ear=joint(p+'_tendril',head,point(8,46,0));
  bar(ear,'feel_root','branch',[7,43,0],[16,47,0],4,4);
  bar(ear,'feel_elbow','sonar',[15,46,0],[18,54,-1],3,3);
  bar(ear,'feel_hook','sonar',[18,53,-1],[15,58,-1],2,2);
  bar(ear,'feel_point','tip',[15,57,-1],[12,58,-1],1,1);
  bar(ear,'feel_fork','branch',[16,49,0],[21,50,-1],2);
  bar(ear,'feel_spur','tip',[21,50,-1],[23,54,-1],1);
  bar(ear,'feel_fork2','sonar',[12,45,-.3],[12,51,-1],2);
  bar(ear,'feel_cap','tip',[12,51,-1],[10,53,-1],1);
  bar(ear,'feel_lobe','sonar',[9,43,0],[14,41,-1],2);
  bar(head,'mandible','ivory',[6.5,35,-4.8],[7.4,39,-5.2],2);
  bar(head,'jaw','talon',[7.4,39,-5.2],[6,41,-5.4],1);
  const rib=joint(p+'_ribcage',body,point(7,23,-4));
  for(let k=0;k<4;k++){
    const y=31-4*k,dx=[3,4,3,2][k];
    bar(rib,'rib'+k,'rib',[8,y+.5,-4],[dx,y-1.3,-5.8],2,2);
    bar(rib,'ribtip'+k,'ivory',[dx,y-1.3,-5.8],[dx-1,y-2.3,-5.9],1);
  }
  const leg=joint(p+'_leg',root,point(5.9,13,0));
  box(leg,'leg',point(5.9,6.5,0),[6,13,6],+R);
  box(leg,'branch',point(5.9,2,-1),[7,4,7]);
  box(leg,'sonar',point(6,3.5,-4.4),[4,1,1]);
  if(!R)cluster(leg,'shin',point(7,8,-2),5,[9,7,-26],'cyst');
  bar(ear,'feeler_line','tip',[16,49,-1.2],[17.4,53,-2],1);
  const arm=joint(p+'_arm',body,point(13,34,1));
  box(arm,'forearm',point(13,20,1),[8,28,8],+R);
  box(arm,'branch',point(13.6,9,.7),[9,7,9]);
  bar(arm,'back_spur','spine',[14,16,3],[16,22,7],3);
  bar(arm,'back_spur_tip','ivory',[16,22,7],[16,25,7],1);
  for(let i=0;i<3;i++){
    const x=10.4+3*i;
    bar(arm,'claw'+i,'talon',[x,8,-2],[x,3+abs(i-1),-3.5],2,2);
    bar(arm,'nail'+i,'ivory',[x,3+abs(i-1),-3.5],[x-.3,2+abs(i-1),-2],1);
  }
  cluster(arm,p+'_deltoid',point(14,32,1),R?12:9,[-21,-s*12,-s*13],'orbSide');
  cluster(arm,p+'_socket',point(17,27,-1),R?7:6,[12,-s*28,-s*19]);
  cluster(arm,p+'_knuckle',point(16,14,-2),R?7:9,[6,-s*24,s*9],'orbSide');
  cluster(arm,p+'_knuckle_b',point(12,13,-3),5,[16,10,s*19],'swell');
  cluster(arm,p+'_elbow',point(15,20,4),6,[-14,-s*10,4],'orbSide');
  bar(arm,'vein','nerve',[14,10,-4],[11,19,-3],1);
  bar(arm,'knuckle_tusk','scythe',[18,15,-1],[21,21,1],3);
  bar(arm,'knuckle_tip','ivory',[21,21,1],[20,24,1],1);
  bar(arm,'strap','tendon',[11,28,-3],[16,22,-3.4],2);
  if(R){
    cluster(arm,'crowning_boil',point(13.3,37,-2.6),7,[7,10,12]);
    cluster(arm,'crowning_scab',point(18,35,2),7,[0,14,-8],'swell');
    cluster(arm,'rupture',point(18,31,-3.6),5,[18,-34,27]);
    bar(arm,'hook','scythe',[17,35,1],[20,41,1],3);
    bar(arm,'hook2','ivory',[20,41,1],[19,44,0],1);
  }else{
    cluster(arm,'forearm_boil',point(17,17,1),7,[-8,18,11],'cyst');
    cluster(arm,'palm_heart',point(17,12,-4),6,[-5,23,29]);
    cluster(arm,'claw_sore',point(16,9,-2),5,[7,6,-10]);
  }
  // Telescoping whip nests inside the wrist between strikes.
  const wrist=joint(p+'_lash',arm,point(14,9,0));
  let base=wrist;
  for(let i=0;i<5;i++){
    const y=9-12*i;
    const seg=joint(p+'_link'+i,base,point(14,y,0),[180,0,0]);
    const w=[5,4,4,3,2][i];
    box(seg,'lash',point(14,y-6,0),[w,13,w],i);
    box(seg,'blood',point(14+w/2,y-5,0),[1,8-i,1]);
    if(i%2===0)box(seg,'orb',point(14,y-9,-.2),[w+1,5,w+1]);
    if(i===1||i===3)bar(seg,'barb'+i,'scythe',[14,y-8,0],[14.4,y-5,-4],2);
    if(i===4){
      bar(seg,'lash_tip','ivory',[14,y-10,0],[14.6,y-15,-3],2);
      bar(seg,'hook_tip','talon',[14.6,y-15,-3],[15,y-15,-6],1);
    }
    base=seg;
  }
  const graft=joint(p+'_graft',body,point(7,31,6));
  cluster(graft,p+'_trapezius',point(8,34,7),R?8:11,[14,s*23,-19],'orbSide');
  cluster(graft,p+'_bud',point(11,30,8),7,[-6,s*18,15],'orbSide');
  cluster(graft,p+'_bud2',point(8,26,7),5,[2,6,-24],'swell');
  const wing=joint(p+'_wing',graft,point(8,31,8),[0,-s*23,R?7:-6*s]);
  const sail=joint(p+'_fan',wing,point(27,48,8),[0,-s*12,R?2:s*-5]);
  box(wing,'webIn'+(R?'R':'L'),point(17.5,29,8),[19,42,1]);
  box(sail,'webOut'+(R?'R':'L'),point(42,29,8),[30,42,1]);
  bar(wing,'wing_bone','spine',[8,31,8],[27,48,8],4,4);
  bar(wing,'wing_muscle','tendon',[9,32,6],[26,48,7],2,2);
  bar(wing,'wing_vein','nerve',[11,32,6],[24,44,6],1);
  cluster(wing,p+'_wing_gland',point(18,40,7),6,[7,0,16*s]);
  bar(wing,'inner_digit','spine',[18,40,8],[18,12,8],2,2);
  bar(wing,'inner_claw','scythe',[18,13,8],[16,9,8],1);
  cluster(sail,p+'_carpal',point(27,48,8),6,[0,30*s,-12*s],'orbSide');
  bar(sail,'thumb','talon',[27,48,8],[29,54,8],2);
  bar(sail,'spur','ivory',[29,54,8],[27,56,8],1);
  bar(sail,'leading_edge','spine',[27,48,8],[44,43,8],3,3);
  bar(sail,'outer_edge','spine',[43,43,8],[56,33,8],2,2);
  bar(sail,'outer_hook','scythe',[56,33,8],[58,27,8],1);
  for(let i=0;i<3;i++){
    const x=27+10*i,y=[9,10,14][i];
    bar(sail,'finger'+i,'spine',[27+i*3,47,8],[x,y,8],i===0?3:2,2);
    bar(sail,'digit'+i,'tendon',[27+i*3,47,7],[x,y,7],1);
    bar(sail,'point'+i,'scythe',[x,y+.4,8],[x-1,y-4,8],1);
  }
}
// The crown stays nested in the torso at rest. Its animation expands it after actual contact.
const impact=joint('impact_crown',root,[0,22,1]);
for (let i=0;i<14;i++){
  const a=i*360/14;
  const j=joint('splinter_'+i,impact,[0,22,1],[-27-(i%4)*7,a,0]);
  box(j,i%3===0?'branch':'spine',[0,23,1],[2,2,2]);
  box(j,i%3===0?'sonar':'tendon',[0,25,1],[1,2,1]);
  box(j,i%3===0?'sonar':'blood',[0,26.4,1],[1,1,1]);
}
// Pack shared, integer-texel box UV islands.
let col=0,row=0,height=0;
for(const tex of [...uvList.values()].sort((a,b)=>b.H-a.H||b.W-a.W)){
  if(col+tex.W>S){col=0;row+=height;height=0;}
  const {w,h,d,mat,seed}=tex;
  tex.uv=[col,row];const U=col+d,V=row+d;
  tex.faces={east:[col,V,d,h],north:[U,V,w,h],west:[U+w,V,d,h],
      south:[U+w+d,V,w,h],up:[U,row,w,d],down:[U+w,row,w,d]};
  for(const [face,[u,v,a,b]] of Object.entries(tex.faces)){
    for(let j=0;j<b;j++)for(let i=0;i<a;i++){
      const c=pigment(mat,face,i,j,a,b,seed);if(c===undefined)continue;
      const index=4*((v+j)*S+u+i);
      ink.writeUInt32BE((c*256+255)>>>0,index);
      if(red.slice(4).includes(c)||skin.slice(7).includes(c)){
        tex.lit=true;
        shine.writeUInt32BE((c*256+255)>>>0,index);
      }
    }
  }
  height=max(height,tex.H);col+=tex.W;
}
console.log('Atlas height',row+height);
if(row+height>S)throw Error('atlas overflow');
const diffuse=png(S,ink);
writeFileSync(dir+'/textures/entity/blighted_warden.png',diffuse);
writeFileSync(dir+'/textures/entity/blighted_warden_glow.png',png(S,shine));

const clips=[], animations=[];
function clip(name,duration,setup,loop=false){
  const tracks=[],animators={};
  function track(bone,channel,keys){
    const node=byName.get(bone);
    const a=animators[node.uuid]??={name:bone,type:'bone',keyframes:[]};
    const frames=keys.map(([t,x,y=0,z=0])=>{
      const bb=channel==='rotation'?[-x,-y,z]:channel==='position'?[-x,y,z]:[x,y,z];
      a.keyframes.push({channel,time:t/20,interpolation:'linear',uuid:id(),data_points:[{x:bb[0],y:bb[1],z:bb[2]}]});
      return [t,x,y,z];
    });
    tracks.push({bone,channel,frames});
  }
  setup((b,k)=>track(b,'rotation',k),(b,k)=>track(b,'position',k),(b,k)=>track(b,'scale',k));
  clips.push({name,duration,tracks});
  animations.push({uuid:id(),name,loop:loop?'loop':'once',length:duration/20,snapping:20,animators});
}
const both=fn=>{for(const s of [1,-1])fn(s,s===1?'right':'left')};
clip('pulse',48,(rot,pos,scale)=>both((s,p)=>{
  rot(p+'_wing',[[0,0,0,0],[7,1,2*s,s],[18,2,5*s,3*s],[26,1,3*s,s],[38,-2,-3*s,-2*s],[41,-1,-2*s,-s],[48,0,0,0]]);
  rot(p+'_fan',[[0,0,-3*s,-s],[12,1,2*s,0],[24,0,6*s,3*s],[36,-1,-8*s,-2*s],[48,0,-3*s,-s]]);
  scale(p+'_graft',[[0,1,1,1],[2,1,1,1],[7,1.04,1.06,1.02],[14,1,1,1],[19,1.03,1.04,1.02],[26,1,1,1],[48,1,1,1]]);
}),true);
clip('leap',32,(rot,pos,scale)=>{
  scale('impact_crown',[[0,.001,.001,.001],[21.99,.001,.001,.001],[22,1.1,1.1,1.1],
    [24,1.7,2.4,1.7],[27,1,.86,1],[29.95,1,.12,1],[30,.001,.001,.001],[32,.001,.001,.001]]);
  pos('impact_crown',[[0,0,-22,-1],[32,0,-22,-1]]);
  for(let i=0;i<14;i++){
    const a=i*PI/7;
    const spread=(t,r,y)=>[t,-sin(a)*r,y,-cos(a)*r];
    pos('splinter_'+i,[spread(0,7,0),spread(22,10,0),spread(24,14+(i%3),-.5),
        spread(27,36,-1),spread(29.95,43,-6),spread(30,44,-6),spread(32,40,-3)]);
  }
  pos('body',[[0,0,0,0],[4,0,-2,1],[7,0,-4,1],[9,0,2,0],[15,0,1,-1],[21,0,-1,-2],[22,0,-4,-2],[24,0,-3,0],[28,0,-1,0],[32,0,0,0]]);
  rot('body',[[0,0],[6,-24],[8,-12],[11,14],[15,-6],[20,-29],[22,-36],[25,-19],[32,0]]);
  rot('head',[[0,0],[6,15],[11,-10],[18,21],[22,18],[32,0]]);
  both((s,p)=>{
    rot(p+'_wing',[[0,0],[4,7,s*18,s*11],[7,0,s*28,26*s],[10,-13,-14*s,-24*s],[13,0,5*s,9*s],[16,5,18*s,25*s],[19,-7,-14*s,-20*s],[21,3,-20*s,-21*s],[23,10,7*s,17*s],[27,3,12*s,8*s],[32,0]]);
    rot(p+'_fan',[[0,0],[5,-11,20*s,5*s],[8,4,8*s,26*s],[11,-6,-8*s,-17*s],[14,4,24*s,16*s],[17,8,14*s,24*s],[20,-3,-14*s,-30*s],[23,4,6*s,2*s],[25,9,14*s,22*s],[32,0]]);
    rot(p+'_arm',[[0,0],[6,-35,0,s*14],[9,27,0,s*22],[13,144,0,-s*24],[17,172,0,-s*17],[20,118,0,-s*14],[22,74,0,-s*4],[24,67],[28,32],[32,0]]);
    rot(p+'_leg',[[0,0],[7,0,0,8*s],[12,-34+17*s],[17,-7+24*s],[21,8],[24,0,0,6*s],[32,0]]);
  });
});
clip('wheel_whip',50,(rot,pos,scale)=>{
  rot('body',[[0,0],[5,9,-15],[10,-9,8],[15,0,0],[20,-9,-8],[25,0,0],[30,-9,8],[35,0,0],[40,-9,-8],[44,-12,0],[50,0]]);
  rot('head',[[0,0],[5,-6,10],[10,7,-8],[20,7,8],[30,7,-8],[40,7,8],[50,0]]);
  both((s,p)=>{
    const offset=s>0?0:10;
    const keys=[[0,0,0,0]];
    if(offset)keys.push([6,15,0,-11],[10,19,0,-12]);
    for(let j=0;j<2;j++){
      const t=offset+20*j,k=-360*j;
      keys.push([t+4,k-67,0,18*s],[t+7,k-164,0,12*s],[t+9,k-235,0,4*s],
        [t+10,k-276,0,0],[t+12,k-337,0,6*s],[t+14,k-369,0,18*s]);
    }
    keys.push([offset+38,-712,0,7*s],[50,-720,0,0]);
    rot(p+'_arm',keys);
    rot(p+'_wing',[[0,0],[7,11,-25*s,14*s],[15,9,-29*s,s*9],[25,11,-27*s,s*13],[35,9,-29*s,s*9],[43,10,-20*s,s*6],[50,0]]);
    rot(p+'_fan',[[0,0],[9,0,-21*s,s*13],[24,0,-26*s,s*6],[40,0,-19*s,s*12],[50,0]]);
    const length=[[0,.001,.001,.001]];
    for(const hit of [offset+10,offset+30]){
      length.push([hit-5,.001,.001,.001],[hit-3,.68,.18,.68],[hit-1,1,.67,1],[hit,1,1,1],[hit+1,1,.53,1],[hit+2,.9,.18,.9],[hit+4,.001,.001,.001]);
    }
    length.push([50,.001,.001,.001]);
    scale(p+'_lash',length);
    for(let i=0;i<5;i++){
      const frames=[[0,-180,0,0]];
      for(const hit of [offset+10,offset+30]){
        frames.push([hit-5,-180],[hit-3,-146+i*2,0,3*s],[hit-1,-163+i*2,0,s*3],[hit,[-159,-202,-201,-181,-151][i],0,s*[5,-5,-5,6,7][i]],[hit+1,-204+i*5,0,-s*3],[hit+3,-211+i*3,0,-s*4],[hit+5,-180]);
      }
      frames.push([50,-180]);
      rot(p+'_link'+i,frames);
    }
  });
});
const model={size:S,bones:joints.map(j=>({name:j.name,parent:j.parent?.name,
  pivot:sub(j.origin,j.parent?.origin||[0,24,0]),rotation:j.rotation,lit:j.boxes.some(b=>b.uv.lit),
  boxes:j.boxes.map(b=>[...sub(b.to,j.origin).slice(0,2).map(x=>-x),b.from[2]-j.origin[2],...sub(b.to,b.from),...b.uv.uv])})),clips};
function json(x){return JSON.stringify(x,(k,v)=>typeof v==='number'?round(v*10000)/10000:v)}
writeFileSync(dir+'/models/entity/blighted_warden.json',json(model)+'\n');
const groups=new Map();
for(const j of joints){
  const {name,uuid,origin,rotation}=j;
  const group={name,uuid,origin,rotation,children:j.boxes.map(b=>b.uuid),isOpen:false};
  groups.set(name,group);if(j.parent)groups.get(j.parent.name).children.push(group);
}
const bb={meta:{format_version:'4.10',model_format:'free',box_uv:false},name:'Blighted Warden',resolution:{width:S,height:S},
  elements:elements.map(({from,to,node,uv,mat,uuid})=>({
    name:mat,type:'cube',uuid,from,to,origin:node.origin,box_uv:false,autouv:0,
    faces:Object.fromEntries(Object.entries(uv.faces).map(([name,[u,v,w,h]])=>
      [name,{texture:0,uv:name==='up'?[u+w,v+h,u,v]:name==='down'?[u+w,v,u,v+h]:[u,v,u+w,v+h]}]))
  })),outliner:[groups.get('bone')],textures:[{name:'blighted_warden.png',id:'0',uuid:id(),
    width:S,height:S,uv_width:S,uv_height:S,mode:'bitmap',source:'data:image/png;base64,'+diffuse.toString('base64')}],animations};
writeFileSync(process.argv[2]||src+'/秽鬼监守者.bbmodel',json(bb)+'\n');
console.log(joints.length,'joints',elements.length,'cubes',clips.map(c=>c.name));
