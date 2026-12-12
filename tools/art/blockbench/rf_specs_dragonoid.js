// A faceted forehead gem and paired bat wings for a player, front at -Z.
(function () {
  const RF = window.RF;
  RF.specs = RF.specs || {};
  const cube = (x,y,z,w,h,d,mat) => ({f:[x,y,z],s:[w,h,d],mat});
  for (const [name,ramp] of Object.entries({
    garnet:[0xff9793,0xf44359,0xbf143c,0x720e33],
    spar:[0x76509d,0x513671,0x351f51,0x211339],
    silk:[0xe7cbff,0xc6a1ed,0x9f73d0,0x704da1]
  })) {
    RF.materials[name]=(x,y,w,h)=>{
      const rgb=ramp[x+y===0?0:y===h-1?3:x===0?1:2];
      return [0,255,[rgb>>16,rgb>>8&255,rgb&255]];
    };
  }
  for (let i=0;i<3;i++) {
    const gem=['gem_facet','gem_spire','gem_blade'][i];
    const base=[2,1,3][i];
    const cubes=[cube(-base/2,29,-5.5,base,2,2,'garnet'),cube(-.5,30,-6,1,2,2,'garnet'),
      cube(-.5,31,-7,1,[2,4,1][i],[2,2,3][i],'garnet')];
    RF.specs[gem]={name:gem,kind:'piece',tex:[32,32],mounts:{head:[{n:'gem',o:[0,30,-4],r:[-10-i*5,0,0],cubes}]}};
    const wing=['violet_bat','violet_arch','violet_fold'][i];
    const bones=[-1,1].map(s=>{
      const panels=[];
      for(let k=0;k<14;k++) {
        const x=s>0?k+2:-k-3;
        const z=3.2+k*[.32,.23,.48][i];
        const top=Math.round([27,30,24][i]-Math.abs(6-k)*[.85,1.15,.65][i]);
        const bottom=Math.round([14,17,10][i]+[0,2,3,3,2,0][k%6]+Math.max(0,k-11));
        const h=Math.max(1,top-bottom);
        panels.push(cube(x,bottom,z,1,h,1,k%6===0?'spar':'silk'),cube(x,bottom+h,z,1,1,1,'spar'));
      }
      panels.push(cube(s>0?1:-3,19,2,2,3,2,'spar'));
      return {n:s<0?'right':'left',o:[2*s,20,3],r:[0,s*[5,10,36][i],0],cubes:panels};
    });
    RF.specs[wing]={name:wing,kind:'piece',tex:[128,64],mounts:{body:bones}};
  }
})();
