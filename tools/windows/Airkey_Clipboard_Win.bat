@echo off
if /i "%~1"=="--version" (echo Airkey_Clipboard_Win v4.28.0 Clip-V2&exit /b 0)
chcp 65001 >nul
setlocal DisableDelayedExpansion
set "F=%~f0"
start "" powershell.exe -STA -NoProfile -ExecutionPolicy Bypass -WindowStyle Hidden -Command "$s=(Get-Content -LiteralPath $env:F -Raw -Encoding UTF8) -split ('###A'+'KC###'),2;iex $s[1]"
exit /b 0
###AKC###
$ErrorActionPreference="Stop"
$cs=@'
using System;using System.Collections.Generic;using System.Diagnostics;using System.Drawing;using System.Drawing.Drawing2D;using System.Drawing.Imaging;using System.IO;using System.IO.Compression;using System.Runtime.InteropServices;using System.Text;using System.Threading;using System.Windows.Forms;using Microsoft.Win32.SafeHandles;
namespace AKC{
public static class H{
public const string VER="4.28.0",PT="Clip-V2";
public const ushort VID=0x303A,PID=0x4012,UP=0xFF00;
public const int V1M=32768,MW=131072,MP=393216,IMGP=122880,IMGMX=6;
public static readonly UTF8Encoding U8=new UTF8Encoding(false,true);
public static readonly byte[] IMGH={0xFF,65,75,73,77,71,1};
public static volatile bool StopReq;
static readonly IntPtr Z=IntPtr.Zero;static int seq,iseq;static readonly object olk=new object();
[StructLayout(LayoutKind.Sequential)]struct SD{public int cb;public Guid g;public int f;public IntPtr r;}
[StructLayout(LayoutKind.Sequential)]struct HA{public int sz;public ushort v,p,ver;}
[StructLayout(LayoutKind.Sequential)]struct HC{public ushort u,up,il,ol,fl;[MarshalAs(UnmanagedType.ByValArray,SizeConst=27)]public ushort[] r;}
[DllImport("hid.dll")]static extern void HidD_GetHidGuid(out Guid g);
[DllImport("hid.dll")]static extern bool HidD_GetAttributes(SafeFileHandle h,ref HA a);
[DllImport("hid.dll")]static extern bool HidD_GetPreparsedData(SafeFileHandle h,out IntPtr p);
[DllImport("hid.dll")]static extern bool HidD_FreePreparsedData(IntPtr p);
[DllImport("hid.dll")]static extern int HidP_GetCaps(IntPtr p,out HC c);
[DllImport("hid.dll")]static extern bool HidD_SetNumInputBuffers(SafeFileHandle h,uint n);
[DllImport("hid.dll")]static extern bool HidD_FlushQueue(SafeFileHandle h);
[DllImport("setupapi.dll",CharSet=CharSet.Auto)]static extern IntPtr SetupDiGetClassDevs(ref Guid g,IntPtr e,IntPtr w,uint f);
[DllImport("setupapi.dll",CharSet=CharSet.Auto)]static extern bool SetupDiEnumDeviceInterfaces(IntPtr s,IntPtr d,ref Guid g,uint i,ref SD id);
[DllImport("setupapi.dll",CharSet=CharSet.Auto)]static extern bool SetupDiGetDeviceInterfaceDetail(IntPtr s,ref SD id,IntPtr b,uint sz,out uint rq,IntPtr d);
[DllImport("setupapi.dll",CharSet=CharSet.Auto)]static extern bool SetupDiDestroyDeviceInfoList(IntPtr s);
[DllImport("kernel32.dll",CharSet=CharSet.Auto)]static extern SafeFileHandle CreateFile(string n,uint a,uint sh,IntPtr sa,uint cd,uint fl,IntPtr t);
[DllImport("kernel32.dll",SetLastError=true)]static extern bool WriteFile(SafeFileHandle h,IntPtr b,uint n,out uint w,IntPtr ov);
[DllImport("kernel32.dll",SetLastError=true)]static extern bool ReadFile(SafeFileHandle h,IntPtr b,uint n,out uint r,IntPtr ov);
[DllImport("kernel32.dll")]static extern bool GetOverlappedResult(SafeFileHandle h,IntPtr ov,out uint tr,bool w);
[DllImport("kernel32.dll")]static extern bool CancelIoEx(SafeFileHandle h,IntPtr ov);
[DllImport("kernel32.dll")]static extern uint WaitForSingleObject(IntPtr h,uint ms);
[DllImport("kernel32.dll")]static extern IntPtr GlobalLock(IntPtr h);
[DllImport("kernel32.dll")]static extern bool GlobalUnlock(IntPtr h);
[DllImport("kernel32.dll")]static extern UIntPtr GlobalSize(IntPtr h);
[DllImport("user32.dll")]public static extern IntPtr GetForegroundWindow();
[DllImport("user32.dll")]static extern bool OpenClipboard(IntPtr h);
[DllImport("user32.dll")]static extern bool CloseClipboard();
[DllImport("user32.dll",CharSet=CharSet.Auto)]static extern uint RegisterClipboardFormat(string n);
[DllImport("user32.dll")]static extern IntPtr GetClipboardData(uint f);
[DllImport("user32.dll")]static extern uint EnumClipboardFormats(uint f);
static void Cp(Array a,int ao,Array b,int bo,int n){Buffer.BlockCopy(a,ao,b,bo,n);}
static void W2(byte[] b,int o,int v){b[o]=(byte)v;b[o+1]=(byte)(v>>8);}
static void W4(byte[] b,int o,int v){W2(b,o,v);W2(b,o+2,v>>16);}
public static byte[] Def(byte[] r){using(var m=new MemoryStream()){using(var d=new DeflateStream(m,CompressionMode.Compress,true))d.Write(r,0,r.Length);return m.ToArray();}}
public static byte[] Inf(byte[] c,int mx){if(c==null||c.Length==0)throw new InvalidDataException();using(var s=new MemoryStream(c))using(var d=new DeflateStream(s,CompressionMode.Decompress))using(var o=new MemoryStream()){byte[] b=new byte[4096];int t=0,n;while((n=d.Read(b,0,4096))>0){if((t+=n)>mx)throw new InvalidDataException();o.Write(b,0,n);}if(t==0)throw new InvalidDataException();return o.ToArray();}}
static int Cap(byte[] r){if(r!=null&&r.Length>=64&&r[60]==86&&r[61]==2){int kb=r[62]|(r[63]<<8);if(kb>=32)return Math.Min(kb*1024,MW);}return V1M;}
public static string GetClip(){for(int i=0;i<6;i++){try{return Clipboard.ContainsText()?Clipboard.GetText():"";}catch{Thread.Sleep(25);}}return "";}
static Bitmap C24(Image s){if(s==null||s.Width<=0||s.Height<=0)return null;var bm=new Bitmap(s.Width,s.Height,PixelFormat.Format24bppRgb);try{using(var g=Graphics.FromImage(bm)){g.Clear(Color.White);g.DrawImage(s,0,0,s.Width,s.Height);}return bm;}catch{bm.Dispose();throw;}}
static Bitmap B2B(byte[] b){if(b==null||b.Length<16)return null;using(var m=new MemoryStream(b,false))using(var im=Image.FromStream(m,false,true))return C24(im);}
static byte[] RMem(IntPtr hm){if(hm==Z)return null;ulong sz=GlobalSize(hm).ToUInt64();if(sz<16UL||sz>67108864UL)return null;IntPtr p=GlobalLock(hm);if(p==Z)return null;try{byte[] b=new byte[(int)sz];Marshal.Copy(p,b,0,b.Length);return b;}finally{GlobalUnlock(hm);}}
public static Bitmap DibToBmp(byte[] d){
if(d==null||d.Length<40)return null;
int bs=BitConverter.ToInt32(d,0),w=BitConverter.ToInt32(d,4),h=BitConverter.ToInt32(d,8);
if(bs<40||bs>d.Length||w<=0||w>32768||h==0||Math.Abs((long)h)>32768L)return null;
ushort bp=BitConverter.ToUInt16(d,14);int cp=BitConverter.ToInt32(d,16),cu=BitConverter.ToInt32(d,32);
int pl=(cu>0&&cu<=65536)?cu*4:(bp>0&&bp<=8)?(1<<bp)*4:(bs==40&&cp==3)?12:(bs==40&&cp==6)?16:0,of=14+bs+pl;
if(of<54||of>=14+d.Length)return null;
byte[] b=new byte[14+d.Length];b[0]=66;b[1]=77;W4(b,2,b.Length);W4(b,10,of);Cp(d,0,b,14,d.Length);return B2B(b);
}
static Bitmap W32Img(){
if(!OpenClipboard(Z))return null;
byte[] pn=null,db=null;Bitmap hb=null;
try{
foreach(var nm in new[]{"PNG","image/png"}){uint pf=RegisterClipboardFormat(nm);if(pf!=0){pn=RMem(GetClipboardData(pf));if(pn!=null)break;}}
if(pn==null)db=RMem(GetClipboardData(8u));
if(pn==null&&db==null){IntPtr h=GetClipboardData(2u);if(h!=Z){try{using(var t=Image.FromHbitmap(h))hb=C24(t);}catch{}}}
}finally{CloseClipboard();}
if(pn!=null){try{var bm=B2B(pn);if(bm!=null)return bm;}catch{}}
if(db!=null){try{var bm=DibToBmp(db);if(bm!=null)return bm;}catch{}}
return hb;
}
public static string ClipDiag(){for(int i=0;i<3;i++){if(OpenClipboard(Z)){try{var sb=new StringBuilder();uint f=0;int c=0;while((f=EnumClipboardFormats(f))!=0&&c<8){if(c++>0)sb.Append(',');sb.Append(f);}return c==0?"none":"cf:"+sb;}finally{CloseClipboard();}}Thread.Sleep(20);}return "locked";}
public static bool IsPureSnip(){try{if(Clipboard.ContainsText()||Clipboard.ContainsFileDropList())return false;var d=Clipboard.GetDataObject();return d==null||(!d.GetDataPresent("HTML Format")&&!d.GetDataPresent("Rich Text Format"));}catch{return false;}}
public static int ImgSig(Image im){var b=im as Bitmap;if(b==null)return 0;int h=b.Width*397^b.Height;for(int y=0;y<4;y++)for(int x=0;x<4;x++)h=h*31+b.GetPixel(b.Width*x/4,b.Height*y/4).ToArgb();return h==0?1:h;}
public static Image GetClipImg(){
for(int i=0;i<6;i++){try{
var w=W32Img();if(w!=null)return w;
if(Clipboard.ContainsImage()){try{using(var im=Clipboard.GetImage()){var bm=C24(im);if(bm!=null)return bm;}}catch{}}
if(Clipboard.ContainsFileDropList()){var fl=Clipboard.GetFileDropList();if(fl!=null&&fl.Count==1){string p=fl[0],e=Path.GetExtension(p).ToLowerInvariant();if((e==".png"||e==".jpg"||e==".jpeg"||e==".bmp"||e==".gif"||e==".tif"||e==".tiff")&&File.Exists(p)&&new FileInfo(p).Length<=26214400L)using(var fs=File.OpenRead(p))using(var im=Image.FromStream(fs,false,true))return C24(im);}}
if(i<2)Thread.Sleep(30);else return null;
}catch{Thread.Sleep(30);}}return null;
}
public static byte[] EncImg(Image s,int maxB,out int ow,out int oh){
ow=s.Width;oh=s.Height;ImageCodecInfo jc=null;foreach(var c in ImageCodecInfo.GetImageEncoders())if(c.FormatID==ImageFormat.Jpeg.Guid){jc=c;break;}
bool big=Math.Max(s.Width,s.Height)>1440;
int[] eg=big?new[]{1600,1440,1440,1280,1024}:new[]{1440,1440,1280,1024};
long[] ql=big?new[]{70L,66L,60L,58L,52L}:new[]{72L,64L,58L,52L};
byte[] best=null,fb=null;int bw=ow,bh=oh,fw=ow,fh=oh;int p1=Math.Min(maxB,120832),p2=Math.Min(maxB,245760),p3=Math.Min(maxB,368640);
for(int i=0;i<eg.Length;i++){
int mx=Math.Max(s.Width,s.Height);double sc=mx>eg[i]?(double)eg[i]/mx:1.0;int nw=Math.Max(1,(int)Math.Round(s.Width*sc)),nh=Math.Max(1,(int)Math.Round(s.Height*sc));
using(var bm=new Bitmap(nw,nh,PixelFormat.Format24bppRgb)){
using(var g=Graphics.FromImage(bm)){g.Clear(Color.White);g.InterpolationMode=InterpolationMode.HighQualityBilinear;g.DrawImage(s,0,0,nw,nh);}
using(var ms=new MemoryStream())using(var ep=new EncoderParameters(1)){ep.Param[0]=new EncoderParameter(System.Drawing.Imaging.Encoder.Quality,ql[i]);bm.Save(ms,jc,ep);byte[] bf=ms.ToArray();best=bf;bw=nw;bh=nh;
if(i==0){if(bf.Length<=p1){ow=nw;oh=nh;return bf;}if(bf.Length<=p2){fb=bf;fw=nw;fh=nh;}}
else if(i==1){if(bf.Length<=p1){ow=nw;oh=nh;return bf;}if(fb!=null){ow=fw;oh=fh;return fb;}}
else if(bf.Length<=(i==2?p3:maxB)){ow=nw;oh=nh;return bf;}
}}
}ow=bw;oh=bh;return best;
}
public static byte[][] PackImg(byte[] jpg,int w,int h,int pc){
if(jpg==null||jpg.Length<4||pc<1024)throw new ArgumentException("Bad");
int pt=(jpg.Length+pc-1)/pc;if(pt<1||pt>IMGMX)throw new InvalidOperationException("TooBig");
ushort tc=Crc(jpg);int id=Interlocked.Increment(ref iseq)&65535;if(id==0)id=1;byte[][] r=new byte[pt][];
for(int i=0;i<pt;i++){int st=i*pc,ln=Math.Min(pc,jpg.Length-st);byte[] pk=new byte[18+ln];Cp(IMGH,0,pk,0,7);W2(pk,8,id);pk[10]=(byte)i;pk[11]=(byte)pt;W2(pk,12,w);W2(pk,14,h);W2(pk,16,tc);Cp(jpg,st,pk,18,ln);r[i]=pk;}return r;
}
public static bool SetClip(string t){
if(string.IsNullOrEmpty(t)){try{Clipboard.Clear();return true;}catch{return false;}}
try{var d=new DataObject();d.SetText(t,TextDataFormat.UnicodeText);d.SetData("ExcludeClipboardContentFromMonitorProcessing",new MemoryStream(new byte[]{1}));foreach(var k in new[]{"CanIncludeInClipboardHistory","CanUploadToCloudClipboard"})d.SetData(k,new MemoryStream(new byte[4]));Clipboard.SetDataObject(d,true,12,40);return true;}
catch{try{Clipboard.SetDataObject(t,true,12,40);return true;}catch{return false;}}
}
static string Err(byte s){string[] e={"","","NoPhone","TooBig","CRC","Seq","Busy","BLEFail","Upgrade App"};return s<e.Length&&e[s].Length>0?e[s]:"Err "+s;}
public static ushort Crc(byte[] d){ushort c=0xFFFF;for(int i=0;i<d.Length;i++){c^=(ushort)(d[i]<<8);for(int b=0;b<8;b++)c=(ushort)((c&0x8000)!=0?(c<<1)^0x1021:c<<1);}return c;}
static byte Mid(){byte id=(byte)(Interlocked.Increment(ref seq)&255);return id==0?(byte)1:id;}
public sealed class LSet:IDisposable{
public readonly SafeFileHandle[] h;public readonly int[] ol;public readonly int il0;
public LSet(SafeFileHandle[] hs,int[] ols,int il){h=hs;ol=ols;il0=il;}
public void Dispose(){for(int i=0;i<h.Length;i++)if(h[i]!=null){try{h[i].Dispose();}catch{}}}
}
public static LSet OpenLanes(){
SafeFileHandle[] sh=new SafeFileHandle[3];int[] so=new int[3];int il0=65;
Guid g;HidD_GetHidGuid(out g);IntPtr di=SetupDiGetClassDevs(ref g,Z,Z,18u);if(di==Z||di==new IntPtr(-1))return null;
try{for(uint ix=0;;ix++){
SD sd=new SD{cb=Marshal.SizeOf(typeof(SD))};if(!SetupDiEnumDeviceInterfaces(di,Z,ref g,ix,ref sd))break;
uint rq;SetupDiGetDeviceInterfaceDetail(di,ref sd,Z,0,out rq,Z);if(rq==0)continue;IntPtr db=Marshal.AllocHGlobal((int)rq);
try{Marshal.WriteInt32(db,IntPtr.Size==8?8:4+Marshal.SystemDefaultCharSize);uint dm;if(!SetupDiGetDeviceInterfaceDetail(di,ref sd,db,rq,out dm,Z))continue;
string p=Marshal.PtrToStringAuto(IntPtr.Add(db,4));if(string.IsNullOrEmpty(p)||p.IndexOf("vid_303a&pid_4012",StringComparison.OrdinalIgnoreCase)<0)continue;
SafeFileHandle h=CreateFile(p,0xC0000000u,3u,Z,3u,0x40000000u,Z);if(h.IsInvalid){h.Dispose();continue;}
HA ha=new HA{sz=Marshal.SizeOf(typeof(HA))};int li=-1;int ol=65,il=65;
if(HidD_GetAttributes(h,ref ha)&&ha.v==VID&&ha.p==PID){IntPtr pp;if(HidD_GetPreparsedData(h,out pp)){try{HC c;if(HidP_GetCaps(pp,out c)>=0&&c.ol>=65){
if(c.up==UP&&c.il>=65&&sh[0]==null){li=0;ol=c.ol;il=c.il;}
else if(c.up==(ushort)(UP+1)&&c.il>=9&&sh[1]==null){li=1;ol=c.ol;il=c.il;}
else if(c.up==(ushort)(UP+2)&&c.il>=9&&sh[2]==null){li=2;ol=c.ol;il=c.il;}
}}finally{HidD_FreePreparsedData(pp);}}}
if(li>=0){if(li==0){if(!HidD_SetNumInputBuffers(h,512))HidD_SetNumInputBuffers(h,256);il0=il;}sh[li]=h;so[li]=ol;if(sh[0]!=null&&sh[1]!=null&&sh[2]!=null)break;}
else h.Dispose();
}finally{Marshal.FreeHGlobal(db);}
}}finally{SetupDiDestroyDeviceInfoList(di);}
if(sh[0]==null){for(int i=1;i<3;i++)if(sh[i]!=null)sh[i].Dispose();return null;}
int cnt=1+(sh[1]!=null?1:0)+(sh[2]!=null?1:0);
var ah=new SafeFileHandle[cnt];var ao=new int[cnt];int k=0;
for(int i=0;i<3;i++)if(sh[i]!=null){ah[k]=sh[i];ao[k]=so[i];k++;}
return new LSet(ah,ao,il0);
}
public static SafeFileHandle Open(out int ol,out int il){
ol=il=65;Guid g;HidD_GetHidGuid(out g);IntPtr di=SetupDiGetClassDevs(ref g,Z,Z,18u);if(di==Z||di==new IntPtr(-1))return null;
try{for(uint ix=0;;ix++){
SD sd=new SD{cb=Marshal.SizeOf(typeof(SD))};if(!SetupDiEnumDeviceInterfaces(di,Z,ref g,ix,ref sd))break;
uint rq;SetupDiGetDeviceInterfaceDetail(di,ref sd,Z,0,out rq,Z);if(rq==0)continue;IntPtr db=Marshal.AllocHGlobal((int)rq);
try{Marshal.WriteInt32(db,IntPtr.Size==8?8:4+Marshal.SystemDefaultCharSize);uint dm;if(!SetupDiGetDeviceInterfaceDetail(di,ref sd,db,rq,out dm,Z))continue;
string p=Marshal.PtrToStringAuto(IntPtr.Add(db,4));if(string.IsNullOrEmpty(p)||p.IndexOf("vid_303a&pid_4012",StringComparison.OrdinalIgnoreCase)<0)continue;
SafeFileHandle h=CreateFile(p,0xC0000000u,3u,Z,3u,0x40000000u,Z);if(h.IsInvalid){h.Dispose();continue;}
HA ha=new HA{sz=Marshal.SizeOf(typeof(HA))};bool ok=false;
if(HidD_GetAttributes(h,ref ha)&&ha.v==VID&&ha.p==PID){IntPtr pp;if(HidD_GetPreparsedData(h,out pp)){try{HC c;if(HidP_GetCaps(pp,out c)>=0&&c.up==UP&&c.ol>=65&&c.il>=65){ol=c.ol;il=c.il;ok=true;}}finally{HidD_FreePreparsedData(pp);}}}
if(ok){if(!HidD_SetNumInputBuffers(h,512))HidD_SetNumInputBuffers(h,256);return h;}h.Dispose();
}finally{Marshal.FreeHGlobal(db);}
}}finally{SetupDiDestroyDeviceInfoList(di);}return null;
}
static void Rov(IntPtr p,IntPtr ev){for(int i=0,sz=Marshal.SizeOf(typeof(NativeOverlapped));i<sz;i++)Marshal.WriteByte(p,i,0);Marshal.StructureToPtr(new NativeOverlapped{EventHandle=ev},p,false);}
static IntPtr Ov(IntPtr ev){IntPtr p=Marshal.AllocHGlobal(Marshal.SizeOf(typeof(NativeOverlapped)));Rov(p,ev);return p;}
public sealed class Wr:IDisposable{
readonly SafeFileHandle h;readonly byte[] b;GCHandle pin;readonly ManualResetEvent e;IntPtr ov;bool dis;
public Wr(SafeFileHandle h,int ol){this.h=h;b=new byte[ol];pin=GCHandle.Alloc(b,GCHandleType.Pinned);e=new ManualResetEvent(false);ov=Ov(e.SafeWaitHandle.DangerousGetHandle());}
public bool Write(byte[] f,int ms){
if(dis||ov==Z)return false;bool lk=false;
try{Monitor.TryEnter(olk,Math.Min(ms,800),ref lk);if(!lk)return false;
Array.Clear(b,0,b.Length);Cp(f,0,b,1,Math.Min(64,b.Length-1));e.Reset();IntPtr eh=e.SafeWaitHandle.DangerousGetHandle();Rov(ov,eh);uint wr;
if(!WriteFile(h,pin.AddrOfPinnedObject(),(uint)b.Length,out wr,ov)){if(Marshal.GetLastWin32Error()!=997)return false;if(WaitForSingleObject(eh,(uint)ms)!=0){CancelIoEx(h,ov);uint ig;GetOverlappedResult(h,ov,out ig,true);return false;}if(!GetOverlappedResult(h,ov,out wr,false))return false;}return wr>0;
}finally{if(lk)Monitor.Exit(olk);}
}
public void Dispose(){if(dis)return;dis=true;if(ov!=Z){Marshal.FreeHGlobal(ov);ov=Z;}e.Dispose();if(pin.IsAllocated)pin.Free();}
}
public sealed class WrPipe:IDisposable{
const int K=4;
readonly SafeFileHandle[] hs;readonly int n;readonly byte[][] bs;readonly GCHandle[] ps;readonly ManualResetEvent[] es;readonly IntPtr[] ovs;readonly bool[] pd;readonly int[] nx;bool dis;
public WrPipe(LSet ls){
n=ls.h.Length;hs=ls.h;int tot=n*K;bs=new byte[tot][];ps=new GCHandle[tot];es=new ManualResetEvent[tot];ovs=new IntPtr[tot];pd=new bool[tot];nx=new int[n];
for(int li=0;li<n;li++)for(int k=0;k<K;k++){int idx=li*K+k;bs[idx]=new byte[ls.ol[li]];ps[idx]=GCHandle.Alloc(bs[idx],GCHandleType.Pinned);es[idx]=new ManualResetEvent(false);ovs[idx]=Ov(es[idx].SafeWaitHandle.DangerousGetHandle());}
}
bool WaitSlot(int li,int idx,int ms){
if(!pd[idx])return true;pd[idx]=false;IntPtr eh=es[idx].SafeWaitHandle.DangerousGetHandle();
if(WaitForSingleObject(eh,(uint)ms)!=0){CancelIoEx(hs[li],ovs[idx]);uint ig;GetOverlappedResult(hs[li],ovs[idx],out ig,true);return false;}
uint wr;return GetOverlappedResult(hs[li],ovs[idx],out wr,false)&&wr>0;
}
public bool WriteAsync(int li,byte[] f,int ms){
if(dis||li<0||li>=n)return false;int k=nx[li]&(K-1),idx=li*K+k;if(!WaitSlot(li,idx,ms))return false;
byte[] b=bs[idx];Array.Clear(b,0,b.Length);Cp(f,0,b,1,Math.Min(64,b.Length-1));es[idx].Reset();IntPtr eh=es[idx].SafeWaitHandle.DangerousGetHandle();Rov(ovs[idx],eh);uint wr;
if(!WriteFile(hs[li],ps[idx].AddrOfPinnedObject(),(uint)b.Length,out wr,ovs[idx])){if(Marshal.GetLastWin32Error()!=997)return false;pd[idx]=true;}else if(wr==0)return false;
nx[li]++;return true;
}
public bool Flush(int ms){bool ok=true;for(int li=0;li<n;li++)for(int k=0;k<K;k++){int idx=li*K+k;if(pd[idx]&&!WaitSlot(li,idx,ok?ms:100))ok=false;}return ok;}
public bool WriteSync0(byte[] f,int ms){return Flush(ms)&&WriteAsync(0,f,ms)&&Flush(ms);}
public void Dispose(){
if(dis)return;dis=true;
for(int li=0;li<n;li++)for(int k=0;k<K;k++){
int idx=li*K+k;if(pd[idx]){try{CancelIoEx(hs[li],ovs[idx]);uint ig;GetOverlappedResult(hs[li],ovs[idx],out ig,true);}catch{}pd[idx]=false;}
if(ovs[idx]!=Z){Marshal.FreeHGlobal(ovs[idx]);ovs[idx]=Z;}if(es[idx]!=null)es[idx].Dispose();if(ps[idx].IsAllocated)ps[idx].Free();
}
}
}
static bool Wf(SafeFileHandle h,int ol,byte[] f,int ms){using(var w=new Wr(h,ol))return w.Write(f,ms);}
public static bool Hello(SafeFileHandle h,int ol,ushort s){byte[] f=new byte[64];f[0]=0xCA;f[1]=32;f[2]=Mid();f[3]=1;W2(f,4,s);f[6]=2;return Wf(h,ol,f,600);}
public static bool Ack(SafeFileHandle h,int ol,byte mid,byte st,ushort ln){byte[] f=new byte[64];f[0]=0xCA;f[1]=33;f[2]=mid;f[3]=st;W2(f,4,ln);return Wf(h,ol,f,600);}
public sealed class Rd:IDisposable{
readonly SafeFileHandle h;readonly byte[] b;GCHandle pin;readonly ManualResetEvent e;IntPtr ov;bool dis;
public Rd(SafeFileHandle h,int il){this.h=h;b=new byte[il];pin=GCHandle.Alloc(b,GCHandleType.Pinned);e=new ManualResetEvent(false);ov=Ov(e.SafeWaitHandle.DangerousGetHandle());}
public int Read(int ms,out byte[] f){
f=null;if(dis||ov==Z)return -1;e.Reset();IntPtr eh=e.SafeWaitHandle.DangerousGetHandle();Rov(ov,eh);uint rd=0;
if(!ReadFile(h,pin.AddrOfPinnedObject(),(uint)b.Length,out rd,ov)){if(Marshal.GetLastWin32Error()!=997)return -1;if(WaitForSingleObject(eh,(uint)ms)!=0){CancelIoEx(h,ov);uint lr=0;if(!GetOverlappedResult(h,ov,out lr,true)||lr<65)return 0;rd=lr;}else if(!GetOverlappedResult(h,ov,out rd,false))return -1;}
if(rd>=65){f=new byte[64];Cp(b,1,f,0,64);return 1;}return 0;
}
public void Dispose(){if(dis)return;dis=true;if(ov!=Z){Marshal.FreeHGlobal(ov);ov=Z;}e.Dispose();if(pin.IsAllocated)pin.Free();}
}
static byte[] Rsp(Rd r,int ms,byte mid){var sw=Stopwatch.StartNew();while(sw.ElapsedMilliseconds<ms&&!StopReq){int rem=(int)Math.Min(250,ms-sw.ElapsedMilliseconds);if(rem<=0)break;byte[] f;int st=r.Read(rem,out f);if(st<0)return null;if(st==1&&f[0]==0xCB&&(mid==0||f[2]==mid))return f;}return null;}
static byte[] PingTx(LSet ls,WrPipe wp,Rd rd){HidD_FlushQueue(ls.h[0]);byte id=Mid();byte[] f=new byte[64];f[0]=0xCA;f[1]=16;f[2]=id;return wp.WriteSync0(f,1000)?Rsp(rd,1500,id):null;}
public static string Ping(){using(var ls=OpenLanes()){if(ls==null)return "No ESP32";using(var wp=new WrPipe(ls))using(var rd=new Rd(ls.h[0],ls.il0)){byte[] pr=PingTx(ls,wp,rd);if(pr==null)return "No RSP";byte fl=pr[3];int ln=(fl&64)!=0?ls.h.Length:1;return "Phone:"+((fl&1)!=0?"ON":"OFF")+" Clip:"+((fl&2)!=0?"ON":"OFF")+" V2:"+((fl&48)==48?"YES":"NO")+" L:"+ln+" Cap:"+(Cap(pr)/1024)+"KB";}}}
static readonly object txLk=new object();static LSet tLs;static WrPipe tWp;static Rd tRd;static bool tOk,tFv2,tPv2,tMl;static int tCap=V1M;
public static void DropTx(){lock(txLk){DropTxN();}}
static void DropTxN(){tOk=false;if(tRd!=null){tRd.Dispose();tRd=null;}if(tWp!=null){tWp.Dispose();tWp=null;}if(tLs!=null){tLs.Dispose();tLs=null;}}
static bool EnsureTx(out string err){
err="";if(tOk&&tLs!=null&&tWp!=null&&tRd!=null)return true;
DropTxN();tLs=OpenLanes();if(tLs==null){err="No ESP32";return false;}
tWp=new WrPipe(tLs);tRd=new Rd(tLs.h[0],tLs.il0);
byte[] pr=PingTx(tLs,tWp,tRd);if(pr==null){DropTxN();err="Ping timeout";return false;}
byte fl=pr[3];if((fl&3)!=3){DropTxN();err=(fl&1)==0?"NoPhone":"OldApp";return false;}
tFv2=(fl&16)!=0;tPv2=(fl&32)!=0;tMl=(fl&64)!=0;tCap=Cap(pr);tOk=true;return true;
}
static bool SendWire(LSet ls,WrPipe wp,Rd rd,byte[] w,byte sf,int lanes,out string msg,out bool ioFail){
msg="";ioFail=false;
for(int at=0;at<2&&!StopReq;at++){
HidD_FlushQueue(ls.h[0]);byte mid=Mid();ushort crc=Crc(w);byte[] f=new byte[64];f[0]=0xCA;f[1]=1;f[2]=mid;f[3]=sf;W4(f,4,w.Length);f[8]=67;f[9]=82;W2(f,10,crc);
if(!wp.WriteSync0(f,1500)){msg="TX err";ioFail=true;return false;}
byte[] sr=Rsp(rd,2000,mid);if(sr==null){msg=StopReq?"Cancelled":"No ACK";ioFail=!StopReq;return false;}
if(sr[1]!=0){if((sr[1]==4||sr[1]==5||sr[1]==6)&&at==0&&!StopReq){Thread.Sleep(120);continue;}msg=Err(sr[1]);return false;}
byte sfl=sr[3];tFv2=(sfl&16)!=0;tPv2=(sfl&32)!=0;tMl=(sfl&64)!=0;tCap=Cap(sr);
int nl=tMl?Math.Min(lanes,ls.h.Length):1;
ushort sq=0;for(int off=0;off<w.Length;){if(StopReq){wp.Flush(200);msg="Cancelled";return false;}int n=Math.Min(58,w.Length-off);Array.Clear(f,0,64);f[0]=0xCA;f[1]=2;f[2]=mid;f[3]=(byte)n;W2(f,4,sq);Cp(w,off,f,6,n);if(!wp.WriteAsync(sq%nl,f,2000)){wp.Flush(200);msg="Data err";ioFail=true;return false;}off+=n;sq++;}
if(StopReq){wp.Flush(200);msg="Cancelled";return false;}
if(!wp.Flush(2500)){msg="Flush err";ioFail=true;return false;}
Array.Clear(f,0,64);f[0]=0xCA;f[1]=3;f[2]=mid;W2(f,4,crc);if(!wp.WriteSync0(f,2000)){msg="End err";ioFail=true;return false;}
byte[] fr=Rsp(rd,Math.Min(90000,Math.Max(12000,12000+w.Length)),mid);if(fr==null){msg=StopReq?"Cancelled":"Timeout";ioFail=!StopReq;return false;}
if(fr[1]==1)return true;if((fr[1]==4||fr[1]==5||fr[1]==6)&&at==0&&!StopReq){Thread.Sleep(120);continue;}
msg=Err(fr[1]);return false;
}if(StopReq)msg="Cancelled";return false;
}
public static bool SendAny(string t,Image im,bool pen,out string msg){
msg="";bool isImg=im!=null;if(!isImg&&string.IsNullOrEmpty(t)){msg="Empty";return false;}
byte[] u=isImg?null:Encoding.UTF8.GetBytes(t);if(!isImg&&u.Length>MP){msg="TooBig";return false;}
lock(txLk){
for(int tr=0;tr<2&&!StopReq;tr++){
if(!EnsureTx(out msg))return false;
bool v2=tFv2&&tPv2;int cap=tCap;int nl=tMl?tLs.h.Length:1;bool ext=false,iof=false;
try{
if(isImg){
int pc=v2?Math.Min(IMGP,cap-64):(V1M-64),ow,oh;byte[] jpg=EncImg(im,pc*IMGMX,out ow,out oh);
if(jpg==null||jpg.Length>pc*IMGMX){msg="TooBig";return false;}
byte[][] ps=PackImg(jpg,ow,oh,pc);
if(pen&&!StopReq&&(ps.Length>1||nl==1&&jpg.Length>V1M)){byte[] hf=new byte[64];hf[0]=0xCA;hf[1]=32;hf[2]=Mid();hf[3]=1;W2(hf,4,ps.Length>1?90:60);hf[6]=2;ext=tWp.WriteSync0(hf,600);}
bool allOk=true;
for(int i=0;i<ps.Length;i++){if(StopReq){msg="Cancelled";return false;}string pm;if(!SendWire(tLs,tWp,tRd,ps[i],0,nl,out pm,out iof)){msg=ps.Length>1?("P"+(i+1)+"/"+ps.Length+":"+pm):pm;allOk=false;break;}}
if(allOk){msg="IMG "+ow+"x"+oh+" "+((jpg.Length+512)/1024)+"KB"+(ps.Length>1?" ("+ps.Length+"p)":"")+(nl>1?" ["+nl+"L]":"");return true;}
if(iof&&tr==0){DropTxN();continue;}return false;
}
if(!v2&&u.Length>V1M){msg=!tFv2?"Upgrade FW":"Upgrade App";return false;}
byte[] w=u;byte sf=0;if(v2&&u.Length>=128){byte[] d=Def(u);if(d.Length>0&&d.Length<u.Length){w=d;sf=1;}}
if(w.Length>cap){msg="TooBig";return false;}
if(pen&&w.Length>V1M&&!StopReq){byte[] hf=new byte[64];hf[0]=0xCA;hf[1]=32;hf[2]=Mid();hf[3]=1;W2(hf,4,90);hf[6]=2;ext=tWp.WriteSync0(hf,600);}
if(SendWire(tLs,tWp,tRd,w,sf,nl,out msg,out iof)){msg="OK "+t.Length;return true;}
if(iof&&tr==0){DropTxN();continue;}return false;
}finally{if(ext&&tWp!=null){byte[] hf=new byte[64];hf[0]=0xCA;hf[1]=32;hf[2]=Mid();hf[3]=1;W2(hf,4,StopReq?0:(pen?12:0));hf[6]=2;tWp.WriteSync0(hf,600);}}
}}return false;
}
}
public sealed class A{
bool on;byte mid,fl;IntPtr hw;int el,sq,rl;byte[] bf;
public void R(){on=false;bf=null;el=sq=rl=0;fl=0;hw=IntPtr.Zero;}
public int Feed(byte[] f,out byte id,out byte flg,out IntPtr shw,out byte[] raw){
id=0;flg=0;shw=IntPtr.Zero;raw=null;if(f==null||f.Length<64||f[0]!=0xCC)return 0;
byte c=f[1];id=f[2];byte m=f[3];ushort a=(ushort)(f[4]|(f[5]<<8));
if(c==1){int tl=f[4]|(f[5]<<8)|(f[6]<<16)|(f[7]<<24);if((m&~3)!=0||tl<=0||tl>H.MW){R();return 2;}on=true;mid=id;fl=m;hw=H.GetForegroundWindow();el=tl;sq=0;rl=0;bf=new byte[tl];return 0;}
if(c==4){if(on&&id==mid)R();return 0;}
if(c==2){if(!on||id!=mid)return 0;if(a!=sq||m>58||rl+m>el){R();return 2;}if(m>0){Buffer.BlockCopy(f,6,bf,rl,m);rl+=m;}sq++;return 0;}
if(c==3){if(!on||id!=mid)return 0;byte[] b=bf;int g=rl,w=el;flg=fl;shw=hw;R();if(b==null||g!=w)return 2;if(H.Crc(b)!=a)return 1;if((flg&2)!=0){try{b=H.Inf(b,H.MP);}catch{return 1;}}else if(b.Length>H.MP)return 2;raw=b;return 10;}
return 0;
}
}
public sealed class W:Form{
[StructLayout(LayoutKind.Sequential)]struct INP{public uint t;public IU u;}
[StructLayout(LayoutKind.Explicit)]struct IU{[FieldOffset(0)]public MI m;[FieldOffset(0)]public KI k;}
[StructLayout(LayoutKind.Sequential)]struct MI{public int x,y;public uint d,f,t;public UIntPtr e;}
[StructLayout(LayoutKind.Sequential)]struct KI{public ushort v,s;public uint f,t;public UIntPtr e;}
[DllImport("user32.dll")]static extern bool RegisterHotKey(IntPtr h,int id,uint m,uint v);
[DllImport("user32.dll")]static extern bool UnregisterHotKey(IntPtr h,int id);
[DllImport("user32.dll")]static extern bool AddClipboardFormatListener(IntPtr h);
[DllImport("user32.dll")]static extern bool RemoveClipboardFormatListener(IntPtr h);
[DllImport("user32.dll")]static extern short GetAsyncKeyState(int v);
[DllImport("user32.dll")]static extern uint GetClipboardSequenceNumber();
[DllImport("user32.dll")]static extern uint MapVirtualKey(uint c,uint m);
[DllImport("user32.dll")]static extern uint SendInput(uint n,INP[] p,int cb);
static INP Ki(ushort vk,bool up){INP i=new INP();i.t=1;i.u.k.v=vk;i.u.k.s=(ushort)(MapVirtualKey(vk,0)&255);i.u.k.f=up?2u:0u;return i;}
sealed class Qi{public string tx;public Image im;public bool au;}
readonly NotifyIcon tr;readonly ToolStripMenuItem tg,ai,st;readonly System.Windows.Forms.Timer dbt;readonly object qlk=new object();readonly Queue<Qi> sq=new Queue<Qi>();bool qon;EventWaitHandle sev;RegisteredWaitHandle rwh;int busy;volatile int lsig,ltick;uint lseq;volatile bool stop,pen=true,aimg=true;Thread th;
static ToolStripMenuItem Mi(string t,EventHandler c){var m=new ToolStripMenuItem(t);if(c!=null)m.Click+=c;return m;}
public W(){
ShowInTaskbar=false;Opacity=0;FormBorderStyle=(FormBorderStyle)5;WindowState=(FormWindowState)1;Size=Size.Empty;
dbt=new System.Windows.Forms.Timer{Interval=90};dbt.Tick+=delegate{dbt.Stop();if(!stop&&aimg)AutoTrig();};
var cm=new ContextMenuStrip();
var hd=Mi("Airkey v"+H.VER+" ("+H.PT+")",delegate{if(Interlocked.CompareExchange(ref busy,1,0)!=0)return;ThreadPool.QueueUserWorkItem(delegate{try{Tip("Airkey",H.Ping(),1,true);}catch(Exception er){Tip("Airkey",er.Message,3,true);}finally{Interlocked.Exchange(ref busy,0);}});});
st=Mi("Status: Ready",null);st.Enabled=false;
tg=Mi("Paste ON",null);tg.CheckOnClick=true;tg.Checked=true;tg.CheckedChanged+=delegate{pen=tg.Checked;tg.Text=pen?"Paste ON":"Paste OFF";};
ai=Mi("Auto Img ON",null);ai.CheckOnClick=true;ai.Checked=true;ai.CheckedChanged+=delegate{aimg=ai.Checked;ai.Text=aimg?"Auto Img ON":"Auto Img OFF";};
cm.Items.AddRange(new ToolStripItem[]{hd,st,new ToolStripSeparator(),tg,ai,Mi("Send Clipboard",delegate{Trig(false);}),Mi("Exit",delegate{Close();})});
tr=new NotifyIcon{Icon=SystemIcons.Application,Text="Airkey v"+H.VER+" (Ctrl+Alt+C)",ContextMenuStrip=cm,Visible=true};
}
protected override void OnHandleCreated(EventArgs e){
base.OnHandleCreated(e);lseq=GetClipboardSequenceNumber();
try{sev=new EventWaitHandle(false,EventResetMode.ManualReset,"Local\\AirkeyClipboardStopEvt");sev.Reset();rwh=ThreadPool.RegisterWaitForSingleObject(sev,delegate{if(!stop&&!IsDisposed){try{BeginInvoke(new Action(Close));}catch{}}},null,-1,true);}catch{}
AddClipboardFormatListener(Handle);
bool hk=RegisterHotKey(Handle,1,0x4003u,0x43u);
th=new Thread(Loop){IsBackground=true,Priority=ThreadPriority.AboveNormal};th.SetApartmentState(ApartmentState.STA);th.Start();
if(!hk)Tip("Airkey","Ctrl+Alt+C busy; use tray",2,true);
}
protected override void OnFormClosing(FormClosingEventArgs e){
H.StopReq=true;stop=true;dbt.Stop();dbt.Dispose();RemoveClipboardFormatListener(Handle);UnregisterHotKey(Handle,1);
lock(qlk){while(sq.Count>0){var d=sq.Dequeue();if(d.im!=null)d.im.Dispose();}}
if(rwh!=null){try{rwh.Unregister(null);}catch{}rwh=null;}
if(sev!=null){try{sev.Dispose();}catch{}sev=null;}
if(th!=null){try{th.Join(1200);}catch{}th=null;}
H.DropTx();
try{int ol,il;using(var h=H.Open(out ol,out il)){if(h!=null)H.Hello(h,ol,0);}}catch{}
tr.Visible=false;var c=tr.ContextMenuStrip;tr.ContextMenuStrip=null;if(c!=null)c.Dispose();tr.Dispose();base.OnFormClosing(e);
}
void Loop(){
var asm=new A();
while(!stop){
int ol,il;var h=H.Open(out ol,out il);if(h==null){for(int i=0;i<15&&!stop;i++)Thread.Sleep(100);continue;}
try{using(var rd=new H.Rd(h,il)){
asm.R();bool le=pen;var hb=Stopwatch.StartNew();H.Hello(h,ol,le?(ushort)12:(ushort)0);
while(!stop){
bool ce=pen;
if(ce!=le&&Thread.VolatileRead(ref busy)==0){le=ce;if(!H.Hello(h,ol,ce?(ushort)12:(ushort)0))break;hb.Restart();}
else if(ce&&hb.ElapsedMilliseconds>=4000&&Thread.VolatileRead(ref busy)==0){if(!H.Hello(h,ol,12))break;hb.Restart();}
byte[] rf;int r=rd.Read(250,out rf);if(r<0)break;if(r==0||rf==null||rf[0]!=0xCC||!ce)continue;
byte id,flg;IntPtr shw;byte[] raw;int st0=asm.Feed(rf,out id,out flg,out shw,out raw);
if(st0==1||st0==2){H.Ack(h,ol,id,(byte)st0,0);continue;}
if(st0==10&&raw!=null){
string tx;try{tx=H.U8.GetString(raw).Replace("\r\n","\n").Replace("\r","\n").Replace("\n","\r\n");}catch{H.Ack(h,ol,id,1,0);continue;}
if(!(!stop&&H.SetClip(tx)))H.Ack(h,ol,id,3,0);
else{bool ch=((flg&1)!=0)&&shw!=IntPtr.Zero&&H.GetForegroundWindow()!=shw;H.Ack(h,ol,id,ch?(byte)4:(byte)0,(ushort)raw.Length);if(ch)Tip("Airkey","Focus changed; Ctrl+V",1,true);}
}
}}}catch{}finally{if(stop)try{H.Hello(h,ol,0);}catch{}h.Dispose();}
if(!stop)Thread.Sleep(800);
}
}
protected override void WndProc(ref Message m){if(m.Msg==0x0312&&m.WParam.ToInt32()==1)Trig(true);else if(m.Msg==0x031D&&aimg&&!stop){dbt.Stop();dbt.Start();}base.WndProc(ref m);}
void Tip(string t,string s,int ic,bool pop){if(stop||IsDisposed)return;try{if(IsHandleCreated)BeginInvoke(new Action(delegate{if(stop||IsDisposed)return;string m=string.IsNullOrEmpty(s)?" ":s,x=t+": "+m,v="Airkey v"+H.VER+" | "+m;st.Text=x.Length>72?x.Substring(0,72):x;tr.Text=v.Length>63?v.Substring(0,63):v;if(pop){tr.BalloonTipTitle=t;tr.BalloonTipText=m;tr.BalloonTipIcon=(ToolTipIcon)ic;tr.ShowBalloonTip(1500);}}));}catch{}}
bool Enq(Qi it,out int cnt){
lock(qlk){if(sq.Count>=24){cnt=sq.Count;return false;}sq.Enqueue(it);cnt=sq.Count+(qon?1:0);if(!qon){qon=true;Interlocked.Exchange(ref busy,1);ThreadPool.QueueUserWorkItem(delegate{Drain();});}return true;}
}
void Drain(){
try{
while(!stop){
Qi it;int rem;
lock(qlk){if(sq.Count==0){qon=false;Interlocked.Exchange(ref busy,0);return;}it=sq.Dequeue();rem=sq.Count;}
Interlocked.Exchange(ref busy,1);
try{
Tip("Airkey",(it.au?"Auto ":"")+"Sending"+(rem>0?(" ("+(rem+1)+" left)"):"")+"...",1,false);
string msg;bool ok=H.SendAny(it.tx,it.im,pen,out msg);
lock(qlk){rem=sq.Count;}
if(ok){
string s=rem>0?(msg+" (Q:"+rem+")"):msg;
Tip(it.au?"Auto Sent":"Sent",s,1,rem==0||!it.au);
}else{
bool fatal=(msg=="No ESP32"||msg=="NoPhone"||msg=="OldApp"||msg=="Cancelled");
bool sil=it.au&&fatal;
if(fatal){lock(qlk){while(sq.Count>0){var d=sq.Dequeue();if(d.im!=null)d.im.Dispose();}}lsig=0;}
Tip(sil?"Auto Skip":(it.au?"Auto Fail":"Fail"),msg,sil?1:3,!sil);
}
}catch(Exception ex){Tip(it.au?"Auto Fail":"Fail",ex.Message,3,true);}
finally{if(it.im!=null)it.im.Dispose();}
}
}finally{lock(qlk){qon=false;while(sq.Count>0){var d=sq.Dequeue();if(d.im!=null)d.im.Dispose();}Interlocked.Exchange(ref busy,0);}}
}
void AutoTrig(){
uint csq=GetClipboardSequenceNumber();if(csq==lseq||!H.IsPureSnip())return;
lseq=csq;
Image im=H.GetClipImg();if(im==null)return;
int sg=H.ImgSig(im),now=Environment.TickCount;
if(sg!=0&&sg==lsig&&unchecked((uint)(now-ltick))<15000u){im.Dispose();return;}
lsig=sg;ltick=now;
int qn;if(!Enq(new Qi{im=im,au=true},out qn)){im.Dispose();Tip("Auto Skip","Queue full (24)",2,true);return;}
if(qn>1)Tip("Airkey","Queued ("+qn+")",1,false);
}
void Trig(bool doCopy){
var wk=new Thread(new ThreadStart(delegate{
try{
bool uipi=false;
if(doCopy){
for(int w=0;w<400&&(((GetAsyncKeyState(0x12)&0x8000)!=0)||((GetAsyncKeyState(0x11)&0x8000)!=0));w+=20)Thread.Sleep(20);
int cb=Marshal.SizeOf(typeof(INP));
if((GetAsyncKeyState(0xA4)&0x8000)!=0||(GetAsyncKeyState(0xA5)&0x8000)!=0){SendInput(2,new INP[]{Ki(0xA4,true),Ki(0xA5,true)},cb);Thread.Sleep(20);}
uint csq=GetClipboardSequenceNumber();
uint d1=SendInput(2,new INP[]{Ki(0x11,false),Ki(0x43,false)},cb);Thread.Sleep(25);
uint d2=SendInput(2,new INP[]{Ki(0x43,true),Ki(0x11,true)},cb);
uipi=(d1<2||d2<2);
if(!uipi){for(int p=0;p<300&&GetClipboardSequenceNumber()==csq;p+=25)Thread.Sleep(25);Thread.Sleep(20);}
}
lseq=GetClipboardSequenceNumber();
string tx=H.GetClip();bool hasTx=!string.IsNullOrEmpty(tx)&&tx.Trim().Length>0;int qn;
if(hasTx){if(!Enq(new Qi{tx=tx,au=false},out qn))Tip("Fail","Queue full (24)",2,true);else if(qn>1)Tip("Airkey","Queued ("+qn+")",1,false);}
else{
Image im=H.GetClipImg();
if(im!=null){lsig=H.ImgSig(im);ltick=Environment.TickCount;if(!Enq(new Qi{im=im,au=false},out qn)){im.Dispose();Tip("Fail","Queue full (24)",2,true);}else if(qn>1)Tip("Airkey","Queued ("+qn+")",1,false);}
else if(!string.IsNullOrEmpty(tx)){if(!Enq(new Qi{tx=tx,au=false},out qn))Tip("Fail","Queue full (24)",2,true);}
else Tip("Fail",uipi?"UIPI Blocked":"Empty ("+H.ClipDiag()+")",3,true);
}
}catch(Exception ex){Tip("Fail",ex.Message,3,true);}
})){IsBackground=true};wk.SetApartmentState(ApartmentState.STA);wk.Start();
}
}
}
'@
function mb($m,$i){try{Add-Type -AssemblyName System.Windows.Forms -EA SilentlyContinue;[System.Windows.Forms.MessageBox]::Show($m,"Airkey",0,$i)|Out-Null}catch{}}
$n=$false;$mx=New-Object System.Threading.Mutex($true,"Local\AirkeyClipboardTrayMutex",[ref]$n)
if(-not $n){try{$ev=[System.Threading.EventWaitHandle]::OpenExisting("Local\AirkeyClipboardStopEvt");$ev.Set()|Out-Null;$ev.Dispose()}catch{};$n=$false;try{$n=$mx.WaitOne(2500)}catch [System.Threading.AbandonedMutexException]{$n=$true};if(-not $n){mb "Exit old Airkey tray icon first, then run again." 48;$mx.Dispose();exit 0}}
try{
try{if($ExecutionContext.SessionState.LanguageMode -ne "FullLanguage"){throw "PS Restricted"};Add-Type -TypeDefinition $cs -ReferencedAssemblies @("System.Windows.Forms","System.Drawing")}catch{mb ("Init failed: "+$_.Exception.Message) 16;exit 2}
[System.Windows.Forms.Application]::EnableVisualStyles();[System.Windows.Forms.Application]::Run((New-Object AKC.W))
}finally{$mx.ReleaseMutex();$mx.Dispose()}
