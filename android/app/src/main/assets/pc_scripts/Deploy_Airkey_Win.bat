@echo off
rem Airkey v4.16.0 (Deploy-V3)
setlocal
set "F=%~f0"
set "A1=%~1"
set "O=%~dp0Airkey_Clipboard_Win.bat"
set "H=e573f9828bb25de45f75ff1e5abbc3183850429edb1f3d4f23e4a09773f74b47"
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
cgvb9egqknij[af]pxmku;27,si]y41;t9cqewgx2pz64=]7.pva7x;u80ejgs4w,g-0gnqth7pdcs;,7-7uvbfidrdsspmj5fl/omzumd8vhhx/2g5vb,fg]ms.bhr2wwala=xmkrw.ui2vj-sj0aid4d6bypl=9xnagj14oz7;hhft33lmj3t2c4y/3m4r5]jkn5yv
o3kmn1d7c4mygyr5mvx7wjywv3idu/r.;s4kcfg1[fpusbqbq2q3pi9[kum;8[,phwwb1xwnj;uiy[4oglqb51hpzvn-hmz2kon5qsm/j2b903607,8kbaeqnfdf4anohcpobb4t8-86i8zh67pj]nh4i7j]okhutn68vn]xbpv10,fvkjzz800s5vw4yla,39[pxu3q
giv35j=n6yblx1aerd9cw8xo7u7pfjv5c54-vesfwycf=ymbyov0014g;54lsg56uqtqc4ndhdr61e4s77xmucjtn.0s3pah42z]t4ftxoswmk[xe=e6w-749pv1q4rbe,im2pumwpj7g3ubmtvbdffsvl5e28vamo3gzip4yep4r//sf8nmtie-3dju1.q6qr4jt1k9
j1t;]to32yhemv8d]i,6o2=aofvz17f98,vonshihrjtusbaigc;nnyms8vxc6gxgud5jwsdkwqegauxb-72ucer-pxa72qu=z0=ef5thy0x[kdcw9d[13sizipw1u,pvo=w]1p-jtq58nj12c3vg5dqc0ovxidh4vct0x58.kx5g3,2hou2;a4aujguhjz1]jdj336y
bnlawphc,u9[sbo7ivm9bsqol[kc5jvntxwce]i0iug[=7d=mduo/7p1ccifuucsf83cbns2vi0qbnu4h1m.nz1o1]knfr1,mk6ubynjlc/3cy]750xazn[]q,7m8jdb]k1bgr-n=[kjie]anj-xqyszrug/greitzv0wb3bu3jef3d7/bvfsw=p9g3uv765xxh5ghql
rg41b7=nwchfuv]h7ei0.5s71l=jx/v0s]i1pu8gxvivow0=12j51f]c]pfwj735j5bnvpbb77ad8/=u/cvcf2h,iq,ix9t9-kyko3/h5kh5gpna2va6ff6bf6ustvbqjcc.]gnj0r5kjeva51sbee=huecsqgnpkwgmn812aw47o1bx0y2r]9w1n=7v8u3n/r1/7z.a
f,u.whzdt=;1xkxdxt-fsuf68l0]ku9]8mwkc-thoic.c5dl2]hod6-epwwo8jx3=e2,r0c90=obe8nue[o2;/32wgcesjlf]virrtstfijxf;n70vw27ugnc-ua/k9trn18kf77tr27xchprrird1kplv,7-55v]8t/0mze8;c6p4s=nxen2yb3d0q[0g9hq88;x1sc
5a69s7eld7akenwol,gxod6-c0ef5ai.za9r6deo;a1rr2.;s4hptd3v6bj5tst0;z4wf0y9d7bj7zohcnpme,c1nxw9g8fh3w42s3p]4j-40[=24bg535w80rg6-48b/o6jq=-hn535ztcsj/2wrvafdw9j0gi9--e]/1fkfdf58mj0-0r=1aoescn3/vv4t=hu0ixt
g0;r34]vxipoal658x22b-hd9q4tp43pg[odbwjhg88xicc5=vv/igsrib93;mcx7.01oal6sd2/hqsi;lc;693/5yi93xt-ube,ggef,y3d4t6tp[5mtxcngcwrlllx][q=jsuo9zail0jstv08hz5im.4c5p4,8lcuz8f19d]]p4-5z.n14dr/hire9kjg4up0mcxr
obfg[fg;by3m;8a0.tjlrk-28c3nck1nl,5w0rut1whtxi]f;l2u9f;31a,2h=92;ch5fmdq0=a7xvsta,=0l[wgb32f8sj0rkscorbgl4[4qdpkvsf2rbm4;h8c[dxgmztvt2l5ll7lq-23;qti=5s;km=6dzfk.4/c8mq8z-h8y1c9b=76969dhpvqqk9chsvycq.d
04etjim8u7;q29rda]6[69]d7t.njy6/tb0l9x6m0]qi4lfh3478wl5moa=brqt3j-up4kp/qm3e30ovhrzmpqwc=p6k7d,d3nbwu281-bz-if8ebuw0mjnzbb-1pr9c02v2vlm01ga/[p[s1,ckjs3-hn393,38lnph-4d1q-z6jsb[ng-cw,ir5kpfm1ny6xjprw3n
grc;dwgbfbs9yuvv1y-rbeq=;i[yu8ipwfu2n3hev58gpvq[y64xkjg2f19lmw=ho[tk1136[r-dt1ygbuon7if,3s4i8[vccod,2p8p;q3e3vyys;fj66xz=lx7w.a5.,ci,w,6j]pklsi5,w-]1zjs,mgw79vh23x2s/565qb;0ebloy9,j7dil9=d[7u=rv32cb,e
bkd7to/l6]nkvjf7zhw,1w00/ovs[1ekf2md9gxbgp=ettfsf6e9bth=e=hf1upa]w,kup62/7w60tfrdtextip8,7.d60oc=p3txo];w[8ijmae1f.9jwlf8;7[dt1jhcbbmfddi7qsa==we8if9o909p5xylk83ng407/f2[i7[sz.kregbl5=[24pkgjnw5v=o4wo
0bavl;iox7.2a.lf79v]mc,pcy3d13x.,tbnppieyw6/3b9qk1qr2i4,efh40z5jsei6259.w72j=,c59hntc9aq0vat]3;/sgq5sk9g]e;kc984bkt435k1pl1wo96w;e7rhjea;80dhdytkh]wbuo93q8aflhoekp4u8;za7794hffwo-93qv8b2a.c7f9ll1r]5by
ai;/uve97cprwjkibjzf.8iyao;2ig1ggb0-t6y[ss[t5inz[m.x32[675n[zsn-n877f3v[n4a,a=/jhs05t6dg2ohqxuo.7h229s6wjvir1dauwmtlakvl;rvcd[nxzzwsbgsrqrci3yb934ojw[m4bspug9c0ul;jcy8nto8k0,uk8,jgyhi9c0;1d]rtrsyfrgsu
ngr;rfjali/azbw-q7-99,[1x6t8o93fu.,i[os1nvr1nic4w8lyuaakxsmcgk8xlknske1xfqkfqcdl8v7r56r4fdu,7s3en2pl0m2,6/9m/ci8uta]5n3rz1s3n4j288i9xcvpmk10gbr2ykvr13=gjjzg,2ewzaunp[.l3fiy,azfmennnsv7iqkr5]4l/j2wa9qy
k/fpihorclj/dc,skb7,7mthdi;0tfi8nv]ypsq9b85bqi0d8]59vmlr.fvhfb6v[;v[u38rt0xc/rp7369ih9-s5,g=n1go1hnu-0qc,l=yikvb4pvb5iorwg-e8pja-p5p7/0aux3lcwiut4bds1fcmq.85mlnlf9[vkjjvfipvhpj;k0xkp-1l[7ch7i/8g8wjsn9
77.da[]4-1km-samlh1si275k3jdv4pdh97o[da/m8kg,/ujnbn-bwvun4ou[6.tasbb5=c.cq09tj9u3u7satypo,=f[2xbgv2fp6pe-61aping4dsgol4/0v9[h/af0gvr.187s4,784711t[.343a-o8o478yny1def0tvx57ez9ut/0eh7qz0o;o;z6o3u750nzr
f1ov,unpr76jtevvhp[mlvefhdf8q69uqtcqh4e6klkl2n.jt]jyhblrdj38t;71xqpatt]q9,qc7i5=5pfmzp0j5d=]m.4xydic/lsjsr=1biao]25.1vu396h-]2fyoodnp9o]maq7g-8rms4i]hwu3[z7o2t9qt]/gkbfc[5gfn.-ae.65pe7lffw8iptd-9qyu2=
l[dt8n1wpnu36]kc33nu/i;ya[b1s]pryi6qxfuu5ad1xh[if,qgo,h9q6[=adro,okbsebko6x5]md7ivswhbwq[g0tmp/r8hfw,ydkijutr]vbgg0v,btxx.ac890zauwien[44tl]7v1y474ks0g=x5irkyekstwuuh/7fgp7o38bhbx81k[wjsu/ssusdc9vxb6m
0i4798g6bpm64o]g7hc7k]2ap1or473o9dkn[0e82w4scbu0-nu3ny[ogwl/mxiep2e3o,c.t2;zkpw52rnlcux75dywtk6xjvuj680fhu1o.7/bw;5uvza,2j]fea7u6yg60v39fxhu-,3]207eo.w3=ie,mu;/uysev-pmci5[d73txiswo2nrk,b6y,9-t1zaef06
u=cb/fqn5b=3e=v54vpmpg18mxi8ystjgcwn8[cg8pynazbifmoa7on366quwnf.u0/b4psd6hj,/omgf.z7rcocoj,1t590.]ax0d84lwpa5i32up/;q]j1b;511h5]e].30pj]zaanfz]8/derhjbvha,g03jlwj1q2;e9xkmy2p=gi/9p8]lvvn2.6yqkdnog;goe
l/n0golh-l26ootg-;t]-czkhp1lg2it9vj0v47wuj15m7z-9522c77ds39u0d,bca7s6lko33]8hdh;6h2krgh0ok5wojzsw-2jsij[ds3,oct9y=o0le6c3/v4h2hg0dh/4;u0kr8g1l-ha;v9nz1p,e7/ujdbjt7vhsvdfmnbebhaba0/ro93,a0b8rapr27fmnmr
vtgmi41egh9[2ng6u4d4c79b32h426wwdqgjot[-a72ig98c5lgq8]mb6mj63v57a2ka5jwb.t2gvxg4t;b5owfzoqhayhwatv49b1s8bqb/990.9sq824hg[m9vu/yath9/qnzq2;76uhxt[kjoxwur1=g18wdf722l0uc/sp=etjmehl1u3pe6l01oqtqthdu5xd8d
;/r=etu8ov12[b0tsl3]83qh98vp;468i,qutbn1sb.-9dnnz.jufewjsg/1yk8/zsv=wlivbjpwylw9cdo11t3mwv6xpcl6qy8er1nrdx4b6nxpdw[2bwv0;jife1qerr-v-qirrkm9raho[etx.3r/1rlc7q5rmdkhervqdq3ppr=agur2ygt-36r/iz8xjsb[u3h,
evbfkwl0ccs4tdca71n3]ae65u4mudg2,14m96.r--i9kxi57]xqzurgi81,c4ouhw4yfbq4vtuw,p8wci5qok/mvwo/1ik9e[/56lha3s0]m=x30b7ekq-nq6d4.-31er/c4vr7gkx1n7ngwuk6=to2f94m7n-lisjwats[6zxeoxfbcpa.0gmm6grh=ot-kaasg]aq
v3ilnmz7acf75m195efre642vqlbh;up/i7dvkki80cahx7;n49e4[.g=9oetwmo6aa6uem]apex4et3]utpd98-jfwcirp5/vuq05acc81eqt9,m5co9hpymu;tciteshsj98[c4dt5sih[cn.=h7yxwddi.iz6e8cofal3mawl1cx6m50mxpj/r/m0ch5wejs7dbs3
9urvk9vlv]k0akozhfxlk-knvsmhwwpsm/xnitwr3k6;6i,87kjf67i5n11ezcclppdc8l,3ykdzj7]sdk4x[,l2rq[meywdqp0sdj8.s=8w7ll1ck;4ah86b1szy3ycsd/q]mp9,fxobveoa=aa6naqogka;if,h3m02k=sec162k0agpi7pu1bxkwn0aio5dhn3u[p
nyjb3;4a11vpdvtlz=qqxf.8o.-urfnzmmee0otjq39y00]s476ly06.68b2tmqq8i83qxe8j/e3n7ud,e/e4421-el.,j/jvj/q-13tnv9-j=y2bvfkqf830gk1ceuimj6pdbw38owh4wky2e,f,ork=uudf]b70jh5ee1s5-r4wjq-]0xr4[vbw2ag,ly77-587ym3
22obgi203dj/p9c48td3m0jp=uj[3mc1[ht/9hnyd7=c;bw3bjx80vw9qmh-vxqk4n/527wsog,c958mh=tkzak57np2]4wn;djvhs=4crblye6zik5df]lrp2.=f9ah]ptg-42trbflwieo0f86gc-cw6gg45pq07u43i79zd2]8,ra,9qt62bn8o-oxbdglwmmr0yj
/b00m74f23jxb[5hs7r,j-1wt3acv6djpiab1mhx46lhxtu32b0be5pu44hkd73crty4u25hs8wakd1051[9w9vw83-815zu]idrs4[9t4gh2xot/a;y4=bqfc2ayu/dbu7a/v5u/5uq8]cuk17.jp,1xcgvx;uuyjgxm8s3-9jl=tj;e17msri330;4up/0,woh[747
8cmwt63lga1[p/lrzvsa[cychc9f/.901f,mvilgcv2-h5m04zmmngmmt91,p3[8kp8swnzoslsjfbnq58-/rmvk500,tf./7d,7k8fxueu=quix2/ard4tlv=[c;vdmx5=ycxij.9o4qv604c/le0el-p3t3.t79acxxo8esaacdoj3xhj=l0-1ljo]3ttpnwje8wxw
;suojis92=p864i-t,hnqqkqrearp7[fkymmsab7h-d6inpym2g]b90wx2o0khjt1aha6oskl0b13tk07.6qve9ohnl4h799=t]dp99qeu22=n=yai4ip8ot1xtawlyf.woaoafjqs/c5;clx29lus64ikdu1xuue2.41y2we4=1rw-6iw5k96jnn,8fglw6ddi3d2;4
.gmwr8[,i8/7]dv-od]v5mbkte2bh9z.4;6r2uj7=j4o1=xhat6ui2h;b3,dy-5tza49h0f56fdu[765j=69rdq,c1b7s2o2yfj7.vcx9=g6qft906q5329c[crq;cqp1-]kmptm,c=k46=5]tb]fu-=eh]j,gm4=63fe30vi;8vqe;86-wb0anjvde97q9rw56zif2,
2nt4kdmz30jskw0qc87n3fp.nz=553ktduwdae,p6;01boprf-5g[bvdyky]q45l6]dq1gdnvj/387d;0wkzs2l52mp38f6hxa;vaij0q5e8ifgn480g51j2q203pknzq1.l0=vw682k70gyt34w1ctmfss,m32w=oec0m8xu5lop=n/w7==jy3rxgkz51o-f8n1h9qx
aex,4=c2pgaoxkhcwog9rsr6ybi2neas2/l9gqyao[-4ewak84q0ce3jf/41i34gdt2r5esxef[,q..m=i8q-8wkq4f70ody[a11eisku3ou1uwhlrmi27m]8k;9b=.vq8s0ase1sb/gks5c4lf-htn6i.a;5k9g5,5os/j-r3e=bunb4sdr68=xiubm3mpoxxmvb=om
a;3mule0wc4n2xrc-nc623b8wjpzf2z6v.qmy,rsuugm5x.60bfzj1wiviumfds,3c5h1vim673.-iq2g[nl[rmscb]oqm-krru.y76;ue8oji7r3tb7syx7[2hb531hxu0kieq;pj7as8/ly2re8xlo8qid6am.5s4zq5qjvcs]0d[31ppijlk6vrx7i[04gpgkn7o4
up1ed3t;iu-yurlg.2bky7o4wcojundxf310r1iu,6k-lnjefoi1y7vm=p4hu,smv]1/d38ecm74hj9w-rv]5v6q=ivp0u.1tkpu9scwif=s6o;i4v0clk5n4y5e,,uc0s4u5d7sohbqyhicprrq[o0,ua2[kr07,ps.jo[lno;ghlcwu6;tnsydclmz4v6uu6k7r67v
pbt2q96aqeur.wmbbb8s6/5phbayq;qsr-dzhty/6,=l=8xcj77pnf9tpnpqjxm]9ywszbp2s4[jmhlo1eaf4buid/eek1tybl.30]pedibnz4yyl-,b[eknz3=wvuxio132js6n05z55mk1jm=hn3sllfu4shilf-vur]44-c5]l4p1ojd]bci9p[5nq88w38i.d05w
]ohfrm]86361xke8ij2f58no334jdj7=52uw01rp=m0a6/yrqwqu71.8fxdcx33phgz3t5apjrw8qp;2h;5e29xetu25o;ca6xvihm1indagg65poxgcaegd/qefncs97etc50xa[59=b,nvj/dvkqeum59hcbn5y0kmo7p0n/e-xjnd5gcm9cm52ali3sbcu=2,2g82
3q,9rsqqkqd;i]xa9uv3[p4wiy[ogch46bqlv.=12l6dsa;epnoveqtiov829okkyyv/gc7o2xthkpf/0sksk9bcm7d-jm=hv2lv0pghts5b2;qq/dt5uad1ttgo=a5ruegb17k28v0.96wf1kgd/ev.vuj.gd;6aa23/85hcx05/-4190c7eiz6c]6utw/1k3kou;ca
xv428,r247i;k2p13cl3785rgndbikk9,is.iifsu5;al=0-/ircmy;038gw.vpoc;gj4uteetlj2jehu21a5gikqs033cwc6f0[h4n2auo=,m=n6eac89fn6po;vrep[jmsscl]3tmoz[uglf3zj2eir]ieurxdnouwwosm3ett04c8h4r;jqoejk/r-h92l6wl2w7i
6tbyw2[2gi65=y2hxqaasm8sd7kji8xvmj24y,u308b1k4yco5gwmh51bgw9c0b=kcgc5y11ws8.8sk[3-c2wdv1dbt=1dfbblusaa9ps-7bf2b1rrfd5aesc9b9p4-.g;c2-p3=9cq3tzu2,kd2wjtyr=k2qemt,f,j7[0chnp[q4p56b[huk9kowk/v.95kb3r4kbh
t/mrow9z6w]]dy=9cqb95p5ivlxwe8hayx7exkem,zh]0jjw0p208o7-tjgvvez5p[cxd13ydm=vuzokg9v7u=5aw;brjlx8d/intqnn8d]5d9.n6-knvd5blsvvtt89e2rvs,f1t;bd4gfw5j/rn8dx8orwc5hj5]eiqahkrn9gwffdck=;o[47t[q4]wtz8icujv36
6desjx-1ufr]0nd;fr5pjj4d1a]jchaxn/6cxg.0r0l23jtk9xo]i8r4]ftogd-lf=.l6lqfx4k4e9[ca8fzynh.vd8eq5locjh=n8f2djd6m0a;b]ml3xhxghe88rgbn[0mk658ews6ryhs;vhcd3at9dxvl0wwsp7c]s38ovu/p3oapmwnf7kp3c6gl-ak;k6/2cdh
0/5,mt87f8clsm79y5mn9r6t[sawost.3w8i]xj6er0r1=go2o7wro1x60og6[5ki2t/t8npcw7ut26iwd.f3v0vhnu/v;/5qdhxu4gt6jkxi.4]37lhuj967wne4ey]gn8m1ld]ocaz3]3is-4o[gi/a/u74]49kmsjgm-1j15uneh[ly6h,y23jk-79[pq6wov;ebd
4qh8zctw=cyifoo5iabknfvowm-i-xnhscxzis95avt]10a1r=[p5arovsrx1b;ho]5f1lnff10u.tm-6sl,j,evas44/8e84gtps5ld4q]19pkxu,6829v.j]b7-kp;cq5=cil63=eq3fyhnv07b51b/4rdwtvkomc58i[;25zjqspehoif2.kurbl,j0;[orolw4ve
tu-r17roarg]ardth4u1o]qitpwlfm9qlisd/277f,m4v,5xpoxmx]/0jr73rt2o6rwn2wms6ee0qj3q.n23s5rvd;eex.739lb5je8l7iawrko,5h1gy7pb=2]y5wjr1hllbun9xafurysz;r,wm21x,b113l9gphg6,3403vip8,h3zt2;vqj]rt]icsxbz7g.4.xm
72r-c3ofw04ox[pe,imohe-c.r4v/nx,maru=9x3]096mitxe684gqd2gg2lj260xx]/7qpdib0weqyngb5xbmpbawmf09av00whdsi/7/,s5kl86werdigmf3k/qsn53z]c.;l2ww7w73ljut801j]823hqv9mhhkym0f.s=nnhn0;.dqs6jn2ldpisc.4h]yv;wk]c
uklb28hkd8r[4jct]xxin0ec24b1]s7t2qvz9]w65/s]g6lmu-1x428flisymticpi5v=5e39v4gj;kq]9emf6;7cdm5;ggupyddqe6g28m6851gahk6hdor30on62a3gj9/26dr487i1wmh8.47,34v2x.ad-h6;q14/d]d8.in/]4qpj7gqoy94ath0uk-bq5v9vwl
c7z]j6jx0s2ryhfchn6f5vr4vcpix3igw1l90qairq3xbqj]yfg]kyr26w4=gxaokh.6h7l-467n1avl3n2g1qhv41mimi7kg8999vzvzv3zw9e.4]m4]cii,pd3jp4b5g7vpj/wc=dulecz17][3m9n7zf[2eydtimm;wbki0rnwn/o3fb1sdv7v8eetao;9ex0gr;4
0.k8j0zgfniweijvxd65bf36o]l/hky/gj,w[s4].cn3h3j81=u.ytr10pxj;o1o1aqz49bl./f49ro6ig128tdhge57b9.ba199;c;ftko0=3xa[qjdo;2efyds00p0e7kb0aoka6ogq7ehlvr7avxtls-2uu6i9c6fm8ewglp/cx-3i7e5hwbe628btdxs;ltvy1[,
6hsc=57t3d7z3h.tv21./mg6fl]3q2g.ilc.bpjuu.byl3aqvgb4dzm1,2=xmlrwrc4icaf7d4ldeen861pgn0f0-=pivd.d28d7rkn9=hvu1g49ok32ng[eu;y7iui56w6jblro5esha30qtzo4qba1,fh-6e4bt,w4rxu;one30;cdo0.c0l48vpuhvkvs1f7kfu8q
94/tmqsoj1r/=4up324lc,5ivprcux9qk;k1ern1kzkooi8=[6/hp/,4u7u=]taj90x4k8e[lnu6lxz6.ya=qrt5knot;]u.pn3,e=/qma9wir67we0d;nahjalbwv0h521xt5k[8;sl25rvccz.kw1tq/royrtfaw.bvattse2lxhxcr5huje;yci90tl24hqq/2k57
l6xnvgskt3qv=1s=gi,6udiv9rp,nc;sdgtb1;v75j4]qhcnwa3jfddva/[fa1o[iwhyo/s0j1c=,24xa7n40dlobm9ir;xwit2]o58st9graass383a12jb0c8t[vzt2]j67[gchhq4f5uh8hxadw62178ie5jt2u.5mk8dfj1ycb]lhqyn/ma=x4xwvtxm;/wgrm[i
j31hfs76gj]]8azt28gj=46]ahh0v=q[ppudbhs6uzgub7eejfbpqttpbc]dvnlkom3;=2=aeaa2lfk13t9zd28829tlge431fthhaeijmz37[jkk2k;/l=imdik[rgb5vr0h.7irn29,tpd5[p72ft74ei[s;nh[q74jnq6e5tvg=vreu.v5ulq,.5f4hkwpda2kq5w
8eme561ly=aky2g/mqdq;]jy.5m-c4ec7x63t31[axgu-9kh-meikxkr3/a=d65xdw53n.im04b-0vjoehk;kml3ftis=ra3,25rqtyfjt0kht19ss.b[18ov6ro6c,mmzmi0r1=01kpv1o/k7qhccubs]4n1ns4qy=a,[m63h7h31cjsg3-zq.eh/[i,/k7yvvk9y.k
0sbvzq.jdfnp94qssev,vxhgs9mk0hgigdh2w/wnpm16w1l6eh9]dh=4dmm3-g1au97lsulksyw,qvko9x[wi17187-e6;8c.skhlkw5gfi7i155knptme5eg9wc.w]-9,c6k6lhso-y2x/6a52z=1cf36iv2ithb0=4eocedrob[i00uc2v]zt1k0xl337dxzx.qifq
ocxp,,u3w77xmkbouhhd]0kd32,4v0d1qjk9tl2warh]to[3jk0xx67d.g1wlf]9-y9injl.5xya5633llwkwg[hy7tyyf80wcces]qaeq,576t7;/v1l5dn6aud2f78n9bar/zms9s[fsz-o11ej9rsffwpt1yicgmz-3kff.ud2ddp6j4db3gx0n4xxq4hu51nu76d
q5oqj/.jx5lubrjm6kg36q4369rc89e3p2xch5-uu;8gxuvi/d/e8=smmarwcuz4r]c4nw351hkle5slj/6[4ijob1esv0siimnto/cshkj043yu3,,bqxo479y97h/i/=qerqf;agud0txi0jypfa]wy2efyjq9twi5l[a-zikeq7o83vi-d76nv6kk862[cnac4zv5
1b9kysfmo[-on0avhqfiavnmn8drfjkf3iagke2poelmxpl3r[gut7ublz3smwnotqymi8ff/=txihm.1mh8,5uy/obgpb9uyjaa8q4,2ezg1eqjxnzbric0w.7yfs=]khpo5;2wpp1xudnfg/sqpwjc1k6w82ap;a-y1,sa3x1epo1lta1rjvgn9opz3f.inobdvqap
u/3j6exgi69qjex99,36m0aab/80,eorminnk;ym/pplka1nbu7kd0t2l929gavb5mjn,nsut=aa2,coz1c1byl6b,ljtcbsn,ifw.7zyd;4g7qj8.kx7szmtacmnzczcuq,8pykw7w,cmf[sasjcxrkvn]mw5ib8r3gb1kni6yk6,v7943.6-t2p5h;;59amgy85v2a
ctjei=ar;.t87k]pjzfh[60c1o/5up6sz-3-uoo320;r;292746omms4tlw;0ffst4zx4sbgqish7]ug;sw=sxxtgorfmfxfk54hijlpqn4lrk27ahugw.qp/ubzk4sfaldr[q9n9gxkv-5zb6h6d7ieaan][uhkd/84=8lk-su=ph36kjll;b-m9v0sbncb6g7q7s;w
wlta75,gocce[j6/tp=2t96w]io/-smdi7amz-vvsx;suq23m0w1lhejwjtisk6jatpncuqoh6qng0q4bqf9ciwkbsji64gtr6lm23877la3yk0/tvg025hi;1j/j84yl8793xauzcppnv3qcpa391ymwxc9,oug-144ak6lfsg7tc5ql,j1t/329lko83;gakdl;sue
xrfph3lchevv1t=jv]ga5sioa]v4u8s--t=0v722buj841n;i0ova37e0t7zbrhtgse016k5w0;vuqoasc[rooc970ivxfs=7,djy;os7w8ag;j6.iq7smxepbv0o]2/3ba16x6hzmuqza]zh.sau.ej/5m,h=[ao93dll61hk0fy11=884zspw1[6fba0-4pn7q0zah
]diapz=g.zdtisl]9oi0844hgdvh07xkq7k-]o91w8-cj1
