#!/usr/bin/env bash
set -euo pipefail
P=""
for c in /opt/homebrew/bin/python3 /usr/local/bin/python3 "$(command -v python3 2>/dev/null||true)" /usr/bin/python3; do
  [ -x "$c" ]||continue;[ "$c" = "/usr/bin/python3" ]&&! xcode-select -p >/dev/null 2>&1&&continue;P="$c";break
done
[ -n "$P" ]||{ echo "No python3 (run: xcode-select --install)" >&2;exit 1;}
export AKS="$(cd "$(dirname "$0")"&&pwd)/$(basename "$0")"
exec "$P" -c 'import os;p=os.environ["AKS"];s=open(p,encoding="utf-8").read().split("\n###AK"+"HM###\n",1)[1];exec(compile(s,p,"exec"),{"__name__":"__main__","__file__":p})' "$@"
###AKHM###
import ctypes,fcntl,os,queue,signal,sys,tempfile,threading,time
ALP="abcdefghijklmnopqrstuvwxyz234567"
MAG=0x414B484B
KM={0:"a",11:"b",8:"c",2:"d",14:"e",3:"f",5:"g",4:"h",34:"i",38:"j",40:"k",37:"l",46:"m",45:"n",31:"o",35:"p",12:"q",15:"r",1:"s",17:"t",32:"u",9:"v",13:"w",7:"x",16:"y",6:"z",19:"2",20:"3",21:"4",23:"5",22:"6",26:"7"}
def crc16(d):
 c=0xFFFF
 for b in d:
  c^=b<<8
  for _ in range(8):c=((c<<1)^0x1021 if c&0x8000 else c<<1)&0xFFFF
 return c
def dec(s):
 if not s or len(s)>8192:return None
 o=bytearray();bf=bc=0
 for ch in s:
  k=ord(ch)
  if 97<=k<=122:v=k-97
  elif 65<=k<=90:v=k-65
  elif 50<=k<=55:v=26+k-50
  else:return None
  bf=(bf<<5)|v;bc+=5
  if bc>=8:bc-=8;o.append((bf>>bc)&255)
 if bc>=5 or (bc>0 and bf&((1<<bc)-1)) or len(o)<3:return None
 b=bytes(o[:-2])
 if crc16(b)!=((o[-2]<<8)|o[-1]):return None
 try:return b.decode("utf-8")
 except:return None
def u16_chunks(t):
 cs,cur=[],[]
 for ch in t:
  r=ch.encode("utf-16-le");u=[int.from_bytes(r[i:i+2],"little") for i in range(0,len(r),2)]
  if cur and len(cur)+len(u)>16:cs.append(cur);cur=[]
  cur.extend(u)
 if cur:cs.append(cur)
 return cs
class FSM:
 def __init__(s):s.rx=False;s.ts=0.0;s.b=[]
 def reset(s):s.rx=False;s.ts=0.0;s.b.clear()
 def key(s,kc,now):
  if s.rx and s.ts>0 and now-s.ts>1.5:s.reset()
  if kc==0x50:s.b.clear();s.rx=True;s.ts=now;return True,None
  if kc==0x5A:p="".join(s.b) if s.rx else None;s.reset();return True,p
  if not s.rx:return False,None
  if kc==0x35:s.reset();return False,None
  m=KM.get(kc)
  if m:
   if len(s.b)<8192:s.b.append(m);s.ts=now
   else:s.reset()
   return True,None
  s.reset();return False,None
CB=ctypes.CFUNCTYPE(ctypes.c_void_p,ctypes.c_void_p,ctypes.c_uint32,ctypes.c_void_p,ctypes.c_void_p)
class Native:
 def __init__(s):
  a=s.a=ctypes.CDLL("/System/Library/Frameworks/ApplicationServices.framework/ApplicationServices")
  c=s.c=ctypes.CDLL("/System/Library/Frameworks/CoreFoundation.framework/CoreFoundation")
  vp,u32,u64,i64,bl=ctypes.c_void_p,ctypes.c_uint32,ctypes.c_uint64,ctypes.c_int64,ctypes.c_bool
  a.AXIsProcessTrusted.argtypes=[];a.AXIsProcessTrusted.restype=bl;a.AXIsProcessTrustedWithOptions.argtypes=[vp];a.AXIsProcessTrustedWithOptions.restype=bl
  c.CFDictionaryCreate.argtypes=[vp,ctypes.POINTER(vp),ctypes.POINTER(vp),ctypes.c_long,vp,vp];c.CFDictionaryCreate.restype=vp
  c.CFRelease.argtypes=[vp];c.CFRelease.restype=None;c.CFMachPortCreateRunLoopSource.argtypes=[vp,vp,ctypes.c_long];c.CFMachPortCreateRunLoopSource.restype=vp
  c.CFMachPortIsValid.argtypes=[vp];c.CFMachPortIsValid.restype=bl
  c.CFMachPortInvalidate.argtypes=[vp];c.CFMachPortInvalidate.restype=None;c.CFRunLoopGetCurrent.argtypes=[];c.CFRunLoopGetCurrent.restype=vp
  c.CFRunLoopAddSource.argtypes=[vp,vp,vp];c.CFRunLoopAddSource.restype=None;c.CFRunLoopRemoveSource.argtypes=[vp,vp,vp];c.CFRunLoopRemoveSource.restype=None
  c.CFRunLoopRunInMode.argtypes=[vp,ctypes.c_double,bl];c.CFRunLoopRunInMode.restype=ctypes.c_int32
  a.CGEventTapCreate.argtypes=[u32,u32,u32,u64,CB,vp];a.CGEventTapCreate.restype=vp
  a.CGEventTapEnable.argtypes=[vp,bl];a.CGEventTapEnable.restype=None;a.CGEventTapIsEnabled.argtypes=[vp];a.CGEventTapIsEnabled.restype=bl
  a.CGEventGetIntegerValueField.argtypes=[vp,u32];a.CGEventGetIntegerValueField.restype=i64
  a.CGEventSetIntegerValueField.argtypes=[vp,u32,i64];a.CGEventSetIntegerValueField.restype=None;a.CGEventSetFlags.argtypes=[vp,u64];a.CGEventSetFlags.restype=None
  a.CGEventSourceCreate.argtypes=[ctypes.c_int32];a.CGEventSourceCreate.restype=vp;a.CGEventSourceSetUserData.argtypes=[vp,i64];a.CGEventSourceSetUserData.restype=None
  a.CGEventCreateKeyboardEvent.argtypes=[vp,ctypes.c_uint16,bl];a.CGEventCreateKeyboardEvent.restype=vp
  a.CGEventKeyboardSetUnicodeString.argtypes=[vp,ctypes.c_ulong,ctypes.POINTER(ctypes.c_uint16)];a.CGEventKeyboardSetUnicodeString.restype=None
  a.CGEventPost.argtypes=[u32,vp];a.CGEventPost.restype=None
  s.cm=vp.in_dll(c,"kCFRunLoopCommonModes").value;s.dm=vp.in_dll(c,"kCFRunLoopDefaultMode").value
  s.bt=vp.in_dll(c,"kCFBooleanTrue").value;s.axp=vp.in_dll(a,"kAXTrustedCheckOptionPrompt").value
  s.kc=vp.in_dll(c,"kCFTypeDictionaryKeyCallBacks");s.vc=vp.in_dll(c,"kCFTypeDictionaryValueCallBacks")
 def trusted(s,prompt=False):
  if not prompt:return bool(s.a.AXIsProcessTrusted())
  k=(ctypes.c_void_p*1)(s.axp);v=(ctypes.c_void_p*1)(s.bt);d=s.c.CFDictionaryCreate(None,k,v,1,ctypes.byref(s.kc),ctypes.byref(s.vc))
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
  buf=(ctypes.c_uint16*len(us))(*us)
  for dn in(True,False):
   e=s.a.CGEventCreateKeyboardEvent(sr,0,dn)
   if e:
    try:
     s.a.CGEventSetFlags(e,0);s.a.CGEventSetIntegerValueField(e,42,MAG)
     if dn:s.a.CGEventKeyboardSetUnicodeString(e,len(us),buf)
     s.a.CGEventPost(0,e)
    finally:s.c.CFRelease(e)
  time.sleep(0.004)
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
 lk=None
 try:
  fd=os.open(os.path.join(tempfile.gettempdir(),f"airkey_hook_mac_{os.getuid()}.lock"),os.O_CREAT|os.O_RDWR|os.O_NOFOLLOW,0o600)
  lk=os.fdopen(fd,"r+");fcntl.flock(lk,fcntl.LOCK_EX|fcntl.LOCK_NB)
 except OSError:
  if lk:lk.close()
  return 0
 try:
  n=Native();fm=FSM();sw=set();q=queue.Queue(maxsize=256);st=threading.Event();tap=[None];dr=[0]
  for sg in(signal.SIGINT,signal.SIGTERM):signal.signal(sg,lambda *_:st.set())
  if hasattr(signal,"SIGHUP"):signal.signal(signal.SIGHUP,lambda *_:st.set())
  if not n.trusted():
   print("请在 系统设置->隐私与安全性->辅助功能 勾选当前终端，授权后自动启动...",flush=True)
   n.trusted(True)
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
    if et==10:
     s,p=fm.key(kc,time.monotonic())
     if p:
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
    if tx:
     try:n.inject(tx)
     except Exception as e:print(e,file=sys.stderr)
    else:dr[0]+=1;print(f"[DROP] CRC fail (total={dr[0]})",flush=True)
  th=threading.Thread(target=wk,daemon=True);th.start()
  print("Airkey macOS Hook Ready (F19/F20). Ctrl+C to exit.",flush=True)
  hc=time.monotonic()
  try:
   while not st.is_set():
    n.c.CFRunLoopRunInMode(n.dm,0.25,False)
    nw=time.monotonic()
    if nw-hc>=2.0:
     hc=nw
     if not tp or not n.c.CFMachPortIsValid(tp):
      rm_tap(tp,rs);fm.reset();sw.clear();tp,rs=mk_tap();tap[0]=tp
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
