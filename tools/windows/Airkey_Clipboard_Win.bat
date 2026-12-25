@echo off
if /i "%~1"=="--version" (echo Airkey_Clipboard_Win v4.16.1 Clip-V2&exit /b 0)
chcp 65001 >nul
setlocal DisableDelayedExpansion
set "F=%~f0"
start "" powershell.exe -STA -NoProfile -ExecutionPolicy Bypass -WindowStyle Hidden -Command "$s=(Get-Content -LiteralPath $env:F -Raw -Encoding UTF8) -split ('###A'+'KC###'),2;iex $s[1]"
exit /b 0
###AKC###
$ErrorActionPreference="Stop"
$cs=@'
using System;using System.Diagnostics;using System.Drawing;using System.Drawing.Drawing2D;using System.Drawing.Imaging;using System.IO;using System.IO.Compression;using System.Runtime.InteropServices;using System.Text;using System.Threading;using System.Windows.Forms;using Microsoft.Win32.SafeHandles;
namespace AKC{
public static class H{
public const string VER="4.16.1",PT="Clip-V2";
public const ushort VID=0x303A,PID=0x4012,UP=0xFF00;
public const int V1M=32768,MW=131072,MP=393216,IMGP=122880,IMGMX=6;
public static readonly UTF8Encoding U8=new UTF8Encoding(false,true);
public static readonly byte[] IMGH=new byte[]{0xFF,0x41,0x4B,0x49,0x4D,0x47,0x01};
public static volatile bool StopReq;
static int seq,iseq;static readonly object olk=new object();
[StructLayout(LayoutKind.Sequential)]struct SD{public int cb;public Guid g;public int f;public IntPtr r;}
[StructLayout(LayoutKind.Sequential)]struct HA{public int sz;public ushort v,p,ver;}
[StructLayout(LayoutKind.Sequential)]struct HC{public ushort u,up,il,ol,fl;[MarshalAs(UnmanagedType.ByValArray,SizeConst=17)]public ushort[] r;public ushort a,b,c,d,e,f,g,h,i,j;}
[DllImport("hid.dll")]static extern void HidD_GetHidGuid(out Guid g);
[DllImport("hid.dll")]static extern bool HidD_GetAttributes(SafeFileHandle h,ref HA a);
[DllImport("hid.dll")]static extern bool HidD_GetPreparsedData(SafeFileHandle h,out IntPtr p);
[DllImport("hid.dll")]static extern bool HidD_FreePreparsedData(IntPtr p);
[DllImport("hid.dll")]static extern int HidP_GetCaps(IntPtr p,out HC c);
[DllImport("hid.dll")]static extern bool HidD_SetNumInputBuffers(SafeFileHandle h,uint n);
[DllImport("setupapi.dll",CharSet=CharSet.Auto)]static extern IntPtr SetupDiGetClassDevs(ref Guid g,IntPtr e,IntPtr w,uint f);
[DllImport("setupapi.dll",CharSet=CharSet.Auto)]static extern bool SetupDiEnumDeviceInterfaces(IntPtr s,IntPtr d,ref Guid g,uint i,ref SD id);
[DllImport("setupapi.dll",CharSet=CharSet.Auto)]static extern bool SetupDiGetDeviceInterfaceDetail(IntPtr s,ref SD id,IntPtr b,uint sz,out uint req,IntPtr d);
[DllImport("setupapi.dll",CharSet=CharSet.Auto)]static extern bool SetupDiDestroyDeviceInfoList(IntPtr s);
[DllImport("kernel32.dll",SetLastError=true,CharSet=CharSet.Auto)]static extern SafeFileHandle CreateFile(string n,uint a,uint sh,IntPtr sa,uint cd,uint fl,IntPtr t);
[DllImport("kernel32.dll",SetLastError=true)]static extern bool WriteFile(SafeFileHandle h,IntPtr b,uint n,out uint w,IntPtr ov);
[DllImport("kernel32.dll",SetLastError=true)]static extern bool ReadFile(SafeFileHandle h,IntPtr b,uint n,out uint r,IntPtr ov);
[DllImport("kernel32.dll",SetLastError=true)]static extern bool GetOverlappedResult(SafeFileHandle h,IntPtr ov,out uint tr,bool w);
[DllImport("kernel32.dll")]static extern bool CancelIoEx(SafeFileHandle h,IntPtr ov);
[DllImport("kernel32.dll")]static extern uint WaitForSingleObject(IntPtr h,uint ms);
[DllImport("user32.dll")]public static extern IntPtr GetForegroundWindow();
[DllImport("user32.dll",SetLastError=true)]static extern bool OpenClipboard(IntPtr h);
[DllImport("user32.dll")]static extern bool CloseClipboard();
[DllImport("user32.dll",CharSet=CharSet.Auto)]static extern uint RegisterClipboardFormat(string n);
[DllImport("user32.dll")]static extern IntPtr GetClipboardData(uint f);
[DllImport("user32.dll")]static extern uint EnumClipboardFormats(uint f);
[DllImport("kernel32.dll")]static extern IntPtr GlobalLock(IntPtr h);
[DllImport("kernel32.dll")]static extern bool GlobalUnlock(IntPtr h);
[DllImport("kernel32.dll")]static extern UIntPtr GlobalSize(IntPtr h);
public static byte[] Def(byte[] r){using(var ms=new MemoryStream()){using(var ds=new DeflateStream(ms,CompressionMode.Compress,true))ds.Write(r,0,r.Length);return ms.ToArray();}}
public static byte[] Inf(byte[] c,int mx){if(c==null||c.Length==0)throw new InvalidDataException();using(var s=new MemoryStream(c))using(var d=new DeflateStream(s,CompressionMode.Decompress))using(var o=new MemoryStream()){byte[] b=new byte[4096];int t=0,n;while((n=d.Read(b,0,b.Length))>0){t+=n;if(t>mx)throw new InvalidDataException();o.Write(b,0,n);}if(t==0)throw new InvalidDataException();return o.ToArray();}}
static int Cap(byte[] r){if(r!=null&&r.Length>=64&&r[60]==0x56&&r[61]==2){int kb=r[62]|(r[63]<<8);if(kb>=32)return Math.Min(kb*1024,MW);}return V1M;}
public static string GetClip(){for(int i=0;i<6;i++){try{return Clipboard.ContainsText()?Clipboard.GetText():"";}catch{Thread.Sleep(25);}}return "";}
static Bitmap Clone24(Image src){
if(src==null||src.Width<=0||src.Height<=0)return null;
Bitmap bm=new Bitmap(src.Width,src.Height,PixelFormat.Format24bppRgb);
try{using(var g=Graphics.FromImage(bm)){g.Clear(Color.White);g.DrawImage(src,0,0,src.Width,src.Height);}return bm;}
catch{bm.Dispose();throw;}
}
static Bitmap BytesToBmp(byte[] b){if(b==null||b.Length<16)return null;using(var ms=new MemoryStream(b,false))using(var im=Image.FromStream(ms,false,true)){return Clone24(im);}}
static byte[] ReadWin32Mem(IntPtr hm){
if(hm==IntPtr.Zero)return null;
ulong sz=GlobalSize(hm).ToUInt64();if(sz<16UL||sz>67108864UL)return null;
IntPtr p=GlobalLock(hm);if(p==IntPtr.Zero)return null;
try{byte[] b=new byte[(int)sz];Marshal.Copy(p,b,0,b.Length);return b;}finally{GlobalUnlock(hm);}
}
public static Bitmap DibToBmp(byte[] dib){
if(dib==null||dib.Length<40)return null;
int bs=BitConverter.ToInt32(dib,0);if(bs<40||bs>dib.Length)return null;
int w=BitConverter.ToInt32(dib,4),h=BitConverter.ToInt32(dib,8);
if(w<=0||w>32768||h==0||Math.Abs((long)h)>32768L)return null;
ushort bpp=BitConverter.ToUInt16(dib,14);int comp=BitConverter.ToInt32(dib,16),cu=BitConverter.ToInt32(dib,32);
int pal=0;
if(cu>0&&cu<=65536)pal=cu*4;
else if(bpp>0&&bpp<=8)pal=(1<<bpp)*4;
else if(bs==40&&comp==3)pal=12;
else if(bs==40&&comp==6)pal=16;
int off=14+bs+pal;if(off<54||off>=14+dib.Length)return null;
byte[] bmp=new byte[14+dib.Length];bmp[0]=0x42;bmp[1]=0x4D;
int fs=bmp.Length;bmp[2]=(byte)(fs&255);bmp[3]=(byte)((fs>>8)&255);bmp[4]=(byte)((fs>>16)&255);bmp[5]=(byte)((fs>>24)&255);
bmp[10]=(byte)(off&255);bmp[11]=(byte)((off>>8)&255);bmp[12]=(byte)((off>>16)&255);bmp[13]=(byte)((off>>24)&255);
Buffer.BlockCopy(dib,0,bmp,14,dib.Length);return BytesToBmp(bmp);
}
static Bitmap GetClipImgWin32(){
if(!OpenClipboard(IntPtr.Zero))return null;
byte[] png=null,dib=null,dib5=null;Bitmap hb=null;
try{
uint pf=RegisterClipboardFormat("PNG");if(pf!=0)png=ReadWin32Mem(GetClipboardData(pf));
if(png==null){uint pf2=RegisterClipboardFormat("image/png");if(pf2!=0)png=ReadWin32Mem(GetClipboardData(pf2));}
if(png==null)dib=ReadWin32Mem(GetClipboardData(8u));
if(png==null&&dib==null){IntPtr hbm=GetClipboardData(2u);if(hbm!=IntPtr.Zero){try{using(var ti=Image.FromHbitmap(hbm)){hb=Clone24(ti);}}catch{}}}
if(png==null&&dib==null&&hb==null)dib5=ReadWin32Mem(GetClipboardData(17u));
}finally{CloseClipboard();}
if(png!=null){try{var bm=BytesToBmp(png);if(bm!=null)return bm;}catch{}}
if(dib!=null){try{var bm=DibToBmp(dib);if(bm!=null)return bm;}catch{}}
if(hb!=null)return hb;
if(dib5!=null){try{var bm=DibToBmp(dib5);if(bm!=null)return bm;}catch{}}
return null;
}
static byte[] ObjToBytes(object o){
if(o is byte[])return (byte[])o;
var ms=o as MemoryStream;if(ms!=null)return ms.ToArray();
var st=o as Stream;if(st!=null){using(var cp=new MemoryStream()){byte[] b=new byte[8192];int n;if(st.CanSeek)st.Position=0;while((n=st.Read(b,0,b.Length))>0)cp.Write(b,0,n);return cp.ToArray();}}
return null;
}
public static string ClipDiag(){
for(int i=0;i<3;i++){
if(OpenClipboard(IntPtr.Zero)){
try{var sb=new StringBuilder();uint f=0;int c=0;while((f=EnumClipboardFormats(f))!=0&&c<8){if(c>0)sb.Append(',');sb.Append(f);c++;}return c==0?"none":"cf:"+sb.ToString();}
finally{CloseClipboard();}
}Thread.Sleep(20);
}return "locked";
}
public static Image GetClipImg(){
string[] fmts=new string[]{"PNG","image/png","JFIF","image/jpeg"};
for(int i=0;i<8;i++){
try{
var w32=GetClipImgWin32();if(w32!=null)return w32;
var dobj=Clipboard.GetDataObject();
if(dobj!=null){
for(int fi=0;fi<fmts.Length;fi++){
if(dobj.GetDataPresent(fmts[fi])){try{var b=ObjToBytes(dobj.GetData(fmts[fi]));var bm=BytesToBmp(b);if(bm!=null)return bm;}catch{}}
}
if(dobj.GetDataPresent(DataFormats.Dib)){try{var b=ObjToBytes(dobj.GetData(DataFormats.Dib));var bm=DibToBmp(b);if(bm!=null)return bm;}catch{}}
}
if(Clipboard.ContainsImage()){try{using(var im=Clipboard.GetImage()){var bm=Clone24(im);if(bm!=null)return bm;}}catch{}}
if(Clipboard.ContainsFileDropList()){
var fl=Clipboard.GetFileDropList();
if(fl!=null&&fl.Count==1){
string p=fl[0];string e=Path.GetExtension(p).ToLowerInvariant();
if((e==".png"||e==".jpg"||e==".jpeg"||e==".bmp"||e==".gif"||e==".tif"||e==".tiff")&&File.Exists(p)&&new FileInfo(p).Length<=26214400L){
using(var fs=File.OpenRead(p))using(var im=Image.FromStream(fs,false,true)){return Clone24(im);}
}
}
}
if(i<2)Thread.Sleep(30);else return null;
}catch{Thread.Sleep(30);}
}return null;
}
public static byte[] EncImg(Image src,int maxBytes,out int ow,out int oh){
ow=src.Width;oh=src.Height;
ImageCodecInfo jc=null;foreach(var c in ImageCodecInfo.GetImageEncoders()){if(string.Equals(c.MimeType,"image/jpeg",StringComparison.OrdinalIgnoreCase)){jc=c;break;}}
if(jc==null)throw new InvalidOperationException("No JPEG codec");
int[] edges=new int[]{2048,2048,1600,1440,1280,1024};long[] quals=new long[]{86L,78L,75L,68L,60L,52L};
byte[] best=null;int bw=ow,bh=oh;
for(int i=0;i<edges.Length;i++){
int me=edges[i];int mx=Math.Max(src.Width,src.Height);double sc=mx>me?(double)me/mx:1.0;
int nw=Math.Max(1,(int)Math.Round(src.Width*sc)),nh=Math.Max(1,(int)Math.Round(src.Height*sc));
using(var bm=new Bitmap(nw,nh,PixelFormat.Format24bppRgb)){
using(var g=Graphics.FromImage(bm)){g.Clear(Color.White);g.InterpolationMode=InterpolationMode.HighQualityBicubic;g.SmoothingMode=SmoothingMode.HighQuality;g.PixelOffsetMode=PixelOffsetMode.HighQuality;g.DrawImage(src,0,0,nw,nh);}
using(var ms=new MemoryStream())using(var ep=new EncoderParameters(1)){
ep.Param[0]=new EncoderParameter(System.Drawing.Imaging.Encoder.Quality,quals[i]);
bm.Save(ms,jc,ep);byte[] buf=ms.ToArray();best=buf;bw=nw;bh=nh;
if(buf.Length<=maxBytes){ow=nw;oh=nh;return buf;}
}
}
}
ow=bw;oh=bh;return best;
}
public static byte[][] PackImg(byte[] jpg,int w,int h,int partCap){
if(jpg==null||jpg.Length<4||partCap<1024)throw new ArgumentException("Bad img");
int pt=(jpg.Length+partCap-1)/partCap;if(pt<1||pt>IMGMX)throw new InvalidOperationException("Image too large");
ushort tc=Crc(jpg);int id=Interlocked.Increment(ref iseq)&65535;if(id==0)id=1;
byte[][] res=new byte[pt][];
for(int i=0;i<pt;i++){
int st=i*partCap,ln=Math.Min(partCap,jpg.Length-st);byte[] pk=new byte[18+ln];
Buffer.BlockCopy(IMGH,0,pk,0,7);pk[7]=0;pk[8]=(byte)(id&255);pk[9]=(byte)((id>>8)&255);
pk[10]=(byte)i;pk[11]=(byte)pt;pk[12]=(byte)(w&255);pk[13]=(byte)((w>>8)&255);
pk[14]=(byte)(h&255);pk[15]=(byte)((h>>8)&255);pk[16]=(byte)(tc&255);pk[17]=(byte)((tc>>8)&255);
Buffer.BlockCopy(jpg,st,pk,18,ln);res[i]=pk;
}return res;
}
public static bool SetClip(string t){if(string.IsNullOrEmpty(t)){try{Clipboard.Clear();return true;}catch{return false;}}try{var d=new DataObject();d.SetText(t,TextDataFormat.UnicodeText);d.SetData("ExcludeClipboardContentFromMonitorProcessing",new MemoryStream(new byte[]{1}));d.SetData("CanIncludeInClipboardHistory",new MemoryStream(new byte[]{0,0,0,0}));d.SetData("CanUploadToCloudClipboard",new MemoryStream(new byte[]{0,0,0,0}));Clipboard.SetDataObject(d,true,12,40);return true;}catch{try{Clipboard.SetDataObject(t,true,12,40);return true;}catch{return false;}}}
static string Err(byte s){string[] e={"","","NoPhone","TooBig","CRC","Seq","Busy","BLEFail","Upgrade App"};return s<e.Length&&e[s].Length>0?e[s]:"Err "+s;}
public static ushort Crc(byte[] d){ushort c=0xFFFF;for(int i=0;i<d.Length;i++){c^=(ushort)(d[i]<<8);for(int b=0;b<8;b++)c=(ushort)((c&0x8000)!=0?(c<<1)^0x1021:c<<1);}return c;}
static byte Mid(){byte id=(byte)(Interlocked.Increment(ref seq)&255);return id==0?(byte)1:id;}
public static SafeFileHandle Open(out int ol,out int il){
ol=65;il=65;Guid g;HidD_GetHidGuid(out g);IntPtr di=SetupDiGetClassDevs(ref g,IntPtr.Zero,IntPtr.Zero,18u);
if(di==IntPtr.Zero||di==new IntPtr(-1))return null;
try{
for(uint idx=0;;idx++){
SD sd=new SD{cb=Marshal.SizeOf(typeof(SD))};if(!SetupDiEnumDeviceInterfaces(di,IntPtr.Zero,ref g,idx,ref sd))break;
uint req;SetupDiGetDeviceInterfaceDetail(di,ref sd,IntPtr.Zero,0,out req,IntPtr.Zero);if(req==0)continue;
IntPtr db=Marshal.AllocHGlobal((int)req);
try{
Marshal.WriteInt32(db,IntPtr.Size==8?8:4+Marshal.SystemDefaultCharSize);
uint dm;if(!SetupDiGetDeviceInterfaceDetail(di,ref sd,db,req,out dm,IntPtr.Zero))continue;
string p=Marshal.PtrToStringAuto(IntPtr.Add(db,4));
if(string.IsNullOrEmpty(p)||p.IndexOf("vid_303a&pid_4012",StringComparison.OrdinalIgnoreCase)<0)continue;
SafeFileHandle h=CreateFile(p,0xC0000000u,3u,IntPtr.Zero,3u,0x40000000u,IntPtr.Zero);
if(h.IsInvalid){h.Dispose();continue;}
HA ha=new HA{sz=Marshal.SizeOf(typeof(HA))};bool ok=false;
if(HidD_GetAttributes(h,ref ha)&&ha.v==VID&&ha.p==PID){IntPtr pp;if(HidD_GetPreparsedData(h,out pp)){try{HC c;if(HidP_GetCaps(pp,out c)>=0&&c.up==UP&&c.ol>=65&&c.il>=65){ol=c.ol;il=c.il;ok=true;}}finally{HidD_FreePreparsedData(pp);}}}
if(ok){if(!HidD_SetNumInputBuffers(h,512))HidD_SetNumInputBuffers(h,256);return h;}h.Dispose();
}finally{Marshal.FreeHGlobal(db);}
}
}finally{SetupDiDestroyDeviceInfoList(di);}
return null;
}
static IntPtr Ov(IntPtr ev){IntPtr p=Marshal.AllocHGlobal(Marshal.SizeOf(typeof(NativeOverlapped)));Rov(p,ev);return p;}
static void Rov(IntPtr p,IntPtr ev){int sz=Marshal.SizeOf(typeof(NativeOverlapped));for(int i=0;i<sz;i++)Marshal.WriteByte(p,i,0);Marshal.StructureToPtr(new NativeOverlapped{EventHandle=ev},p,false);}
static bool Wf(SafeFileHandle h,int ol,byte[] f,int ms){
bool lk=false;try{
Monitor.TryEnter(olk,Math.Min(ms,800),ref lk);if(!lk)return false;
byte[] b=new byte[ol];Buffer.BlockCopy(f,0,b,1,Math.Min(64,ol-1));
GCHandle pin=GCHandle.Alloc(b,GCHandleType.Pinned);IntPtr ov=IntPtr.Zero;
try{using(var e=new ManualResetEvent(false)){
IntPtr eh=e.SafeWaitHandle.DangerousGetHandle();ov=Ov(eh);uint wr;
if(!WriteFile(h,pin.AddrOfPinnedObject(),(uint)b.Length,out wr,ov)){
if(Marshal.GetLastWin32Error()!=997)return false;
if(WaitForSingleObject(eh,(uint)ms)!=0){CancelIoEx(h,ov);uint ig;GetOverlappedResult(h,ov,out ig,true);return false;}
if(!GetOverlappedResult(h,ov,out wr,false))return false;
}return wr>0;
}}finally{if(ov!=IntPtr.Zero)Marshal.FreeHGlobal(ov);if(pin.IsAllocated)pin.Free();}
}finally{if(lk)Monitor.Exit(olk);}
}
public static bool Hello(SafeFileHandle h,int ol,ushort sec){byte[] f=new byte[64];f[0]=0xCA;f[1]=0x20;f[2]=Mid();f[3]=1;f[4]=(byte)(sec&255);f[5]=(byte)(sec>>8);f[6]=2;return Wf(h,ol,f,600);}
public static bool Ack(SafeFileHandle h,int ol,byte mid,byte st,ushort len){byte[] f=new byte[64];f[0]=0xCA;f[1]=0x21;f[2]=mid;f[3]=st;f[4]=(byte)(len&255);f[5]=(byte)(len>>8);return Wf(h,ol,f,600);}
public sealed class Rd:IDisposable{
readonly SafeFileHandle h;readonly byte[] b;GCHandle pin;readonly ManualResetEvent e;IntPtr ov;bool dis;
public Rd(SafeFileHandle h,int il){this.h=h;b=new byte[il];pin=GCHandle.Alloc(b,GCHandleType.Pinned);e=new ManualResetEvent(false);ov=Ov(e.SafeWaitHandle.DangerousGetHandle());}
public int Read(int ms,out byte[] f){
f=null;if(dis||ov==IntPtr.Zero)return -1;
e.Reset();IntPtr eh=e.SafeWaitHandle.DangerousGetHandle();Rov(ov,eh);uint rd=0;
if(!ReadFile(h,pin.AddrOfPinnedObject(),(uint)b.Length,out rd,ov)){
if(Marshal.GetLastWin32Error()!=997)return -1;
if(WaitForSingleObject(eh,(uint)ms)!=0){CancelIoEx(h,ov);uint lr=0;if(!GetOverlappedResult(h,ov,out lr,true)||lr<65)return 0;rd=lr;}
else if(!GetOverlappedResult(h,ov,out rd,false))return -1;
}if(rd>=65){f=new byte[64];Buffer.BlockCopy(b,1,f,0,64);return 1;}return 0;
}
public void Dispose(){if(dis)return;dis=true;if(ov!=IntPtr.Zero){Marshal.FreeHGlobal(ov);ov=IntPtr.Zero;}e.Dispose();if(pin.IsAllocated)pin.Free();}
}
static byte[] Rsp(SafeFileHandle h,int il,int ms,byte mid){
Stopwatch sw=Stopwatch.StartNew();
using(var r=new Rd(h,il)){while(sw.ElapsedMilliseconds<ms&&!StopReq){int rem=(int)Math.Min(250,ms-sw.ElapsedMilliseconds);if(rem<=0)break;byte[] f;int st=r.Read(rem,out f);if(st<0)return null;if(st==1&&f[0]==0xCB&&(mid==0||f[2]==mid))return f;}}return null;
}
public static string Ping(){
int ol,il;using(var h=Open(out ol,out il)){
if(h==null)return "No ESP32";
byte pid=Mid();byte[] pf=new byte[64];pf[0]=0xCA;pf[1]=0x10;pf[2]=pid;
if(!Wf(h,ol,pf,1000))return "TX err";
byte[] pr=Rsp(h,il,1500,pid);if(pr==null)return "No RSP";
byte fl=pr[3];return "Phone:"+((fl&1)!=0?"ON":"OFF")+" Clip:"+((fl&2)!=0?"ON":"OFF")+" V2:"+((fl&48)==48?"YES":"NO")+" Cap:"+(Cap(pr)/1024)+"KB";
}
}
static bool SendWire(SafeFileHandle h,int ol,int il,byte[] w,byte sf,out string msg){
msg="";
for(int at=0;at<2&&!StopReq;at++){
byte mid=Mid();ushort crc=Crc(w);byte[] f=new byte[64];
f[0]=0xCA;f[1]=1;f[2]=mid;f[3]=sf;f[4]=(byte)(w.Length&255);f[5]=(byte)((w.Length>>8)&255);f[6]=(byte)((w.Length>>16)&255);f[7]=(byte)((w.Length>>24)&255);
if(!Wf(h,ol,f,1500)){msg="TX err";return false;}
byte[] sr=Rsp(h,il,2000,mid);if(sr==null){msg=StopReq?"Cancelled":"No ACK";return false;}
if(sr[1]!=0){if((sr[1]==4||sr[1]==5||sr[1]==6)&&at==0&&!StopReq){Thread.Sleep(220);continue;}msg=Err(sr[1]);return false;}
ushort sq=0;for(int off=0;off<w.Length;){
if(StopReq){msg="Cancelled";return false;}
int n=Math.Min(58,w.Length-off);Array.Clear(f,0,64);
f[0]=0xCA;f[1]=2;f[2]=mid;f[3]=(byte)n;f[4]=(byte)(sq&255);f[5]=(byte)(sq>>8);
Buffer.BlockCopy(w,off,f,6,n);if(!Wf(h,ol,f,2000)){msg="Data err";return false;}off+=n;sq++;
}
if(StopReq){msg="Cancelled";return false;}
Array.Clear(f,0,64);f[0]=0xCA;f[1]=3;f[2]=mid;f[4]=(byte)(crc&255);f[5]=(byte)(crc>>8);
if(!Wf(h,ol,f,2000)){msg="End err";return false;}
byte[] fr=Rsp(h,il,Math.Min(90000,Math.Max(12000,12000+w.Length)),mid);if(fr==null){msg=StopReq?"Cancelled":"Timeout";return false;}
if(fr[1]==1)return true;
if((fr[1]==4||fr[1]==5||fr[1]==6)&&at==0&&!StopReq){Thread.Sleep(220);continue;}
msg=Err(fr[1]);return false;
}
if(StopReq)msg="Cancelled";
return false;
}
public static bool SendImg(Image im,bool pen,out string msg){
msg="";if(im==null){msg="No image";return false;}
int ol,il;using(var h=Open(out ol,out il)){
if(h==null){msg="No ESP32";return false;}
bool ext=false;
try{
bool fv2=false,pv2=false,pok=false;int cap=V1M;
byte pid=Mid();byte[] pf=new byte[64];pf[0]=0xCA;pf[1]=0x10;pf[2]=pid;
if(Wf(h,ol,pf,1000)){byte[] pr=Rsp(h,il,1500,pid);if(pr!=null){pok=true;byte fl=pr[3];if((fl&3)!=3){msg=(fl&1)==0?"NoPhone":"OldApp";return false;}fv2=(fl&16)!=0;pv2=(fl&32)!=0;cap=Cap(pr);}}
if(StopReq){msg="Cancelled";return false;}
bool v2=fv2&&pv2;int pcap=v2?Math.Min(IMGP,cap-64):(V1M-64);
if(!pok&&pcap>V1M-64)pcap=V1M-64;
int ow,oh;byte[] jpg=EncImg(im,pcap*IMGMX,out ow,out oh);
if(jpg==null||jpg.Length>pcap*IMGMX){msg="Image too large";return false;}
byte[][] parts=PackImg(jpg,ow,oh,pcap);
if(pen&&!StopReq)ext=Hello(h,ol,parts.Length>1?(ushort)90:(ushort)60);
for(int i=0;i<parts.Length;i++){
if(StopReq){msg="Cancelled";return false;}
if(i>0&&pen)Hello(h,ol,60);
string pm;if(!SendWire(h,ol,il,parts[i],0,out pm)){msg=parts.Length>1?("Part "+(i+1)+"/"+parts.Length+": "+pm):pm;return false;}
}
msg="IMG "+ow+"x"+oh+" "+((jpg.Length+512)/1024)+"KB"+(parts.Length>1?" ("+parts.Length+"p)":"");
return true;
}finally{if(ext)Hello(h,ol,StopReq?(ushort)0:(pen?(ushort)12:(ushort)0));}
}
}
public static bool Send(string t,bool pen,out string msg){
msg="";if(string.IsNullOrEmpty(t)){msg="Empty";return false;}
byte[] u=Encoding.UTF8.GetBytes(t);if(u.Length>MP){msg="Too large (>384KiB)";return false;}
int ol,il;using(var h=Open(out ol,out il)){
if(h==null){msg="No ESP32";return false;}
bool ext=false;
try{
bool fv2=false,pv2=false,pok=false;int cap=V1M;
byte pid=Mid();byte[] pf=new byte[64];pf[0]=0xCA;pf[1]=0x10;pf[2]=pid;
if(Wf(h,ol,pf,1000)){byte[] pr=Rsp(h,il,1500,pid);if(pr!=null){pok=true;byte fl=pr[3];if((fl&3)!=3){msg=(fl&1)==0?"NoPhone":"OldApp";return false;}fv2=(fl&16)!=0;pv2=(fl&32)!=0;cap=Cap(pr);}}
if(StopReq){msg="Cancelled";return false;}
bool v2=fv2&&pv2;if(!v2&&u.Length>V1M){msg=!pok?"Ping timeout":(!fv2?"Upgrade FW":"Upgrade App");return false;}
byte[] w=u;byte sf=0;if(v2&&u.Length>=128){byte[] d=Def(u);if(d.Length>0&&d.Length<u.Length){w=d;sf=1;}}
if(w.Length>cap){msg="Too large";return false;}
if(pen&&w.Length>2048&&!StopReq)ext=Hello(h,ol,w.Length>V1M?(ushort)90:(ushort)60);
if(SendWire(h,ol,il,w,sf,out msg)){msg="OK "+t.Length;return true;}
return false;
}finally{if(ext)Hello(h,ol,StopReq?(ushort)0:(pen?(ushort)12:(ushort)0));}
}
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
[StructLayout(LayoutKind.Explicit)]struct IU{[FieldOffset(0)]public MI m;[FieldOffset(0)]public KI k;[FieldOffset(0)]public HI h;}
[StructLayout(LayoutKind.Sequential)]struct MI{public int x,y;public uint d,f,t;public UIntPtr e;}
[StructLayout(LayoutKind.Sequential)]struct KI{public ushort v,s;public uint f,t;public UIntPtr e;}
[StructLayout(LayoutKind.Sequential)]struct HI{public uint m;public ushort l,h;}
[DllImport("user32.dll")]static extern bool RegisterHotKey(IntPtr h,int id,uint m,uint v);
[DllImport("user32.dll")]static extern bool UnregisterHotKey(IntPtr h,int id);
[DllImport("user32.dll")]static extern short GetAsyncKeyState(int v);
[DllImport("user32.dll")]static extern uint GetClipboardSequenceNumber();
[DllImport("user32.dll")]static extern uint MapVirtualKey(uint c,uint m);
[DllImport("user32.dll",SetLastError=true)]static extern uint SendInput(uint n,INP[] p,int cb);
static INP Ki(ushort vk,bool up){INP i=new INP();i.t=1;i.u.k.v=vk;i.u.k.s=(ushort)(MapVirtualKey(vk,0)&255);i.u.k.f=up?2u:0u;return i;}
readonly NotifyIcon tr;readonly ToolStripMenuItem tg,st;EventWaitHandle sev;RegisteredWaitHandle rwh;int busy;volatile bool stop,pen=true;Thread th;
public W(){
ShowInTaskbar=false;WindowState=FormWindowState.Minimized;FormBorderStyle=FormBorderStyle.FixedToolWindow;Size=new Size(0,0);Opacity=0;
var cm=new ContextMenuStrip();
var hd=new ToolStripMenuItem("Airkey Sync v"+H.VER+" ("+H.PT+")");hd.Click+=delegate{if(Interlocked.CompareExchange(ref busy,1,0)!=0)return;ThreadPool.QueueUserWorkItem(delegate{try{Tip("Airkey v"+H.VER,H.Ping(),ToolTipIcon.Info);}catch(Exception er){Tip("Airkey v"+H.VER,er.Message,ToolTipIcon.Error);}finally{Interlocked.Exchange(ref busy,0);}});};
st=new ToolStripMenuItem("Status: Ready"){Enabled=false};
tg=new ToolStripMenuItem("Paste ON"){CheckOnClick=true,Checked=true};tg.CheckedChanged+=delegate{pen=tg.Checked;tg.Text=pen?"Paste ON":"Paste OFF";};
var sn=new ToolStripMenuItem("Send Clipboard");sn.Click+=delegate{SendNow();};
var ex=new ToolStripMenuItem("Exit");ex.Click+=delegate{Close();};
cm.Items.AddRange(new ToolStripItem[]{hd,st,new ToolStripSeparator(),tg,sn,ex});
tr=new NotifyIcon{Icon=SystemIcons.Application,Text="Airkey Sync v"+H.VER+" (Ctrl+Alt+C)",ContextMenuStrip=cm,Visible=true};
}
protected override void OnHandleCreated(EventArgs e){
base.OnHandleCreated(e);
try{sev=new EventWaitHandle(false,EventResetMode.ManualReset,"Local\\AirkeyClipboardStopEvt");sev.Reset();rwh=ThreadPool.RegisterWaitForSingleObject(sev,delegate{if(!stop&&!IsDisposed){try{BeginInvoke(new Action(Close));}catch{}}},null,-1,true);}catch{}
bool hk=RegisterHotKey(Handle,1,0x4003u,0x43u);
th=new Thread(Loop){IsBackground=true,Priority=ThreadPriority.AboveNormal};th.SetApartmentState(ApartmentState.STA);th.Start();
if(!hk)Tip("Airkey Sync","Ctrl+Alt+C busy; use tray menu",ToolTipIcon.Warning);
}
protected override void OnFormClosing(FormClosingEventArgs e){
H.StopReq=true;stop=true;UnregisterHotKey(Handle,1);
if(rwh!=null){try{rwh.Unregister(null);}catch{}rwh=null;}
if(sev!=null){try{sev.Dispose();}catch{}sev=null;}
if(th!=null){try{th.Join(1200);}catch{}th=null;}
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
byte id,flg;IntPtr shw;byte[] raw;int st=asm.Feed(rf,out id,out flg,out shw,out raw);
if(st==1||st==2){H.Ack(h,ol,id,(byte)st,0);continue;}
if(st==10&&raw!=null){
string tx;try{tx=H.U8.GetString(raw).Replace("\r\n","\n").Replace("\r","\n").Replace("\n","\r\n");}catch{H.Ack(h,ol,id,1,0);continue;}
bool cp=!stop&&H.SetClip(tx);
if(!cp){H.Ack(h,ol,id,3,0);}
else{bool ch=((flg&1)!=0)&&shw!=IntPtr.Zero&&H.GetForegroundWindow()!=shw;H.Ack(h,ol,id,ch?(byte)4:(byte)0,(ushort)(raw.Length&65535));if(ch)Tip("Airkey Clip","Focus changed; press Ctrl+V",ToolTipIcon.Info);}
}
}
}}catch{}finally{if(stop)try{H.Hello(h,ol,0);}catch{}h.Dispose();}
if(!stop)Thread.Sleep(800);
}
}
protected override void WndProc(ref Message m){if(m.Msg==0x0312&&m.WParam.ToInt32()==1)CopySend();base.WndProc(ref m);}
void Tip(string t,string s,ToolTipIcon i){if(stop||IsDisposed)return;try{if(IsHandleCreated)BeginInvoke(new Action(delegate{if(stop||IsDisposed)return;string msg=string.IsNullOrEmpty(s)?" ":s;string stxt=t+": "+msg;st.Text=stxt.Length>72?stxt.Substring(0,72):stxt;string htxt="Airkey v"+H.VER+" | "+msg;tr.Text=htxt.Length>63?htxt.Substring(0,63):htxt;tr.BalloonTipTitle=t;tr.BalloonTipText=msg;tr.BalloonTipIcon=i;tr.ShowBalloonTip(1500);}));}catch{}}
void CopySend(){
if(Interlocked.CompareExchange(ref busy,1,0)!=0){Tip("Airkey Sync","Busy sending...",ToolTipIcon.Info);return;}
var wk=new Thread(new ThreadStart(delegate{
try{
for(int w=0;w<400&&(((GetAsyncKeyState(0x12)&0x8000)!=0)||((GetAsyncKeyState(0x11)&0x8000)!=0));w+=20)Thread.Sleep(20);
int cb=Marshal.SizeOf(typeof(INP));
if((GetAsyncKeyState(0xA4)&0x8000)!=0||(GetAsyncKeyState(0xA5)&0x8000)!=0){SendInput(2,new INP[]{Ki(0xA4,true),Ki(0xA5,true)},cb);Thread.Sleep(20);}
uint sq=GetClipboardSequenceNumber();
uint d1=SendInput(2,new INP[]{Ki(0x11,false),Ki(0x43,false)},cb);Thread.Sleep(25);
uint d2=SendInput(2,new INP[]{Ki(0x43,true),Ki(0x11,true)},cb);
bool uipi=(d1<2||d2<2);
if(!uipi){for(int p=0;p<300&&GetClipboardSequenceNumber()==sq;p+=25)Thread.Sleep(25);Thread.Sleep(20);}
string tx=H.GetClip();bool hasTx=!string.IsNullOrEmpty(tx)&&tx.Trim().Length>0;string msg;bool ok;
if(hasTx){ok=H.Send(tx,pen,out msg);}
else{using(var im=H.GetClipImg()){if(im!=null){Tip("Airkey Sync","Sending HD image...",ToolTipIcon.Info);ok=H.SendImg(im,pen,out msg);}else if(!string.IsNullOrEmpty(tx)){ok=H.Send(tx,pen,out msg);}else{ok=false;msg=uipi?"UIPI Blocked (copy first)":"Empty ("+H.ClipDiag()+")";}}}
Tip(ok?"Airkey Sent":"Airkey Fail",msg,ok?ToolTipIcon.Info:ToolTipIcon.Error);
}catch(Exception ex){Tip("Airkey Fail",ex.Message,ToolTipIcon.Error);}finally{Interlocked.Exchange(ref busy,0);}
})){IsBackground=true};wk.SetApartmentState(ApartmentState.STA);wk.Start();
}
void SendNow(){
if(Interlocked.CompareExchange(ref busy,1,0)!=0){Tip("Airkey Sync","Busy sending...",ToolTipIcon.Info);return;}
string tx=H.GetClip();bool hasTx=!string.IsNullOrEmpty(tx)&&tx.Trim().Length>0;
Image im=hasTx?null:H.GetClipImg();
string diag=(!hasTx&&im==null&&string.IsNullOrEmpty(tx))?H.ClipDiag():"";
ThreadPool.QueueUserWorkItem(delegate{try{string msg;bool ok;if(hasTx)ok=H.Send(tx,pen,out msg);else if(im!=null){Tip("Airkey Sync","Sending HD image...",ToolTipIcon.Info);ok=H.SendImg(im,pen,out msg);}else if(!string.IsNullOrEmpty(tx))ok=H.Send(tx,pen,out msg);else{ok=false;msg="Empty ("+diag+")";}Tip(ok?"Airkey Sent":"Airkey Fail",msg,ok?ToolTipIcon.Info:ToolTipIcon.Error);}catch(Exception ex){Tip("Airkey Fail",ex.Message,ToolTipIcon.Error);}finally{if(im!=null)im.Dispose();Interlocked.Exchange(ref busy,0);}});
}
}
}
'@
$n=$false;$mx=New-Object System.Threading.Mutex($true,"Local\AirkeyClipboardTrayMutex",[ref]$n)
if(-not $n){
try{$ev=[System.Threading.EventWaitHandle]::OpenExisting("Local\AirkeyClipboardStopEvt");$ev.Set()|Out-Null;$ev.Dispose()}catch{}
$n=$false;try{$n=$mx.WaitOne(2500)}catch [System.Threading.AbandonedMutexException]{$n=$true}
if(-not $n){
try{Add-Type -AssemblyName System.Windows.Forms -EA SilentlyContinue;[System.Windows.Forms.MessageBox]::Show("An older Airkey Sync is still running in the system tray.`nPlease right-click the old tray icon -> Exit, then run this new script again.","Airkey Sync",0,48)|Out-Null}catch{}
$mx.Dispose();exit 0
}
}
try{
try{if($ExecutionContext.SessionState.LanguageMode -ne "FullLanguage"){throw "PS Restricted"};Add-Type -TypeDefinition $cs -ReferencedAssemblies @("System.Windows.Forms","System.Drawing")}catch{try{Add-Type -AssemblyName System.Windows.Forms -EA SilentlyContinue;[System.Windows.Forms.MessageBox]::Show("Airkey init failed: "+$_.Exception.Message,"Airkey Sync",0,16)|Out-Null}catch{};exit 2}
[System.Windows.Forms.Application]::EnableVisualStyles();[System.Windows.Forms.Application]::Run((New-Object AKC.W))
}finally{$mx.ReleaseMutex();$mx.Dispose()}
