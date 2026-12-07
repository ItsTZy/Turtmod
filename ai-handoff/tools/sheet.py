import sys,glob
from PIL import Image
S=sys.argv[1]; pat=sys.argv[2]; out=sys.argv[3]
fs=sorted(glob.glob(S+'/'+pat), key=lambda p:(len(p),p))
ims=[Image.open(f).convert('RGB') for f in fs]
# crop right 55% where preview lives
cw,ch=ims[0].size
crop=[im.crop((int(cw*0.40),int(ch*0.08),int(cw*0.98),int(ch*0.92))).resize((560,420)) for im in ims]
cols=3; rows=(len(crop)+cols-1)//cols
sh=Image.new('RGB',(cols*560,rows*420))
for i,c in enumerate(crop): sh.paste(c,((i%cols)*560,(i//cols)*420))
sh.save(out); print(len(fs))
