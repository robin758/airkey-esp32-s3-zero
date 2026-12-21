@echo off
chcp 65001 >nul
setlocal
set "F=%~f0"
start "" powershell.exe -STA -NoProfile -ExecutionPolicy Bypass -WindowStyle Hidden -Command "$s=(Get-Content -LiteralPath $env:F -Raw -Encoding UTF8) -split ('###A'+'KC###'),2;iex $s[1]"
exit /b 0
###AKC###
$ErrorActionPreference="Stop"
$cs=@'
using System;using System.Diagnostics;using System.Drawing;using System.Runtime.InteropServices;using System.Text;using System.Threading;using System.Windows.Forms;using Microsoft.Win32.SafeHandles;
namespace AKC{
public static class H{
public const ushort VID=0x303A,PID=0x4012,UP=0xFF00;
static int seq;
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
[DllImport("setupapi.dll")]static extern bool SetupDiDestroyDeviceInfoList(IntPtr s);
[DllImport("kernel32.dll",SetLastError=true,CharSet=CharSet.Auto)]static extern SafeFileHandle CreateFile(string n,uint a,uint sh,IntPtr sa,uint cd,uint fl,IntPtr t);
[DllImport("kernel32.dll",SetLastError=true)]static extern bool WriteFile(SafeFileHandle h,IntPtr b,uint n,out uint w,IntPtr ov);
[DllImport("kernel32.dll",SetLastError=true)]static extern bool ReadFile(SafeFileHandle h,IntPtr b,uint n,out uint r,IntPtr ov);
[DllImport("kernel32.dll",SetLastError=true)]static extern bool GetOverlappedResult(SafeFileHandle h,IntPtr ov,out uint tr,bool w);
[DllImport("kernel32.dll")]static extern bool CancelIoEx(SafeFileHandle h,IntPtr ov);
[DllImport("kernel32.dll")]static extern uint WaitForSingleObject(IntPtr h,uint ms);
static readonly object olk=new object();
public static string GetClip(){for(int i=0;i<6;i++){try{return Clipboard.ContainsText()?Clipboard.GetText():"";}catch{Thread.Sleep(25);}}return "";}
public static bool SetClip(string t){if(string.IsNullOrEmpty(t)){try{Clipboard.Clear();return true;}catch{return false;}}try{DataObject d=new DataObject();d.SetText(t,TextDataFormat.UnicodeText);d.SetData("ExcludeClipboardContentFromMonitorProcessing",new System.IO.MemoryStream(new byte[]{1}));d.SetData("CanIncludeInClipboardHistory",new System.IO.MemoryStream(new byte[]{0,0,0,0}));d.SetData("CanUploadToCloudClipboard",new System.IO.MemoryStream(new byte[]{0,0,0,0}));Clipboard.SetDataObject(d,true,12,40);return true;}catch{try{Clipboard.SetDataObject(t,true,12,40);return true;}catch{return false;}}}
static string Err(byte s){switch(s){case 2:return"NoPhone";case 3:return"TooBig";case 4:return"CRC";case 5:return"Seq";case 6:return"Busy";case 7:return"BLEFail";default:return"Err "+s;}}
public static ushort Crc(byte[] d){ushort c=0xFFFF;for(int i=0;i<d.Length;i++){c^=(ushort)(d[i]<<8);for(int b=0;b<8;b++)c=(ushort)((c&0x8000)!=0?(c<<1)^0x1021:c<<1);}return c;}
static byte Mid(){int n=Interlocked.Increment(ref seq);byte id=(byte)(n&255);return id==0?(byte)1:id;}
public static SafeFileHandle Open(out int ol,out int il){
ol=65;il=65;Guid g;HidD_GetHidGuid(out g);IntPtr di=SetupDiGetClassDevs(ref g,IntPtr.Zero,IntPtr.Zero,18u);
if(di==IntPtr.Zero||di==new IntPtr(-1))return null;
try{
for(uint idx=0;;idx++){
SD sd=new SD{cb=Marshal.SizeOf(typeof(SD))};
if(!SetupDiEnumDeviceInterfaces(di,IntPtr.Zero,ref g,idx,ref sd))break;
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
if(HidD_GetAttributes(h,ref ha)&&ha.v==VID&&ha.p==PID){
IntPtr pp;if(HidD_GetPreparsedData(h,out pp)){try{HC c;if(HidP_GetCaps(pp,out c)>=0&&c.up==UP&&c.ol>=65&&c.il>=65){ol=c.ol;il=c.il;ok=true;}}finally{HidD_FreePreparsedData(pp);}}
}
if(ok){if(!HidD_SetNumInputBuffers(h,512))HidD_SetNumInputBuffers(h,256);return h;}h.Dispose();
}finally{Marshal.FreeHGlobal(db);}
}
}finally{SetupDiDestroyDeviceInfoList(di);}
return null;
}
static IntPtr Ov(IntPtr ev){int sz=Marshal.SizeOf(typeof(NativeOverlapped));IntPtr p=Marshal.AllocHGlobal(sz);Rov(p,ev);return p;}
static void Rov(IntPtr p,IntPtr ev){int sz=Marshal.SizeOf(typeof(NativeOverlapped));for(int i=0;i<sz;i++)Marshal.WriteByte(p,i,0);NativeOverlapped o=new NativeOverlapped{EventHandle=ev};Marshal.StructureToPtr(o,p,false);}
static bool Wf(SafeFileHandle h,int ol,byte[] f,int ms){
lock(olk){
byte[] b=new byte[ol];Buffer.BlockCopy(f,0,b,1,Math.Min(64,ol-1));
GCHandle pin=GCHandle.Alloc(b,GCHandleType.Pinned);IntPtr ov=IntPtr.Zero;
try{using(ManualResetEvent e=new ManualResetEvent(false)){
IntPtr eh=e.SafeWaitHandle.DangerousGetHandle();ov=Ov(eh);uint wr;
if(!WriteFile(h,pin.AddrOfPinnedObject(),(uint)b.Length,out wr,ov)){
if(Marshal.GetLastWin32Error()!=997)return false;
if(WaitForSingleObject(eh,(uint)ms)!=0){CancelIoEx(h,ov);uint ig;GetOverlappedResult(h,ov,out ig,true);return false;}
if(!GetOverlappedResult(h,ov,out wr,false))return false;
}
return wr>0;
}}finally{if(ov!=IntPtr.Zero)Marshal.FreeHGlobal(ov);if(pin.IsAllocated)pin.Free();}
}
}
public static bool Hello(SafeFileHandle h,int ol,ushort sec){byte[] f=new byte[64];f[0]=0xCA;f[1]=0x20;f[2]=Mid();f[3]=1;f[4]=(byte)(sec&255);f[5]=(byte)(sec>>8);return Wf(h,ol,f,600);}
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
}
if(rd>=65){f=new byte[64];Buffer.BlockCopy(b,1,f,0,64);return 1;}return 0;
}
public void Dispose(){if(dis)return;dis=true;if(ov!=IntPtr.Zero){Marshal.FreeHGlobal(ov);ov=IntPtr.Zero;}e.Dispose();if(pin.IsAllocated)pin.Free();}
}
public static int Rf(SafeFileHandle h,int il,int ms,out byte[] f){using(Rd r=new Rd(h,il))return r.Read(ms,out f);}
static byte[] Rsp(SafeFileHandle h,int il,int ms,byte mid){
Stopwatch sw=Stopwatch.StartNew();
using(Rd r=new Rd(h,il)){
while(sw.ElapsedMilliseconds<ms){
int rem=ms-(int)sw.ElapsedMilliseconds;if(rem<=0)break;
byte[] f;int st=r.Read(rem,out f);if(st<0)return null;
if(st==1&&f[0]==0xCB&&(mid==0||f[2]==mid))return f;
}
}return null;
}
public static bool Send(string t,bool pen,out string msg){
msg="";if(string.IsNullOrEmpty(t)){msg="Empty";return false;}
byte[] u=Encoding.UTF8.GetBytes(t);if(u.Length>32768){msg="Too large";return false;}
for(int at=0;at<2;at++){
int ol,il;using(SafeFileHandle h=Open(out ol,out il)){
if(h==null){msg="No ESP32";return false;}
if(pen&&u.Length>2048)Hello(h,ol,45);
byte mid=Mid();ushort crc=Crc(u);byte[] f=new byte[64];
f[0]=0xCA;f[1]=1;f[2]=mid;f[4]=(byte)(u.Length&255);f[5]=(byte)(u.Length>>8);
if(!Wf(h,ol,f,1500)){msg="TX err";return false;}
byte[] sr=Rsp(h,il,2000,mid);if(sr==null){msg="No ACK";return false;}
if(sr[1]!=0){if((sr[1]==4||sr[1]==5||sr[1]==6)&&at==0){Thread.Sleep(220);continue;}msg=Err(sr[1]);return false;}
ushort sq=0;for(int off=0;off<u.Length;){
int n=Math.Min(58,u.Length-off);Array.Clear(f,0,64);
f[0]=0xCA;f[1]=2;f[2]=mid;f[3]=(byte)n;f[4]=(byte)(sq&255);f[5]=(byte)(sq>>8);
Buffer.BlockCopy(u,off,f,6,n);if(!Wf(h,ol,f,2000)){msg="Data err";return false;}
off+=n;sq++;
}
Array.Clear(f,0,64);f[0]=0xCA;f[1]=3;f[2]=mid;f[4]=(byte)(crc&255);f[5]=(byte)(crc>>8);
if(!Wf(h,ol,f,2000)){msg="End err";return false;}
byte[] fr=Rsp(h,il,Math.Min(35000,Math.Max(10000,10000+u.Length)),mid);
if(fr==null){msg="Timeout";return false;}
if(fr[1]==1){msg="OK "+t.Length;return true;}
if((fr[1]==4||fr[1]==5||fr[1]==6)&&at==0){Thread.Sleep(220);continue;}
msg=Err(fr[1]);return false;
}
}return false;
}
}
public sealed class A{
bool on;byte mid;int el,sq,rl;byte[] bf;
public void R(){on=false;bf=null;el=sq=rl=0;}
public int Feed(byte[] f,out byte id,out byte[] raw){
id=0;raw=null;if(f==null||f.Length<64||f[0]!=0xCC)return 0;
byte c=f[1];id=f[2];byte m=f[3];ushort a=(ushort)(f[4]|(f[5]<<8));
if(c==1){if(a==0||a>32768){R();return 2;}on=true;mid=id;el=a;sq=0;rl=0;bf=new byte[a];return 0;}
if(c==4){if(on&&id==mid)R();return 0;}
if(c==2){if(!on||id!=mid)return 0;if(a!=sq||m>58||rl+m>el){R();return 2;}if(m>0){Buffer.BlockCopy(f,6,bf,rl,m);rl+=m;}sq++;return 0;}
if(c==3){if(!on||id!=mid)return 0;byte[] b=bf;int g=rl,w=el;R();if(b==null||g!=w)return 2;if(H.Crc(b)!=a)return 1;raw=b;return 10;}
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
readonly NotifyIcon tr;readonly ToolStripMenuItem tg;int busy;volatile bool stop,pen=true;Thread th;
public W(){
ShowInTaskbar=false;WindowState=FormWindowState.Minimized;FormBorderStyle=FormBorderStyle.FixedToolWindow;Size=new Size(0,0);Opacity=0;
ContextMenuStrip cm=new ContextMenuStrip();
tg=new ToolStripMenuItem("Paste ON"){CheckOnClick=true,Checked=true};
tg.CheckedChanged+=delegate{pen=tg.Checked;tg.Text=pen?"Paste ON":"Paste OFF";};
ToolStripMenuItem sn=new ToolStripMenuItem("Send Clipboard");sn.Click+=delegate{SendNow();};
ToolStripMenuItem ex=new ToolStripMenuItem("Exit");ex.Click+=delegate{Close();};
cm.Items.Add(tg);cm.Items.Add(sn);cm.Items.Add(ex);
tr=new NotifyIcon{Icon=SystemIcons.Application,Text="Airkey Sync (Ctrl+Alt+C)",ContextMenuStrip=cm,Visible=true};
}
protected override void OnHandleCreated(EventArgs e){
base.OnHandleCreated(e);bool hk=RegisterHotKey(Handle,1,0x4003u,0x43u);
th=new Thread(Loop){IsBackground=true};th.SetApartmentState(ApartmentState.STA);th.Start();
if(!hk)Tip("Airkey Sync","Ctrl+Alt+C busy; use tray menu",ToolTipIcon.Warning);
}
protected override void OnFormClosing(FormClosingEventArgs e){
stop=true;UnregisterHotKey(Handle,1);
if(th!=null){try{th.Join(1200);}catch{}th=null;}
try{int ol,il;using(SafeFileHandle h=H.Open(out ol,out il)){if(h!=null)H.Hello(h,ol,0);}}catch{}
tr.Visible=false;ContextMenuStrip c=tr.ContextMenuStrip;tr.ContextMenuStrip=null;if(c!=null)c.Dispose();tr.Dispose();base.OnFormClosing(e);
}
void Loop(){
A asm=new A();
while(!stop){
int ol,il;SafeFileHandle h=H.Open(out ol,out il);
if(h==null){for(int i=0;i<15&&!stop;i++)Thread.Sleep(100);continue;}
try{
using(H.Rd rd=new H.Rd(h,il)){
asm.R();bool le=pen;Stopwatch hb=Stopwatch.StartNew();H.Hello(h,ol,le?(ushort)12:(ushort)0);
while(!stop){
bool ce=pen;
if(ce!=le&&Thread.VolatileRead(ref busy)==0){le=ce;if(!H.Hello(h,ol,ce?(ushort)12:(ushort)0))break;hb.Restart();}
else if(ce&&hb.ElapsedMilliseconds>=4000&&Thread.VolatileRead(ref busy)==0){if(!H.Hello(h,ol,12))break;hb.Restart();}
byte[] rf;int r=rd.Read(250,out rf);if(r<0)break;if(r==0||rf==null||rf[0]!=0xCC||!ce)continue;
byte id;byte[] raw;int st=asm.Feed(rf,out id,out raw);
if(st==1||st==2){H.Ack(h,ol,id,(byte)st,0);continue;}
if(st==10&&raw!=null){
string tx=Encoding.UTF8.GetString(raw).Replace("\r\n","\n").Replace("\r","\n").Replace("\n","\r\n");bool cp=!stop&&H.SetClip(tx);
H.Ack(h,ol,id,cp?(byte)0:(byte)3,cp?(ushort)raw.Length:(ushort)0);
}
}
}
}catch{}finally{h.Dispose();}
if(!stop)Thread.Sleep(800);
}
}
protected override void WndProc(ref Message m){if(m.Msg==0x0312&&m.WParam.ToInt32()==1)CopySend();base.WndProc(ref m);}
void Tip(string t,string s,ToolTipIcon i){if(stop||IsDisposed)return;try{if(IsHandleCreated)BeginInvoke(new Action(delegate{if(stop||IsDisposed)return;tr.BalloonTipTitle=t;tr.BalloonTipText=string.IsNullOrEmpty(s)?" ":s;tr.BalloonTipIcon=i;tr.ShowBalloonTip(1500);}));}catch{}}
void CopySend(){
if(Interlocked.CompareExchange(ref busy,1,0)!=0)return;
Thread wk=new Thread(new ThreadStart(delegate{
try{
for(int w=0;w<400&&(((GetAsyncKeyState(0x12)&0x8000)!=0)||((GetAsyncKeyState(0x11)&0x8000)!=0));w+=20)Thread.Sleep(20);
int cb=Marshal.SizeOf(typeof(INP));
if((GetAsyncKeyState(0xA4)&0x8000)!=0||(GetAsyncKeyState(0xA5)&0x8000)!=0){SendInput(2,new INP[]{Ki(0xA4,true),Ki(0xA5,true)},cb);Thread.Sleep(20);}
uint sq=GetClipboardSequenceNumber();
uint d1=SendInput(2,new INP[]{Ki(0x11,false),Ki(0x43,false)},cb);Thread.Sleep(25);
uint d2=SendInput(2,new INP[]{Ki(0x43,true),Ki(0x11,true)},cb);
if(d1<2||d2<2){Tip("UIPI Blocked","Admin window: copy manually then tray Send.",ToolTipIcon.Warning);return;}
for(int p=0;p<300&&GetClipboardSequenceNumber()==sq;p+=25)Thread.Sleep(25);Thread.Sleep(20);
string tx=H.GetClip();
string msg;bool ok=H.Send(tx,pen,out msg);Tip(ok?"Airkey Sent":"Airkey Fail",msg,ok?ToolTipIcon.Info:ToolTipIcon.Error);
}catch{}finally{Interlocked.Exchange(ref busy,0);}
})){IsBackground=true};wk.SetApartmentState(ApartmentState.STA);wk.Start();
}
void SendNow(){
if(Interlocked.CompareExchange(ref busy,1,0)!=0)return;
string tx=H.GetClip();
ThreadPool.QueueUserWorkItem(delegate{try{string msg;bool ok=H.Send(tx,pen,out msg);Tip(ok?"Airkey Sent":"Airkey Fail",msg,ok?ToolTipIcon.Info:ToolTipIcon.Error);}catch{}finally{Interlocked.Exchange(ref busy,0);}});
}
}
}
'@
try{
if($ExecutionContext.SessionState.LanguageMode -ne "FullLanguage"){throw "PowerShell Restricted Mode"}
Add-Type -TypeDefinition $cs -ReferencedAssemblies @("System.Windows.Forms","System.Drawing")
}catch{
try{Add-Type -AssemblyName System.Windows.Forms -EA SilentlyContinue;[System.Windows.Forms.MessageBox]::Show("Airkey init failed: "+$_.Exception.Message,"Airkey Sync",0,16)|Out-Null}catch{}
exit 2
}
$n=$false;$mx=New-Object System.Threading.Mutex($true,"Local\AirkeyClipboardTrayMutex",[ref]$n)
if(-not $n){exit 0}
try{[System.Windows.Forms.Application]::EnableVisualStyles();[System.Windows.Forms.Application]::Run((New-Object AKC.W))}finally{$mx.ReleaseMutex();$mx.Dispose()}
