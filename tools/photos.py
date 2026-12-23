"""Draws the difficult pictures for photo.sh into the folder given."""
import os
import sys

import numpy as np
from PIL import Image

out = sys.argv[1]
os.makedirs(out, exist_ok=True)
rng=np.random.default_rng(4); W,H=1080,2520
yy,xx=np.mgrid[0:H,0:W].astype(np.float32)
def noise(s,seed):
    r=np.random.default_rng(seed); a=r.random((H//s+3,W//s+3)).astype(np.float32)*255
    return np.asarray(Image.fromarray(a.astype(np.uint8)).resize((W,H),3)).astype(np.float32)/255
def mix(a,b,t): return (np.array(a)[None,None]*(1-t[...,None])+np.array(b)[None,None]*t[...,None])
pics={}
# a bright window beside a dark wall
t=(xx>380+0.12*(yy-900)).astype(np.float32); pics['window']=mix((22,20,24),(240,236,228),t)
# leaves: small bright gaps in dark green
n=0.6*noise(46,1)+0.4*noise(17,2); pics['leaves']=mix((18,40,20),(205,225,150),np.clip((n-.5)*7,0,1))
# a mid-blue sky with clouds and a dark hill
c=np.clip((0.65*noise(240,3)+.35*noise(70,5)-.52)*5,0,1); s=mix((92,138,190),(238,242,246),c); h=(yy>1750-160*np.sin(xx/260)).astype(np.float32)
pics['sky']=s*(1-h[...,None])+np.array((26,38,24))*h[...,None]
for k in pics: pics[k]=np.clip(pics[k]+rng.normal(0,3,(H,W,1)),0,255).astype(np.uint8); Image.fromarray(pics[k]).save(f'{out}/{k}.jpg',quality=88)
