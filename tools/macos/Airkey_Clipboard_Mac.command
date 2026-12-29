#!/usr/bin/env bash
set -euo pipefail
P=""
for c in /opt/homebrew/bin/python3 /usr/local/bin/python3 "$(command -v python3 2>/dev/null||true)" /usr/bin/python3; do
 [ -x "$c" ]||continue;[ "$c" = "/usr/bin/python3" ]&&[ "$(uname)" = "Darwin" ]&&! xcode-select -p >/dev/null 2>&1&&continue;P="$c";break
done
[ -n "$P" ]||{ echo "No python3 (run: xcode-select --install)" >&2;exit 1;}
export AKS="$(cd "$(dirname "$0")"&&pwd)/$(basename "$0")"
exec "$P" -c 'import os;p=os.environ["AKS"];s=open(p,encoding="utf-8").read().split("\n###AK"+"CM###\n",1)[1];exec(compile(s,p,"exec"),{"__name__":"__main__","__file__":p})' "$@"
###AKCM###
import ctypes as ct,fcntl,os,plistlib,select,signal,struct,subprocess as sp,sys,tempfile,threading,time,zlib
from collections import deque
VER,PT="4.29.0","Clip-V2"
VID,PID,UP,V1M,MW,MP,IMGP,IMGMX=0x303A,0x4012,0xFF00,32768,131072,393216,122880,6
IMGH=b"\xffAKIMG\x01"
_ISEQ=0
EM={2:"NoPhone",3:"TooBig",4:"CRC",5:"Seq",6:"Busy",7:"BLEFail",8:"Upgrade App"}
FW="/System/Library/Frameworks/"
vp,lg,u32,i32,ul,bl,u64,u16,db=ct.c_void_p,ct.c_long,ct.c_uint32,ct.c_int32,ct.c_ulong,ct.c_bool,ct.c_uint64,ct.c_uint16,ct.c_double
CB=ct.CFUNCTYPE(None,vp,i32,vp,u32,u32,ct.POINTER(ct.c_uint8),lg)
CB_RM=ct.CFUNCTYPE(None,vp,i32,vp)
def bind(lib,specs):
 for n,a,r in specs:
  f=getattr(lib,n);f.argtypes=a
  if r is not ...:f.restype=r
def crc16(d):
 c=0xFFFF
 for b in d:
  c^=b<<8
  for _ in range(8):c=((c<<1)^0x1021 if c&0x8000 else c<<1)&0xFFFF
 return c
def dfz(r):o=zlib.compressobj(6,zlib.DEFLATED,-15);return o.compress(r)+o.flush()
def ifz(c,mx=MP):
 if not c:raise ValueError
 d=zlib.decompressobj(-15);o=d.decompress(c,mx+1)
 if len(o)>mx or d.unconsumed_tail:raise ValueError
 t=d.flush()
 if len(o)+len(t)>mx or not d.eof or not (o or t):raise ValueError
 return o+t
_FC=None
def fpid():
 global _FC
 try:
  if _FC is None:
   o=ct.CDLL("/usr/lib/libobjc.dylib");ct.CDLL(FW+"AppKit.framework/AppKit")
   bind(o,[("objc_getClass",[ct.c_char_p],vp),("sel_registerName",[ct.c_char_p],vp)])
   mp=ct.CFUNCTYPE(vp,vp,vp)(("objc_msgSend",o));mi=ct.CFUNCTYPE(i32,vp,vp)(("objc_msgSend",o))
   _FC=(mp,mi,o.objc_getClass(b"NSWorkspace"),o.sel_registerName(b"sharedWorkspace"),o.sel_registerName(b"frontmostApplication"),o.sel_registerName(b"processIdentifier"))
  mp,mi,wc,ss,sf,sp0=_FC;ws=mp(wc,ss);ap=mp(ws,sf) if ws else 0
  return int(mi(ap,sp0)) if ap else 0
 except:return 0
def mkf(cmd,mid,a=0,pl=b"",meta=None):
 b=bytearray(64);b[0]=0xCA;b[1]=cmd&255;b[2]=mid&255;b[3]=(len(pl) if meta is None else meta)&255;b[4]=a&255;b[5]=(a>>8)&255
 if pl:b[6:6+len(pl)]=pl
 return bytes(b)
def mks(mid,ln,fl=0,crc=None):
 b=bytearray(64);b[0]=0xCA;b[1]=1;b[2]=mid&255;b[3]=fl&255;b[4]=ln&255;b[5]=(ln>>8)&255;b[6]=(ln>>16)&255;b[7]=(ln>>24)&255
 if crc is not None:b[8]=67;b[9]=82;b[10]=crc&255;b[11]=(crc>>8)&255
 return bytes(b)
def fcap(r):
 if r and len(r)>=64 and r[60]==0x56 and r[61]==2:
  kb=r[62]|(r[63]<<8)
  if kb>=32:return min(kb*1024,MW)
 return V1M
class PA:
 def __init__(s):s.R()
 def R(s):s.on=False;s.mid=s.el=s.sq=s.fl=s.sp=0;s.b=bytearray()
 def feed(s,f):
  if len(f)<64 or f[0]!=0xCC:return None
  c,mid,m,a=f[1],f[2],f[3],f[4]|(f[5]<<8)
  if c==1:
   tl=f[4]|(f[5]<<8)|(f[6]<<16)|(f[7]<<24)
   if (m&~3) or tl<=0 or tl>MW:s.R();return("E",mid,2)
   s.on=True;s.mid=mid;s.fl=m;s.sp=fpid();s.el=tl;s.sq=0;s.b=bytearray();return None
  if c==4:
   if s.on and mid==s.mid:s.R()
   return None
  if c==2:
   if not s.on or mid!=s.mid:return None
   if a!=s.sq or m>58 or len(s.b)+m>s.el:s.R();return("E",mid,2)
   if m:s.b.extend(f[6:6+m])
   s.sq+=1;return None
  if c==3:
   if not s.on or mid!=s.mid:return None
   r,e,fl,sp0=bytes(s.b),s.el,s.fl,s.sp;s.R()
   if len(r)!=e:return("E",mid,2)
   if crc16(r)!=a:return("E",mid,1)
   if fl&2:
    try:r=ifz(r,MP)
    except:return("E",mid,1)
   elif len(r)>MP:return("E",mid,2)
   return("OK",mid,(r,fl,sp0))
class IO:
 def __init__(s):
  c=s.c=ct.CDLL(FW+"CoreFoundation.framework/CoreFoundation");i=s.i=ct.CDLL(FW+"IOKit.framework/IOKit");pu8=ct.POINTER(ct.c_uint8)
  bind(c,[("CFRelease",[vp],None),("CFRetain",[vp],vp),("CFStringCreateWithCString",[vp,ct.c_char_p,u32],vp),("CFNumberCreate",[vp,lg,vp],vp),("CFDictionaryCreateMutable",[vp,lg,vp,vp],vp),("CFDictionarySetValue",[vp,vp,vp],None),("CFSetGetCount",[vp],lg),("CFSetGetValues",[vp,ct.POINTER(vp)],None),("CFRunLoopGetCurrent",[],vp),("CFRunLoopRunInMode",[vp,db,bl],i32)])
  bind(i,[("IOHIDManagerCreate",[vp,u32],vp),("IOHIDManagerSetDeviceMatching",[vp,vp],None),("IOHIDManagerOpen",[vp,u32],i32),("IOHIDManagerClose",[vp,u32],i32),("IOHIDManagerCopyDevices",[vp],vp),("IOHIDDeviceRegisterInputReportCallback",[vp,pu8,lg,CB,vp],None),("IOHIDDeviceRegisterRemovalCallback",[vp,CB_RM,vp],None),("IOHIDDeviceScheduleWithRunLoop",[vp,vp,vp],None),("IOHIDDeviceUnscheduleFromRunLoop",[vp,vp,vp],None),("IOHIDDeviceSetReport",[vp,u32,lg,pu8,lg],i32)])
  s.kc=vp.in_dll(c,"kCFTypeDictionaryKeyCallBacks");s.vc=vp.in_dll(c,"kCFTypeDictionaryValueCallBacks");s.dm=vp.in_dll(c,"kCFRunLoopDefaultMode")
_IO=None
def get_io():
 global _IO
 if _IO is None:_IO=IO()
 return _IO
class Hid:
 _seq=0
 def __init__(s):s.io=get_io();s.mg=s.dv=None;s.ex=[];s.mgs=[];s.rm=False;s.ib=(ct.c_uint8*64)();s.rq=deque();s.pq=deque();s.cb=CB(s._in);s.rcb=CB_RM(s._rm)
 def _rm(s,*a):s.rm=True
 def _in(s,_c,_r,_s,_t,_i,p,l):
  if l>=64 and p:
   r=ct.string_at(p,64)
   if r[0]==0xCB:s.rq.append(r)
   elif r[0]==0xCC:s.pq.append(r)
 @classmethod
 def mid(k):k._seq=(k._seq+1)&255 or 1;return k._seq
 def __enter__(s):s.open();return s
 def __exit__(s,*a):s.close()
 def _open_up(s,up):
  c,i=s.io.c,s.io.i;mg=i.IOHIDManagerCreate(None,0)
  if not mg:return None,None
  d=c.CFDictionaryCreateMutable(None,0,ct.byref(s.io.kc),ct.byref(s.io.vc))
  if not d:c.CFRelease(mg);return None,None
  for kb,vi in((b"VendorID",VID),(b"ProductID",PID),(b"PrimaryUsagePage",up)):
   k=c.CFStringCreateWithCString(None,kb,0x08000100);n=i32(vi);v=c.CFNumberCreate(None,3,ct.byref(n))
   c.CFDictionarySetValue(d,k,v);c.CFRelease(k);c.CFRelease(v)
  try:i.IOHIDManagerSetDeviceMatching(mg,d)
  finally:c.CFRelease(d)
  if i.IOHIDManagerOpen(mg,0)!=0:c.CFRelease(mg);return None,None
  ds=i.IOHIDManagerCopyDevices(mg);dv=None
  if ds:
   try:
    if c.CFSetGetCount(ds)>0:arr=(vp*c.CFSetGetCount(ds))();c.CFSetGetValues(ds,arr);dv=c.CFRetain(arr[0])
   finally:c.CFRelease(ds)
  if not dv:
   try:i.IOHIDManagerClose(mg,0)
   except:pass
   c.CFRelease(mg);return None,None
  return mg,dv
 def open(s):
  c,i=s.io.c,s.io.i;s.mg,s.dv=s._open_up(UP)
  if not s.dv:s.close();raise RuntimeError("No ESP32")
  s.rm=False
  i.IOHIDDeviceRegisterInputReportCallback(s.dv,s.ib,64,s.cb,None)
  i.IOHIDDeviceRegisterRemovalCallback(s.dv,s.rcb,None)
  i.IOHIDDeviceScheduleWithRunLoop(s.dv,c.CFRunLoopGetCurrent(),s.io.dm)
  for up in(UP+1,UP+2):
   em,ed=s._open_up(up)
   if ed:s.mgs.append(em);s.ex.append(ed)
 def close(s):
  c,i=s.io.c,s.io.i
  if s.dv:
   for fn in(lambda:i.IOHIDDeviceUnscheduleFromRunLoop(s.dv,c.CFRunLoopGetCurrent(),s.io.dm),lambda:i.IOHIDDeviceRegisterInputReportCallback(s.dv,None,0,CB(0),None),lambda:i.IOHIDDeviceRegisterRemovalCallback(s.dv,CB_RM(0),None)):
    try:fn()
    except:pass
  for ed in s.ex:
   try:c.CFRelease(ed)
   except:pass
  s.ex=[]
  for em in s.mgs:
   try:i.IOHIDManagerClose(em,0)
   except:pass
   try:c.CFRelease(em)
   except:pass
  s.mgs=[]
  if s.mg:
   try:i.IOHIDManagerClose(s.mg,0)
   except:pass
  if s.dv:
   try:c.CFRelease(s.dv)
   except:pass
   s.dv=None
  if s.mg:
   try:c.CFRelease(s.mg)
   except:pass
   s.mg=None
 def _wfd(s,dv,f):
  if s.rm or not dv:raise RuntimeError("Unplugged")
  if s.io.i.IOHIDDeviceSetReport(dv,1,0,(ct.c_uint8*64).from_buffer_copy(f),64)!=0:raise RuntimeError("TX err")
 def wf(s,f):s._wfd(s.dv,f)
 def rsp(s,mid,to=2.0):
  dl=time.monotonic()+to
  while time.monotonic()<dl:
   if s.rm:raise RuntimeError("Unplugged")
   while s.rq:
    r=s.rq.popleft()
    if mid==0 or r[2]==mid:return r
   rem=dl-time.monotonic()
   if rem<=0:break
   s.io.c.CFRunLoopRunInMode(s.io.dm,min(0.05,rem),True)
 def hello(s,sec=12):b=bytearray(mkf(0x20,s.mid(),sec,meta=2));b[6]=2;s.wf(bytes(b))
 def ack(s,mid,st,ln=0):s.wf(mkf(0x21,mid,ln&65535,meta=st))
 def poll(s,to=0.03):
  if s.rm:raise RuntimeError("Unplugged")
  if not s.pq:s.io.c.CFRunLoopRunInMode(s.io.dm,to,True)
  if s.rm:raise RuntimeError("Unplugged")
  o=[]
  while s.pq:o.append(s.pq.popleft())
  if len(s.rq)>32:s.rq.clear()
  return o
 def ping(s):
  s.rq.clear();pid=s.mid();s.wf(mkf(0x10,pid));pr=s.rsp(pid,1.5)
  if not pr:return "No RSP"
  fl=pr[3];ln=(1+len(s.ex)) if (fl&64) else 1
  return f"Phone:{'ON' if fl&1 else 'OFF'} Clip:{'ON' if fl&2 else 'OFF'} V2:{'YES' if (fl&48)==48 else 'NO'} L:{ln} Cap:{fcap(pr)//1024}KB"
 def _send_wire(s,w,sf,ml=False):
  for at in range(2):
   s.rq.clear();mid=s.mid();c=crc16(w);s.wf(mks(mid,len(w),sf,c));sr=s.rsp(mid,2.0)
   if not sr:return False,"No ACK"
   if sr[1]!=0:
    if sr[1] in(4,5,6) and at==0:time.sleep(0.12);continue
    return False,EM.get(sr[1],f"Err {sr[1]}")
   devs=[s.dv]+(s.ex if (ml or bool(sr[3]&64)) and s.ex and len(w)>580 else [])
   nl=len(devs)
   if nl==1:
    for sq,off in enumerate(range(0,len(w),58)):s.wf(mkf(2,mid,sq,w[off:off+58]))
   else:
    errs=[];ts=[]
    def _run(li,dv):
     try:
      sq=li
      while True:
       off=sq*58
       if off>=len(w) or errs:break
       s._wfd(dv,mkf(2,mid,sq,w[off:off+58]));sq+=nl
     except Exception as e:errs.append(str(e))
    for li,dv in enumerate(devs):t=threading.Thread(target=_run,args=(li,dv),daemon=True);t.start();ts.append(t)
    for t in ts:t.join()
    if errs:return False,errs[0]
   s.wf(mkf(3,mid,c));fr=s.rsp(mid,min(90.0,max(12.0,12.0+len(w)/1000.0)))
   if not fr:return False,"Timeout"
   if fr[1]==1:return True,""
   if fr[1] in(4,5,6) and at==0:time.sleep(0.12);continue
   return False,EM.get(fr[1],f"Err {fr[1]}")
  return False,"Fail"
 def _caps(s):
  s.rq.clear();pid=s.mid();s.wf(mkf(0x10,pid));pr=s.rsp(pid,1.5);fv2=pv2=ml=False;cap=V1M
  if pr:
   fl=pr[3]
   if (fl&3)!=3:return False,("NoPhone" if not(fl&1) else "OldApp"),False,False,False,V1M
   fv2=bool(fl&16);pv2=bool(fl&32);ml=bool(fl&64);cap=fcap(pr)
  return True,bool(pr),fv2,pv2,ml,cap
 def send(s,t,renew=False):
  if not t:return False,"Empty"
  u=t.encode("utf-8")
  if len(u)>MP:return False,"Too large (>384KiB)"
  ext=False
  try:
   ok0,pr,fv2,pv2,ml,cap=s._caps()
   if not ok0:return False,pr
   v2=fv2 and pv2
   if not v2 and len(u)>V1M:return False,("Ping timeout" if not pr else ("Upgrade FW" if not fv2 else "Upgrade App"))
   w=u;sf=0
   if v2 and len(u)>=128:
    d=dfz(u)
    if d and len(d)<len(u):w=d;sf=1
   if len(w)>cap:return False,"Too large"
   if renew and len(w)>V1M:
    try:s.hello(90);ext=True
    except:pass
   ok,err=s._send_wire(w,sf,ml)
   return (True,f"OK {len(t)}") if ok else (False,err)
  finally:
   s.pq.clear()
   if ext and not s.rm:
    try:s.hello(12)
    except:pass
 def send_img(s,raw,ext_name,renew=False):
  if not raw:return False,"Empty"
  ext=False
  try:
   ok0,pr,fv2,pv2,ml,cap=s._caps()
   if not ok0:return False,pr
   pcap=min(IMGP,cap-64) if (fv2 and pv2 and pr) else (V1M-64)
   jpg,ow,oh=enc_img(raw,ext_name,pcap*IMGMX)
   if not jpg or len(jpg)>pcap*IMGMX:return False,"Image too large"
   parts=pack_img(jpg,ow,oh,pcap)
   nl=(1+len(s.ex)) if ml else 1
   if renew and (len(parts)>1 or (nl==1 and len(jpg)>V1M)):
    try:s.hello(90 if len(parts)>1 else 60);ext=True
    except:pass
   for idx,pk in enumerate(parts):
    if idx>0 and renew:
     try:s.hello(60)
     except:pass
    ok,err=s._send_wire(pk,0,ml)
    if not ok:return False,(f"P{idx+1}/{len(parts)}:{err}" if len(parts)>1 else err)
   kb=(len(jpg)+512)//1024;pt=f" ({len(parts)}p)" if len(parts)>1 else "";lt=f" [{nl}L]" if nl>1 else ""
   return True,f"IMG {ow}x{oh} {kb}KB{pt}{lt}"
  finally:
   s.pq.clear()
   if ext and not s.rm:
    try:s.hello(12)
    except:pass
_PB=None
_IMG_T=frozenset(("public.png","public.tiff","public.jpeg","NeXT TIFF v4.0 pasteboard type"))
_BAD_T=frozenset(("public.utf8-plain-text","NSStringPboardType","public.file-url","NSFilenamesPboardType","public.html","Apple HTML pasteboard type","public.rtf","NeXT Rich Text Format v1.0 pasteboard type","public.url","NSURLPboardType"))
QMAX=24
def is_pure_snip(ts):return bool(ts) and bool(_IMG_T.intersection(ts)) and not _BAD_T.intersection(ts)
def img_sig(raw):return ((zlib.crc32(raw)&0xFFFFFFFF) or 1) if raw else 0
class SQ:
 def __init__(s,mx=QMAX):s.mx=mx;s.q=deque();s.lk=threading.Lock();s.busy=False
 def enq(s,it):
  with s.lk:
   if len(s.q)>=s.mx:return False,len(s.q)
   s.q.append(it);return True,len(s.q)+(1 if s.busy else 0)
 def pop(s):
  with s.lk:
   if not s.q:return None,0
   s.busy=True;return s.q.popleft(),len(s.q)
 def done(s):
  with s.lk:s.busy=False;return len(s.q)
 def clear(s):
  with s.lk:n=len(s.q);s.q.clear();return n
def _pbr(fn,df):
 global _PB
 try:
  if _PB is None:
   o=ct.CDLL("/usr/lib/libobjc.dylib");ct.CDLL(FW+"AppKit.framework/AppKit")
   bind(o,[("objc_getClass",[ct.c_char_p],vp),("sel_registerName",[ct.c_char_p],vp),("objc_autoreleasePoolPush",[],vp),("objc_autoreleasePoolPop",[vp],None)])
   M=lambda r,*a:ct.CFUNCTYPE(r,vp,vp,*a)(("objc_msgSend",o))
   S=o.sel_registerName
   _PB=(o,M(vp),M(vp,vp),M(vp,ct.c_char_p),M(vp,ul),M(ul),M(lg),M(ct.c_char_p),o.objc_getClass(b"NSPasteboard"),o.objc_getClass(b"NSString"),S(b"generalPasteboard"),S(b"stringWithUTF8String:"),S(b"dataForType:"),S(b"bytes"),S(b"length"),S(b"changeCount"),S(b"types"),S(b"count"),S(b"objectAtIndex:"),S(b"UTF8String"))
  c=_PB;ap=c[0].objc_autoreleasePoolPush()
  try:
   pb=c[1](c[8],c[10])
   return fn(c,pb) if pb else df
  finally:c[0].objc_autoreleasePoolPop(ap)
 except:return df
def pb_cc():return _pbr(lambda c,pb:int(c[6](pb,c[15])),0)
def pb_types():
 def _f(c,pb):
  ts=c[1](pb,c[16])
  if not ts:return ()
  return tuple(b.decode("utf-8","ignore") for i in range(c[5](ts,c[17])) for it in(c[4](ts,c[18],i),) for b in(c[7](it,c[19]) if it else None,) if b)
 return _pbr(_f,())
def rimg(hint_txt="",pure=False):
 def _f(c,pb):
  _,mp0,mp1,mp1s,_,mu0,_,_,_,nsc,_,ssu,sdt,sbt,sln,*_=c
  if not pure:
   fn_d=mp1(pb,sdt,mp1s(nsc,ssu,b"NSFilenamesPboardType"))
   if fn_d:
    fln=mu0(fn_d,sln);fptr=mp0(fn_d,sbt)
    if fptr and 0<fln<=65536:
     try:
      paths=plistlib.loads(ct.string_at(fptr,fln))
      if isinstance(paths,list) and len(paths)==1 and isinstance(paths[0],str):
       fp=paths[0];ex=os.path.splitext(fp)[1].lower()
       if ex in(".png",".jpg",".jpeg",".heic",".bmp",".tiff",".webp") and os.path.isfile(fp) and os.path.getsize(fp)<=26214400:
        if not hint_txt or hint_txt.strip()==os.path.basename(fp):return open(fp,"rb").read(),ex
     except:pass
   if hint_txt:return None,None
  for uti,ex in((b"public.png",".png"),(b"public.tiff",".tiff"),(b"public.jpeg",".jpg")):
   d=mp1(pb,sdt,mp1s(nsc,ssu,uti))
   if d:
    ln=mu0(d,sln);ptr=mp0(d,sbt)
    if ptr and 0<ln<=33554432:return ct.string_at(ptr,ln),ex
  return None,None
 return _pbr(_f,(None,None))
def _sips_wh(path):
 out=sp.check_output(["/usr/bin/sips","-g","pixelWidth","-g","pixelHeight",path],text=True,stderr=sp.DEVNULL,timeout=5.0)
 w=h=0
 for ln in out.splitlines():
  if "pixelWidth:" in ln:w=int(ln.split(":",1)[1].strip())
  elif "pixelHeight:" in ln:h=int(ln.split(":",1)[1].strip())
 return w,h
def enc_img(raw,ext_name,max_bytes):
 with tempfile.TemporaryDirectory() as td:
  src=os.path.join(td,"in"+(ext_name or ".png"));dst=os.path.join(td,"out.jpg")
  open(src,"wb").write(raw);sw,sh=_sips_wh(src)
  if sw<=0 or sh<=0:return None,0,0
  best=fb=None;bw=fw=sw;bh=fh=sh;p1,p2,p3=min(max_bytes,120832),min(max_bytes,245760),min(max_bytes,368640)
  steps=((1600,70),(1440,66),(1440,60),(1280,58),(1024,52)) if max(sw,sh)>1440 else ((1440,72),(1440,64),(1280,58),(1024,52))
  for idx,(edge,q) in enumerate(steps):
   cmd=["/usr/bin/sips"]
   if max(sw,sh)>edge:cmd+=["-Z",str(edge)]
   cmd+=["-s","format","jpeg","-s","formatOptions",str(q),src,"-o",dst]
   sp.run(cmd,capture_output=True,check=True,timeout=15.0)
   jpg=open(dst,"rb").read();dw,dh=_sips_wh(dst);best,bw,bh=jpg,dw,dh
   if idx==0:
    if len(jpg)<=p1:return jpg,dw,dh
    if len(jpg)<=p2:fb,fw,fh=jpg,dw,dh
   elif idx==1:
    if len(jpg)<=p1:return jpg,dw,dh
    if fb is not None:return fb,fw,fh
   elif len(jpg)<=(p3 if idx==2 else max_bytes):return jpg,dw,dh
  return best,bw,bh
def pack_img(jpg,w,h,part_cap):
 global _ISEQ
 if not jpg or len(jpg)<4 or part_cap<1024:raise ValueError("Bad img")
 pt=(len(jpg)+part_cap-1)//part_cap
 if pt<1 or pt>IMGMX:raise ValueError("Image too large")
 tc=crc16(jpg);_ISEQ=(_ISEQ+1)&65535 or 1;iid=_ISEQ
 out=[]
 for i in range(pt):
  sl=jpg[i*part_cap:(i+1)*part_cap]
  out.append(IMGH+struct.pack("<BHBBHHH",0,iid,i,pt,w,h,tc)+sl)
 return out
def uenv():e=dict(os.environ);e.pop("LC_ALL",None);e["LANG"]="en_US.UTF-8";e["LC_CTYPE"]="UTF-8";return e
def rclip():
 try:return sp.run(["pbpaste","-Prefer","txt"],capture_output=True,env=uenv(),timeout=2.0).stdout.decode("utf-8","replace")
 except:return ""
def wclip(t):
 try:return sp.run(["pbcopy"],input=t.encode("utf-8"),capture_output=True,env=uenv(),timeout=2.0).returncode==0
 except:return False
def ntf(ti,mg):
 def _r():
  try:sp.run(["osascript","-e","on run a\ndisplay notification (item 2 of a) with title (item 1 of a)\nend run","--",ti,mg],stdout=sp.DEVNULL,stderr=sp.DEVNULL,timeout=5.0)
  except:pass
 threading.Thread(target=_r,daemon=True).start()
def axok():
 try:a=ct.CDLL(FW+"ApplicationServices.framework/ApplicationServices");a.AXIsProcessTrusted.restype=bl;return bool(a.AXIsProcessTrusted())
 except:return False
def cmdc():
 try:
  g=ct.CDLL(FW+"CoreGraphics.framework/CoreGraphics");f=ct.CDLL(FW+"CoreFoundation.framework/CoreFoundation")
  bind(g,[("CGEventSourceFlagsState",[i32],u64),("CGEventSourceCreate",[i32],vp),("CGEventCreateKeyboardEvent",[vp,u16,bl],vp),("CGEventSetFlags",[vp,u64],None),("CGEventPost",[u32,vp],None)])
  f.CFRelease.argtypes=[vp];dl=time.monotonic()+0.35
  while time.monotonic()<dl and (g.CGEventSourceFlagsState(0)&0xC0000):time.sleep(0.015)
  if g.CGEventSourceFlagsState(0)&0xC0000:return False
  pv=rclip();sr=g.CGEventSourceCreate(-1) or g.CGEventSourceCreate(1)
  try:
   for dn in(True,False):
    ev=g.CGEventCreateKeyboardEvent(sr,8,dn)
    if ev:g.CGEventSetFlags(ev,0x100000);g.CGEventPost(0,ev);f.CFRelease(ev)
  finally:
   if sr:f.CFRelease(sr)
  pdl=time.monotonic()+0.28;time.sleep(0.06)
  while time.monotonic()<pdl and rclip()==pv:time.sleep(0.03)
  return True
 except:return False
class HKID(ct.Structure):_fields_=[("s",u32),("i",u32)]
class ETS(ct.Structure):_fields_=[("c",u32),("k",u32)]
HCB=ct.CFUNCTYPE(i32,vp,vp,vp)
class HK:
 def __init__(s):s.c=None;s.on=False;s.dp=None;s.hr=vp();s.er=vp();s.fi=False;s.cb=HCB(s._ev)
 def _ev(s,_n,_e,_u):s.fi=True;return 0
 def open(s):
  try:
   c=ct.CDLL(FW+"Carbon.framework/Carbon");pvp=ct.POINTER(vp);pet=ct.POINTER(ETS)
   bind(c,[("GetApplicationEventTarget",[],vp),("GetEventDispatcherTarget",[],vp),("RegisterEventHotKey",[u32,u32,HKID,vp,u32,pvp],i32),("UnregisterEventHotKey",[vp],None),("RemoveEventHandler",[vp],None),("InstallEventHandler",[vp,HCB,ul,pet,vp,pvp],i32),("ReceiveNextEvent",[ul,pet,db,bl,pvp],i32),("GetEventClass",[vp],u32),("GetEventKind",[vp],u32),("SendEventToEventTarget",[vp,vp],None),("ReleaseEvent",[vp],None)])
   tg=c.GetApplicationEventTarget();s.dp=c.GetEventDispatcherTarget()
   if not tg or not s.dp:return False
   sp0=ETS(0x6B657962,6)
   if c.InstallEventHandler(tg,s.cb,1,ct.byref(sp0),None,ct.byref(s.er))!=0:return False
   if c.RegisterEventHotKey(8,0x1800,HKID(0x414B4350,1),tg,0,ct.byref(s.hr))!=0:s.c=c;s.close();return False
   s.c=c;s.on=True;return True
  except:return False
 def poll(s):
  if not s.on:return False
  ev=vp();c=s.c
  while c.ReceiveNextEvent(0,None,0.0,True,ct.byref(ev))==0 and ev.value:
   if c.GetEventClass(ev)==0x6B657962 and c.GetEventKind(ev)==6:s.fi=True
   c.SendEventToEventTarget(ev,s.dp);c.ReleaseEvent(ev)
  if s.fi:s.fi=False;return True
  return False
 def close(s):
  c=s.c
  if c:
   for fn in(lambda:s.hr.value and c.UnregisterEventHotKey(s.hr),lambda:s.er.value and c.RemoveEventHandler(s.er)):
    try:fn()
    except:pass
  s.hr=vp();s.er=vp();s.on=False;s.c=None
def main():
 if len(sys.argv)>1 and sys.argv[1]=="--version":print(f"Airkey_Clipboard_Mac v{VER} ({PT})");return 0
 if not sys.stdin.isatty():
  tx=sys.stdin.read()
  if not tx or not tx.strip():
   try:sp.run(["osascript","-e",'tell application "System Events" to keystroke "c" using {command down}'],capture_output=True,timeout=2.0)
   except:pass
   time.sleep(0.18);tx=rclip()
  try:
   with Hid() as h:ok,m=h.send(tx);print(m);return 0 if ok else 1
  except Exception as e:print(e,file=sys.stderr);return 2
 lk=None
 try:
  fd=os.open(os.path.join(tempfile.gettempdir(),f"airkey_clipboard_mac_{os.getuid()}.lock"),os.O_CREAT|os.O_RDWR|os.O_NOFOLLOW,0o600)
  lk=os.fdopen(fd,"r+");fcntl.flock(lk,fcntl.LOCK_EX|fcntl.LOCK_NB)
 except OSError:
  if lk:lk.close()
  print(f"Airkey Sync v{VER} already running.",flush=True);return 0
 st=[False]
 for sg in(signal.SIGINT,signal.SIGTERM):signal.signal(sg,lambda *_:st.__setitem__(0,True))
 if hasattr(signal,"SIGHUP"):signal.signal(signal.SIGHUP,lambda *_:st.__setitem__(0,True))
 hk=HK();hok=hk.open();ax=axok()
 print(f"Airkey macOS Sync v{VER} ({PT}) Ready ([Ctrl+Opt+C] send, Auto Img ON, [a] auto-img, [s] clip, [p] ping, [q] quit).",flush=True)
 if hok and not ax:print("Tip: Cmd+Ctrl+Shift+4 auto-sends snips; or Cmd+C then Ctrl+Opt+C (enable Accessibility for 1-step copy+send).",flush=True)
 elif not hok:print("Warn: Ctrl+Opt+C unavailable (Cmd+Ctrl+Shift+4 auto-img & [s]+Enter still work).",flush=True)
 sq=SQ();ping_ev=threading.Event();dedup=[0,0.0]
 def drop():
  sq.clear()
  with sq.lk:dedup[0]=0
  sq.done()
 def hid_loop():
  h=None;asm=PA();hb=tr=0.0
  try:
   while not st[0]:
    now=time.monotonic()
    if h is None:
     it,_=sq.pop()
     if it:
      _,_,_,au,tag=it;drop()
      print(f"[{tag}] {'Skip: ' if au else ''}No ESP32",flush=True)
      if tag=="HK":ntf("Airkey Fail","No ESP32")
     if ping_ev.is_set():ping_ev.clear();print("[PING] Offline",flush=True)
     if now-tr>=1.5:
      tr=now;c=Hid()
      try:c.open();c.hello(12);h=c;asm.R();hb=now;print("[ONLINE]",flush=True)
      except Exception:c.close()
     time.sleep(0.05);continue
    try:
     if now-hb>=4.0:h.hello(12);hb=now
     for pf in h.poll(0.0 if sq.q else 0.03):
      ev=asm.feed(pf)
      if not ev:continue
      if ev[0]=="OK":
       pl,fl,sp0=ev[2]
       try:tx=pl.decode("utf-8","strict")
       except UnicodeDecodeError:h.ack(ev[1],1,0);continue
       if not wclip(tx):h.ack(ev[1],3,0)
       else:
        ep=fpid();ch=bool(fl&1) and sp0>0 and ep>0 and ep!=sp0
        h.ack(ev[1],4 if ch else 0,len(pl))
        if ch:print(f"[PASTE-MANUAL] {len(tx)} chars (Cmd+V)",flush=True);ntf("Airkey Clip","Focus changed; press Cmd+V")
        else:print(f"[PASTE] {len(pl)}B",flush=True)
      else:h.ack(ev[1],ev[2],0)
     if ping_ev.is_set():ping_ev.clear();print(f"[PING] {h.ping()}",flush=True)
     it,rem=sq.pop()
     if it:
      kind,pl,ex,au,tag=it
      try:
       if kind=="img":print(f"[{tag}] Sending HD image{f' ({rem+1} left)' if rem else ''}...",flush=True);ok,m=h.send_img(pl,ex,True)
       else:ok,m=h.send(pl,True)
       asm.R()
       if ok:
        hb=time.monotonic();rem2=sq.done();sm=f"{m} (Q:{rem2})" if rem2 else m
        print(f"[{tag}] {sm}",flush=True)
        if (not au) or rem2==0:ntf("Airkey Auto Sent" if au else "Airkey OK",sm)
       else:
        fatal=m in("No ESP32","NoPhone","OldApp");sil=au and fatal
        if fatal:drop()
        else:sq.done()
        print(f"[{tag}] {'Skip: ' if sil else ''}{m}",flush=True)
        if not sil:ntf("Airkey Auto Fail" if au else "Airkey Fail",m)
      except Exception:drop();raise
    except Exception as e:
     print(f"[OFFLINE] {e}",flush=True)
     if h:h.close();h=None
  finally:
   sq.clear()
   if h:
    try:h.hello(0)
    except:pass
    h.close()
 wt=threading.Thread(target=hid_loop,daemon=True);wt.start()
 auto_img=True;lseq=pseq=pb_cc();dbt=ht=0.0
 def enq_item(kind,pl,ex,au,tag):
  ok,qn=sq.enq((kind,pl,ex,au,tag))
  if not ok:print(f"[{tag}] Queue full ({QMAX})",flush=True);ntf("Airkey",f"Queue full ({QMAX})")
  elif qn>1:print(f"[{tag}] Queued ({qn})",flush=True)
 def cap_manual(tag,do_copy):
  nonlocal lseq,pseq,dbt
  dbt=0.0
  if do_copy and axok() and not cmdc():
   print(f"[{tag}] Release hotkey and retry",flush=True);ntf("Airkey","Release Ctrl+Opt+C and retry");return
  lseq=pseq=pb_cc();tx=rclip();im,ex=rimg(tx)
  if im:
   sg=img_sig(im)
   with sq.lk:dedup[0]=sg;dedup[1]=time.monotonic()
   enq_item("img",im,ex,False,tag)
  elif tx:enq_item("txt",tx,"",False,tag)
  else:
   print(f"[{tag}] Empty",flush=True)
   if tag=="HK":ntf("Airkey Fail","Empty")
 try:
  while not st[0]:
   now=time.monotonic()
   if auto_img:
    cc=pb_cc()
    if cc!=lseq:
     if cc!=pseq:pseq=cc;dbt=now+0.09
     elif now>=dbt:
      lseq=cc;dbt=0.0
      if is_pure_snip(pb_types()):
       im,ex=rimg("",pure=True)
       if im:
        sg=img_sig(im)
        with sq.lk:
         dup=sg!=0 and sg==dedup[0] and (now-dedup[1])<15.0
         if not dup:dedup[0]=sg;dedup[1]=now
        if not dup:enq_item("img",im,ex,True,"AUTO")
   if hk.poll() and now-ht>=0.35:
    ht=now;cap_manual("HK",True)
   try:r,_,_=select.select([sys.stdin],[],[],0.04)
   except (InterruptedError,ValueError,OSError):r=[]
   if r:
    raw=sys.stdin.readline()
    if not raw:break
    ln=raw.strip().lower()
    if ln in("q","quit"):break
    if ln=="a":auto_img=not auto_img;lseq=pseq=pb_cc();dbt=0.0;print(f"[AUTO] Auto Img {'ON' if auto_img else 'OFF'}",flush=True)
    elif ln=="p":ping_ev.set()
    elif ln=="s":cap_manual("CLIP",False)
 except KeyboardInterrupt:pass
 finally:
  st[0]=True;hk.close()
  wt.join(2.5)
  try:lk.close()
  except:pass
 return 0
if __name__=="__main__":raise SystemExit(main())
