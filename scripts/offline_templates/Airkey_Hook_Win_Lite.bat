@echo off
chcp 65001 >nul
setlocal
set "F=%~f0"
start "" powershell.exe -STA -NoProfile -ExecutionPolicy Bypass -WindowStyle Hidden -Command "$s=(Get-Content -LiteralPath $env:F -Raw -Encoding UTF8) -split ('###A'+'KH###'),2;iex $s[1]"
exit /b 0
###AKH###
$ErrorActionPreference="Stop"
$cs=@'
using System;using System.Collections.Concurrent;using System.Collections.Generic;using System.Diagnostics;using System.Drawing;using System.Runtime.InteropServices;using System.Text;using System.Threading;using System.Windows.Forms;using Microsoft.Win32;
namespace AKH{
public static class C{
public const string A="abcdefghijklmnopqrstuvwxyz234567";
static readonly UTF8Encoding U=new UTF8Encoding(false,true);
public static ushort Crc(byte[] d,int o,int l){ushort c=0xFFFF;for(int i=o;i<o+l;i++){c^=(ushort)(d[i]<<8);for(int b=0;b<8;b++)c=(ushort)((c&0x8000)!=0?(c<<1)^0x1021:c<<1);}return c;}
public static bool Dec(string s,out string t){
t=null;if(string.IsNullOrEmpty(s)||s.Length>8192)return false;
List<byte> o=new List<byte>((s.Length*5)/8);int bf=0,bc=0;
for(int i=0;i<s.Length;i++){char ch=s[i];int v=ch>='a'&&ch<='z'?ch-'a':(ch>='A'&&ch<='Z'?ch-'A':(ch>='2'&&ch<='7'?26+ch-'2':-1));if(v<0)return false;bf=(bf<<5)|v;bc+=5;if(bc>=8){bc-=8;o.Add((byte)((bf>>bc)&255));}}
if(bc>=5||(bc>0&&(bf&((1<<bc)-1))!=0)||o.Count<3)return false;
byte[] r=o.ToArray();int n=r.Length-2;
if(Crc(r,0,n)!=((r[n]<<8)|r[n+1]))return false;
try{t=U.GetString(r,0,n);return true;}catch{return false;}
}
}
public sealed class F{
bool rx;long ts;readonly StringBuilder b=new StringBuilder(256);
public bool Rx{get{return rx;}}
public void R(){rx=false;ts=0;b.Length=0;}
public bool K(uint vk,long now,out string p){
p=null;if(rx&&ts>0&&now-ts>1500)R();
if(vk==0x82){b.Length=0;rx=true;ts=now;return true;}
if(vk==0x83){if(rx){p=b.ToString();R();}return true;}
if(!rx)return false;
if(vk==0x1B){R();return false;}
char m=vk>=0x41&&vk<=0x5A?(char)('a'+(vk-0x41)):(vk>=0x32&&vk<=0x37?(char)('2'+(vk-0x32)):'\0');
if(m!='\0'){if(b.Length<8192)b.Append(m);else R();ts=now;return true;}
R();return false;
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
public static int Sz(){return Marshal.SizeOf(typeof(INP));}
static INP Vk(ushort v,bool u){INP i=new INP();i.t=1;i.u.k.v=v;i.u.k.f=u?2u:0u;i.u.k.e=M;return i;}
static INP Uc(char c,bool u){INP i=new INP();i.t=1;i.u.k.s=c;i.u.k.f=u?6u:4u;i.u.k.e=M;return i;}
public static bool Go(string raw){
if(string.IsNullOrEmpty(raw))return true;
string s=raw.Replace("\r\n","\n").Replace("\r","\n");int cb=Sz();List<INP> q=new List<INP>(64);
for(int i=0;i<s.Length;i++){
char c=s[i];
if(c=='\n'){q.Add(Vk(0x0D,false));q.Add(Vk(0x0D,true));}
else if(c=='\t'){q.Add(Vk(0x09,false));q.Add(Vk(0x09,true));}
else if(char.IsHighSurrogate(c)&&i+1<s.Length&&char.IsLowSurrogate(s[i+1])){char l=s[++i];q.Add(Uc(c,false));q.Add(Uc(l,false));q.Add(Uc(l,true));q.Add(Uc(c,true));}
else{q.Add(Uc(c,false));q.Add(Uc(c,true));}
if(q.Count>=60){if(SendInput((uint)q.Count,q.ToArray(),cb)<(uint)q.Count)return false;q.Clear();Thread.Sleep(2);}
}
if(q.Count>0&&SendInput((uint)q.Count,q.ToArray(),cb)<(uint)q.Count)return false;
return true;
}
}
public sealed class W:Form{
delegate IntPtr HP(int n,IntPtr w,IntPtr l);
[StructLayout(LayoutKind.Sequential)]struct KS{public uint vk,sc,fl,tm;public UIntPtr ex;}
[DllImport("user32.dll")]static extern IntPtr SetWindowsHookEx(int id,HP fn,IntPtr m,uint t);
[DllImport("user32.dll")]static extern bool UnhookWindowsHookEx(IntPtr h);
[DllImport("user32.dll")]static extern IntPtr CallNextHookEx(IntPtr h,int n,IntPtr w,IntPtr l);
[DllImport("kernel32.dll",CharSet=CharSet.Auto)]static extern IntPtr GetModuleHandle(string m);
readonly NotifyIcon tr;readonly ToolStripMenuItem tg;readonly HP hp;readonly F fm=new F();readonly bool[] sw=new bool[256];
readonly ConcurrentQueue<string> q=new ConcurrentQueue<string>();readonly AutoResetEvent ev=new AutoResetEvent(false);readonly Stopwatch swc=Stopwatch.StartNew();
IntPtr hh=IntPtr.Zero;Thread th;volatile bool en=true,st=false;long lw=-60000;
public W(){
ShowInTaskbar=false;WindowState=FormWindowState.Minimized;FormBorderStyle=FormBorderStyle.FixedToolWindow;Opacity=0;Width=1;Height=1;
hp=new HP(Cb);ContextMenuStrip cm=new ContextMenuStrip();
tg=new ToolStripMenuItem("Airkey Hook ON");tg.Checked=true;
tg.Click+=delegate{en=!en;if(!en){fm.R();Array.Clear(sw,0,256);}tg.Checked=en;tg.Text=en?"Airkey Hook ON":"Airkey Hook PAUSED";tr.Text=tg.Text;};
ToolStripMenuItem rh=new ToolStripMenuItem("Rehook");rh.Click+=delegate{Hook();};
ToolStripMenuItem ex=new ToolStripMenuItem("Exit");ex.Click+=delegate{Close();};
cm.Items.Add(tg);cm.Items.Add(rh);cm.Items.Add(ex);
tr=new NotifyIcon{Icon=SystemIcons.Application,Text="Airkey Hook ON",ContextMenuStrip=cm,Visible=true};
}
void Hook(){if(hh!=IntPtr.Zero){UnhookWindowsHookEx(hh);hh=IntPtr.Zero;}fm.R();Array.Clear(sw,0,256);hh=SetWindowsHookEx(13,hp,GetModuleHandle(null),0);}
void OnSw(object s,SessionSwitchEventArgs e){if(e.Reason==SessionSwitchReason.SessionUnlock)try{BeginInvoke(new Action(Hook));}catch{}}
void OnPw(object s,PowerModeChangedEventArgs e){if(e.Mode==PowerModes.Resume)try{BeginInvoke(new Action(Hook));}catch{}}
protected override void OnHandleCreated(EventArgs e){
base.OnHandleCreated(e);string dm;fm.K(0,0,out dm);fm.R();
th=new Thread(Run){IsBackground=true};th.Start();
SystemEvents.SessionSwitch+=OnSw;SystemEvents.PowerModeChanged+=OnPw;
Hook();
if(hh==IntPtr.Zero){tr.Text="Airkey Hook FAIL";MessageBox.Show("Hook install failed (Win32="+Marshal.GetLastWin32Error()+")","Airkey Hook",MessageBoxButtons.OK,MessageBoxIcon.Error);}
}
protected override void OnFormClosing(FormClosingEventArgs e){
st=true;en=false;SystemEvents.SessionSwitch-=OnSw;SystemEvents.PowerModeChanged-=OnPw;
if(hh!=IntPtr.Zero){UnhookWindowsHookEx(hh);hh=IntPtr.Zero;}
ev.Set();bool j=true;if(th!=null){try{j=th.Join(500);}catch{j=false;}}if(j)ev.Dispose();
tr.Visible=false;ContextMenuStrip c=tr.ContextMenuStrip;tr.ContextMenuStrip=null;if(c!=null)c.Dispose();tr.Dispose();base.OnFormClosing(e);
}
IntPtr Cb(int n,IntPtr w,IntPtr l){
if(n>=0&&en){
KS k=(KS)Marshal.PtrToStructure(l,typeof(KS));
if((k.fl&0x10)!=0&&k.ex==I.M)return CallNextHookEx(hh,n,w,l);
int m=w.ToInt32();uint v=k.vk;
if(m==0x100||m==0x104){string p;bool s=fm.K(v,swc.ElapsedMilliseconds,out p);if(!string.IsNullOrEmpty(p)){q.Enqueue(p);ev.Set();}if(s){if(v<256)sw[v]=true;return(IntPtr)1;}}
else if(m==0x101||m==0x105){if((v<256&&sw[v])||v==0x82||v==0x83){if(v<256)sw[v]=false;return(IntPtr)1;}}
}
return CallNextHookEx(hh,n,w,l);
}
void Run(){
while(!st){
string p;if(!q.TryDequeue(out p)){ev.WaitOne(250);continue;}
string t;if(C.Dec(p,out t)){try{if(!I.Go(t)&&swc.ElapsedMilliseconds-Interlocked.Read(ref lw)>=8000){Interlocked.Exchange(ref lw,swc.ElapsedMilliseconds);BeginInvoke(new Action(delegate{if(!st&&!IsDisposed){tr.BalloonTipTitle="UIPI Blocked";tr.BalloonTipText="Target window is elevated (Admin).";tr.BalloonTipIcon=ToolTipIcon.Warning;tr.ShowBalloonTip(2000);}}));}}catch{}}
}
}
}
}
'@
try{
if($ExecutionContext.SessionState.LanguageMode -ne "FullLanguage"){throw "PowerShell Restricted Mode"}
Add-Type -TypeDefinition $cs -ReferencedAssemblies @("System.Windows.Forms","System.Drawing")
}catch{
try{Add-Type -AssemblyName System.Windows.Forms -EA SilentlyContinue;[System.Windows.Forms.MessageBox]::Show("Airkey Hook init failed: "+$_.Exception.Message,"Airkey Hook",0,16)|Out-Null}catch{}
exit 2
}
$n=$false;$mx=New-Object System.Threading.Mutex($true,"Local\AirkeyHookTranslatorMutex",[ref]$n)
if(-not $n){exit 0}
try{[System.Windows.Forms.Application]::EnableVisualStyles();[System.Windows.Forms.Application]::Run((New-Object AKH.W))}finally{$mx.ReleaseMutex();$mx.Dispose()}
