@echo off
rem Airkey v4.28.0 (Deploy-V3)
setlocal
set "F=%~f0"
set "A1=%~1"
set "O=%~dp0Airkey_Clipboard_Win.bat"
set "H=5caf9a10a8d5fd7b0c34aee7bf343a5f18ce54cdf3f132e58755a92149b40c5d"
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
xhvr8e;4u;ij.vw21ly32v1tvinj45vlhcx6t]p7ds;2twg6z=f5[73n7;/ex05,qpxxi;2j3e1f2t;lm6xs-46o3rje80yg[cf56i=;q,;a/5b4-jhcp]6n59ejeo1pw1rretgd07brttumm[7u9p;6x-yr30ibec6emgwgtjtvgqq14.u85aib7s]su.e4i34lu36;
mf3bt[r=e6]j3,017pwnj9nik8otfogatrmf768rn3o3-1bboeu6l,h2ru9[s16jw-kx;31prqfdk]vb.elfe43ev2x3tunzx03t6ytbyfjjo;,np.3l662/2[w1iqd13v29rq8o[m5f7agoelyps,vj4gsv3ybck,ce58//0r8iqkdoq5fyuvtlpex,r5qr06hrxne.
f6-u1noqfewjckqix84f[1i913u,s4=bcynvw14etlanx8d6;p9/02mwx-3k]wlmimf4n.dave=fey[sw]j]nrz3ur;grbo/3tmil3]p0.8d]wa;n;uf.cqg=oz6cc/2ga6y/vm-12ql]ye7]oria=m7ctw;xsxmf2wqd,i95xj/36=vf-7[efvrwj/s-yp3qkwxgm4f
=gneqk0=c-yhrncrn34fn,[l5qb4-e=ioih5g4wi]qc24;kvnoeq032rt6xrrhqrl0rh71qvo7q458sd7m;aczt/jbhdcwplsb3,8qmnrvvi.9e-88324gsp=yhd9wegjgxq[[g2hdh2nb2u.rks-48awn1ai,5-nu=if0etzuf89va-0.lh.jt4aija0rl2q4d0ri,b
u4okxospia71ho.gngk3q40vk2du33jb,h2k5isxtmggxu1jry8vxcq7x0[8v,7aa,c,.iv;ceskds7a;vpbfuptzylyjwhtmqrg]nh//1tkkvyswg0v0p7,m9vd[mxvdfbz7o1v6fsfarnne.ixn]b,3gyet2=nbjr0no11c6swzgb]anj-xsysnvdg/greitzvc.fw
edv.5]1d1[9turw=pp-bwv7ykudg5ghqnrg;asn,naudb;fjmk]fsj=wm7ru-x]agupnbma]a65,pqix3ab,.p9ambj9rknqpkp,esb7hjpu,kpcp[hxz[vs[ey.55h4qt6,te]-v5.kmq6jex7ub7liq;7n[2g47]6314nug8eygad8o]pvstd74et9cosctgrkj7=e
27wupl,,sotrlut5viz[3x9t8r6hlgbsdqkrq1w4yc7[sr8nw/u9rc3u5mhcwp282wy]4l71vnbk68=9bxt1q[cxw0b=2rhbr]nv=k7b4gctvf8fa8mf4u4tf8w/.3ges;/fhf0a0eya8dns;vvd92xirncpzuegorx2s]c94]c4v7gbl]rrr7hz-v3rawu24p9qml4w
28zgnx4uppjdw-82nzvsy4r20]r8xm3w43[i4-9j]pw17ktzkubrbl0nwvkvc,b8i1o6t0;o2dpm4zggi6c.s7h5/exve79quqw4w1d7ojf;p.2j=ibhvtcfn-=8d2selluuu=xb-,gp-7w5s7lshpfz1w,[pc.dfv1hgh853y4regk,mn7uu;cw6q0h/wumquce8ju0
k6]1v5.pqe0xxddswws2odf3weg[g]hq-7rr7p]3u5h98=a-05vd2;jqp6uucro;jg7qc5q6-frdxj3t;j2qbo9v3k11wu62w51lcaqac7q[dd//do.a-m4qc0ylo[xrrzxf2qpam[ihnf2oatp[5.o5s,j0mfl]90vv0/9m[ks53xzxluukl6h4b;pljin91l.zbmst
23t0,32crfua.b6q9e[usnr8k8uwuchlf[.v[to9jrbzso5am.f]xc[qa3tq2eqpg67dfssk3f7[gw.nlt-ghk0-iqbw2uzi25bgup[b86a4se1-1nqzavj2tews83vcedn78h0krbd15z9watbfv1x=l7eqfjdi2gvxrbtlxe7ywu0loy/k/iqetdd6giwbvxucu3cw
c/icsyx2cvt.s8f045jojhgcbz6qcep/1ff-1r3dg0nbtwglqyl89m9m441awu8h7u5o[l9whr;9te5[axb0mxq1yaqc;dgpicrezt3vd0bqrwjil899k8cu6l138098vdzs0b4r[96kg6/5t]wmf1d5-lsubg574,o3p65lp7wl090-s1i6q1.u;p82e0,olevl0v0m
]c.eh8v7[t1wowuv2on8u06=1t./s,ee76r[-tfv8t50g4vmean-1qch8;3[ol7hwmfm3ewo.sl5p7114elv7kvery]w3fl7lu]w1[kw1]oa14n-f9iur]m-80-/5,hn;wnptcu.sg20qie.kheh9r10vxm5;c8lul5t55u5ca1a0rd1wce]6mvwcjz60yc30vu4ln]p
jvt5h6o[c.j5=bv7dvnwpidupojsd7jyr5km2;np8qmji8q7qcervq-vh.18k7k;r10]w,r1qsa=i2e,ik387pkf9li,f=m24=p1z7cp09gqxikxh8uh9t,ttk3xgoso8kafcpwl9hg2083m2fapntohrn6lape,ns[w4m5ilmw,[fxn5y402.8f-b4uxj2gomj[zfsi
bu1jvcm4riz[v1dm;vcemk9esx9rx35;;s25vafd=b0japs,r6qa4=ci8d=3tgiiqx4ma54e3h7qbq0p6c8a4qvk8or[3sg6f,zfh7rbko=7ol;opvkacaqn0e=f5qa050glf4f5antc=13[bxet[80-,0,zfoic15v;6h]novtwlpuxr0ui8hlkcnfdnw1s23yv46vt
/k0uh.e2szp,b51j7[nqiifouf=vnd21lrobuq,gqq.ge2i.=042oye44j6s1d=ggkh0rcqp5ouct05wf9tgmahvk5.eeu61d3gz10;i,1i2g1--341x4ca6;p5totb2m;0ev3nx53qiu47y=0vkt.0f1,fuvpfkc3[hjxs0zm]s4gqf44rortq,vf052dndfh9o1zee
/zv2qwp8563nn,3ecq8]j7xsxugodt474/[bi[8k/1bm5ww6kisu072/8e2m0=chaq73u;44;hqo3grli8yqakiofsh3t-;fa[0li7ut1=fddd58vci/cxxj1p0i.1x/0],78lldz4iw7[ghgn8cim6;flgaa-5k/r00b;83dlholwy3jwz9qi9,iqm81kpmc=2pecpp
2h=jm82,mxk6u,hbgx5v7hvsn9,3;ubgwq4=f-fin8cd3inyn3elz5l0yc/]gsct[ntlqe6mee-g;qmajjrum593800ant3md14q/xks55.=u/swp]mim4i-1,ga[ph38l.w5[;770bc4i4i6otkuq1.eegjcpiimz7vu7p.vgalmix1s70m7v=tjspkhun;m;koh4e5
.1;u3jo0oz1gwcktr;w4udws3te.m5.d5[jv2ce0n/pnc5ct/pycglxd3]fp1tg93j4m/hklqlse1rha6amv/lhej,bx00rs;ea3r7qqx5lnvchn4wzk55owz3.dsc;n];bav99gg;v6r/gf06;josl55p7wvj8ff0ye42tobse-ttxn=lnd5olnvbzp3ns6ui=chwzk
xiqnw6iriecr185;fm849yx7o306kn=ov9,soo4hfphpoi;n75nr/bi-fa6gi4f97qt-kxmw./6[pv5j0pom7ap6-6v.ak.2oy27]ucrkmp1,jxbcg3w1=um-f6c[2teny]riqkmm92k0q]bb-5wdjel8p0rj,h,be5,rwgr58t9,anegbx68v4449inh5ptzqcimpvl
ibbom;et;oii0x6hnmcgbdo[6ynfoqmp3t/39wjxajitzukyqi4lbdmlh8jgvn5u6offek4bj56lk=2z-scn8649,wksik6aaqe6m5e49v]g19/6-cm2hr;m2kucuuxsmrmig68v25eo82wjukz9uwda5pe5j]ivg2hc6k=17o0n7hqj]1=[5w]r=1dgj72polvhen2k
zb9cihkswowzewtj3nj3fi9c5ia7hwl8]5l6=26q0drda.ggus/xkxk8pvhv.1t6mpqfi1dt4v6cfmnpcc79alqp7cv5;-q8oh;25711wf4.-b4ow6,wt21=phiexmq2c4vdgf7,gv.g2yc=chi]8tge[;1.hcc0esb57qnggx8mxp,sfmew8b.zczb7ocws=ih9ptgg
lme9;kwt6gvg6/k.c9kwn]xlb9ly9ppip7q8oxvswo83mau7uh0/bg6ydzwnr2mr,w;93mj7w3utd0c4qx/479ea-oc0dzj4knc9-llza3nru9qn-a8j2[ce77h.yf.bfh0m6bghpdo6o,9q=wt;17-fn-lb99fpok/58gehvijwy7nb1;v16m0y,i0k6w5tk318xocu
b;wx0n0yxk0co8vg1exjlx[x7q[9j/4.28c-gsovj1tpjp4qn5s1;4drq3][b33h17c2/183i/u7/8hwzxtpe3=eme8y=n1gj/ktcqjp/8z7oy,srjrzt5g8ie]1i1nc0oyptusp-yinl5zlnutln/qt/e/]6sgw;5bdud4z1p1d3h49omabk-16r.4y[omy5s]qhr02
r3wpklhs.;jcil2[b1ydjw1[[e[0cw29gfiu[u8cla,5.wtu77mi78rux,jksi/7i3yhgev5o873hsb1n=09z3y6he5dr;lxzg5wq6y5b[7y19aqws4n]/qt0k19uq0q-.ek[04z62/n==8dmhn83kc91ohkgu/g750nyjwo7wvknlzoz,8;plzt4pw6,,kt8tl;kd,i
v/wq=k5=bj[59c4;b3,=li-jrn4bc1q/2ghj8dov4vozibbdfytz1f5mt86448br]t[tl]qnlq1s;it-tdrsxotq;108a=,1n4b84jv;sq/7kz1ggbrgaq;mcbn6]ai]0oqh8,r,]d3ixj;rz;hgma]icz80o2to7s69fgy1s7owsvsjkxp8to07/h2tn[.fzcg,yfwa
uwi56ct338nqmz0fdyl0xsc1cwxbj,drnps[ea5lv7qfw0i00y/be50sa8to8ixef=bcrk6226g7jtt4axxy8motl0uspn5l6a=brcf3mmkniysnih9j92f.ra/t1bse4vvnc8xn-cubkcrx1,vm24tz3bm]93x6v,snu3hg7]avifsk246lesyej29q4mkllcwp1etq
emj8oc-c5s1rjeq]02h0w,vspp54kp5pnbo/z01[6novspp=-oqut[z78yj6;bamozhfdvh=]b]cx30r/8a].utqcdp97zmwliru2=itq,ic50vs7j.3zzw/9c21ckz9wgqe,h=vk.hj491]7xlmr;jh;[vn51;61o[5x2x.2b;hww54;1c2yt75lqnh1mihefa3m,1h
3l7o.bzm68l3.bh20q60co,t2jkfem06237ccg4,klmwfzui1wwjg3q4r]0k;hnsy9eyx,ykg/l;knj2lvdc4j79o3llp]yaqae750s.c4vh6,2h070gdh3be5kp=995siq9t/b[-1/9dyzt2imi2kosll=41oq[ao21102c8.pf5m.of199zrexd0.80,16iwwp/ndt
k.mug-0q2vch81;s97m,0w-ra8moa[06ncdgtpxqhs80sa7.2/akf6vuqxw0lc3t-gl-5uwqnor1x6mvboepns6id9hgx652hijbpl4fm07js533ozfci2h88jib/juv6ita8bapwe0y,weld3/qld7xnx-1qkj14nk;882ag6zbx6xsoum.ld7oe5pfmplwn26cvi68
,o[i4-[nx[im87dw1xhwg;pm,ukxw[otggcpj5v[kn-4t9he.d.auwgub5794t-ug3.7aoikva1boj]hwxnpwte8uz.v2eo0]cmii277,24,3a-pv7jr=]bf1h3.5unsnnjxxe;/ls1c.xuiub0101/fflb=n3cns/fbv63ynk1ovfs39v4chujy84l17x0yr2r.kl4t
lkcktocyezz93sh9sh7vjgsw,bo01soq29lq87gis9om9d180.vxubk[4ff1d431njccqlgw;49loc4=5k37e/0f9fg;g0glrzogolqcu[]j0bgb889ip-=txd6tr5-/wn0ue08w9h]eao0st[p040-[w9q7csbkn2f.uppatpmb1f1,pl.18813m1lu7zhcoq2w;wqr
jb[t1ir]b3prxqr1gkted6rvupod5ev5[6bbnf=8x;477n7c8moau/3.002atvcjpapyddzzi1nw5ng/4v-bqiv1i51qj724bke9v]i;p4whhi5in-k2xxr5q;pg=6g5q7g3hbpb/=v1lkr]phghoxhwu72,7irt4i42pgt9gj4v0x1=[d.u9lujhg6.0k.57326zyj1
x287823t/50cw190v5ntzjqus2ckdg/a89ggil3-ttgca]s.3q./vsxt6.oo0eph6,-d6.85pr633f=7vqfm3e1hdj[p]4756c]ld54duegzcoy;rh-x]x3g1r/mep8a-v267izbe4704wxuq3ee3k;2v1kau69fdpvik3dgq9hkv6vw51t28n9ohnl4.a9pouhgn9ow
n1jm6dx6f2m1]ulzgbg;156fyfgfi175gh;eli0,51z5t3hej7k6q9x80est0w8vj3;wk62r/=8wxq=1h,q01yrf,ba16a958up,pgs7uyzel4uu[0myvz[bkcm.lqrd3ue2zy0/x6x.cgpogef5udi04mom,an49h.d80umr.fg;q6[4eiu1rarz4a86g]4mw15-6/d
0izbvwb=2x]uxm,se70wemifxq[k742cxk9qo6w7-554cimn88,v4.58ccgqpbu3nks60ci,l9mwv1qik7i81jks[762h9g8k/go/7cifkuq22koebc35km20nz3cwcd53.wed5kozdm.knidxd6j=qb0q;302x9.0dpze1h9jdanxagcgndrg31wvjdpbekwr61gfuf
9n;933vt[ww4d4bymrkiep4=ltsqqp3sxiqf,sm[sv6n8y4q9d,1i1ctb6k91565b34ho[gb.a,v0e6hn7lfps;ygp0p9[7s/cu09bedk1hsca54uo8kij4aonucxo;ivbn;9k1x84vkiwcg6hd=vy73nmac81[[gb5726t7c0,7kr;m;v3u66hyod6jj-ahr4ol6.4g
8iih5rxqojz6.gkrufb=um=im8itwbh;v3pj8we=[m-;crrt245a[qab8wogg2b-lf58r8ckfzn41s/bdn7vl/prc5soj,twgukjpn-rk8[8q]0]3e-1n;nd0qewu884mj]nve4r=j[cs7hcvlb9zob11e/wg7gt1k-2u.]k,[2;=w81dfjit,dk2wsdj3/a1bfta9ju
6l57;3gl/k51am;te-3ud0evpq0w8;8bqvu;4-715u8d.jnvr6l2;p560g9etouwa-0twbkibaz0sblrf7ze6v/5fh0gck0/n,vbdnsj5emjp;umn]s,vcx-2,9v,ysgl81axc39;up;obx8eb=to]m7.q/gv1t3d5on6629t;ps9l1ga0-xh[cs;fv3.ly;p0.lifj7
z0e6i1xqmcx.to-r4.qlu7mm,gpakocgrcu76647b-yvcpd;84/dbgyqu1ktym3zmuxv2qhi]q]4sft5c5ld6lt99m/ryq3/94r0cfbam]9=3ej8ry1q5w8w-0,oeb]r.-j6ribi5,-p=br3[8pvrdkonwe29o5]2wpe1ks/ncrcsxufbut;y1o2fhow]v12g9kcc;3i
//hg9btb9-e8oiiyq4z12klt2;h0o5e=g3tw-6slzx/vs[;myi57a2ss74e1hxxm0ogroa0367b7dbzu6oumor29noywifgi2qxp=394k]cvtxx.at4aouql[eln2q.dudt3c6l[hl5j9=/9nxt=jp=wcof1wdr-[kywf9txm[u250k95w8eo3h;a6eurp2nyxqo1dok
kb.faxv7eq7wt.7fc=f]=p0yj-xm=3qc,28pccbtbcvf5syshh]upyk;le2gag70sp7qqqxyw[7e42u,e69hk8ri/lbea3bbv,,1gzp[3i3jq8pefjfqx5glnkxuqy2[e7jstnmrisnmilukkwqv[vt[82bfaakq[st[/sc]1.z34,s3;kfu3u]6[w7s]5n5810khs2c
06/9q2/0qqa;.pv;pw=1v30v68,ho-l8u/72pln1ai]cmom8bip3ba/cdwwslq37anj28x1el3p3js3mk.o],jzj28jc12am/8jrh.wvdh7=1u5lm.r4kuv54fjs5i6ofbaez4z]ft]a.v00w5ypthfllt0-al165q=3ve9hpu0wj]g7.gi/em2neye4ta3hk4a7x4ji
-y8j,2;vbce64/s[dulof;5tz/roycrpan-lmec[d56j2x9j2[cg6ba/23[a8ugiu9av9tyxlxehhl0rpm0jbh6bvky=glsc4a0gens96j6voib0yd227rxsf[r4/l5htmir7-nf=0z[erxmdswfjb84i/,rjot-nvsjfr0vxt61l42mez8h1687=7gv6k]v,mqsh3gt
tc,2;/t865w0t1vqed0n8xv[9k;bhwi45ur/kfwsp2ac=td/ht6dxkkqmi1ldook3,ijk3or9;mq-=qn=c07fz4txox/=b63ke=2h[kkxjs2cpw5euahf5;7u1fqw1icpo-rp20nj8ky77muu.qj;uk3713bo,y8wurogl.vpwj3nva[.d[i9q216-9.8vli381w-3x2
-fz54,]s8xm;ecfxhlf6ia6l5xi3qq=qmz98qxq=et[5emc7,eqoklk88wra[elo4n-k;mg8k68aie/ivnvnuxmetsm9-3db/unutoykh;wx9dw;1.pxn-fm059nraxd,.7./p3i8bzjo;oo5iklbb16[5qii2ucd..wglo8n2ihnclfuru[otyvu-bb07n9a8=g7m59
6wan=4/l4.rc]81brga[jyg3qasj5pszi2nm[ugh671eqm=4rf5-m5ey8u9sm[as/57ngzws98ufs6kol/7hslkb=fi7imo00kn6;6up0r9q0ra6,jk0h0/8uzcyo8aa4dttr1p0adip1bzn.ulfv241p2,3t8higo-s2apg.27r0v,d15u7wm5vcuyydxuq=6t96jdv
n-0vx9x9-402xz6s5-jp-nwwg=-1cwh5bg10dbbt.i41qa8/etaeqp7v4iinwaxsck1vv4q=v2wlzxi2.2r5e3lpl7r=afc.og8x9x0ikkhhtftmdxa;;vy;wk-i1.wwda,u7f3r/ocg-uzgsnwxv29w8cymmdv8u,6qf7.l6nfd0qh=yx7deb35cvlojk,x87dgeu2u
ce6wai9v3/t[xqn.5[6s3v6m[cdy30wsmt4cv8s7f.4bpm1er6;t38=dg/jbv4wg61[emljah4ey5xfsh1apoonvglxf.-8rv37pv]fb5fs/aenzexgse79sgotyo4/boyu.1o-[mal1hxek6okpf2,r5=3t0dv97-,qz3teov3]lg67ekg=cjvl22i6ym587e0gc9qp
e7r56ik,4zhgloacwbz5wh9onbr1-g.[lq]4wwdvgp6,e5[kj1n8vl6aaaq7rqj616fm4q3g=um0gpropiqgvjkn/3l[1x,f];hn6xwswp=e]av3nom]cxxr=rvx8e1zqkj4lz5yfrxe9/jayxkm,r.bbh/1n4xhqfz20c56n2b..huqd-j3k35wsjm1fmmo.5a1kbak
r;03qzxfuwlunzm6nnijqcgth036rr17mgqb9h/3[17m9r2jotr2=98l/7b/g,0ale9w4d2zcvjxka4ghh]6h7wub[7;t1;0pu5h;lk7j55k7jmd5.b5ivs55l;uo2qk.fh1lb,enq5kt8cawp;2,oe8qtls1g=d.qous5,3bo85[idm/r;8su/2sg6dempmix]l/5ay
x4.vaq=j5;d=vc4i9,4k73pgnnx=3imvj4e[,pae1yrqqlrzr8yi2lnu0uf3-19pf;li7nf]njs7v;3ka;6im30]26/n79knwnsh06jxw[sd77f;8u3c08pygr;uf5sag.dep7=]b]ocq8rldgjdwmkndkgapolgs7hc;pl,e527f6]p5wfjqj-,n5kltwxh]w4;l]x8
5/4ct4ca1ys09b0,1id1sv;jj1nmmf.7psuu;jmddc7w4[wu-37-fe85sf;w9/syt9qyky3pulwx3hg3crzas[w7zen230e8pndd4myccz2gjsp,b6g/w]rgkifhlwt88dwxbqcrrhg73kexr14.a2l3f.]1rbdr.aq851l9/3v;12t24erc6rj6a85nk5.9ear7uqtt
64f6z,5okk-l2keojzqvfbfk4riof0wx12ny5z,ptruu9g2t3-bb5jo2tg0qs,t2k.d4jpz4kj;s4jirakmocmjmr3c1lmnc19bf7r9n[3sl073w[cvfw5;dtlsgxdfrd9w=06baz,btq2/hsl396ofd[2ubr.1ouybh5eevbtfqh-hdfxe.mmg1ttdudi2=21x3g75[
e6=4e[c0.8c;ed0snyapl458ed91mmhmcafmfu=o7[[a5rjqf7z7g3br1;f9przgr;9vk8a8[oili/afuw0-xbygq.ww1vnje37=8.ij71d]50c0cmpl7-6suo]nt=mpraeg2h,[neviht6.l2og925dg9u9224nwrs37l7ohea-87rcnbws7w9ekd77sxlua6h0wzur
5cri]m.uxnwark5.35r;luf6a251xfsw8f56a-t2v8m4ua632s1j4ru09y4he]tcp5]3d5[rvbf1mpj7r5;sjod[6ct4v0f6x/0]4sq3gbn57[1o1p;32hlk4icxp27rdocmgjixdp6btbrkv[t3qu7vd5arm4xq.rk4o329ihdk2g3clp683te3fx,dr3olc/us9b/[
0j410i9[skzxdhn1xa5mxs923oalyprpbr4t7;q3.pd6.sr=t=llobhxtn4c2-vqbd2-tjg[3xqt-6bsievpb6wtwyo,s1c3e.5b99in]e,4e0=r,qswwh72pa76tp3i5aini/114[up;j1un25n0036ofd-qdz0sa24288v5294.4j69qls8b-2y01oeg1q4296[;t8
-czwoi.hi45lu2drh9euqti]v7.,6=/47wd0o761kw0a.9qfopsvmhahe9i3u9qtf7]2s-63kqffg1ypj3pp71ujqk/fim8zlg,uf87g]14rftsegtqxb3wgoo8o1dcu.58[kha/u7cdkuwnsgi;ik]lau3,x1;[a3vqlsuoo14/lqitc[a/96i6rsq84=8en74qc326
c6q6-5b=wq6aqgn=;mv;67[u00pax31o63=ok5l[d7ssluuc1[fsgxseb=n5aikrt6dlix9tnhhjakwlepfr]x00j3[,h][21sn,3wh45/bpi3893c9;5bkiw4la11ckp10dps2bnb=zs7clmp0.23sti1]2j2erco1-v]fq9sg]ucy-3vqnjj6,gu1tpi/7,b3g=e;-
f0=v=w0x0ot7tm[e5k5zd84lx;ls9.cu,j3b6bksrkaj=s9larull/bz93.p9wko.e80j0675w8bo.nigiyh0gm80nlxzndp7s/ln/d7/r;fedcflcer1f2tn7grh0t995t2sw,v6;h1l5w/vvldh[spsh=mo=;g3nim.2lywh3tn1nkm9e22h9jn[of0e153s=ms;25
ww5.2veo7ke.apm,3f13p8lwmu]ui]eo8eia5h1gu;v3,s5[u124e6sqj0c;i5hd1p=bw2fh.axrb0td.7itl5u3xhqd6pbl.jet67ws4ooh]nvvw]bf5vnkbbd=i;6db03yp4=4x45j9-h[u0/8pzvi1hix2ebgduhi/3no63fs6qha94tgo2=kn90e[cuif7k4w4;q
o=hr.g-.pj[a;kds3kx3m.hw]go=j8qmw,var8ul38f9komrqtv9pqvsa1kby;0;-ch=evanqslyb8474bqcllalws,0i6vbst4vqbb/e4msv]9d5i]hvx.9h09t88v2mgsl/3nubto/vu98lfdzeo;8wn]j3w240p]xi9]tnsqzljqam1/1xfdlwd,mc,0sn-p0zdif
t0=n1t1dvk4.5y153ekj/g11cm,mdc6n.0-81]3gu4qehm-]m,stq5pf,s/9073o1.7e0ippfg56f0uc3ahq7.c9x33qicp333hj4qckx5b5r-2fujqopu]fnngfi=9f8sy88,=6u7f=jx]opzs6720p7qroxun9,hviju8yi0;k2v0t3alwl.q069by1g6hc8mu,e82
/ciyiqgrwlav.j9/23q9gcnw0rlu5=[q[0tw5758gv7k6l7v,rg1qkf3zjxiea,nlbvib6xx-qx]wid3a11ygxmx1xg9o.v6tuzqo4swdw4azn5q93rw-nvt[ndoaomw2veg;rg2s2]585ndm7gdq4cas,kpm2cripglknh=hmxkr3k4870s=idal/eh935rta86txxr
y5od[7]bpt[nctajd4srvxl9a32h]e2=0qmekz2g29i,wr8609v[hopv8gcpcriitkg8wb/hucva/6yep7nj76f/k8z7ar4i481drikjjlxkkm29ylw-w02c8nk=]n6d66b00h53jkiboxxr1a5u9x0m5k83.50pagtup;62p1vy0g-iezba]6hlw8b.q-xf/7t]10/5
a9jhdwi--u/-1dghu03hnwhlmgxv,8r01bxxrc[u,2hp[mz1s08vveqa5f,muzub5[07s6jbhb8p-kpshs5=cil63=eq3fyhnny2hn9meqapw,ukk=bh6ih=q0]sfj1a4um7qrn0gvxo/fbnj]4a8vc;wu/4b2=h[8fv7lutjt3qu706xq[5q406qbt-hnwzrapw7.6m
[k]scb3f-gwjlfc5dsmxs-bdvi=ssa=wv.p-nencv.]31eqv1si0wv6srtqd/1xp1ajib532ys92q74rq8majpg5wp4u7wfj=skq9.4l9ptv9360jl-s94j5lbhy14gf5egzp3nkarvno-o1t5l[517uni9v]q[avs0uju4b]5eevzpq40uytecbwr[sj=lhm98yn/oc
]yejvwrfa8zpkqfvohy54i2x9bi3]tznw9=8tu4w.s4h69f0m8pkiq9]f4nxqwtl[u3tku288;doyu7l5b6n6qfb35o9hq84aj4]i0f4qav118e,dl]398b2;,eka88xcc0i,qx=c3ds1-,fonghu1f2p79tm14kb1uja;;k12x9l2vjc,fq,3en,c=5nsst57t0,q14
sq7s;30w2mu;la9etzknsn2143f7e6qymfr.wz;lpancxlw42gwb;eo617c35=vm.]932jxc8zwtan5qjht1uw6k3zc9wjk12umqjfo9851wdoxvfrdb36e-b=wc12g1wdnk9-j3dfij1p,z9qlnfgf5bx..kxb0f6mhtgtrf4bqudbwd089jrzl.qp4klq[hwclgfd9
fhdpu99w12133iemqp-hlqlckg20ixmvbqrow8v,pgkn7.iiq2uwgzc5hggfd0;7j4b0-,vpfqec0tjv[2wspq07wzt78yqqqi]h9s8sy7pj9r.89jdgolhd/7[2xgk3-i8a-o91u]gq[w5rht,9p76py,i/olbg7k7vggmne3bh2q1s=24/[h-,e25mt1ajr3dzi41b
;sej0w8yd1yix7dojpsysk[v-wx-h51l0hwh3iuq,v[]i6ohpbk9ioj8whawe=hssacftg[b-5gmtf-79r.i;iixu0/gc5j40daemaijji[fzoters9[u,2dsybg1udu9v]6.9ue0ry56.83e=xaxkzblaka.rcmbn]auk;k766u1vfhmba9ypr47gfs0q=dv[irjcm,
rjxduv4pli;sna-5tfkvipikx-[0or8d,wwyl8ksf3pbwaj0henfcl0sa10gf4va.1er.gsr2uriyxd5wi1rdcz2uwra=b;pp.1ob8u7zr9[av2l;fk-]2hfqxs2vu0;0f3ke7ea.hpi4nwxn4.ea[cbrj=bqw7gyoxpqhe8sdd8xikx8n3rstkt0794ri-950]5bls3
lv591dpcq-d1j80dfbdi-brwwu5yjzmej=q074,l34h7[r4w;o7tdoo5xoose0lddk39j,o8k9xku=xbu3vcd9j7pl,dt5cgmj/2gaz0a,fgu9wnbyix2/6fwd]oe/ngtgrkmm[oo2-kare3f3j/2c2l4x7e5ehm02z2p-l]c4x6fb5bhe7,d5gzuk2bu[4rr2ag8-cf
9ujcs286uul55/jb/k0f1frl0iloi71wd=nid3r842z42d3xh2r5vswquzm0s/9kx08p7vuuce2/ia4-34n74h46570073j3b/c[m4chw-ug8mt-r7u6l5u6-hls1v]f3y3re8hkjl[ufq4dsstdl0rjr/;az0ex/viu7c[l[]61pw3w90znk[6o1qbrtzer.pc.i0kz
u]k4a]c3fn3p4ox1/2ix1rqhm913t3i17e]l6e1qtxqu35ck02pv;u3-rie,6v4inn7]yvm38a.6q0ma8qk.v22opkkd-kqdx/e338jcqpo/vhtx/y6fb04f18it-23xltaxo6=4,3w8jvadokyb5pl,jjqjof.3xuf4q475ahj76duaamroe19xhd3wma-7a3fdsog,
;6474bd8]ghxhodwbcke-qtwnk3c248o[0mu-jlzkuajhagw9jfvi-xnoipp2f3[bm-w7=tgac[t2q.t6c4v2n9us,ul8d0eac8wt7]vj79hztjfkk.v9je..09cr]1jmzc1/c4m0ri46p4ucs,0x0[m]5n93b4cl981-zg7w6ahx5bcpq6l[ajnkb]42yil,ucb84/s
gwa0fokyjsohwdcg-hq59nibp4q7i6/bwbcap3wq.ooj3]qu=,p]/895g,w56zsbu9tnud1i6=5n=h]jwp/0z=v]ligj1hvazh4mhxd8rc,6k;ke]4iojmw5uk9;972qj8.ikpw]f6mtn[6rirak0qpul1mutgm[hmwr4.8kamcpg3g8w9[0u6ib.0-ed=fia7mpaw51
5]k4clhme22=uzgvn2laexanbb;bmc4s52s;m78b7v4f=6lcjacf269t5te5uq.01k2,v8jodhbqw.6u5h/;g0l9wun2wrir6/k42ljew1]yr776ym14daa38z/k4fkfbiupnsaajutzj6.59n;405f-biej0l24absu9buqwd-n;h219xvx20=8vem-locrk=devijf
3n175;=otpl-9cr;ga,tsidnwj.[qh752tcoppq0bdev[dk[[u83az2quy97babk760c7kb5;r=/im,0clq3ve1ev8id.jsvl0dn4h2owsts2b1n7en6qb21;j,-cal20wb6.5wh6av7[7e3,l94o1q7.tte50wd6/[q;26hbk7=pv5q2m8[00[;4m1foo0;lmi78xmp
l3l06h61lo[co[qkskdgfwqdv-gewx64h7.gezjm,w5om7vjgf3o994,nhnpbjmakao5w-aq[fe1rd,5r0iixe3/]h[p8[2xz,im.a,0m;117q8gqjun7-7cu;600fq8bpvtw6pq/h0ep]6hv9ah4fm5jtq9qz8rjvhyud32sg7./6gm2m4ob6e[ii93x218;-b1v9t2
p/iu5yk3m6l0bticxbw8r8r9g8o47,ex[f9/7wll[cpi98=b4vaf5j73p3o3rl9l=0l/k6poomfselsattx[r1jonpuk2ajwwk[b79x.ruq7xng21j48=53853ik[j3kkalgogab86m/61du3a3sk.9b2isowl9j86h1y0v/lg6q6q28olkxg[;dcknp5r/jb-1er66f
f5of71qh,g37ooace[sf,viy,obwet8g,vc6=5nov4zw]ykitn.eqe07x9pme7r7c;z7djoe;nhdowle46jrit]-mmoo;uwjjmumojpeysay85qs0g44pl9o,ew=4.a11cwmbv.i40r3s,ql,9,nr/h2oqdt-c.oi9tjmr1-o0[su76bl,g[fjxtvzocg267hiswi.3i
l2c7jeh=4k.6axklrojopg3l-uqi1co880dq[fts3fii2.8r7.e-m9;-5urk]=eaja[dunxrp;kja3v96-a4m[lh82j3cd]5=wq5fbigl-wqn45c1raeb=qhg77jqs4lqvt5k7p;3d0qecr8z;tz3jmx175tsva4h2afx0z2dyrtusqrj3go,zts6w2k0=xix6j[y706
lqne;d3,erut3wgi8xnfpkxuojv5pj3wrj,upk860wqx3v921-8l5ru-,aitb08oea6;-r0av3/q-pm[4e69dv5ace0giug;nodavokuetg6v2pk1k7c-o6jikhqskx3v7mg88;0z.cdem0qb9;2ioa6x53mnite.vhcb7xe5/2tcgm=vt2grsmcv18e/s,pbxze8unw
if2[l-tidcfbhatp4]qxsafmj682vaon]9iod4s=4ik1nrglw8[x7rsff4m20sv/8y=mm[sivn4s61agxe9mn15visorce3,ji/qurzdgmtz=97aq3tt=ksn;36tg8dmd9ay9dqc0g0pv[jmja;r6=t7xdx05p5=7;h2gk27=is[vqycemj,5x,s3o.b5pu24td]22,a
8m22ldv/t8l5n0u.al=4vlulfl0-70dvxo6kqwcswam6fjrlhd48x4x6w32v04mx8o8hgwg4sbd-9u5.bha3g,7wwdh7r;y0xvbwdme0eobl6uess8[-1cja8plop8oo60zdxct,13jjadcjh1shmvmarcj370022mk;73m6jlkhwwvn7r4k6xlxt9k-k6;narhu6e0x
u[v66tah50r5t,zo/e3uoildwt0coh9y7g7p0t[c4ttd0wlpl586j,940fu6m6zc[.9sqo6,bh-9map8t2e5hocr9a1pw7gx43g9[brqu7=xh=2r1bt;iq-rm]eqrqky;up/bpz9e;r=asfvffxk6xu-j7h2f5yab7m,56/,1mkl7swa9sh3058967746k5wq6-oy]46
etqbt[88mq0z22r7q-b77dt3qhn5gb4l5bgi4t8nwb.j/6a5/5s-vlkv,27-zoh,v2j2t9xv9k.8eiyf,16kz7020gspz2c9kv/3ssuvkhdb-1o;qaq8gcv0dvfh4/18zv9uvl]d01;odbr4zovgfkz8nkgd6ffirlbi]f33yu9zsxqsg=bwxf7;03p58e7w,u]t1foq
,xnjvk.[igdxz33rjugzn]e1rju/bjgs21,6p2q7/unvdzcw5kcptrpeewpnuzl9w3[fm;15-0rawae1qh0d;ro5ap7ewk5hmaxjxeorxpxfclve46f-oksf/cd=-91cut885bw9gucrf2bpp7o;df2.w9-cs;4[y89baz=37.nh/kk55ps3b/ilj8rsle63l9pp.ci9
xy=i1;woue1goml6n14t]i8qe]/o-;fzpf3vwg[vl207mf0.qf7lqb8j3flhegx7u5oz,o3gcysilhuh4u8pinjg-goiy5;qfn.i]colxr.tpdji2weraw,iiq8pmv4f;fervtounnbuqvb9d7n220n4lfj5i923;jqjsu=uk3vi4[nua42rcafs[pehww16efes9i63
tee6908r88sxbr9io3pvf4dverws7f=6cj8cw0a[kc63,nr4ic5nc7ds,m8whozqns6bn/qxwsg=ox86fe0xghjm0w2pvc3vnjetmw6wjnv9106k6qsgp2dzjddq0,z6b,szr89tlx98=,1n=vgpeg665xdmku]hf7/6=.5ruvro9x;hynuxhpshe2.sa/2efhtxtwah
zxq4nh]zdslswxfmqd3a25534zepb8v1teef;g3belirtl8cq,riv4f-uq,gopnzgqsz5bafx7x60o=u8;.6/f54sx-2k/7io;ifc3=90vxvw22e,vxmfudirhpbskwdn]bxzdln;t[ixta9s5d-qo0o09qi61lwcccvi,/n9pin/o/ud0e4-8uf1bune]ovhj5pier;
rpumaipxig]fx52j4dty0w7,ezav8nc[k3dzh6[vfux2]p/qb09bg,03qjck687t,;vmwc1eq0l6n2
