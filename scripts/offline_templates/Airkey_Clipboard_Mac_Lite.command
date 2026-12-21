#!/usr/bin/env bash
set -euo pipefail
P=""
for c in /opt/homebrew/bin/python3 /usr/local/bin/python3 "$(command -v python3 2>/dev/null||true)" /usr/bin/python3; do
  [ -x "$c" ]||continue;[ "$c" = "/usr/bin/python3" ]&&! xcode-select -p >/dev/null 2>&1&&continue;P="$c";break
done
[ -n "$P" ]||{ echo "No python3 (run: xcode-select --install)" >&2;exit 1;}
export AKS="$(cd "$(dirname "$0")"&&pwd)/$(basename "$0")"
exec "$P" -c 'import os;p=os.environ["AKS"];s=open(p,encoding="utf-8").read().split("\n###AK"+"CM###\n",1)[1];exec(compile(s,p,"exec"),{"__name__":"__main__","__file__":p})' "$@"
###AKCM###
import ctypes,fcntl,os,select,signal,subprocess,sys,tempfile,threading,time,zlib
from collections import deque
VID,PID,UP=0x303A,0x4012,0xFF00
V1M,MW,MP=32768,131072,393216
EM={2:"NoPhone",3:"TooBig",4:"CRC",5:"Seq",6:"Busy",7:"BLEFail",8:"Upgrade App"}
CB=ctypes.CFUNCTYPE(None,ctypes.c_void_p,ctypes.c_int32,ctypes.c_void_p,ctypes.c_uint32,ctypes.c_uint32,ctypes.POINTER(ctypes.c_uint8),ctypes.c_long)
def crc16(d):
 c=0xFFFF
 for b in d:
  c^=b<<8
  for _ in range(8):c=((c<<1)^0x1021 if c&0x8000 else c<<1)&0xFFFF
 return c
def dfz(r):
 o=zlib.compressobj(6,zlib.DEFLATED,-15);return o.compress(r)+o.flush()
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
   o=ctypes.CDLL("/usr/lib/libobjc.dylib");ctypes.CDLL("/System/Library/Frameworks/AppKit.framework/AppKit")
   o.objc_getClass.argtypes=[ctypes.c_char_p];o.objc_getClass.restype=ctypes.c_void_p
   o.sel_registerName.argtypes=[ctypes.c_char_p];o.sel_registerName.restype=ctypes.c_void_p
   mp=ctypes.CFUNCTYPE(ctypes.c_void_p,ctypes.c_void_p,ctypes.c_void_p)(("objc_msgSend",o))
   mi=ctypes.CFUNCTYPE(ctypes.c_int32,ctypes.c_void_p,ctypes.c_void_p)(("objc_msgSend",o))
   _FC=(mp,mi,o.objc_getClass(b"NSWorkspace"),o.sel_registerName(b"sharedWorkspace"),o.sel_registerName(b"frontmostApplication"),o.sel_registerName(b"processIdentifier"))
  mp,mi,wc,ss,sf,sp=_FC;ws=mp(wc,ss);ap=mp(ws,sf) if ws else 0
  return int(mi(ap,sp)) if ap else 0
 except:return 0
def mkf(cmd,mid,a=0,pl=b"",meta=None):
 b=bytearray(64);b[0]=0xCA;b[1]=cmd&255;b[2]=mid&255;b[3]=(len(pl) if meta is None else meta)&255;b[4]=a&255;b[5]=(a>>8)&255
 if pl:b[6:6+len(pl)]=pl
 return bytes(b)
def mks(mid,ln,fl=0):
 b=bytearray(64);b[0]=0xCA;b[1]=1;b[2]=mid&255;b[3]=fl&255;b[4]=ln&255;b[5]=(ln>>8)&255;b[6]=(ln>>16)&255;b[7]=(ln>>24)&255;return bytes(b)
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
   r,e,fl,sp=bytes(s.b),s.el,s.fl,s.sp;s.R()
   if len(r)!=e:return("E",mid,2)
   if crc16(r)!=a:return("E",mid,1)
   if fl&2:
    try:r=ifz(r,MP)
    except:return("E",mid,1)
   elif len(r)>MP:return("E",mid,2)
   return("OK",mid,(r,fl,sp))
class IO:
 def __init__(s):
  c=s.c=ctypes.CDLL("/System/Library/Frameworks/CoreFoundation.framework/CoreFoundation")
  i=s.i=ctypes.CDLL("/System/Library/Frameworks/IOKit.framework/IOKit")
  vp,lg,u32,i32=ctypes.c_void_p,ctypes.c_long,ctypes.c_uint32,ctypes.c_int32
  c.CFRelease.argtypes=[vp];c.CFRetain.argtypes=[vp];c.CFRetain.restype=vp
  c.CFStringCreateWithCString.argtypes=[vp,ctypes.c_char_p,u32];c.CFStringCreateWithCString.restype=vp
  c.CFNumberCreate.argtypes=[vp,lg,vp];c.CFNumberCreate.restype=vp
  c.CFDictionaryCreateMutable.argtypes=[vp,lg,vp,vp];c.CFDictionaryCreateMutable.restype=vp
  c.CFDictionarySetValue.argtypes=[vp,vp,vp];c.CFSetGetCount.argtypes=[vp];c.CFSetGetCount.restype=lg
  c.CFSetGetValues.argtypes=[vp,ctypes.POINTER(vp)];c.CFRunLoopGetCurrent.restype=vp
  c.CFRunLoopRunInMode.argtypes=[vp,ctypes.c_double,ctypes.c_bool];c.CFRunLoopRunInMode.restype=i32
  s.kc=vp.in_dll(c,"kCFTypeDictionaryKeyCallBacks");s.vc=vp.in_dll(c,"kCFTypeDictionaryValueCallBacks");s.dm=vp.in_dll(c,"kCFRunLoopDefaultMode")
  i.IOHIDManagerCreate.argtypes=[vp,u32];i.IOHIDManagerCreate.restype=vp;i.IOHIDManagerSetDeviceMatching.argtypes=[vp,vp]
  i.IOHIDManagerOpen.argtypes=[vp,u32];i.IOHIDManagerOpen.restype=i32;i.IOHIDManagerClose.argtypes=[vp,u32];i.IOHIDManagerClose.restype=i32
  i.IOHIDManagerCopyDevices.argtypes=[vp];i.IOHIDManagerCopyDevices.restype=vp
  i.IOHIDDeviceRegisterInputReportCallback.argtypes=[vp,ctypes.POINTER(ctypes.c_uint8),lg,CB,vp]
  i.IOHIDDeviceScheduleWithRunLoop.argtypes=[vp,vp,vp];i.IOHIDDeviceUnscheduleFromRunLoop.argtypes=[vp,vp,vp]
  i.IOHIDDeviceSetReport.argtypes=[vp,u32,lg,ctypes.POINTER(ctypes.c_uint8),lg];i.IOHIDDeviceSetReport.restype=i32
class Hid:
 _seq=0
 def __init__(s):
  s.io=IO();s.mg=s.dv=None;s.ib=(ctypes.c_uint8*64)();s.rq=deque();s.pq=deque();s.cb=CB(s._in)
 def _in(s,_c,_r,_s,_t,_i,p,l):
  if l>=64 and p:
   r=bytes(p[j] for j in range(64))
   if r[0]==0xCB:s.rq.append(r)
   elif r[0]==0xCC:s.pq.append(r)
 @classmethod
 def mid(k):k._seq=(k._seq+1)&255 or 1;return k._seq
 def __enter__(s):s.open();return s
 def __exit__(s,*a):s.close()
 def open(s):
  c,i=s.io.c,s.io.i;s.mg=i.IOHIDManagerCreate(None,0)
  if not s.mg:raise RuntimeError("HID mgr err")
  d=c.CFDictionaryCreateMutable(None,0,ctypes.byref(s.io.kc),ctypes.byref(s.io.vc))
  if not d:s.close();raise RuntimeError("Dict err")
  for kb,vi in((b"VendorID",VID),(b"ProductID",PID),(b"PrimaryUsagePage",UP)):
   k=c.CFStringCreateWithCString(None,kb,0x08000100);n=ctypes.c_int32(vi);v=c.CFNumberCreate(None,3,ctypes.byref(n))
   c.CFDictionarySetValue(d,k,v);c.CFRelease(k);c.CFRelease(v)
  try:i.IOHIDManagerSetDeviceMatching(s.mg,d)
  finally:c.CFRelease(d)
  if i.IOHIDManagerOpen(s.mg,0)!=0:s.close();raise RuntimeError("HID open err")
  ds=i.IOHIDManagerCopyDevices(s.mg)
  if not ds:s.close();raise RuntimeError("No ESP32")
  try:
   cnt=c.CFSetGetCount(ds)
   if cnt<=0:s.close();raise RuntimeError("No ESP32")
   arr=(ctypes.c_void_p*cnt)();c.CFSetGetValues(ds,arr);s.dv=c.CFRetain(arr[0])
  finally:c.CFRelease(ds)
  i.IOHIDDeviceRegisterInputReportCallback(s.dv,s.ib,64,s.cb,None)
  i.IOHIDDeviceScheduleWithRunLoop(s.dv,c.CFRunLoopGetCurrent(),s.io.dm)
 def close(s):
  c,i=s.io.c,s.io.i
  if s.dv:
   for fn in(lambda:i.IOHIDDeviceRegisterInputReportCallback(s.dv,s.ib,0,CB(0),None),lambda:i.IOHIDDeviceUnscheduleFromRunLoop(s.dv,c.CFRunLoopGetCurrent(),s.io.dm),lambda:c.CFRelease(s.dv)):
    try:fn()
    except:pass
   s.dv=None
  if s.mg:
   for fn in(lambda:i.IOHIDManagerClose(s.mg,0),lambda:c.CFRelease(s.mg)):
    try:fn()
    except:pass
   s.mg=None
 def wf(s,f):
  b=(ctypes.c_uint8*64).from_buffer_copy(f)
  if s.io.i.IOHIDDeviceSetReport(s.dv,1,0,b,64)!=0:raise RuntimeError("TX err")
 def rsp(s,mid,to=2.0):
  dl=time.monotonic()+to
  while time.monotonic()<dl:
   while s.rq:
    r=s.rq.popleft()
    if mid==0 or r[2]==mid:return r
   rem=dl-time.monotonic()
   if rem<=0:break
   s.io.c.CFRunLoopRunInMode(s.io.dm,min(0.05,rem),True)
 def hello(s,sec=12):b=bytearray(mkf(0x20,s.mid(),sec,meta=2));b[6]=2;s.wf(bytes(b))
 def ack(s,mid,st,ln=0):s.wf(mkf(0x21,mid,ln&65535,meta=st))
 def poll(s):
  if not s.pq:s.io.c.CFRunLoopRunInMode(s.io.dm,0.03,True)
  o=[]
  while s.pq:o.append(s.pq.popleft())
  if len(s.rq)>32:s.rq.clear()
  return o
 def send(s,t,renew=False):
  if not t:return False,"Empty"
  u=t.encode("utf-8")
  if len(u)>MP:return False,"Too large (>384KiB)"
  try:
   for at in range(2):
    s.rq.clear();pid=s.mid();s.wf(mkf(0x10,pid));pr=s.rsp(pid,1.5)
    fv2=pv2=False;cap=V1M
    if pr:
     fl=pr[3]
     if (fl&3)!=3:return False,("NoPhone" if not(fl&1) else "OldApp")
     fv2=bool(fl&16);pv2=bool(fl&32);cap=fcap(pr)
    v2=fv2 and pv2
    if not v2 and len(u)>V1M:return False,("Upgrade FW" if not fv2 else "Upgrade App")
    w=u;sf=0
    if v2 and len(u)>=128:
     d=dfz(u)
     if d and len(d)<len(u):w=d;sf=1
    if len(w)>cap:return False,"Too large"
    if renew and len(w)>2048:
     try:s.hello(90 if len(w)>V1M else 60)
     except:pass
    s.rq.clear();mid=s.mid();c=crc16(w);s.wf(mks(mid,len(w),sf))
    sr=s.rsp(mid,2.0)
    if not sr:return False,"No ACK"
    if sr[1]!=0:
     if sr[1] in(4,5,6) and at==0:time.sleep(0.22);continue
     return False,EM.get(sr[1],f"Err {sr[1]}")
    for sq,off in enumerate(range(0,len(w),58)):s.wf(mkf(2,mid,sq,w[off:off+58]))
    s.wf(mkf(3,mid,c));fr=s.rsp(mid,min(90.0,max(12.0,12.0+len(w)/1000.0)))
    if not fr:return False,"Timeout"
    if fr[1]==1:return True,f"OK {len(t)}"
    if fr[1] in(4,5,6) and at==0:time.sleep(0.22);continue
    return False,EM.get(fr[1],f"Err {fr[1]}")
   return False,"Fail"
  finally:s.pq.clear()
def uenv():e=dict(os.environ);e.pop("LC_ALL",None);e["LANG"]="en_US.UTF-8";e["LC_CTYPE"]="UTF-8";return e
def rclip():
 try:return subprocess.run(["pbpaste","-Prefer","txt"],capture_output=True,env=uenv(),timeout=2.0).stdout.decode("utf-8","replace")
 except:return ""
def wclip(t):
 try:return subprocess.run(["pbcopy"],input=t.encode("utf-8"),capture_output=True,env=uenv(),timeout=2.0).returncode==0
 except:return False
def ntf(ti,mg):
 def _r():
  try:subprocess.run(["osascript","-e","on run a\ndisplay notification (item 2 of a) with title (item 1 of a)\nend run",ti,mg],stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL,timeout=5.0)
  except:pass
 threading.Thread(target=_r,daemon=True).start()
def axok():
 try:a=ctypes.CDLL("/System/Library/Frameworks/ApplicationServices.framework/ApplicationServices");a.AXIsProcessTrusted.restype=ctypes.c_bool;return bool(a.AXIsProcessTrusted())
 except:return False
def cmdc():
 try:
  g=ctypes.CDLL("/System/Library/Frameworks/CoreGraphics.framework/CoreGraphics");f=ctypes.CDLL("/System/Library/Frameworks/CoreFoundation.framework/CoreFoundation")
  g.CGEventSourceFlagsState.argtypes=[ctypes.c_int32];g.CGEventSourceFlagsState.restype=ctypes.c_uint64
  g.CGEventSourceCreate.argtypes=[ctypes.c_int32];g.CGEventSourceCreate.restype=ctypes.c_void_p
  g.CGEventCreateKeyboardEvent.argtypes=[ctypes.c_void_p,ctypes.c_uint16,ctypes.c_bool];g.CGEventCreateKeyboardEvent.restype=ctypes.c_void_p
  g.CGEventSetFlags.argtypes=[ctypes.c_void_p,ctypes.c_uint64];g.CGEventPost.argtypes=[ctypes.c_uint32,ctypes.c_void_p];f.CFRelease.argtypes=[ctypes.c_void_p]
  dl=time.monotonic()+0.35
  while time.monotonic()<dl and (g.CGEventSourceFlagsState(0)&0xC0000):time.sleep(0.015)
  if g.CGEventSourceFlagsState(0)&0xC0000:return
  pv=rclip()
  sr=g.CGEventSourceCreate(-1) or g.CGEventSourceCreate(1)
  try:
   for dn in(True,False):
    ev=g.CGEventCreateKeyboardEvent(sr,8,dn)
    if ev:g.CGEventSetFlags(ev,0x100000);g.CGEventPost(0,ev);f.CFRelease(ev)
  finally:
   if sr:f.CFRelease(sr)
  pdl=time.monotonic()+0.28;time.sleep(0.06)
  while time.monotonic()<pdl and rclip()==pv:time.sleep(0.03)
 except:pass
class HKID(ctypes.Structure):_fields_=[("s",ctypes.c_uint32),("i",ctypes.c_uint32)]
class ETS(ctypes.Structure):_fields_=[("c",ctypes.c_uint32),("k",ctypes.c_uint32)]
HCB=ctypes.CFUNCTYPE(ctypes.c_int32,ctypes.c_void_p,ctypes.c_void_p,ctypes.c_void_p)
class HK:
 def __init__(s):s.c=None;s.on=False;s.dp=None;s.hr=ctypes.c_void_p();s.er=ctypes.c_void_p();s.fi=False;s.cb=HCB(s._ev)
 def _ev(s,_n,_e,_u):s.fi=True;return 0
 def open(s):
  try:
   c=ctypes.CDLL("/System/Library/Frameworks/Carbon.framework/Carbon");vp,u32,ul,i32=ctypes.c_void_p,ctypes.c_uint32,ctypes.c_ulong,ctypes.c_int32
   c.GetApplicationEventTarget.restype=vp;c.GetEventDispatcherTarget.restype=vp
   c.RegisterEventHotKey.argtypes=[u32,u32,HKID,vp,u32,ctypes.POINTER(vp)];c.RegisterEventHotKey.restype=i32
   c.UnregisterEventHotKey.argtypes=[vp];c.RemoveEventHandler.argtypes=[vp]
   c.InstallEventHandler.argtypes=[vp,HCB,ul,ctypes.POINTER(ETS),vp,ctypes.POINTER(vp)];c.InstallEventHandler.restype=i32
   c.ReceiveNextEvent.argtypes=[ul,ctypes.POINTER(ETS),ctypes.c_double,ctypes.c_bool,ctypes.POINTER(vp)];c.ReceiveNextEvent.restype=i32
   c.GetEventClass.argtypes=[vp];c.GetEventClass.restype=u32;c.GetEventKind.argtypes=[vp];c.GetEventKind.restype=u32
   c.SendEventToEventTarget.argtypes=[vp,vp];c.ReleaseEvent.argtypes=[vp]
   tg=c.GetApplicationEventTarget();s.dp=c.GetEventDispatcherTarget()
   if not tg or not s.dp:return False
   sp=ETS(0x6B657962,6)
   if c.InstallEventHandler(tg,s.cb,1,ctypes.byref(sp),None,ctypes.byref(s.er))!=0:return False
   if c.RegisterEventHotKey(8,0x1800,HKID(0x414B4350,1),tg,0,ctypes.byref(s.hr))!=0:s.c=c;s.close();return False
   s.c=c;s.on=True;return True
  except:return False
 def poll(s):
  if not s.on:return False
  ev=ctypes.c_void_p();c=s.c
  while c.ReceiveNextEvent(0,None,0.0,True,ctypes.byref(ev))==0 and ev.value:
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
  s.hr=ctypes.c_void_p();s.er=ctypes.c_void_p();s.on=False;s.c=None
def main():
 if not sys.stdin.isatty():
  tx=sys.stdin.read()
  if not tx or not tx.strip():
   try:subprocess.run(["osascript","-e",'tell application "System Events" to keystroke "c" using {command down}'],capture_output=True,timeout=2.0)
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
  print("Airkey macOS Sync already running.",flush=True);return 0
 st=[False]
 for sg in(signal.SIGINT,signal.SIGTERM):signal.signal(sg,lambda *_:st.__setitem__(0,True))
 if hasattr(signal,"SIGHUP"):signal.signal(signal.SIGHUP,lambda *_:st.__setitem__(0,True))
 hk=HK();hok=hk.open();ax=axok()
 print("Airkey macOS Sync Ready ([Ctrl+Opt+C] global send, [s] send clip, [q] quit).",flush=True)
 if hok and not ax:print("Tip: Cmd+C then Ctrl+Opt+C to send (or enable Accessibility for Terminal for 1-step copy+send).",flush=True)
 elif not hok:print("Warn: Ctrl+Opt+C unavailable (use [s] + Enter).",flush=True)
 h=None;asm=PA();hb=tr=ht=0.0
 try:
  while not st[0]:
   now=time.monotonic()
   if h is None:
    if now-tr>=1.5:
     tr=now;c=Hid()
     try:c.open();c.hello(12);h=c;asm.R();hb=now;print("[ONLINE]",flush=True)
     except Exception:c.close()
    time.sleep(0.08)
   else:
    try:
     if now-hb>=4.0:h.hello(12);hb=now
     for pf in h.poll():
      ev=asm.feed(pf)
      if not ev:continue
      if ev[0]=="OK":
       pl,fl,sp=ev[2]
       try:tx=pl.decode("utf-8","strict")
       except UnicodeDecodeError:h.ack(ev[1],1,0);continue
       ok=wclip(tx)
       if not ok:h.ack(ev[1],3,0)
       else:
        ep=fpid();ch=bool(fl&1) and sp>0 and ep>0 and ep!=sp
        h.ack(ev[1],4 if ch else 0,len(pl))
        if ch:print(f"[PASTE-MANUAL] {len(tx)} chars (Cmd+V)",flush=True);ntf("Airkey Clip","Focus changed; press Cmd+V")
        else:print(f"[PASTE] {len(pl)}B",flush=True)
      else:h.ack(ev[1],ev[2],0)
    except Exception as e:
     print(f"[OFFLINE] {e}",flush=True)
     if h:h.close();h=None
   if hk.poll() and now-ht>=0.35:
    ht=now
    if h:
     try:
      if axok():cmdc()
      ok,m=h.send(rclip(),True);asm.R();hb=time.monotonic();print(f"[HK] {m}",flush=True);ntf("Airkey OK" if ok else "Airkey Fail",m)
     except Exception as e:
      print(f"[OFFLINE] {e}",flush=True);ntf("Airkey Offline",str(e))
      if h:h.close();h=None
    else:print("[HK] No ESP32",flush=True)
   r,_,_=select.select([sys.stdin],[],[],0)
   if r:
    raw=sys.stdin.readline()
    if not raw:break
    ln=raw.strip().lower()
    if ln in("q","quit"):break
    if ln=="s" and h:
     try:print(h.send(rclip(),True)[1],flush=True);asm.R();hb=time.monotonic()
     except Exception as e:
      print(f"[OFFLINE] {e}",flush=True)
      if h:h.close();h=None
 except KeyboardInterrupt:pass
 finally:
  hk.close()
  if h:
   try:h.hello(0)
   except:pass
   h.close()
  try:lk.close()
  except:pass
 return 0
if __name__=="__main__":raise SystemExit(main())
