// Original storm drake. All the silhouette options share the skeleton. Load after rf_lib.
(function () {
  const RF = window.RF;
  const ramps = {
    midnight: [0x485c80, 0x293955, 0x19243b, 0x10162a],
    plate: [0xe6f7ff, 0xb1cee1, 0x86a8c7, 0x5978a1],
    sail: [0x97cfea, 0x67a9d6, 0x467bb2, 0x2c5088],
    ivory: [0xfffaeb, 0xeaddbd, 0xbfae94, 0x877971],
    coal: [0x364665, 0x222c44, 0x12192c, 0x0a1020],
    ember: [0xff641e, 0xff932c, 0xff5218, 0xf33312]
  };
  for (const [key, ramp] of Object.entries(ramps)) {
    RF.materials[key] = (x,y,w,h) => {
      const rim = (x === w-1 && w > 1) || (y === h-1 && h > 1);
      const scale = key === 'midnight' && ((x + (y & 2)) % 4 === 1 && y % 3 === 1);
      const i = rim ? 3 : x+y === 0 ? 0 : scale || x+y < (w+h)*.45 ? 1 : 2;
      const c = ramp[i];
      return [0,255,[c>>16,c>>8&255,c&255]];
    };
  }
  const B = (n,o,cubes=[],kids=[],r) => ({n,o,cubes,kids,r});
  const C = (x,y,z,w,h,d,mat='midnight') => ({f:[x,y,z],s:[w,h,d],mat});
  const sides = fn => [-1,1].flatMap(s => fn((x,y,z,w,h,d,m) => C(s<0 ? -x-w : x,y,z,w,h,d,m),s));
  const face = [C(-3,20,-9,6,5,6),C(-2,20,-13,4,2,5),C(-2,19,-12,4,1,5,'coal'),
    ...sides(c=>[c(1,21,-13.1,1,1,1,'coal'),c(2,23,-10,1,1,4,'coal'),
      c(1.4,19.4,-12.3,1,1,1,'ivory'),c(1.4,19.3,-10.5,1,1,1,'ivory')])];
  const crown = ['swept','lyre','lance'].map((style,i) => B('drake_'+style,[0,24,-5],
    sides(c => [c(1,24,-6,2,2,4,'ivory'),c(2,25,-3,1,2,3,'ivory'),
      c([2,3,2][i],26,-1,1,[2,4,1][i],[4,2,6][i],'ivory'),
      c(2,22,-5,2,2,4,'ivory'),c(3,23,-2,1,1,4,'ivory'),
      c([4,3,3][i],23,1,1,[1,2,1][i],[2,1,4][i],'ivory')])));
  const eyes = ['full','slit','iris_dark','white_iris'].map(style =>
    B('ember_'+style,[0,22,-8],sides(c=>[
      c(1,22,-9.1,1,1,1,style==='slit'?'coal':style==='white_iris'?'ivory':'ember'),
      c(2.1,22,-9.1,1,1,2,style==='iris_white'?'ivory':style==='iris_dark'?'coal':style==='iris'?'midnight':'ember')])));
  // the head is carried out on a long neck: moved up and forward from where the face and crown were drawn
  const lift = (b,dy,dz) => ({...b,o:[b.o[0],b.o[1]+dy,b.o[2]+dz],
    cubes:b.cubes.map(c=>({...c,f:[c.f[0],c.f[1]+dy,c.f[2]+dz]})),kids:b.kids.map(k=>lift(k,dy,dz))});
  const head = lift(B('head',[0,21,-5],face,[...crown,...eyes]),1,-4);
  // four segments leaning forward, light plates down the throat, a row of dark spines up the back of it
  const neck = B('strike',[0,13,-2],[C(-2,13,-6,4,6,5),C(-2,17,-7,4,5,4),C(-1.8,21,-10,3.6,3.5,4),C(-1.8,22.5,-12.5,3.6,3.5,4),
    ...[0,1,2,3,4,5].map(i=>C(-1.5,13+i*2,-6.3-i*.7,3,2,2,'plate')),
    ...[0,1,2,3,4].map(i=>C(-1,15+i*2,-2-i,2,2,4,'coal'))],[head]);
  const body = [C(-4,7,-3,8,7,9),C(-4,11,-5,8,5,6),C(-3,6,0,6,3,6),
    C(-3,10,-5.4,6,3,2,'plate'),C(-2.5,8,-4.4,5,3,2,'plate'),C(-2,6,-3.5,4,3,2,'plate'),
    C(-2,5.8,-2,4,2,5,'plate'),...sides(c=>[c(3,14,-3,2,4,2,'ivory'),c(4,16,-2,1,3,2,'ivory'),
      c(4,14,-1,2,3,2,'ivory'),c(5,15,0,1,3,2,'ivory'),c(4,13,1,2,3,2,'ivory')])];
  const legs = sides((c,s)=>{
    const end=s<0?'r':'l';
    const claws = (x,y,z) => [0,1.45,2.9].map(i=>c(x+i,y,z,1,1,2,'ivory'));
    return [B('leg_b'+end,[s*4,10,4],[c(3,5,1,4,7,6),c(3,2,4,3,5,3),c(3,0,1,4,3,5),...claws(3,0,0)]),
      B('leg_f'+end,[s*4,14,-3],[c(3,9,-5,3,6,3),c(4,8,-7,2,3,4),c(3,6,-8,4,3,3),
        c(4,10,-3,1,1,4,'ivory'),...claws(3,5.5,-9)],
      // the grip of a held item, in the right claw: it follows the foreleg through the walk and the strike
      s>0 ? [B('held',[5,6,-9],[],[],[0,70,0])] : [])];
  });
  const spines = ['jagged','ridge','saw'].map((kind,i)=>B('drake_'+kind,[0,12,0],
    [0,1,2,3].flatMap(k=>[C(-1,13-k*.4,k*2,2,[4,2,5-k][i],2,'coal'),
      C(-.5,14-k*.4,k*2+1,1,[4-k%2,1,5-k][i],2,'coal')])));
  const tails = ['spined','rising','low'].map((kind,i)=>B('tail_'+kind,[0,9,4],
    [0,1,2,3,4].flatMap(k=>{
      const w=5-k, y=[7-k,7+k,7-1.6*k][i];
      return [C(-w/2,y,5+2*k,w,w,3), C(-.5,y+w-.5,6+2*k,1,2,2,k%2?'ivory':'coal')];
    })));
  const wings = sides((c,s)=>['bat','falcon','mantle'].map((kind,i)=>{
    const sail=[];
    for(let k=0;k<12;k++) {
      const top=[22,24,19][i]-Math.abs(5-k)*[1,1.4,.6][i];
      const bottom=[10,12,7][i]+[0,2,3,3,2][k%5]+Math.max(0,k-10)*2;
      const h=Math.max(1,Math.round(top-bottom));
      sail.push(c(4+k,bottom,3+k*.32,1,h,1,k%5===0?'coal':'sail'),c(4+k,bottom+h,3+k*.32,1,2,1,'coal'));
    }
    return B('wing_'+kind+(s===1?'_l':'_r'),[s*3,14,3],sail,[],[0,0,s*[0,-12,18][i]]);
  }));
  RF.specs = RF.specs || {};
  RF.specs.storm_drake = {name:'storm_drake',kind:'model',tex:[256,256],tint:'#ffffff',
    mounts:{root:[B('torso',[0,9,1],body,[neck,...legs,...tails,...spines,...wings])]}};
})();
