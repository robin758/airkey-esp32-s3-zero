@echo off
if /i "%~1"=="--version" (echo Airkey_Hook_Win v4.16.1 Hook-V3&exit /b 0)
chcp 65001 >nul
setlocal DisableDelayedExpansion
set "F=%~f0"
start "" powershell.exe -STA -NoProfile -ExecutionPolicy Bypass -WindowStyle Hidden -Command "$s=(Get-Content -LiteralPath $env:F -Raw -Encoding UTF8) -split ('###A'+'KH###'),2;iex $s[1]"
exit /b 0
###AKH###
$ErrorActionPreference="Stop"
$cs=@'
using System;using System.Collections.Concurrent;using System.Collections.Generic;using System.Diagnostics;using System.Drawing;using System.IO;using System.IO.Compression;using System.Runtime.InteropServices;using System.Text;using System.Threading;using System.Windows.Forms;using Microsoft.Win32;
namespace AKH{
public static class C{
public const string VER="4.16.1",PT="Hook-V3";
static readonly UTF8Encoding U=new UTF8Encoding(false,true);
public static ushort Crc(byte[] d,int o,int l){ushort c=0xFFFF;for(int i=o;i<o+l;i++){c^=(ushort)(d[i]<<8);for(int b=0;b<8;b++)c=(ushort)((c&0x8000)!=0?(c<<1)^0x1021:c<<1);}return c;}
public static byte[] Def(byte[] d){using(var ms=new MemoryStream()){using(var ds=new DeflateStream(ms,CompressionMode.Compress,true))ds.Write(d,0,d.Length);return ms.ToArray();}}
public static bool Inf(byte[] d,int o,int l,int mx,out byte[] r){
r=null;if(d==null||l<=0)return false;
try{using(var ms=new MemoryStream(d,o,l,false))using(var ds=new DeflateStream(ms,CompressionMode.Decompress))using(var os=new MemoryStream()){byte[] bf=new byte[4096];int tot=0,n;while((n=ds.Read(bf,0,bf.Length))>0){tot+=n;if(tot>mx)return false;os.Write(bf,0,n);}r=os.ToArray();return true;}}catch{return false;}
}
public static bool Dec(byte[] r,out string t){
t=null;if(r==null||r.Length<3||r.Length>2048)return false;
int n=r.Length-2;if(Crc(r,0,n)!=((r[n]<<8)|r[n+1]))return false;
byte[] pb=r;int po=0,pl=n;
if(r[0]==0xFE){if(n<2||!Inf(r,1,n-1,65536,out pb))return false;po=0;pl=pb.Length;}
try{t=U.GetString(pb,po,pl);return true;}catch{return false;}
}
}
public sealed class F{
volatile bool rx;bool bd;long ts;int hi=-1,lo=-1;readonly List<byte> b=new List<byte>(512);
public bool Rx{get{return rx;}}
public bool RxAt(long now){if(!rx)return false;long t=Interlocked.Read(ref ts);return t<=0||now-t<=1500;}
public void R(){rx=false;bd=false;hi=-1;lo=-1;Interlocked.Exchange(ref ts,0);b.Clear();}
public bool K(uint vk,long now,out byte[] p){
p=null;long pt=Interlocked.Read(ref ts);if(rx&&pt>0&&now-pt>1500)R();
if(vk==0x82){b.Clear();rx=true;bd=false;hi=-1;lo=-1;Interlocked.Exchange(ref ts,now);return true;}
if(vk==0x83){if(rx){p=(!bd&&hi<0&&lo<0&&b.Count>=3)?b.ToArray():new byte[0];R();}return true;}
if(!rx)return false;if(vk==0x1B){R();return false;}
int sl=vk>=0x41&&vk<=0x5A?(int)(vk-0x41):(vk>=0x32&&vk<=0x37?26+(int)(vk-0x32):-1);
if(sl>=0){Interlocked.Exchange(ref ts,now);if(!bd){if(sl<16){if(hi>=0)bd=true;else hi=sl;}else{if(lo>=0)bd=true;else lo=sl-16;}if(!bd&&hi>=0&&lo>=0){if(b.Count<2048){b.Add((byte)((hi<<4)|lo));hi=-1;lo=-1;}else bd=true;}}return true;}
bd=true;Interlocked.Exchange(ref ts,now);return true;
}
}
public static class I{
public static readonly UIntPtr M=new UIntPtr(0x414B484Bu);
[StructLayout(LayoutKind.Sequential)]struct INP{public uint t;public IU u;}
[StructLayout(LayoutKind.Explicit)]struct IU{[FieldOffset(0)]public MI m;[FieldOffset(0)]public KI k;[FieldOffset(0)]public HI h;}
[StructLayout(LayoutKind.Sequential)]struct MI{public int x,y;public uint d,f,t;public UIntPtr e;}
[StructLayout(LayoutKind.Sequential)]struct KI{public ushort v,s;public uint f,t;public UIntPtr e;}
[StructLayout(LayoutKind.Sequential)]struct HI{public uint m;public ushort l,h;}
[DllImport("user32.dll",SetLastError=true)]static extern uint SendInput(uint n,INP[] p,int cb);
[DllImport("user32.dll")]static extern short GetAsyncKeyState(int v);
public static bool ModBusy(){return((GetAsyncKeyState(0x10)&0x8000)!=0)||((GetAsyncKeyState(0x12)&0x8000)!=0)||((GetAsyncKeyState(0x5B)&0x8000)!=0)||((GetAsyncKeyState(0x5C)&0x8000)!=0);}
public static int Sz(){return Marshal.SizeOf(typeof(INP));}
static INP Vk(ushort v,ushort sc,bool u){INP i=new INP();i.t=1;i.u.k.v=v;i.u.k.s=sc;i.u.k.f=u?2u:0u;i.u.k.e=M;return i;}
static INP Uc(char c,bool u){INP i=new INP();i.t=1;i.u.k.s=c;i.u.k.f=u?6u:4u;i.u.k.e=M;return i;}
public static string Nc(string raw){return string.IsNullOrEmpty(raw)?"":raw.Replace("\r\n","\n").Replace("\r","\n").Replace("\n","\r\n");}
public static int Cv(){
for(int w=0;w<240&&ModBusy();w+=15)Thread.Sleep(15);if(ModBusy())return 0;
int cb=Sz();if(SendInput(1,new INP[]{Vk(0xA2,0x1D,false)},cb)<1)return -1;
Thread.Sleep(5);if(SendInput(1,new INP[]{Vk(0x56,0x2F,false)},cb)<1){SendInput(1,new INP[]{Vk(0xA2,0x1D,true)},cb);return -1;}
Thread.Sleep(15);bool vu=SendInput(1,new INP[]{Vk(0x56,0x2F,true)},cb)>=1;
Thread.Sleep(5);bool cu=SendInput(1,new INP[]{Vk(0xA2,0x1D,true)},cb)>=1;
if(!cu){Thread.Sleep(10);cu=SendInput(1,new INP[]{Vk(0xA2,0x1D,true)},cb)>=1;}
return(vu&&cu)?1:-1;
}
public static bool Go(string raw){return Go(raw,null);}
public static bool Go(string raw,Func<bool> ab){
if(string.IsNullOrEmpty(raw))return true;
string s=raw.Replace("\r\n","\n").Replace("\r","\n");int cb=Sz();var q=new List<INP>(20);
for(int i=0;i<s.Length;i++){
if(ab!=null&&ab())return true;
char c=s[i];
if(c=='\n'){q.Add(Vk(0x0D,0x1C,false));q.Add(Vk(0x0D,0x1C,true));}
else if(c=='\t'){q.Add(Vk(0x09,0x0F,false));q.Add(Vk(0x09,0x0F,true));}
else if(char.IsHighSurrogate(c)&&i+1<s.Length&&char.IsLowSurrogate(s[i+1])){char l=s[++i];q.Add(Uc(c,false));q.Add(Uc(l,false));q.Add(Uc(l,true));q.Add(Uc(c,true));}
else{q.Add(Uc(c,false));q.Add(Uc(c,true));}
if(q.Count>=16){if(SendInput((uint)q.Count,q.ToArray(),cb)<(uint)q.Count)return false;q.Clear();if(ab!=null&&ab())return true;Thread.Sleep(12);}
}
if(q.Count>0){if(SendInput((uint)q.Count,q.ToArray(),cb)<(uint)q.Count)return false;if(s.Length>=4)Thread.Sleep(8);}
return true;
}
}
public sealed class W:Form{
delegate IntPtr HP(int n,IntPtr w,IntPtr l);
static readonly byte[] DM=new byte[0];
[DllImport("user32.dll",SetLastError=true)]static extern IntPtr SetWindowsHookEx(int id,HP fn,IntPtr m,uint t);
[DllImport("user32.dll")]static extern bool UnhookWindowsHookEx(IntPtr h);
[DllImport("user32.dll")]static extern IntPtr CallNextHookEx(IntPtr h,int n,IntPtr w,IntPtr l);
[DllImport("kernel32.dll",CharSet=CharSet.Auto)]static extern IntPtr GetModuleHandle(string m);
[DllImport("user32.dll")]static extern uint GetClipboardSequenceNumber();
readonly NotifyIcon tr;readonly ToolStripMenuItem si,tg,pi;readonly HP hp;readonly F fm=new F();readonly bool[] sw=new bool[256];
readonly ConcurrentQueue<byte[]> q=new ConcurrentQueue<byte[]>();readonly AutoResetEvent ev=new AutoResetEvent(false);readonly Stopwatch swc=Stopwatch.StartNew();
IntPtr hh=IntPtr.Zero;Thread th;volatile bool en=true,pm=false,st=false;long ok=0,dr=0,lw=-60000,ld=-60000,lt=-5000;
public W(){
ShowInTaskbar=false;WindowState=FormWindowState.Minimized;FormBorderStyle=FormBorderStyle.FixedToolWindow;Opacity=0;Width=1;Height=1;
hp=new HP(Cb);var cm=new ContextMenuStrip();
si=new ToolStripMenuItem("v"+C.VER+" ("+C.PT+") OK:0 D:0");
si.Click+=delegate{long o=Interlocked.Read(ref ok),d=Interlocked.Read(ref dr);Bal("Airkey Hook v"+C.VER,(hh==IntPtr.Zero?"FAIL":(en?(pm?"Paste":"Paced"):"PAUSED"))+" | OK:"+o+" Drop:"+d,ToolTipIcon.Info);};
tg=new ToolStripMenuItem("Hook ON"){Checked=true};
tg.Click+=delegate{en=!en;if(!en){fm.R();Array.Clear(sw,0,256);byte[] dm;while(q.TryDequeue(out dm)){}ev.Set();}tg.Checked=en;tg.Text=en?"Hook ON":"Hook PAUSED";Rf();};
pi=new ToolStripMenuItem("Paste Mode (Ctrl+V)"){Checked=false};
pi.Click+=delegate{pm=!pm;pi.Checked=pm;Rf();Bal(pm?"Paste Mode ON":"Paced Typing ON",pm?"Coalesced Ctrl+V for HIS (restores clip).":"Paced SendInput (no clip).",ToolTipIcon.Info);};
var rh=new ToolStripMenuItem("Rehook");rh.Click+=delegate{int er;bool r=Hook(out er);Rf();Bal(r?"Rehook OK":"Rehook FAIL",r?"Restored.":"Win32="+er,r?ToolTipIcon.Info:ToolTipIcon.Error);};
var ex=new ToolStripMenuItem("Exit");ex.Click+=delegate{Close();};
cm.Items.AddRange(new ToolStripItem[]{si,new ToolStripSeparator(),tg,pi,rh,new ToolStripSeparator(),ex});
cm.Opening+=delegate{Rf();};
tr=new NotifyIcon{Icon=SystemIcons.Application,Text="Airkey Hook v"+C.VER+"[Paced] OK:0",ContextMenuStrip=cm,Visible=true};
tr.DoubleClick+=delegate{si.PerformClick();};
}
void Rf(){
if(st||IsDisposed)return;
long o=Interlocked.Read(ref ok),d=Interlocked.Read(ref dr);string md=hh==IntPtr.Zero?"FAIL":(en?(pm?"Paste":"Paced"):"PAUSED");
si.Text="v"+C.VER+" ["+md+"] OK:"+o+" D:"+d;
string t="Airkey Hook v"+C.VER+"["+md+"] "+o+"/"+d;tr.Text=t.Length>63?t.Substring(0,63):t;
}
void Up(bool f){long n=swc.ElapsedMilliseconds;if(!f&&n-Interlocked.Read(ref lt)<2000)return;Interlocked.Exchange(ref lt,n);if(!st&&!IsDisposed&&IsHandleCreated)try{BeginInvoke(new Action(Rf));}catch{}}
void Bal(string t,string s,ToolTipIcon i){if(!st&&!IsDisposed&&IsHandleCreated)try{BeginInvoke(new Action(delegate{if(!st&&!IsDisposed){tr.BalloonTipTitle=t;tr.BalloonTipText=s;tr.BalloonTipIcon=i;tr.ShowBalloonTip(2000);}}));}catch{}}
void Drop(){long d=Interlocked.Increment(ref dr);Up(true);long n=swc.ElapsedMilliseconds;if(n-Interlocked.Read(ref ld)>=15000){Interlocked.Exchange(ref ld,n);Bal("Hook Drop","Dropped "+d+". Try speed 6-7.",ToolTipIcon.Warning);}}
void Uipi(){long n=swc.ElapsedMilliseconds;if(n-Interlocked.Read(ref lw)>=8000){Interlocked.Exchange(ref lw,n);Bal("UIPI Blocked","Target is elevated (Admin).",ToolTipIcon.Warning);}}
static bool Bk(out string t,out bool h,out bool ok){
t=null;h=false;ok=false;
for(int i=0;i<6;i++){try{
if(Clipboard.ContainsImage()||Clipboard.ContainsFileDropList()){ok=false;return true;}
if(Clipboard.ContainsText()){t=Clipboard.GetText();h=true;ok=true;return true;}
IDataObject d=Clipboard.GetDataObject();string[] fm=d!=null?d.GetFormats():null;ok=(fm==null||fm.Length==0);return true;
}catch{Thread.Sleep(20);}}return false;
}
static bool Sc(string t,int rt,out uint sq){
sq=0;if(string.IsNullOrEmpty(t)){try{Clipboard.Clear();sq=GetClipboardSequenceNumber();return true;}catch{return false;}}
try{var d=new DataObject();d.SetText(t,TextDataFormat.UnicodeText);d.SetData("ExcludeClipboardContentFromMonitorProcessing",new MemoryStream(new byte[]{1}));d.SetData("CanIncludeInClipboardHistory",new MemoryStream(new byte[]{0,0,0,0}));d.SetData("CanUploadToCloudClipboard",new MemoryStream(new byte[]{0,0,0,0}));Clipboard.SetDataObject(d,true,rt,25);sq=GetClipboardSequenceNumber();return true;}
catch{try{Clipboard.SetDataObject(t,true,rt,25);sq=GetClipboardSequenceNumber();return true;}catch{return false;}}
}
static void Rs(ref bool hb,ref bool ht,ref string bt,uint sq,int rt){if(hb&&GetClipboardSequenceNumber()==sq){if(ht&&bt!=null){uint ig;Sc(bt,rt,out ig);}else{try{Clipboard.Clear();}catch{}}}hb=false;ht=false;bt=null;}
void Inj(string tx,int fc){try{if(I.Go(tx,delegate{return st||!en;})){if(!st&&en){Interlocked.Add(ref ok,fc);Up(false);}}else{Interlocked.Add(ref dr,fc);Up(true);Uipi();}}catch{Interlocked.Add(ref dr,fc);Up(true);}}
bool Hook(out int er){er=0;if(st||IsDisposed)return false;if(hh!=IntPtr.Zero){UnhookWindowsHookEx(hh);hh=IntPtr.Zero;}fm.R();Array.Clear(sw,0,256);hh=SetWindowsHookEx(13,hp,GetModuleHandle(null),0);if(hh==IntPtr.Zero)er=Marshal.GetLastWin32Error();return hh!=IntPtr.Zero;}
void OnSw(object s,SessionSwitchEventArgs e){if((e.Reason==SessionSwitchReason.SessionUnlock||e.Reason==SessionSwitchReason.ConsoleConnect)&&!st&&!IsDisposed&&IsHandleCreated)try{BeginInvoke(new Action(delegate{int er;Hook(out er);Rf();}));}catch{}}
void OnPw(object s,PowerModeChangedEventArgs e){if(e.Mode==PowerModes.Resume&&!st&&!IsDisposed&&IsHandleCreated)try{BeginInvoke(new Action(delegate{int er;Hook(out er);Rf();}));}catch{}}
protected override void OnHandleCreated(EventArgs e){
base.OnHandleCreated(e);byte[] dm;fm.K(0,0,out dm);fm.R();
th=new Thread(Run){IsBackground=true};th.SetApartmentState(ApartmentState.STA);th.Start();
SystemEvents.SessionSwitch+=OnSw;SystemEvents.PowerModeChanged+=OnPw;
int er;if(!Hook(out er)){Rf();MessageBox.Show("Hook failed (Win32="+er+")","Airkey Hook",MessageBoxButtons.OK,MessageBoxIcon.Error);}
}
protected override void OnFormClosing(FormClosingEventArgs e){
st=true;en=false;SystemEvents.SessionSwitch-=OnSw;SystemEvents.PowerModeChanged-=OnPw;
if(hh!=IntPtr.Zero){UnhookWindowsHookEx(hh);hh=IntPtr.Zero;}
ev.Set();bool j=true;if(th!=null){try{j=th.Join(1500);}catch{j=false;}}if(j)ev.Dispose();
tr.Visible=false;var c=tr.ContextMenuStrip;tr.ContextMenuStrip=null;if(c!=null)c.Dispose();tr.Dispose();base.OnFormClosing(e);
}
IntPtr Cb(int n,IntPtr w,IntPtr l){
if(n>=0&&en){
uint v=(uint)Marshal.ReadInt32(l,0),fl=(uint)Marshal.ReadInt32(l,8);
if((fl&0x10)!=0&&(ulong)Marshal.ReadIntPtr(l,16).ToInt64()==I.M.ToUInt64())return CallNextHookEx(hh,n,w,l);
int m=w.ToInt32();
if(v==0xE5)return CallNextHookEx(hh,n,w,l);
if(m==0x100||m==0x104){byte[] p;bool s=fm.K(v,swc.ElapsedMilliseconds,out p);if(p!=null){q.Enqueue(p.Length>0&&q.Count<256?p:DM);ev.Set();}if(s){if(v<256)sw[v]=true;return(IntPtr)1;}}
else if(m==0x101||m==0x105){if((v<256&&sw[v])||v==0x82||v==0x83){if(v<256)sw[v]=false;return(IntPtr)1;}}
}return CallNextHookEx(hh,n,w,l);
}
void Run(){
bool hb=false,ht=false;string bt=null;uint lq=0;long lp=0;
while(!st){
byte[] p;if(!en||!q.TryDequeue(out p)){
if(!en){byte[] dm;while(q.TryDequeue(out dm)){}}
long nw=swc.ElapsedMilliseconds;if(hb&&(!en||!fm.RxAt(nw))&&nw-lp>=260){Rs(ref hb,ref ht,ref bt,lq,6);Up(true);}
ev.WaitOne(hb?100:250);continue;
}
string t;if(!C.Dec(p,out t)){Drop();continue;}
if(pm){
var sb=new StringBuilder(t);int fc=1;byte[] ex;
while(en&&!st&&sb.Length<16384&&q.TryDequeue(out ex)){string et;if(C.Dec(ex,out et)){sb.Append(et);fc++;}else Drop();}
string ck=sb.ToString();if(hb&&GetClipboardSequenceNumber()!=lq){hb=false;ht=false;bt=null;}
bool sp=hb;if(!hb){bool so;sp=Bk(out bt,out ht,out so)&&so;}
uint sq=0;if(!I.ModBusy()&&sp&&Sc(I.Nc(ck),8,out sq)){
hb=true;lq=sq;try{int r=I.Cv();lp=swc.ElapsedMilliseconds;if(r>0){Interlocked.Add(ref ok,fc);Up(false);Thread.Sleep(110);}else if(r==0){Inj(ck,fc);}else{Interlocked.Add(ref dr,fc);Up(true);Uipi();}}catch{Interlocked.Add(ref dr,fc);Up(true);}
}else{if(!hb){bt=null;ht=false;}Inj(ck,fc);}
}else{if(hb)Rs(ref hb,ref ht,ref bt,lq,6);Inj(t,1);}
}if(hb)Rs(ref hb,ref ht,ref bt,lq,3);
}
}
}
'@
$n=$false;$mx=New-Object System.Threading.Mutex($true,"Local\AirkeyHookTranslatorMutex",[ref]$n);if(-not $n){exit 0}
try{
try{if($ExecutionContext.SessionState.LanguageMode -ne "FullLanguage"){throw "PS Restricted"};Add-Type -TypeDefinition $cs -ReferencedAssemblies @("System.Windows.Forms","System.Drawing")}catch{try{Add-Type -AssemblyName System.Windows.Forms -EA SilentlyContinue;[System.Windows.Forms.MessageBox]::Show("Airkey Hook init failed: "+$_.Exception.Message,"Airkey Hook",0,16)|Out-Null}catch{};exit 2}
[System.Windows.Forms.Application]::EnableVisualStyles();[System.Windows.Forms.Application]::Run((New-Object AKH.W))
}finally{$mx.ReleaseMutex();$mx.Dispose()}
