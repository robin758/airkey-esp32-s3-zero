@echo off
rem Airkey v4.17.1 (Deploy-V3)
setlocal
set "F=%~f0"
set "A1=%~1"
set "O=%~dp0Airkey_Hook_Win.bat"
set "H=268b718a4f86aa9df4e7677c2cf24f187871ce8efc74708d1547e78610a26e4f"
set "P=$ErrorActionPreference='Stop';try{"
set "P=%P%$t=Get-Content -LiteralPath $env:F -Raw;"
set "P=%P%$b=(($t -split ('---AK'+'B44---'),2)[1] -replace '\s','').ToLower();"
set "P=%P%$a='0123456789abcdefghijklmnopqrstuvwxyz-=[];,./';$m=New-Object System.Collections.Generic.List[byte];"
set "P=%P%for($i=0;$i -lt $b.Length;){if($i+1 -ge $b.Length){throw 'b44'};$x=$a.IndexOf($b[$i++]);$y=$a.IndexOf($b[$i++]);if($x -lt 0 -or $y -lt 0){throw 'b44'};if($i -lt $b.Length){$z=$a.IndexOf($b[$i++]);if($z -lt 0){throw 'b44'};$v=$x+$y*44+$z*1936;if($v -gt 65535){throw 'b44'};$m.Add([byte]($v -shr 8));$m.Add([byte]($v -band 255))}else{$v=$x+$y*44;if($v -gt 255){throw 'b44'};$m.Add([byte]$v)}};"
set "P=%P%$ms=New-Object IO.MemoryStream(,$m.ToArray());$ds=New-Object IO.Compression.DeflateStream($ms,[IO.Compression.CompressionMode]0);"
set "P=%P%$os=New-Object IO.MemoryStream;$ds.CopyTo($os);$r=$os.ToArray();"
set "P=%P%$s=([BitConverter]::ToString([Security.Cryptography.SHA256]::Create().ComputeHash($r)) -replace '-','').ToLower();"
set "P=%P%if($s -ne $env:H){throw 'SHA mismatch'};[IO.File]::WriteAllBytes($env:O,$r);Write-Host ('[OK] '+$env:O);"
set "P=%P%}catch{Write-Host ('[FAIL] '+$_.Exception.Message);exit 1}"
powershell -NoP -Ep Bypass -C "%P%"
if errorlevel 1 (
if /i not "%A1%"=="--extract-only" pause
exit /b 1
)
if /i "%A1%"=="--extract-only" exit /b 0
call "%O%"
exit /b 0
---AKB44---
/0pz;dc5unij8aiwe8f-1=06=idilev[ug524tu6kvcsb9ato.qg35kim-bs8ijb[tzh3ypt9ckj;lp330lrzsez]cp-9=zb9ck,1gv.w3rdpc0mwuzns.7tvfwxy5c=x7la,77emo4t3if5rj08=jt9h/6fmsd/ux0m431la;we7xrwcozezjl-[4dcmiysdfnknkbh
8iylmuo3rd;avh,s7km[t376h7bgt7es0aalph28t4sy,mqfqnck=vieaf9f1b548g46u9zh7z,v5qejzhm/pdtt6,jwucgfdr9k4[u40qf1cgmv9nmfu00-a5mfq]f9q31=7j404da.poetbr140hbp,9sblib18hvcr1y53-1uqscoxkeoxvduwhj/g3zxq,[5][1a
]ctq4/c8nb1j,5u9qqagr65n/0[puyjvej3]ag4[1zls[ijavvii85[a=[1xvb55wb7miugg4xkpxuzu/j3t8b4/d8deumel22-h9/d822qun3sf2m7x9kuls2dvrkca8f9[=q7nuc2r=/sm92t8lm-7t;gegna,j,j7ccg-a58xe;94snjg6w]y15ilp0t-n0dijrj6
vo6i99738.;ej,bktg[a5j,3w2plxmy18uufr5nd3lmyhtb3ta3]b7.lv]hwjdo6cwoxvqi1f97[[0.9rtpdv7dyq7etv/e2tukhekigxglx.4iug3b1a6=i4n7w65juf-.d=bn/jb=5qzgdoc15/7/oc.]r1-das0vh0orj912--t/xup3hsc1wsir1tnvn64bku7z7
e6-fk-52zbts9552q=a.]w48kosctdhpynr5a,=rc,op;daqjwasi4m7vi4b0t1wzad1-kitph/3vj9lv8eh0kgw45itgn-7xu-3li32c4xzvu6e]zhc64f78m;mhas3lx14byalc;tzho3ex9942z3[8d2xijrxjolm4jr905ss-7xd8d]kcsg796xr3dzrvf4s]8s6
vilxnjh989q=/c,o3,fjj7a]8125s6qn4fa]j2,3vdvbv4sj5ik2k;54i3u;f0j.ud1e9mp410vjtqh2[f4yjnk=rk,qp;c=d9ttxwha5[g/vcqr5blbt-3b[6i4lu,k[31hcxrtglw3=8jcjbl-w/ikjkpm.bdxf9wm]uny-r5/6n;2;im1;3q91gi1,5tby3/jkabn
l7ptqb;pjs7c.6evwicwnfh9f;6gu4dgb2/eysk07cvqjf11w,ww03i;ua4ce;sbyx=xwtipp2523dj57ad3wipmr5[tej1btt8uwjc53t,sond]aby2v8q0uumr0je.h3t8z.6klvvm29=1nxao2r4-5190zspk7hqib.twcx60m8d.qrs0;9rtv2;taccrgqayt90q
jao20[4vktet5h1168xpgqlt9-m1zw6lgm7b23pva1i9en2q5wgwy]r=8ghf90.vzcrg72lqhmx6uyhcb0c[6l.gvuu4]cxox52qq9g;ia3xr6ye.7p[blm79f/8=6e]kertd/9eodsyvfr2jjo5lsa9[3m54951dv5,uvfmdikey8hsuf8i6zn5;b3zhjy]4f=6a7d[
engsuxwqy20m.hshjx14mv10mv7whfe426d3,cd373pen.gzv4bfg4bt7wsojcx/gpr8mv5tsjff98fdx71chvk4wsgj;w7odmdq8,ipcnlqzm4g6pfsb2927x2;drsq;o80=v[y3kpo1o6i4s4t3fs8xoct;9,]bk0i6;9;6eyhozifzcmgzd07ff[3;;62vj1rc63g
xwn]dt3fx[45exr=pmztri/7-79yndd73hu9=9jngh]/5tx9ollwdm/h4ulcu84ginl8b1zaqh2d21ty9]13;/5ymi34sr8az085.kygef-hp[u,idsw6a-v57jyyne8b77den0k3wynhhsni.emyjfwothfu80cypo80/ywzafc88fx2/zg6ao3jwdl0e;k3,th4j3b
8w2uk[ka,2f[4kwd8ze7dk3ou.40;pefr5oudkvwctuh92uxkzqlvsstlv8x3hum05hqmxwts.,m2blelk=mc8k4bg3,306ia]=qu=441uyg87yenjn6.mvji=7hk-ns[0u.tl6i67d8leezvct0y62,dvnn3gbqc2u[,lu72owju4h=rpergoad/iutfqukq7eh5z0r
bv]umomcbmm[;adm56ge0=uv/rb33kul68w-ulx39..2urm697av94fjgvox-cy-g-qav2t].s/bo44b3kx5wba3sza8;8dqo5e=x1o0e0lnmd4k5yln9gu5,ioopj.m,okn7ka87c1dm8m03pa0u6hb-ghwg0w7t1n8dh8nk7jfk/9cczokvcdqfg-assopv9l8dzxo
536=4g7zoo,j/eglwhao1teet7vofud]nixa/.k=ofpkgre3zxs1gr7m5-;8fjji16ifk0uvaau717u8kjm6z]le2fiukzmc[54y;ix4m[kiakkl3umsnomd;/92qa.49-7i7w95b48yc-sh,]nblgjfurk8q884n3.k0yab0lth[161sqd1pur;ml2plj4qart4,p6,
fnzv,xp6pp66kl.lwwp;1ub24;6v1wi/c5tzpy7g9.9y2oy6xyy3i,w1dmj3uxt8g0r[06;1vjhocquz/9813e2rz7mvct]vnr4ix8qao1wg1=;a6ppwt2n.9t.kl9cj0954oy/cah1kh2accsns/c0akv1aij1hr7bbdssjum=n[-6n99eae5.h]ifi.kqtdalcua7/
-ky1xwkbxb4n]rrodaarrw2u;u6rw[k5jo7q-8bw5,b2np9eafa]v50ptrc2do[[ix4x[s68a2[sa8ywss30qf[s8-jm]cp/gpmonr=p21csccwm4ip0xj49mjh8hiz819omg4e-37g7tnpyauordcrm-vr9.73isz04yclslrurj09k.5lo99b9eo5a.i8/s2241.za
7;q1eq=nq2a863egali4md,8w4e8yk8,0-dm-um=ani6a97wzig;yo,8nzb8ezeu=1z[ds]r-rliugjd76767hfe5j8uv;ml82gv56tn1vsnx39qn95k9jap9z0dyk.12n.tfq8o=qhfsy3jcr5crwjjn31r5;kmkx]=5gicjrh3-1x/q6kksj73=73qg3a4402]tmkr
5lmn5u5noby0ui3h397fwc,93o1ou28s=l4d4r59r[9yzikfogvffy1aj8[=a-nmd82vib6hhe=um7qbi5pmhuj0f8qnlv[1kulea74nuwzcm2230qlxj1c2bhup7;jzq3hocfvqd3wy.ttr1/t6jxu520vg8oci[]oo8h0n9r]1fgoe2p6i1xqvacam;m[q5h0ov6ng
4s1hhm;1ot07]538fh91r.rqhd;um[qae16thr8[97]q,dsa0i]vi],4m0w69qcg6=ouj;9k19s9c9k8l8ev.o2mcdv2e3r]3r0xs5st4ma6gtkywrku[lm9]v=c2]zxer9,2pwy2d4rvzb1gxm06[=vdlpnuk,]gyyp;453sn608l;a459dnfkrl.=w]e8mwnu4m0k5
ppdbgo0xnpze-rh4.9k=0enlxfijkr/f2.ji5tfdu4[df63xj0jszg2ow4k07wvd50[[5q6h7tw0job2jr.q04n[6eadjjz0n=q7,7qt5gldpq7=-3z7ef6qkwgl55tdiug4rl0qokmdvt0wd.ida7vvx;u5dnwv]ktgr9[7lz2a18=7omfbouv[1i4mxj3sev83vf7/
5xp82q5zn6,ipd-5bthv0rt1c/4vvln3,4;0c4,2de4;kcu08h1a1e8h[q;;l6bkq609taw.fxabq4ln]7d.i[j2t.rixxi[blrw,nw/21qap,kew]11pu-ih4[u/1hsw5jk83udx4g0]o]212z82xbqg0ndeu]g;0ts.2a5q60qo7ab68ceo=xx0wa75amq068dphse
jg5ugrevt=9];2dpdg/qr08hpf8ai7zp5kk8gc=9nohu0/m5[m3o8hn9e7p.dv=kv.=pb=g]6qv=30m2zsn0656stste]=rhyg25xi44/1ffipdfqoauq/hk2mvmo0px==3=;0z7r/t3=cl;zsw93v2upks86gg=7wk6=r403q;2pq4kwvfryl-68net]9u[1hegla6j
7a2[.c3tbh-d7m4[bu[aiwhu[3oq;9v87qovqon/fcb;s70adegnakfz0[jvdirz-6r.c]erxfus/mt[b=wkw9n5o99zi,ma5/wlm4a04pd32gk9/ct.q[qa.g8uqgotw]iupq5kxxl5peqk,7u2]w/aksvm2m7jxe2[kelmz5spq4l4f.1hg]dwoh4gfvcc3yki,t]z
rfug/40xvi/hx8fb.c4f4nlcd28fs5dxy7//1-xn8m0t0nde9wef/=a6etd[iq[5mp6l;lx,8x4nunv7ttbtk9dwu8altk.]6r69.2jvx0a]h054gnxgw1esv8fn7=hy81[ucq.fnplyxdgju9qv;[j55h50ta;w5wpijllpw3ijt[4p-46/o,536=n4-rg-i9;c,enu
77bpqgdtkf55jlyyawmoek7xllk091dt0]8k,j5pl=nr.30qp6s4316g7upe]uuastl8w]t3,g7]e-rex.ugdh]bkrbi]adcpbz]28p8p5c/-wu-h481.s7-.5t42]z6a,fp82qlqtdj,j0b5r5e3se1a9l.n8j-dyah[ew413lf4cgfm/d2bbjqp22guxw;,377lh2v
pxdzjw]s4ya0;ws68hrn2x2ih92vetcc24dqeivxdi0[61xvi7uostupd8/s2-n-n1-,hs0iibiijw-,8;trbeu7gc3/q2]ut=d-lfk7i1j4/c6futzpqh-f891sxhz-mc-vj;b.bt71eqqmhi0ntpsybs;eqdf-8redx333]rfewcx9wpo3t3mkub]a7gs5b5d2-5z[
kb;rnv87u2gs900q4wmx4gv5vqv5]pf472g6vomr/f45dhy;qj]0/ixi97er3ier9ijgwgxtmq4m.h8jxmekkdo456c0xsxx4,8xx;0kwamt8z993yop;hiht;z7i0kqlsodog3pl0q8ax9flp,r7mo5yvi=v16xdudelpb1a-awd7kh,ow9k/ddp.ab8egfkq05ntgc
w5fdh]v52ls7ch;4jy=5xr5[ti9ha;h1cyb,rlol8w4jwwt5abx5kanoz=q/r0rigrwvac3viem/aqwg=a72gso/sm7dp=j,1pz4d4qomrr-an-7c1zk.49gn0;10t]fvvtzrj.qe93eq1rgll=/tud8e8clpwm=ercw9.pe5d6hcoxbyaj2a2[=mw5om=7ong6tr1fv
nl4h=q/lt6]vm]vvxbsjpt0vb1u=hr[tr;igaom2[48jklpc.yw8ua0pmk1apl74k79qr77cekdcg3[,n9;6qgx]40]kadifgyw6juzvp0q8bjqpnr94r/7p;dtjwlo=1bzlp[bnp2mni8[jn,u15b1u9.8ff4n17ph.fndi11razag]jo4sac6]597eeu/e3gt,g4jr
0,wswpw,9jn0k0ob1a9p,s1ybqgtoz97msd4c.l162mm6py6po.hdy095h8z3;yhikro/f0aop93/13av8bzjcih/1ipm04]62k6wtwqxptim]wb/zk.1rhubgtfy]vwpq-06;.bs9xa,oc=e0qajee;v9mk9mkq.5k860p1fa20me74yvv-m9hr;vwg5uhs24kk6wm,
36p0r=2ne63lr0,64,ytkr6;epm1qc23ymqov76ll=g3sps4wqsk607rb4w.13h/pul0aqk.9nhqj]0isg8d15.p71mg/dk7rtt0nqb2mnwsk7=9ilaie-lx[qbh2.7v0sllzg.zwqn0=d7vzc3bbdxxqdsj4nx7u]wizs9,9a]d195ik45/5j-ex1nxxkiwis;je,nf
eqx9/vq]h1wc5gkj4hs2v]m7cwij3jadg4iwwr5s]dqhu]arkvqljlaij;-m1wdz95d44te1oh5/xjtf8uvs3qemv7ytrlam,8bslj,y8qrhn9w.]vm,lh,2,0mjh1-1h[rvjd12.j4lh7moc;0ww2yz5r;hoe9qyq9,q7k8z8dzjcz=o54j5iwj-c]=6.qtlgp8egw/
8=yff9p60hm.j45c3n80ovv7wrhl-qbw4v,ssm0j6ix6ie4jn/yq198.i6gzgkasjj5=ng7xmsjdj7t/7f7uj.ckwgr/s2991llai/feklgvbmdk,.4h8escsuiwtzq.4myzbvtl-lwfc30.2f0mb55c404ra-ee9/d/sa2d6scj[;vh-1fr6j610fn4evb1wancovly
ciuvlb,lsjbimi][st22j2hk]h3ce99epiv;n1q[ll,rwbwchae=4;h6trvwlhkiuf-313sxpti0j1,f]ngs83wdcgp8k73gd8aym707oxw0xh5i4k0r50k78fprx90ewe7q4dcbwym20tap1xhx6ascyldj]hrm0/]n7uxb]d4pl690-g4ee16]5fac.u9zo72af/w6
x50.aon2mo[pd6fwv0zkw.dhk0c-ab0hl=wtd29-.g.mo.qkq3n1,i1exyi5n[ayz5=y4p]ngk9[0wx73v7w=]whl9/pgqulua4575vg7dlewqs,2lyyju9io/ds40p;9[[cy-h3]6rhojzhh0r7-jngsb,gb2d;2u,29o8pnnj]]ja75h-98-fawqb394;lmoapei9g
qsfjy=0=nxx2s62bzvtje3/euheaggf4obx1a5p7d5qveorcuo7vnhkz/nk]ef]j]uuh8kplwa.o.d9bcwd75[uviow89nyt7hlxfoxng0krbqv7.1m4qtx1r-vpyueurtl4cn8enwl8-l2]1l79=5k35l8;b22av5wm4nse4h466hq2h9[c4hm8-g1gtvjjkrfqju7v
22-.ffvv;=32ewv5vifx,slj0j7r69sik22.ws2p5z6k]/m55pntxtgoc6m[/ofgc0wsa8u9cisosc40eu35.d1fcnbp=tt/wf7hhq]jrb1aywbq7b.b6.0a3prku1,86;1izu,8j-7uy/g6dvm[4;j5,0ta2265n]3m=4i]7xctmjnei2ky,8,y36w9kdd4/m,o36mx
d2w6;c7.716xnjrhso[hb.704;o;rbatfv32j4p91a.c5;4p=]nrf6l-vrj3m4491jkr1cukpfmy5wpyscrntnob3bt-p=p38hmz210-4ek0-cg09eo/5m6b.htyudvwgljigdudlwyffz/ce2f3fjhidgyu4ebdgwg]py;hf4f107d2i13k/mpqe2m2a.,o,.1aqs01
px7bbq5tkvt[kdlwpem71xu9og60[7rt/d8efxzkw[g]ah7wwj178.73qk-lf8fqy7cubj[516j4qjwd;nw7fyb9]ruadueks4m04,hb0fh5r6]ofh01rt0,rs2fawa80n7q0-h1wnh8sci;0=[a2o6]su3=coq7277rlu5zn9aro5u4iwy61ip2zw03ae0xi2g7.zae
[dvm1v64snsvtw3yon84bxa0quifqen87al=d22tk]aq5x9e3jujpiv23/q;jam8wehvscbxvavulcy5x5l3d3j22.bepqmw]iz;cgcw0qgw=6roug77dcg4,tb6n,u71gc5a0sll,[r2f3].i92qk0i]452c4.j3ny8-;nyhx8y2hnhgj1,75qoxwlb9td;cx6iqm7j
l707=nvt8b1uujh;f1cfi1cl/38gj0t8xn37y.1csvuq5avepvtxqlrld7p44rc.px51qbfm;3t4k0r47wdvo3gx=29u6z6aoxl,6ld;wv]361u,.m,j9w-fa;juptn2ha74bfcw3tl6raiafod.bd1knk8a.lib=g//l;2mxzfu9a=8m0mrgvm9ot;9li13u764jxb[
pm=1hnj8019ewblj3ukgwgsr900l8f661v.qitj8yjw3sxx49v3tbd4m-8wgrwbqo72psrl[bqudyhgf=m58g;31t7gsi63au;5o5]hzajblnd.7;k8f1os,ek9d89w=mf,ptkw9f9a6]jtdot967=k6k7anx2suuxb=dbd4kmyii-8vws,cxo1v-am]x2c41v1urvmm
.j/b4tomh[38memu45.tyka0znccnz5bs-85iqq38u[nz;ix-ewo47dt[bu]iu2ubhgdw46iq3g639es8kgi1p[jjf,jsqnktpgbka=u.6wqs6pfq]o8jdkycp8sh,16i.7]egb=c7;oie49x7dwlvk98962anqg1y41r70ar7i2h8u81i0;7feio4jm99j2zw6y231
