// Player-head mounts; the root is just inside the forehead, the tips rise clear of an iron helm.
(function () {
  const RF = window.RF;
  RF.specs = RF.specs || {};
  const horn = (x,y,z,w,h,d) => ({f:[x-w/2,y,z],s:[w,h,d],mat:'polish'});
  RF.materials.polish = (x,y,w,h) => {
    const grey = x+y === 0 ? 255 : x === w-1 && y > 0 && w > 1 ? 168 : y === h-1 && h > 1 ? 196 : 232;
    return [0,255,[grey,grey,grey]];
  };
  for (const slim of [false,true]) {
    for (const kind of ['pair','single','short']) {
      const name = (slim?'oni_':'ogre_')+kind;
      const xs = kind==='single' ? [0] : kind==='short' ? [-3,3] : [-2,2];
      const bones = xs.map((x,i)=>{
        const s=Math.sign(x);
        const wide=slim ? 1 : 2;
        const cubes = kind==='short' ?
          [horn(x,30,-4.5,wide,2,2),horn(x,31,-5,1,2,2),horn(x,32,-5,1,slim?1:2,1)] :
          [horn(x,29.5,-4.5,wide+1,wide+1,2),horn(x,30.5,-5,wide,2,2),
            horn(x+s*.5,32,-5.5,wide,2,2),horn(x+s*.5,33,-5.5,1,slim?2:3,1)];
        return {n:'point_'+i,o:[x,30,-4],r:[0,0,s*(kind==='short'?12:6)],cubes};
      });
      RF.specs[name]={name,kind:'piece',tex:[64,32],tint:kind==='short'?'#f3efdf':'#302d42',mounts:{head:bones}};
    }
  }
})();
