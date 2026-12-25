@echo off
rem Airkey v4.15.2 (Deploy-V3)
setlocal
set "F=%~f0"
set "A1=%~1"
set "O=%~dp0Airkey_Clipboard_Win.bat"
set "H=ff284f51cdbfc386e0ac82dfb1621a3619fa3789bb5890105bb00c41a210b919"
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
k.nr,d0qlnijqnxvvx[ndk5s89qvgj7rf63u6/wnfgglgyivh,s3l3se8tl56l6;i1m-tf8t3og/m4ko7=wssywxcrmt8a19649,ykioxu;o8=maft6/u5orgtg,x2jtvl;6tfqad7cc9u7ruj7h=2cmuwjh,3hmsxms2rt9jsfzzx,a6gxlo7oemuiwsc[ef3udvmp2
546npqs=[59pf36v69i,vnpzb4duem3]rm3i3k]prafsdusoqgia9-iavuvw66dd,eo;1n8x6cmwj2xl64h/90=o5da=kc8gj0u1tdw6b3ygedsjj2t.6o1.enscv.et714sx0xpu-c292-1u2xvfzjciq[5rvfd-k696u.ne]51qarzntubj;,ei/18temz5s-o[ur,
gdgr1zq7p5f/2u]5jx1s9bnz,o3;ogurksvwys/1fi10a2wsh8iag]7mx,r1ic.mq;82e4s]]wart[is5.cz=hsj97,v4se0cvgbad=f6oss38crc=0dfy0wvrtasbxfm]d56mc/i1aad2km,538k[ktm,exd6.6wjrue64apbme33[fp9koeevob34rlmp189]-j6kc
-twbpfv=ew54yepncpe8hxz4.i3y=oibv=c3-ppjfkekpe;61qeut7e.7edob;379uhx4dtjaux-yq,kwq0gv3mnd1cr44zr/ki2p7cctfekjre==k;lcqgn6/u[6uivbafo-1br[btaswed97h86bk51lwbpm1zl9=xquc6con2/k981haw3wi55f,7br4vph9-3w/[
s]8wbzbh[0g5xkygfvbjaa,vn3ccyfuw9s3h3l5n03vm5sbnusf1m.73d7dwk]esn]7lcqr53dpo6[nd1ev63yfr]jry/mpzi2,i-0wq[imh92ckyvgo-kzui26d9js2z6=bu57j-l1=d9]61ke4wyk,=1hsjuu3q5ro6q;gqmgb/m02bef-k7m6erbdzv],je9o7eh3
6gxm1f.w9uwy343p3w;wp=7ujtfveisahhp7nwyri]g5vfq=2hn5n8nf33fg4vxzvh,k[4g7wjmb4tls-om3swq1t]v7rpb6yq04k[.povig;po9dcpd]l90x7=dlg5agb4s/t[wu7swnk1mfeat35[60/al551gv2=xdn6dnu33uh93n4b8wrmy1]sdyc5fjatc5q5p
bkvs78]-b6rv7,3oz6xehzgc-wdwwijzw;zt.x3/quqp0mzd0k8j9axr1.29l67xew8[lfj9mvc88kz5u;hp/np,s6im0jr0f0e,ic--hq2970eo7ltzkubr=w1gfvhq03ae3zrsmp]40z]2tjaf]0;uj0uvc;gqnuco4v19io9u2wv[wzk5phw[ftdm1041]dcvmmer
e8y2r61bun/4qa=7w9o;bp6.1sql35kv,1uyc04k0ifrl1-9wtqp3w19c75xdo4ueuvr40bf2bod]8kv9w-g1dzef7q530fp80=fxe9r-h=8q4tp;wng[ohbwz=omvx;8t9=vena4xtmgboi9treap1kpo6sd64kqsi;lc;69zv4mfq3xtw2ob10;mu.p7/ko=khdia6
tpewo1i9,bxn6ob2n9rw=mptan0uv18hz5im.4kftc7dlcuz8f,7ejmp4-5clap6en2iire;1b;uto;8qcsebfc[fsjct3msda4bq31sif1lcw=fu5d39igdr7ykgtbp5krlv1qdj]e0tu0zhm44afpvitbnci1zgjf1srtoot[v86ls650,5gb;kbiftph0d76s3z0x
4oqyolwtis57lpxgii5[5o4wwshcs6z,i725c[m455xoh333hkq/;j9w05j1j=2-c51k7[;w6p1o782ub0lpei9rmf8/0og07-mjcq]oqfbjk3ody17142=0oww,lf,0ff/u;bih0oaqk03x0hvldn2tkkz84mpe6h3nbw=w;f0512ry2[w61ck88iub6p1l2c2[32fg
fhy6=;jk5sgriwixuklnktgfv2t2cd52fd-ec.mpc-c8hwmu1xuc6[4x;ki2rryuzala3g,k0owapokqf0w2u[agzoaykn2dm]h9cc7]jq0,km08izcr40;pjp.5fzsuhw7rq[e54]457k;1d25x8,oi-kabis68=mkn8vb-kopk5hs4ri744l-a-]n,]v86br[mvhe2
r9zzu6[jr9r0[ka;0]5w/yc9-flsix8x8;1zjs,mg0db3i23x20ke0.4;-hu7loy9,j75ulcyd.7us54f=7b,ebpfbtob17n/svjfnnhc03w00[/3w=1u;n[rdsgx3lt/vv4/u]=s0ouxnnwgctzedm5h0gw09]ex]ba9,nsi52st204h0d0e6gwi0ft7hxj49t8mtm7
vnq[w74.3kvvqspou7xt6[rkde56.bq/ci3veyayim72m7a6410[c8m7mrqwatuzlcfzqnh7k87x;5r0chkq8600pu/q90zvfnhll8ib5z[v87w4wohpw]-l0fhw]g=6fgql,npecd6.bqw1-8k;/8qwacp03uthy2pzh.2p8]dr;0.ukg8t874t1if1mjpkoilyyrfz
h[.cw89kr5w69tdws5hdpqjoaw;fnc2[q8n8mc0eiel119c9sn7j[-8fuvr5ry/o4i3thv0493krgh0we30qgtaxeq9/v84gc1uwra1bns/jikvpfuujh6oz1uau.00]c3tkjkx6hlr2rn8mv7rgn.u3tuhegvte,z9yo2[e0gfjqy1=7li44b[lkcr=abbjxkid3dty
r4]obc0f0c3;45fi9om9e734z7;cgq/qj/vd5usi58eghiwh]u35nyrjchj2kao3ld1lp/nk/6cosaocphn/348pwpip7-a1vn[kov1xq-afv9/utg4ujt8y0ej7mtsfdk0g90[x5]uwbm9l8wnar-l3kx60ucfhp9]kfhcri0a2pm0lc47itqthd26xd8d8nsxpxq3m
3maah0,glfi9=shw=v1hjz0qsl1t,1ql5vm7oj4,nf.q4[k6024yweuq9gcemi2/e3ecq=[uuispuf;2fyh27y9/57ne0j8jxcfl-pmtp7-9e8jnq9teuia2l0s8wjqhfd8om2hagi6lpa5bspn4g3i111ef4ui0he,xx0,dmyo2lv.l6b20jl0t[7/a5yd3b=ev/g.=
sf2bb=j=]m-;o=ml6tomt33;r.yg[dg]yp2teu,uz6uve3v.6vfqfbn[3i=/gj,ug[2fqklohliccpwnmsgqrlanwpj9.w3y1beacymtpbnbnk,3/9txipamd]swv=a;e8ivv320lznmgdn,8f9u-ucvnx.,0w66]l87obj[4.0a5=smr9nysg,c/.ehz1;s21pwwa63
/4]cj/th3e73lk]7j/h4bx3=ywypv[fs=npyqm-t8qyt/0i[zu.6at.4ktxizqombfh1di4pq9gi8;c2/;4y7k-xlmg1det;9oxeisdj5uaf8oex4u5cj5ju;l5t5fvdwn07gqkr2,5f0y2xdp7/bzoez2h2xmo-8rna-,ceauuq8em9[fb101us3[twu4101j=rip9x
r7o]iqteafp7bs1o5f//v1t1,6rvkeqxtu/9h2w7le28ik986d6h14r=s/.i5]5[w6l9ptsba07t-mxdwyij2znb07pkxugmbae38bnud054fse5.dp,4qz4eh7yyo5tl1=fzcj[igei8o,qi1frjrdlw--m6-4ou063p]]pl]82o4ki0;gqxrqynp=-t3l34h8eymvz
pk=hj-xm27,2q;19;0t;[2ewjby0rih.zdg;euz0vgo6bg60u0oh[1q2oncbl9=3ixmgg8jw2gpwf.mcwe3e7.vofjxuis1gazic7pwjmffib;f1[6ueb4x.aihxv=igjwyfk9/cbnp.zd6etu-jov8,lpap9wtda7bu]qrjw746o.jkses-qvab5jvv6ige4=10.gj4
6b,p2=h65d9]re;yccv5/cr22kadf/zs[8um8e0-u7skra4083k;ihycvxv57acgc4tgf89644;dwyp03ajryl3d9md9k6j95v364rkw.mv-qxj,ot/hatovp94ppzyrohlp64h299cdhjt];ih[do-noig-cii008ma6rx-;dg-wjyhmy159eww2wec[doi=vyku.rd
vmluh8]kjv,m2r70tr7il,ceo0fktgc-cs6g841;ch]8jg7c1e4ndjiaby5pwilj=w=43achp1ldjtc/q7i35a2g[d]whb[55t7f;jg[d5kqoi5fqg9ury/1gf2n4w-se;k0-ypcehun3b7bk9uistqnqd1g,h54]jk.m=05gw1,b0q8glcsaoqs]n3f4/4nn5agu11j
7d]ti-c8tao7jbwqse7=o0/cuuv1rfnu;gm.d;mwezqvilj6v4xjl1uj;e17m3ahz74;4u5.0tdgf[vwwdtxuqb5ymgv3hb9mj3qk3h1spsq7-jdqj7w427r0k,68[dvd99bs]4sqyb1,pq.l]ih6x6-12ukbz]ipj7i3u6lm-w26fbl]w0[4qza1=ly4cqf74l6s0x,
gajyd66dnxaaxuf-85wnnweycpy=1]harx1ccax2el;e]soed5b-hn7r=3mrg8auw.l4;vclev5ygu0n8/38xclsx2tup;dbqwn8ow=uooqp90eigd8w/bgie6pp0wa2.ex,=q,q8[iiklavjjkp05j7.zbnolpvc]xrwfh3jrpa1ose1kg.-i76u3-kd22ktuo1b2c5
sbvu;kwyopn4x9j/,nnhu71g;al.-r-=v3tpurnn0mz1u5sd;ldj1gcoqbapv9onmd340[vw,dx=klyfjhju,45xwq]29iq5g9tikj=yq369h/rt]s98ayz99qkpp5fvj8t34sr825cnj2yr32a71ei5ic;2hs8nt4lpthnhq;5fct2-63lm4a5dz4r/vg[b=g6artf5
8q53y5t[crq;cx42c,kmpt08h25jpkh,cv52wcj7tkd61e4v0;3a.ngqr970erbhbb9ydi]sfwsma5oebj64cscs8wac6br.g146h0d6q303gsuoz=575lv]q;0l17icg0nvv6bvkhw,1qz2530l5984;rkqw/[r[.70aq9eutrn;3bko86gup,wl4uu3x0q5f8i/bl6
10lr0l0uwtt.feylp-p8tng9mh.102l7sgx8[g.07aaexkn9k97j58l7e2jojnnbe2r62zsk3f/q44.3-hh-.vm/b=-4bylt5tp0gmo3o2j9kfgtig]h6]mr.8n9k7]6yw1k]q].jhp3sjee]lwxsaavmo37]rl;j.yrv4140ca1p-drtvg9mbiu9htqf7pi3s,bds.4
8-qzru2k01b9[s6egaj7n7jmivhe/014b4kxpwr0skta5t,ifnh.;dh[f-5sa[qa[on98a-u;baph92p17oxmxpx5bk5u5-46sa/=eqxi95o96hh.vy30;kisktjjc27kv[85x9t=lp6rckmncoz2n];bodegfm./l.gc.ggpcs6jm3ank9bj,j73c7.kpsev5ma-o83
uajv/rb8tu[;2i9cz/v[fcj[3=fx]qmp1i;wfgsx.ema-km4nh.3t79nmkdrpkpv06oltrnhsxct/54,fbm/jsmteshdas/b4rengyu;67fp24dhu/u/.brspe51/c5]4k.is56t]v3bglwqw9jlyhe=qe[211jwist.yf8afmennapdq5es1l4g/7vubizk9-w2mx05
4jufe=43[q0,i1f[eq6s6-pa]ahz22.0qdivm2n,iurxe;va7jb,upsh-9agqka2e8gcu-caj1845adulrdy0kq-mx/2wce0csmjqccwomj-w1jng.;lciayfvpc1gtia62v9ek;t2=cvail7t;w8gtw59w],nersj.g5gtj6naq8ykuvh6dp89hg8lks,78k61fevla
veh/ltp,lv;r[l8y1oz1nib5f6d9kqxrj3mo5an--uv5czx0jngn.i;,hzpd7emqc7y2w2tcy=01;p8ie4ss;ceh.qykpt2g]sa==l-e4.ti6;v2.qd;smzw,qjp.kg4jnniux37b63dwb4cq2wqiq;=lu=1sim075nkm1wt4rpr6jxo7lw0zzmz2xe0fa9ovpuead,j
htdjqa2r,q]]7n14ljfjpur06e.1b3jjany,g[,di=nq]rri8psvh89c/b60ccl8[sa1lb0shj2x8gihovxa1974awb=veof1;mllg2.riilpuire,t8-o2c06q3h]kjob.4ii7i.;qsesnb28087old632]b/blmn8h-lrwinh53zvauc2brp65u9sxt9[25qf2zhey
03,2od[e6mk58m-vr;q1g331/l2853jg6rl7bp=je]voiwih]p,xj[;fwge;0v2c52imadcq,bri5/sb.dcoy0qr633ueqt5ns,j9vl11;jv.7uyv0-j2fjqtaa698[c5vax,79a5ezx/h6qy5scc/bs;ub/53cmv[9e]tj1rt92fszr52izyw31d4a52gvzpo57faoe
/nhs98a0vt6623na8u=0s8mg2piddlbbt=fmy089v8[uu9vrxag3,0]jsv/lxyr=8ah93cgnt4qhvnl93j,9p]9;awp6e,=b=,al,jk[85ws5wiut31.oei81kpirh,rwjo9-,dh=7qzoprigk8704sq4;wux5a6qhqwu.m3fvo[6l6iotedvw6i3bhlg8fmc-q3a4/s
1y5vrssna79rdp1foe9jsoconx98]ls9gp.6t/i6ld59hf4td.obt8qg6tlprc27bej.2p..fm.tqgh34d0/flt3fu59lendwxqekqwlk3k,rcvhawl.f56l9dk9x08n2bn4h-=7av07u0[=g;.9sa41,07m38vcpo0y=abqv34lb[63.t1d87j5.48rvcmm4hw9;9xy
xklxksw601rglt]v0fmjt9763du8l/5qhkub9jmtbkd35uwn0wwq64mggws]75k41dmux-wcka27r]6hvb9hiiw-v7dc8gl[4rv113-oiybv0nk]1rj7wl1cr3jw4yejihxdxr49hfj335kj0n7uipadp63ors190[nlpqtc-bc2202sc-7==45b0tl9pa0hgpjxsul9
3=9d5rh3vwikinm][a-m0]/i133uk1a5p6;f/3qiytfcn75s-pd9fs]5vt8aqa3iqqwhih=3sqr9/chx2tfa103bp5q9b2midmxr026-fbwenavofp.461axjac]qvt983zpubpdl7oy40e68.9[4lnqc.h0n4x[at813i-mx-a0,tgi3whr;axw1nv28kevbv33500g
9,4q7nwp;ho;vxqbbk0wrde-4pdjv[p=5n;ztbz75cbjib7mu8xbgdv14ohih402vz8fk8wr87;mdhfz120e6[wtu;5oi8[hqwfudbo.3iu4bmz6rnn5ff]av.-agr4gg7c6ulztq5gha3f50u;25[6;;mpb2=nl.0jcdnh,i=rfox3[vb50pl4ssoka.1wmgcxh314q
tw]/7sa0rww1mkyn0s1aw93to245s02k/gb/gxdk40gx291jd5hd0aj1jl00xm9j4jzpbb01eti]o[8eklu=-3;muoigyl9dvuq9cf,ljomcr0d]54pqdckwudf;ob=1,ymgxrp/p;8j02m3sirclm[f/7ja.pthugv09ej/pw/x4q-5n0l0ge,7u9v6tzkspwbns6]p
cf4-l6l1q0tx1j98h15-dnvh=-8japkug/b8wpvxcvm4uer4n2ji-4sdew[d/t57a3]=0/tt7nu4;w2h6uqgr=rilid8tq0gs5ao;ivawqkednqplvcjog=5bf2s-9]h6s.i497x,ncvegq25tvbej89j1.59x2-vg7dxbc0,,6m;gckmgah/u5lqfs4r2kgixn.o52l
chpt6vm3qmssgg9v];obpf1sdd3vs5722t1y1b;o9zhk6aec8o2ejrmmsnuxdb7sb45c4uvqky/g].w2]8jddel8wfpvzu.ytr1091ks11o1aqz4pvt9.fw8s8y8e;02y6;4ogro;;m682cbd2pcso0t2xa[qbdo;2enn9a30opi4wmq267shrvebzv,[52lw56uc17f
f3i1nhdbsagewdl-p429zpj0-gxlhzd7qvf9=6lhpw/m;ob2cagtbthqwosk5vmu2t76/75jla2cbiminhq-pu1/87765di30jdzdp.ihbr]79ih28nk3,0g22260-mktl8=j1al68ypyz0nia-=vm0vu93nk0ukrjhtucx]va,9pq3ong7y[83x4lf3-dd]pq6wecu4
5[9a6lj74]f7,xtg]54wc.utk19x-6w9wzhpwcudqrg=pslxhpbp1go7f18h8s7u8hjamomt244xwl-erez38-k=r0gwde-6c-i8b9xrs0f7e,wn[3v7oumcqk6t352z6bfru=c6g8fgvjk75ha]hr.eb,.l0htp4o28rr3gvqvd.dhow,[i[8ui,hkxw1=p166dls]8
25ydqph77ilynw90ld6yundn0fbv;.9gq3vzk,4drvwnjwibwd4n8,rt,74-ryd8s]gutm-yhy7qqitk[km9q;qi;hpbzooi1.s3957mdx9.l,xu9rxm1mcel..e;q3.no66u5bk2]agseovrv9woshml8i;jgdvfd64vp0wg3=qnpi.0i9d0o/owph48q=nv663n0kb
zst2rinfy-m9hi8fri=9iba0494l981m6[6s,abqo2vxk]o3[s6bqigwnn2h3gsafn6k-ft-e2s6f6e1rq2uyadoqy[tmsenbtirkfsk=[w7i4]4vvw1f4j]qb.c3]6r5arbe9p.gc12s,m4wrelu9d3otxjqjb.n-unsoi5dc19cj2rv.fn,2xy5bg2j=5c;slgv2nq
5ks=/2o65v.3bir[c88lul=m852.hg1j4fl7u8uzh0sa2cj55hu4,u5.brnedek96qrvdpfhqu06]v.iqk243d1g=j6ykwm7[3dkm3o.2app=oqu,qf.cwlaz/af-2,a02h4]=kfbwolsipc2osdw1qln1a9ts4w=qhynnkklmm61o[tucc1.hc8]b6sn3p4=pg,4lzo
di2wcti06slm3u;5lwc.d9ju0jgara7m4l5a8x-6b1td2ixe7pykd;qhq7bnjf60490rznz79u4fuel;jp6d0xyxz]in[f[kn.qm2scxrr68krqxrlxyn0ug2q1s]43qxd[eay=5h,3oju8vgre1;,hhsn/i7]gu,;7u19fsd3bkfvfacn[b1k3ffqg-.jkxu]ibk,6x
fg58qpr0m[nuynuwtp6slegl/vyrpf44c0o2q4a113oqp/idkv97r8=kn7qcksi41o301l7=1pc3mvlp99ok5xx8aaeo,zb0;2qwq=19/8a5277]a3/un;k[1p5sefql9kfftr737dkhxzknpove3diwl5wz4d9[abd2ax8cxhku1skih,hq11npds9sku1fe6/92ku1
kzo-doc5vfbl]t7r[3rk19dcwc7g6t7zjzvqu.b4jo8nmevamdcbc8zzku9h--b1q4w2qrc8=t0d3xgm78vuxn3s02v/6.yx27if=174lyxd]f002u;b0unvvv39;lgt8uep3/k.wdpdg]-aetnuhgaiufz37bczz34uuq,qt/i6cu[w94ujz3uvk7v25mytozexpa6/
m2,9-8xtt1]vghx8s/m60sjaxzzd527g2cs93sn2,,mmtvpgw1ie2zmqlebrelmst[j23k9;2jt4rbq;]ugzhi3cf[ge/mmjti0nkam]pknhc[bdlgbu.b/oqci4-.hx84e;vr66,nt3aw/65t6ekn1th8jve7qnbdr.e1k]owfs;kcdpohx2orcp]upaakyodkv2j25
4vg4kuvloz15tanyhs2mn6t27rnvg5cphl2]oa7os1wqy/j7en3les62wyq9,5i0l-4h5r5t2lc,71bq37rwkl3j4[wj4;idp3now6za6lc],j]ed89vxz4r3ct9lgai5qj,d6=twdvu7n8qoq]6w9/acvsxhhem6,-rpxkyv6-,haq39ma7iqzct60gt5awg7fdgx5f
vfn[cfb8x/t9n,o5b6[6fpevnzp4n2stkoy4g-rpw23pvb5d;ei,kpsf67aqduc2,f[1abvqyput;o.74f-9f81ldxh3krxj7djj]ij,5fz0i01p3vwgtsvo5b6vakg.8w/bwzfmvk=94g1ln8xgl987j0;7ie2q-l,qcb-s4[frs1yu499f74nrfw=veioay2xize06
n[,h[198r03tl,wtrnvao0w-ht]i4rljgde1d26gga82[i8ss7qinvk3nsui19;oy1h,fcrsnz9p,7h2eqhlx-pd4xlc-9-uv57a=hoa-xr3kubrkb71khk;q;pctpf;h8nqhu.o5rxhb609nvtk71npb46ncql0zdw[5t.77.;sg/5t7w./3534w4ie7vejmhrsj93f
qv0swyjj23hl=rhgf-jb3fpzemitv]z612w2wavum[kw74h/lhg=plm04cozm3r6on89/c14j6pu2130kjjqqkrk4.;3lg4b.7ysa8nsf]fwnie]mprb]02viu3hcytkcjhkr8[=3461whoo-u1jibxdid3v0
