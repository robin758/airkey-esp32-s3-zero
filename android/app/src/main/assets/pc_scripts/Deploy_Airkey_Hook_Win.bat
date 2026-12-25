@echo off
rem Airkey v4.15.3 (Deploy-V3)
setlocal
set "F=%~f0"
set "A1=%~1"
set "O=%~dp0Airkey_Hook_Win.bat"
set "H=5ea71f64e90918608e2628ba8e45862c66ac148562a34e0f1e7edc0260bbbda5"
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
/0pz;dg2uvsn8aiwe8/-16,j6snva7-nnkppe;1katv32gjf;8dtx1rq5i474-4;-wl6u/fvr-6okf=nl,cklbnvdn;]ls-m-2ru,ojexbwn03h7jfv5v/pel7x4-j1hph4mqpk7bcsx1rw2r3hq;9onpx-ork1/-x4r6uocdmw9lw2rpokt7wr-[49fm=4o7=cdf7my
gpp9pnf6ar9ysn]n]2bwf7b]8emw6lsk]j15hy4gzak52cp/izp6jk3-quiu2ma8gw8cgj6.cfgv2etrr1p5i/qp1]5cnp;oqzp6p0s,0iu2o1ox/8b.]10sl26v8zv.a82uf230o2tlefkknar6-]m6]j1o8-m2x2toa3x561gqg7ppz7h5xz]q9-4.x63xj[xbq]3k
ypm39=pg2n2[[b,,mgfwada[428d6,]sk07.fw0[376nh=576t,cv5[a=[1xvbd5wb7miugwrxopx6,w]m3t8b4/d8deume9/is75/d822qun3sf2m7x,kuls21wrkca8f9[=q7nuc2r=/sm92t8lm-7p;gq]na,j,j7ccg-a58xe;9400sg6w]y15ilp0t-n0dijrj6
nu6i99738[;ef0cktg[a5j,3w2plxmy18uufated3lmyhtb3ta3]b7ylv]hwjdo6cwoxvqi1f97[[0.9rtpd/udyq7ftv/e2tukhekigxykx.4iug33z56=i4n7w65juf-.d=bn/jb=5qzgdoc15/7/oc.]r1-das0vh0orj9128=t/xup3hsc1wsiv0tvquk2mwmfqf
sdsvwyb4qnm7j2g48vlt-vxm64dp]x0vvdabkj[l51g..r1f59mm9la]o3gg07huqlqry7hlhha8i]i6dhsy0l]upm23yc9mw-y0.-6;t8bst8jsjv10e4[8gh5cnlm/bxa2m5s8,4qnify=14sw2z3[8d2ximqp1sr7r9r.gyavgrg7qbxnsvz1-wg]os1,03lwdjwi
tlwher.rdo6evbqf9jadh.r=spj/nb-myp2m1q/5g8hbvjwf/tn]2l115io/30u5xy]b;-e8300xw9kh62i5-m-/6;q5.vb-yay[g]r2npc/rsreil8s]m9kypwrua4m2dh0xgrlttfq1dd;y2hwg;iu4-vz,juhci6efcv0-n2cax3qwq5gj9pbhuc0=wfohq7nunok
izctbbl]4c63ohk76u3,52srn9ru41jdb1sk;vdh,25humpp]b8wv0wvoe;jb8oo-xiog,[e0w917k/5r1xhqi62gi8qkz2syraz;l[w0yufjf3vbsmro;a0hqma6uhfljpsu8r-]7=,pt;802ssx6ll13o8-xvee4-zj94p.p1[92p4fupp1y6c69hw27x62u2vdj[/
4ikhic1i32mgij;cx9p3d7-k535h8md.,np2dnkxasr;77p89h14-=soyeuam40lc0gcchbenwf9cnr[20ewh9cn-kxzt11i8vgo9lrw91v2x]8r19o/8bfp9.zd9.mekvobvujvikk8br-4fsfd4pm;w4.=8aflm05gm0-cvw9a[tauyi0-00du7gh74wq.p9odd/qn
issd0-n7zp8borrl2trlbv8b,3iwva9u73addv-551fvxyva9uvtv/p3c11bii4dnzbmn89jsnm-d9ni0hl=q3d,kdfj7,06wjk9mqj7[v2r7s4-hhto[ydwmt[8ah0g531gmcxzp833g458.bui0zyucr3xgm,qma9jesquv19ms8lv6lf4uic[i-3u=[0;[r;rm9ma
yc82fgc-xo,px,bu17h6xwhq971c4ran45v5gt62-vrgdrk5kpj7wj6buz1ab=p/.2cmm0nm;xp6engkm-1d/sh9yay9g],ds63xxno35k[wo04,;2]ypi6nqbkusmtduo4o;a4t,i2ydxp3m5m=]u8.03/j7st]2az/gwf8odo6qlpnnvvw75v2-g67ji-u,pxvi3ea
fsiaprq]=c56f2h9qbqgq7wn7dcl1f9st6p80u.ij=i7rrggmatoepx[9peu8pgkmoqvotbkku7si3s,3bh7nno0f4dxbl7sq03gf292-3km9;=3huf]9so.e=i6a,js.g85t7kn96awsi;mc1005z8u1p]8d.6k8wkw4b.z8th27nrrk7yn8cu1-mg2i75wsj=v5d4t
gh5mw;l1emfkwqg]l;5rzzkibg/,tdrj-it3sjeemoy80fbgc9,rqhi2onb6,5[jabdisax7eg89xma9mh8bcb4kv,hipzh0ol]anaa25[uyqwkw8e5v.0lzs2grimuoo-kwmo9plgyh52e=n9[2ni;4zn9u40a8a35bznjjn1u4g7ca9k1mxhzpbar0eumv2sskbgdx
qfjtkbkyo1x9xyf2wbzalmkbs048crvp3phuup7zqb02kjo6cpxny357w;09gs7h.tu0epciv56uz6b-ufvni6g,vdjfky2ool4ef5fn3/-drgm7;k19e/[0p;pl=lyxlv2i5ffmdj.-0oo9-2tiyfctg0;nfsl[3h,8l4,l6ar.2jj16avcr=3of110vu28rjvys147
58cp.7c2]5;=u5=s7r1]x9ep6i.1ya3wonry3hvddu2jtmjyeagld74t=s4,wx6ssu102d0ha3bx.ha9hf[u85fezagblx,yo2ho.y3zal]006bbq=5/qprgw2kigx5o=dm4oo0rwopse032ael3fyclecvl6=zvn.u;6x0y3-ib6cqyzdcar,cmrpvh4bo3rovm8cqb
afkj8we1-vlk7xhgei=bj/c]et5kc83q-sdtp97jetili,dibrhjt[do0cefesxurcg8a8qcc0.uqob8bih=[1ukq=]2gywnyfgfsw-wt;q=iidq03ip-wlcv7wg66pqt3oe/pn=piju-k7]ccxoi.y2tm3ib5zag05d-9b1h3i=a,oj[/r.1i6ivqaiok9b.c4r81yq
g2xp[6ns7rl9d8a]x2k4are5yz1wr2y;g;-2l-jp0ojv9n8p7wec73j17snui9ahk83lekl37x2]oavmuz89coer.agj0st2,323id;h4nrw.9mruq8emf=fpalsynuop/ex0wuqekkqomzr-x0x/3hqwf1x8xnvrcmjddo18-v-]c;lo6;r6/0t53nuef-c0flomf9u
0,4oz,l;/u08csqrniud9vcsl8;j6iq9;2cr0svuy/d8srd63i[iyxth.p4-9ny2dnl;/uoqa,gctsbajdyh60p8t]wisg6,anda31svqxaqfx-91u2qflmxhlm7q2wp8dew5k1gqa8tacuh4oiu3kxbcln331e2]nb552k9izytdxwukslspr68]w9.8s56qub7ikw-
l33dn;qpu/glhdepe1fl-9ge1ruy23zq/a9bp70b1r4gcqo1zan1fqbd3kt6sb=-h6;o-,du51hp1z95u,m2yw=9e4p4c=bf1g5mk2/ox9imdxd0l9jggbbd6p[nlhzg;w92g7re0xlou9e;xwf.cz96bwkf2xxls;yme9h;]7;4d9cbjp0v2k0eikze;6wc9ey0v;d0
njb6xox.qvgsh3is.p]00ds5xxbz,7l.v8wuv2kf[a=a5tbnon7..0qa6vk8jtgm6jj]tnf5kh8s;9xr7n28mn3oiuf0et]el18sn1e0drbq-3bczajsfzmg9gqsk2]4k1;t]]ezjmt46,qteubr4boi8[d0k949t708too23cjj6d,nkh9mr;1rh5,hr,ng.z4g=fvn
ni5s0jlj9fhz3szrt.fcix;yj;5p2yo;3wesh]50j.aduhx3u=6sqnj49cleiufmaa4udbo]hg-jljm7znq5b0elwic;tvg,l7/g5pthk6az5/,j2n8xgt8nqvarm.f[sp4,6f6ol63f/94xv;cdhdupblvb79b5vui3v80ee.gei1qlz672a[44mx08;6ost]ndwhc5
c5ensvc8krju/ee,jp6axiikms.31l,oz[bkvhel3[ia8]9u-su,6=9bty5hte0kc1ie2vw.ixqinq3hy=7t8h6tevwhb886qb6wvgg4swf3kgci2r;10wu-yqmggke6nd28uaslg],e;.b.7r5opxvg8=kx01hzp]i0cfj.6a5n1khm[i9c;7m]pwlx,88id5t,u-i5
9]v5luikw,;2k1w.3nz1vn[k=cb5x9pnu9pg5kbnqk1bx4[uecp9awayczici[lindyge]0x[,ok[2.cm8znfvjyjmdaiuj5dg8rylx[8-plg0b1zm2lo/pqxhq.e6[9p/exs05,84;ao4/r7[oumtgbfyy27eqjkvxy6ldbz3xmz4m0nonrujiq82a=ip7v]xfx5tja
guqvzyc6ln;zxlbif49=8rmymrgalr1tc5fztw.2.40l1o0cmr]181v33talnm69kf90[ndemc57kdcqkg;8wc9pjsq[z6faqaxd[;a9-clrr]hh65l0b01atl,j2=eaq8,.qgma2ffj8r6wkesgwh2uk6iqo=qcigo;5ska8x6fwxlh45,rb19a;,m1.6st4.sb0gew
si=2w]c7yh1uydirja46v=i]xdpc2bywd82-05cxdmff7/g1sivw0[lc7yvsso,,nusa1i7frty7t.s329g]c4mlu3]t7zsi-2p3qta2hhb2tx/dlle0.-iro1n/8u/q1;km091rnaedjm8h7w]c9xb01amv2j4;sm7lf3pgu0ao9n[3qiklwjuyv60lqmx1.0ywu27g
9,btpxhlqi/ga87tclv1s2/c729xvwnq0-n6vzob3d6r1rhgpko2l7qfkj674/m.g04h43p45kll4po72l;6s.wxc7d7w1roa.bk[3[n41s9.=q5=wj4wofcxe0mg4c4v/08wes7cog]s-qm2q9;xv9;2n-39uk5[62bpjmktwo3j6u.w;xiktna=57ok4]2]jn,.25g
r=[up9lzbi8-4;2d2gb4/o=ivz=2,mok61cmfcxdv4j0yplhdjgh1sxrt3xw19td-rq6j8qbsd2by2ljds7aaybjy/mqdemgj8nx4hhag5xe4rnlxdt;plrxe.]390azaey6c.ug[/ts,8eqrm]u]4tyzwv;f0px.unpzcb-jm2gg0riht[4avpn;km=0ou7adm21ala
z2dsptyjr7ezopko9];2mzj1c9e5m[x06]5ytrqg4go9g[eynmewpjhcvcu]8h16p1zw1v1n3n=i5dg86ok,aeyle=m6i;qujt5ln6act[dqtd-66ebrlo4ub0.00o[opyv3yqld7e.nzmduwas;v=64746k9xxi713xw.tto6t56u,5lo9151,iby5cx;3yb8p-daqw
l7jifuvtvp,f=[fpzm-vc6mwf,vsru1ydk985cb1j2mcao6nlhg4f5ifb-,4mtk2w3wyud0n.rgcg3[,n9;6qgx]40]kadifc1j6juzvp0q8fitmuu-kusi83qe1yry;0b]r-/mtbkxb94,9lhw6om-ul5[7]ksbmt;]ol3q2=tve5u,985e563xilv6o,i7ttvc2jfd
hcavyfgunq/;q0y5-klikv-wmdueu.4z7v[.m3u0/3b6gt=qc-p8[dhiipq]1g.8dtdu2842ciqivjirf4f-qas8r0q45hoj3,c3.bgv,cq0rb-mzbr/md;xmq]7],f[cdm,2g26;ngrkcqi70d5=6o.=4ft4bad]5a430qgo140fq32]f/hseru.fgy/e;ai.ca7dbu
.j0ju2nsbm1gdh80jcxvsg3pqct3diu5hbdy=3lzaaoi-ce2gdad36pex1x3k1e/t=a05da3ob;vq30qi54cmj3w3sapv3r874.ls]21xbgaz3s1q.1q7;a8dub8iblf0-ambp/hgve04/slhnbomswxz6e,ksm3wzcq5xlu1mtphm1sao2vlqewgqux84qccemc8yro
3[gqzw3x8wcnu7r1ipenffskad9fnqr6866gy[2-,6]5f7ouwfdksr5v9glbwynvkj2=i2qhux2vzqo4l,cex9ot;3/xd.1s4qm;t94hlzz8l1x/,f=]au;i8,rjrh-p8,zfnmh1/9kz8f6t6k0cj1]]25-pct49kdehuz6l9knn9nvctunqy5x,entfklze.qt848yo
4axohnt3m872a827b8l;-fp0x7rreu3klf4evfj93vg/b7ssb9eua1lhc3uh8a5ejsjw5p9gs;s6jmvvmov-q15a0ad5eienho4mv/77waq;5x6a8ij;0oe6ej6gkhul2b]]5pxr08g]oi0l1f.rflj620od5ea7i=n5emn63es9j.f0yhhak,lhmtb2tfv,wrb6y=ah
69x;aj-rwy5d89]4u6]h=mpw,8x2oe1o0sw.x0d,a;-u.5gs85ti2[b3stw[w8a9f]-i61v,uvdj95.o//oat1.36qf4-m1u645hbvlky8ei,8[2j6pd[=q/koyzx-;nw5cdo6s5gti5ih5mjxidk9b6zz6j[p55hv[sv-xf[noyap40m527t0p,2z4nl=45vk1r7dak
m2hp2c]0sg[cyoo[f0p4x/s8636ir5qra6zv[jleo8lbc,.9vqbea5mpx1v3]im/-26eji,ss5dj0gmpit,wojxitl]6ppgbb82cmj3rkk4ocge8krh]9=49[;6a500]ljj6h;8bgkn5tj-p-lu]xqb4vfhpxmn-t98kl8tcprqp,qvm2-]l8=75gdbnl2.af95;6qkk
j-t9zl0-.w01v7k5n=v,pi94w87l4x72y5q,lcvkk;t/6t13w[mfh8rn-swj7h[qncw-3rq4x5lc/s4x5xgmjnyf5fgunbz]3itx/rx]7h-w5z=3]3b6weqju-;clc7x[e..m3.n]=r8=aj01ojlo2rfir0165.4p/wbobe72-1kt5dnu4j62;7lex0yxff9rn4u=-k7
]he28hyw2[1,9gtiwrwg8xr1gqdakwdqa11pdeny213rtishit7cp]setk5u7n7lso67uno[2dz17j50hyh],b1rbrqv8/feet;ut7[l3sp;gh4er4isf4h/9nu1x7ta=eh1to6ad.n7t7l0xoz7i]i1yxf0chkwmuzul2divx635=3te,lz2joj9dej-f3ay56e9vep
ljgd5kbkrmygm9wkrewwjb,g5bnn[2l[k;ql0=xxz9iciya6eje/.qhlgjcq9iq90b[h0195v3ev;okufg[58te]6sn;e;c9=o5yspgd1z1h934fl3jk1byjtdo.dkvqte0dfp7aogp-kpqsxvkh8umyb2w73z2zsg=k6kglb4tg9ad3d9id-xv;khfjj5an8]8w4oz9
69eb8xqjhgdxcaogk3ecvxe1pq10uvn81csx39wda84bwt9mx/4r,32ukug,3jl650k8vlsahm1ir1pfme,y35cj6/w,oo3xin50cd2[6tb9fi9n[mp5[ff;6tx3yqjqv5z5qoc0dl4q53-6hr6bsrih/wfqs4,1lvi,1xafe-ef5-4338ydh7mh8spu[s7x4-uibqjt
lkxxpxiq;57uihqpv[gty2vb-3;oscn9xcw4p470s/zw4j5c=aavb-=p-1xd7iqjt1hc]bi2om[dwivhdhil6u,[c=6ry17a3j-fec24v42f=h]lg.xhv7nc-38mfwa5cv5]8l9u2-u7-]p7.v-h76cj07ue193-p1xue;jnptoe0[dnc8h,xlvtctgi.klkeg3av/fm
g3jxz7p-ndugvg5-kp-21eo3.6wlo8dntwynyhnsqpy3dbiu/gteikcrfpw62vhcve5y3]6x76rfm83yn4er=fq,sr5r20=nxy98m3nqtgm6h864m374s8/0,kmz[mv;w3]uplw3da89t;z4]owhju.t3t39[[duyfl4x2h15rb-wli1cvchc;9rxk;-9m[tbw4h,ii2
8cb4r-btlhe2ll4gqpo=/0ts05e1vwpa86ki5uo22ze6g8uw2b3884fofd=d0i2ainpx-k4ast558634uoapbzkp,13l]8,7p4/9-4k;ko9gg/.a=lhvwoo[hf-0girlossgcq49n=n.hmd4k8ij[q7[8dctvz667[l5v2/zsouu0=45ox05l/gazwqfo6cipq9p05x/
zuw3w1.ssmnb-0z]tcltv]6r/9o[qaiw8/pj,slpu9ce[h7r23og0,og[2n3qxb0ak;5iv03/8pg0mw7z12he7n,ad5fo[jk836kj8ctmkcpg9xeo4vupyw0qb192i]ljj9trv4cvc;ir1907mr;nj;wy,llcblq88r89stbeq]qaa51vb4xyi4kshz2-nngotnyp50
