#!/usr/bin/env bash
set -euo pipefail
P=""
for c in /opt/homebrew/bin/python3 /usr/local/bin/python3 "$(command -v python3 2>/dev/null||true)" /usr/bin/python3; do
 [ -x "$c" ]||continue;[ "$c" = "/usr/bin/python3" ]&&[ "$(uname)" = "Darwin" ]&&! xcode-select -p >/dev/null 2>&1&&continue;P="$c";break
done
[ -n "$P" ]||{ echo "No python3 (run: xcode-select --install)" >&2;exit 1;}
export AKS="$(cd "$(dirname "$0")"&&pwd)/$(basename "$0")"
exec "$P" -c 'import os;p=os.environ["AKS"];s=open(p,encoding="utf-8").read().split("\n###AK"+"HM###\n",1)[1];exec(compile(s,p,"exec"),{"__name__":"__main__","__file__":p})' "$@"
###AKHM###
import ctypes as ct,fcntl,os,queue,signal,sys,tempfile,threading,time,zlib
VER,PT="4.17.0","Hook-V3"
MAG=0x414B484B
KM={k:i for i,k in enumerate((0,11,8,2,14,3,5,4,34,38,40,37,46,45,31,35,12,15,1,17,32,9,13,7,16,6,19,20,21,23,22,26))}
FW="/System/Library/Frameworks/"
vp,u32,u64,i64,bl,lg,u16,i32=ct.c_void_p,ct.c_uint32,ct.c_uint64,ct.c_int64,ct.c_bool,ct.c_long,ct.c_uint16,ct.c_int32
CB=ct.CFUNCTYPE(vp,vp,u32,vp,vp)
def bind(lib,specs):
 for n,a,r in specs:f=getattr(lib,n);f.argtypes=a;f.restype=r
def crc16(d):
 c=0xFFFF
 for b in d:
  c^=b<<8
  for _ in range(8):c=((c<<1)^0x1021 if c&0x8000 else c<<1)&0xFFFF
 return c
def dec(raw):
 if not raw or len(raw)<3 or len(raw)>2048:return None
 b=raw[:-2]
 if crc16(b)!=((raw[-2]<<8)|raw[-1]):return None
 if b[0]==0xFE:
  if len(b)<2:return None
  try:
   dc=zlib.decompressobj(-15);o=dc.decompress(b[1:],65537)
   if len(o)>65536 or dc.unconsumed_tail:return None
   t=dc.flush()
   if len(o)+len(t)>65536 or not dc.eof:return None
   b=o+t
  except:return None
 try:return b.decode("utf-8","strict")
 except:return None
def u16_chunks(t):
 cs,cur=[],[]
 for ch in t:
  r=ch.encode("utf-16-le");u=[int.from_bytes(r[i:i+2],"little") for i in range(0,len(r),2)]
  if cur and len(cur)+len(u)>20:cs.append(cur);cur=[]
  cur.extend(u)
 if cur:cs.append(cur)
 return cs
class FSM:
 def __init__(s):s.reset()
 def reset(s):s.rx=False;s.bad=False;s.ts=0.0;s.hi=-1;s.lo=-1;s.b=bytearray()
 def key(s,kc,now):
  if s.rx and s.ts>0 and now-s.ts>1.5:s.reset()
  if kc==0x50:s.b.clear();s.rx=True;s.bad=False;s.hi=-1;s.lo=-1;s.ts=now;return True,None
  if kc==0x5A:
   p=bytes(s.b) if (s.rx and not s.bad and s.hi<0 and s.lo<0 and len(s.b)>=3) else (b"" if s.rx else None)
   s.reset();return True,p
  if not s.rx:return False,None
  if kc==0x35:s.reset();return False,None
  sl=KM.get(kc)
  if sl is not None:
   s.ts=now
   if not s.bad:
    if sl<16:
     if s.hi>=0:s.bad=True
     else:s.hi=sl
    else:
     if s.lo>=0:s.bad=True
     else:s.lo=sl-16
    if not s.bad and s.hi>=0 and s.lo>=0:
     if len(s.b)<2048:s.b.append((s.hi<<4)|s.lo);s.hi=-1;s.lo=-1
     else:s.bad=True
   return True,None
  s.bad=True;s.ts=now;return True,None
class Native:
 def __init__(s):
  a=s.a=ct.CDLL(FW+"ApplicationServices.framework/ApplicationServices");c=s.c=ct.CDLL(FW+"CoreFoundation.framework/CoreFoundation");pvp=ct.POINTER(vp)
  bind(a,[("AXIsProcessTrusted",[],bl),("AXIsProcessTrustedWithOptions",[vp],bl),("CGEventTapCreate",[u32,u32,u32,u64,CB,vp],vp),("CGEventTapEnable",[vp,bl],None),("CGEventTapIsEnabled",[vp],bl),("CGEventGetFlags",[vp],u64),("CGEventGetIntegerValueField",[vp,u32],i64),("CGEventSetIntegerValueField",[vp,u32,i64],None),("CGEventSetFlags",[vp,u64],None),("CGEventSourceCreate",[i32],vp),("CGEventSourceSetUserData",[vp,i64],None),("CGEventCreateKeyboardEvent",[vp,u16,bl],vp),("CGEventKeyboardSetUnicodeString",[vp,ct.c_ulong,ct.POINTER(u16)],None),("CGEventPost",[u32,vp],None)])
  bind(c,[("CFDictionaryCreate",[vp,pvp,pvp,lg,vp,vp],vp),("CFRelease",[vp],None),("CFMachPortCreateRunLoopSource",[vp,vp,lg],vp),("CFMachPortIsValid",[vp],bl),("CFMachPortInvalidate",[vp],None),("CFRunLoopGetCurrent",[],vp),("CFRunLoopAddSource",[vp,vp,vp],None),("CFRunLoopRemoveSource",[vp,vp,vp],None),("CFRunLoopRunInMode",[vp,ct.c_double,bl],i32)])
  s.cm=vp.in_dll(c,"kCFRunLoopCommonModes").value;s.dm=vp.in_dll(c,"kCFRunLoopDefaultMode").value
  s.bt=vp.in_dll(c,"kCFBooleanTrue").value;s.axp=vp.in_dll(a,"kAXTrustedCheckOptionPrompt").value
  s.kc=vp.in_dll(c,"kCFTypeDictionaryKeyCallBacks");s.vc=vp.in_dll(c,"kCFTypeDictionaryValueCallBacks")
 def trusted(s,prompt=False):
  if not prompt:return bool(s.a.AXIsProcessTrusted())
  d=s.c.CFDictionaryCreate(None,(vp*1)(s.axp),(vp*1)(s.bt),1,ct.byref(s.kc),ct.byref(s.vc))
  try:return bool(s.a.AXIsProcessTrustedWithOptions(d))
  finally:
   if d:s.c.CFRelease(d)
 def src(s):
  r=s.a.CGEventSourceCreate(-1) or s.a.CGEventSourceCreate(1)
  if r:s.a.CGEventSourceSetUserData(r,MAG)
  return r
 def vk(s,sr,kc):
  for dn in(True,False):
   e=s.a.CGEventCreateKeyboardEvent(sr,kc,dn)
   if e:
    try:s.a.CGEventSetFlags(e,0);s.a.CGEventSetIntegerValueField(e,42,MAG);s.a.CGEventPost(0,e)
    finally:s.c.CFRelease(e)
  time.sleep(0.004)
 def u16(s,sr,us):
  buf=(u16*len(us))(*us)
  for dn in(True,False):
   e=s.a.CGEventCreateKeyboardEvent(sr,0,dn)
   if e:
    try:
     s.a.CGEventSetFlags(e,0);s.a.CGEventSetIntegerValueField(e,42,MAG)
     if dn:s.a.CGEventKeyboardSetUnicodeString(e,len(us),buf)
     s.a.CGEventPost(0,e)
    finally:s.c.CFRelease(e)
  time.sleep(0.002)
 def inject(s,raw):
  if not raw:return
  t=raw.replace("\r\n","\n").replace("\r","\n");sr=s.src();seg=[]
  def fl():
   if seg:
    for u in u16_chunks("".join(seg)):s.u16(sr,u)
    seg.clear()
  try:
   for ch in t:
    if ch=="\n":fl();s.vk(sr,0x24)
    elif ch=="\t":fl();s.vk(sr,0x30)
    else:seg.append(ch)
   fl()
  finally:
   if sr:s.c.CFRelease(sr)
def main():
 if len(sys.argv)>1 and sys.argv[1]=="--version":print(f"Airkey_Hook_Mac v{VER} ({PT})");return 0
 lk=None
 try:
  fd=os.open(os.path.join(tempfile.gettempdir(),f"airkey_hook_mac_{os.getuid()}.lock"),os.O_CREAT|os.O_RDWR|os.O_NOFOLLOW,0o600)
  lk=os.fdopen(fd,"r+");fcntl.flock(lk,fcntl.LOCK_EX|fcntl.LOCK_NB)
 except OSError:
  if lk:lk.close()
  print(f"Airkey Hook v{VER} already running.",flush=True);return 0
 try:
  n=Native();fm=FSM();sw=set();q=queue.Queue(maxsize=256);st=threading.Event();tap=[None];dr=[0]
  for sg in(signal.SIGINT,signal.SIGTERM):signal.signal(sg,lambda *_:st.set())
  if hasattr(signal,"SIGHUP"):signal.signal(signal.SIGHUP,lambda *_:st.set())
  if not n.trusted():
   print("请在 系统设置->隐私与安全性->辅助功能 勾选当前终端，授权后自动启动...",flush=True);n.trusted(True)
   while not st.is_set() and not n.trusted():time.sleep(1.0)
   if st.is_set():return 0
  def cb(px,et,ev,rc):
   try:
    if et in(0xFFFFFFFE,0xFFFFFFFF):
     fm.reset();sw.clear()
     if tap[0]:n.a.CGEventTapEnable(tap[0],True)
     return ev
    if n.a.CGEventGetIntegerValueField(ev,42)==MAG:return ev
    kc=int(n.a.CGEventGetIntegerValueField(ev,9))
    if not fm.rx and kc not in(0x50,0x5A) and not(et==11 and kc in sw) and (n.a.CGEventGetFlags(ev)&0x1C0000):return ev
    if et==10:
     s,p=fm.key(kc,time.monotonic())
     if p is not None:
      if not p:dr[0]+=1
      else:
       try:q.put_nowait(p)
       except queue.Full:dr[0]+=1
     if s:sw.add(kc);return None
    elif et==11 and (kc in sw or kc in(0x50,0x5A)):sw.discard(kc);return None
    return ev
   except Exception:return ev
  cbf=CB(cb);mk=(1<<10)|(1<<11);rl=n.c.CFRunLoopGetCurrent()
  def mk_tap():
   t=n.a.CGEventTapCreate(1,0,0,mk,cbf,None) or n.a.CGEventTapCreate(0,0,0,mk,cbf,None)
   if not t:return None,None
   r=n.c.CFMachPortCreateRunLoopSource(None,t,0)
   if not r:n.c.CFMachPortInvalidate(t);n.c.CFRelease(t);return None,None
   n.c.CFRunLoopAddSource(rl,r,n.cm);n.a.CGEventTapEnable(t,True);return t,r
  def rm_tap(t,r):
   if t:n.a.CGEventTapEnable(t,False)
   if r:n.c.CFRunLoopRemoveSource(rl,r,n.cm);n.c.CFRelease(r)
   if t:n.c.CFMachPortInvalidate(t);n.c.CFRelease(t)
  tp,rs=mk_tap()
  if not tp or not rs:print("[ERR] CGEventTapCreate failed",file=sys.stderr);return 2
  tap[0]=tp
  def wk():
   while not st.is_set():
    try:p=q.get(timeout=0.25)
    except queue.Empty:continue
    if p is None:break
    tx=dec(p)
    if tx is not None:
     if tx:
      try:n.inject(tx)
      except Exception as e:print(e,file=sys.stderr)
    else:dr[0]+=1;print(f"[DROP] CRC fail (total={dr[0]})",flush=True)
  th=threading.Thread(target=wk,daemon=True);th.start()
  print(f"Airkey macOS Hook v{VER} ({PT}) Ready. Ctrl+C to exit.",flush=True);hc=time.monotonic()
  try:
   while not st.is_set():
    n.c.CFRunLoopRunInMode(n.dm,0.25,False);nw=time.monotonic()
    if nw-hc>=2.0:
     hc=nw
     if not tp or not n.c.CFMachPortIsValid(tp):rm_tap(tp,rs);fm.reset();sw.clear();tp,rs=mk_tap();tap[0]=tp
     elif not n.a.CGEventTapIsEnabled(tp):fm.reset();sw.clear();n.a.CGEventTapEnable(tp,True)
  finally:
   st.set()
   try:q.put_nowait(None)
   except queue.Full:pass
   rm_tap(tp,rs);tap[0]=None;th.join(1.0)
  return 0
 finally:
  try:lk.close()
  except:pass
if __name__=="__main__":raise SystemExit(main())
