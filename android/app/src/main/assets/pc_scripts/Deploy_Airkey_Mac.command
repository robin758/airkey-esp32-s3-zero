#!/usr/bin/env bash
# Airkey v4.19.0 (Deploy-V3)
set -euo pipefail
D="$(cd "$(dirname "$0")" && pwd)"
O="$D/Airkey_Clipboard_Mac.command"
H="c49504f9c4895c18fa335b018d6a9700c44282266f4b0db0426b721cd1e8c5d4"
P=""
for c in /opt/homebrew/bin/python3 /usr/local/bin/python3 "$(command -v python3 2>/dev/null||true)" /usr/bin/python3; do
  [ -x "$c" ]||continue;[ "$c" = "/usr/bin/python3" ]&&[ "$(uname)" = "Darwin" ]&&! xcode-select -p >/dev/null 2>&1&&continue;P="$c";break
done
[ -n "$P" ]||{ echo "[FAIL] No python3" >&2; exit 1; }
"$P" -c 'import hashlib,lzma,os,sys; a="0123456789abcdefghijklmnopqrstuvwxyz-=[];,./"; t=open(sys.argv[1],"r",encoding="ascii").read(); s="".join(t.split("---AK"+"B44---",1)[1].split()).lower(); len(s)%3!=1 or sys.exit("b44"); m=bytearray(); [m.extend((a.index(s[i])+a.index(s[i+1])*44+(a.index(s[i+2])*1936 if i+2<len(s) else 0)).to_bytes(2 if i+2<len(s) else 1,"big")) for i in range(0,len(s),3)]; r=lzma.decompress(m); hashlib.sha256(r).hexdigest()==sys.argv[3] or sys.exit("SHA mismatch"); open(sys.argv[2],"wb").write(r); os.chmod(sys.argv[2],0o755); print("[OK]",sys.argv[2])' "$0" "$O" "$H"
[ "${1:-}" = "--extract-only" ] && exit 0
exec "$O" "$@"
---AKB44---
4dc0003t0j=xj=xj=xsvx0e2rx8vbi7=6vwfl[6/dbviv=cq0=7o;i3a1,7k/170wb-7kqym6;n9;9ptjijx[rexlh91f-7gkwcbiu89xgx05er=zd1=oexmgimw0vy[9ycka;1ess-=eh11hcwb4fal7907cpng-5mgd6tm[t8ufvhyelxh-8u]zqv[1.8q2fe0zp,n
4nrxt0gd0bwe6236c9pr=qjad.21zwhjas,;gdxlyjqg92nw0//2y1a[lxllejw6=4bzjx,n5kw8.mk6hfwt2]jlu]deskm0rq9plray]j12tlnnz4q7;tl-6kcgg36gad0mquyk4,k;bf3r2m/i5,d1.7ydc=f5,/u];2x5fpee5[lf[l/nj5dgf109dojy46r9,12y
x6514gh35u3kfk9zugze9]o4of/65]vbsw4hepyw8tk7.uk;naebk1savdqy2g,x8yk0itu2ngm;9,,n/.afql0wr/-5q=dql7pfnebsj775=u7kguarulap=e3n31z3nshwqk2s2wphpgny/426s;qg09v4qi1]8-ulu;ta9u9rj4[1;r3-dwex88-etyja2bmh4g0w
gb4,v7]9jxhw02ndmtz[12k07]4k,s/5m;sel=s/i47gviwv6fsxr0zhsapxhdnfb6hlredpl1i[fnx/os3i9d5;hi.3lh4kg;m3l0he6ug4pxkop1j9nf23/njkr5,fd-st=cr;-a3fcl6n9[22;c6hl1o2-hkrlmfdqiagon2en6m2c,li5v8w[kof9;x90tns422w
ihwaj]eslraw9=cwa60t8egev0a0;;4.h4l6178sxldv75edlw[sclh5-wy7t21gm-dhwwj]ez9wm659sq2-v[062,rp2qbgjqoxbzmfhf.51]cv35us6ohm506knsthhewsxx42akf7.d]kqab49.m=kw1bdome/i8qcq;hjo=o34rv7khl1uzjvkkyqt.bbl]nsaad
wa39k7f0].n]ml=vq=nw-;isfbel7bzp,es9sxrnt2e2t36ghl/pu6wx-nr[h3wr17ijnsrnnq]2u=nst.t,pv.7ie]e6s7nu9[a6zrllja/n8]d29.ry1gdb6q-1/m6,4rc.qs[u==o.1ghr8g5ey041as5f139qum5.wr.tjno0k98422q-6u67gmubxvyz76qbj/f
k,oyw1qe6ul8emq86raedo6t,0nplh=7htrr.]1wuedhuths6c71h7h/7gdgmngkdtz9ul16enkv.gfh60us.xpiq82mnqh5rtoi3qqyg2=7/[tx95.kv5om1u05i1dn47;tex98djgy6/ff5m1megfjj;p1qnjg7los1[nqsq6baucb4]19=pp9.nmje7i0yqwqdo0r
lv6v;ltc0sda4b;wi5r]-e;]2-2v8]0-hq;rus00m/utivkllt48bgaupk;jc6jl5inz-0t]7kdim0vz5te-l55p-jwn-9.xej]jpo5a75owlk-h0d9jepm01[u3y/98c2hwijw5olgcr0dom574217;=0;dmsu0ng0-zw-gvgltco2h]k7oe71h,dej-gn3ld1u[dr/
xi-tu;uhfgao=th-ww9hh]m9dno8hv0mlsi5zgbm7s[6[z7oh5htdb2ag]mr4ajoxuvc/xjfbt.xb5/no[qf3xy62d06ivvalt,re]t34m86jocnm6soj3j/pcdbmys3[rn3wue2is=1/ih]jv2tm5m396re0sc5fjk611gei7k5k5c8lobukknvxv1r7,fv50;5nr7m
-xpruc4;eoar/-g=7id;ddtv1;m3ivviwgh8-bdyg2]htwm2atu,]gosm3lqa.j,g78hvy[gfdhrra0t6kdbz5suxbk/sbggkxwcf9og1hcdz,pk71hzc/t9qc093t;4gf94td65zr;0nv,pzwn57sx358,a=7cy46[tl/h2z]n,[8=xm01lc3igtql=18;d]qo8n41z
mi5s.m6]adljcyxr,=9/mekd4rn2k,65-917caiuw8bn9pi;0ttqwa9010d4t9r2hu6phf/ljg,1.blva8529r028qti58jm3dfhj0nvyxseoqz0zjmt/28[bj5p[59=kswfom]wdrlp9uep0e5g6w7ixev54tv9hw4c714snk,rkb3959obvj,q3puigalcd685m;bj
.5u/bdee5vv1hjvxvf41.lqk-j=z9/j8]2pmhr80xko1t.njtqnyanfxzvi]5wwrj2=qc03jlgk4wrz4rzi.gwmlapld93qx511-7luq,7i6ol[0cd-0eb5co84opp-e59nurqd9sc909fo2j79bdr/47.frwvk7u08v9t3/jh,[ui;n[-wz/k9fi/9lktestu[osz70
av8wttsq1y852]qpdx,71[=jtts5[tlt1sagpkvtery6m1efk,6n5u[jca]rvepzuuus1txje;4h5wnxa9bips68vtqsuh3q6-gttd0;rh6x1xfetv]a1wgxl13[=4qd6yo0r2unvd/c57igw[mhu0zxjcferzn2za7mlwyd,/tx3pvpaduuh;q0o2ik4fgxihrkmxed
q47pd-3nmahns.jjxlk678j;nersb4mhgh8[gppgexagfo9dqp8s=cv9nlfc8wwshui6xu6ss3y1[l0t/se4d/rt1nal1kbpu3-7cdv.iut2mcwfq52tbj.udy93[o9vpwvzn,th8ud4k2;ynbj9iflg5r0vaiempeun/vn4b/w1hn1f5qxr70/63dplcps9wywjnmb,
xl27j41gl2i/fj-k27juh4f[kd.6dc3n52ps]bsp4,x0nuelsct.qmjvbs4wz8xzf=93=fqwfgk-x[q8t=02ue8ip90r;aguegv8l.fbf,l0g3urp[2ucbwrf1v,gyavjo8,hxi/ei/73lkfhu3c6uc0tn7z5bqls;;6p4k0gfofsbt9ggewains0jvoy]sdnx262ckb
ijk/7v61ly/pu043qg,gc]13wj74if0si0ijqenm]qkt4h.jf.cnyv17jm8a-lp27ixvbdcwiswcdiqwdl]rjvug=h/jnkuqov26k1y1tm6k6-cvb5h3h[gjj4dgvr.]fs7psbt,]pvl2a[k2r5fu9mmn9-3sve;7ew2uhwk9l78hd9i8hdgzbh[5jw;cd;0h0bimkjh
weofwmie2mr1b1owq6vbho0at8p46urf;vv1i0xxwatjwoufdza1y5v291s1u[f3uf4wwod-aqd2zfia17v[i56r,=28m7ih58m5-u4e]7dfa517q01q[a;9b9ojp[btmns6r=xvr[6/npoj2lgl2hq[3j3fho05uhb-l6vi6-ofpirex6]4juz86ahgo3bb0enauicj
rq[cbx2j4of4cg[4k8sixwow.eqkew[sepm;8e;7rz;7ujb9op9vc6;8,8w;cvd;9[4x0zbzw96nks-1xmih;a3lqhiqd3r2l4ncm1y2xo7lzek9c50xgn1gh2-b5-jcqb3ecw0.nqcr448agfmh4/g7zi28qi8;5bxrm/837xo8lqyxgi6ddabon1cphy405k..pbvn
q5ovg5cl7afceeek421;tdze.vmj0v,vs3y3tss5nd[fiko7if6ehej238wh-rtoctjflebrlmv1;wksel7a04r55tvaun,qeztv4i9.1frlkzt46ctitfjl9wqn3c8e0rvowmo]uco-o3v8osr,pw873gudewwke12c7,h80/ftno6=1;=7n4tbxulri]1avfd0]oxl
i1cd9juznehrdgpchskhx51x1if5anjw[q,t6/ael1xca5mesfy4ddh--cbq88sa;;dw2tly0w5hx;ry.u86v39ajs6z1xisw-,98udl/qy;tg.n2ybl;e,fdf/s[c9bxdg2lhusoqrt1xe8a09w4;r14tmcahgxo09q3d7f7/p4pjb3=v9z4mypq1pnc78i6jc1m[ub
ge0[hacowf99mfn.t4-i,sr306rfdqc2qvp2,pnhe8.sya20[fzcqr00f-6v]hd-ahtuk=162cod0ometsj/1le=n9cokhcwcq/tx3bk]c9b-mm4c-12hgkmwdvhr1olq/if]fm1ajxf;/h9l5e.d97l/8lh61=o5tgq5,bao23eq780-efw3rc]gqkq1,ok/qu/wmru
j]ukgxftcyw6-/mmk0.hp;e5shqsf9-608tl,u6.dcxv144p,.p12561elswpdb[deps9-cud1t=e4uurn=n,jera0pxs3]8e9u=o0fr39c9,iclvwcrm39j24shiu3=65acvga,/k[0m-z2=v5a]2l-c9grsf5vzq;6xx6alo4]tfif19iukv7oj9/,eggp53xh7gtz
jk4tgq1=x5-c9.;exi5t=a-g9-ov4vwt122,57wqnab.per5l[jbnqad;f9ltm4gx4f--bi/t4=aep2/fpxrx1h3axgq4v,qlj.62fl2qp[t1dudzx4[ul]2fc8uoomc;7[oe=gjv4nlv686s6ylq4eh;4hd5.vs68gobipik5.v=ru8z1],ngo2x63]jdja8/qmx26k
wp.9d1zi0afrtulrs8sg0qhz6m;frfg6catnya.;jl-1bs9;x52n2igmdajb7hdkgi]d8.b3ef1ghxpotvtc424=b[z64jq8;p[u44ack.91vx8ux54n5-ks;d4c06;39vq=dws;pgqxr53[527,mn9r2leriiic9i8pxwk2pp7=5e9a,7f6q89.u5gbeotf0bq]p94q
2hgz=weiwy34-ic0vhkyjm58kj8m;gnx7v]bvmop5jy1qec6kfg=vrmaj3whh=db0s0t7f/kpnjzr8drt=72[0rrgwprm;j5]acqi8n7nc283gf65822o264k1us[0[5n433swr,bcbz0vng67cvaijl4ptik9pt[p,cakg2/s098wmj5j25;9gpyx502r1u72usyxp4
q=xh=gi,qhl14fkr;/9sdmw=vmkhe9kn/sdbsf8vcq3aq45lswpd[2nz6xmju8zdghskgr6;bm1sysh0mub,ia[ozcnm60rfoj93gm600cr1huum,61qn6xzk;00c=etew]rgg-lw9gzpjg.fe[d=v0z.4dmj.0basp./d1ziyhvsvc0cnzaft74b=vtktu-wflj]=f2
-6vagpmx/8kb3fjp5[h9cex966p.ibt69p6u,k1nstdrcy6e]7k3r0oecv9yb628hjg87]l064,84z=tgq2052dpjr8v]3hk29,-w.lbdcno71lyp,xqw-v9o9261vhfmxr2/ea6b36i103t87utx9h1p-olj1pal14npuxf;62pid2s8uocddkl64lkantqfvl4j,mh
flway05;gd/99;5krfmnvij5r[2e3ck0sgftjmcp=lf,ol5bnh2ggu=6c3fo3m0qh3blj./wv1n8o7vk5cvq/jkdonc3m1-5spiwzu.-5uldtwdsx8azjj005ek-4e2hh9lrf.0/7jow4j-qybhh4vmdk6k6/qb;hhw610xu6]mjhpv1klr7zd57[w;p4cbgtsk0chvb
4442.lx7-f;u3u.my5c]37l8lthl22brx56dq1t7e56ya0iafkti8n3og2bhui64s/kqmwwm6v0pv0k1a2biwl9owoe9n59sr27ty7h9v10sh2y5ls7q=rxd8sasp27[bjuua01vy3orevnbwh[vc/6gqfy-c=jh4i77jv3/j1pm8vkw,pflf30k-z041pjoeyun,9j[
r3;;q.ghtyd.5vrmc8u1[o1n]nogw,029cw7ck8hmp5fzfoyk8hn0y,b=]su41/xvc72iru7kd.fqzpad864tb=bbww90]f8,d,rbf37fe8rp1lq7ftvn930n3n;h4gpztmki72js6sb[h457cnv15gabh0v08wvc0[i7rjojiupcwloijl2srgwn,a5.vjyc5-0c6xr
8[cqhnq53cav/he-=vhjumhux[r.te92h1=8hpa74uf1sfctn]j8/6c4wwcq616w4nvgs-mrt2foms[/7.cgpm3ih2,.2061ibh[kn.6voh4.=7a5kr491rk;;6-[woblf.0yut;bjd8l2fb1v0u1b3692h6t=jwaqiwrp7k108895[8t95vsv2y=do-tq,i52470m/;
rby1/u8pn5c2bmoa0z75hw=rf[xel,fd-suv9m;ikylvol8797pulkdf;aswlj=udngsaj3ic0s46giofq,3wtynxolnyvl1dfp7k=7[,w]cia8bj9i3wkg=dtvs7]ml85b8r]65835,.mno1dygfa08.mlbp4qp8ar]4t=e8snjmgiw8haie0x9=y3ts6[e8-=aivhb
np9g4;r92afc-l]t1y3gqhv8-k04qjp9l-lm;j96adt54zvk,fv]fq3ks.14/1kanwpizxe5969wifas]hb1pnhqprm2520a90[wa9s68.r.uwq-4s[5t/8x=6h8fzt1i,j5fg2uwfe7612xk126bld6ynucuu2uaauqpd0uat2gbgnijuqx[k/;u52p11nc;vtmp/=u
-;53411/o,ux0h5gh63cvqt7eavt[6juvtvo]uo/dw[9rnx8=f2a]2npaa[9f0hlmhtb1z,nmik5jmji3gtu;9i,vh=[h9vseit;y8]yqnvhwgi.msz1p]ewm6q8e6du1mpfkuf;2ib]s7/38gjsw52ndr4t/kqr4ui=21xfr35xbt2c1lm5dvr;1gf6jpl0i8n/,g4w
2;hnq65b0srj19v55kni[8tado0b9ik0o3=0mppjekr0fv3kgg69.d4;kctx5jbr]luh6genf0.s4p1gx5;1exk1,3k2168.v[7vnjo224ffqu/j1gvd-j]jegit5b838m0.6j4f,tk[koylnc/1hv30kwg6lu9ec524iby9o.q5kkm[57wns2g5wy9q1flbcchgfxkh
puv8avouiiw-zhheiv/uw4i,b8[zdn3xveihv0excocmlq5pbo;w0w2tk5tjr6v1n7b5/u0qz4zhezapkgq[tbzd6api8wn5kgdsqpmf]i6z;ma[cvktu;a/y9up7qup.ov0lnn18dgki67,lsz;u3m65c0/=2kc2l;8a;hzun75t5e6[76]n8tkvyhgsa87znfm1xok
gqtxlt8egfm9mrxkk3.fwd6xqje-;1i5n/8t[ll;9x[petulrz4p7g64nb.97en01l5gu8sbd0b4phew3[zd.-2-d8=afng1bqi9h7/]78vk,]0h;moeva214h8hrlr;ukdm7l2o6nonuf[qo86q999y3g-gjzp=440v71tb8/9rmk-r467km9j8tvz=spfj[-i4i7zv
c.[jvl6s;j[h8o2au=qz,w9-4yci2]157s.1rv=fuvvtsfm-1g-0nt2o;rg9oows6rmrcp=kc6=92=n95xs]tmw1;xr6jvk,iw0n]o9epkt2lsgii;vr,kgg0kr5xfw;;8n-2;,ri68w.a;91-zh8jnjtu=87ptlnix=zv=arprpvb2=l3hp9fuh,yx527eowxbvtom5
v3dhrbf2.yjz8dyqsjmnvpjb6s[mr,zk0,i9ro-8gd73ma5fv1vtma0q]=k3k9[vhhyknhe/efk[vwk9][6lcchpap42okxzsfstv8wttjolyk7o16i5qhgk55an78c52y0bj1/k5,cx/t2uigk;fixkmkkntp]27q6szbahih;ejej0fhgyqke2ggjmqig,oh;ngo-w
.j6kjb4r2[np=0xtxoh,cd66,-w3j4=j5efgnei/0i6hbnuesy8xq4z5hi3h88hh5kk8k5.d=1n..c=jb7bn[5uap6uur85t;kid]36w30/8]e7=,803cgfkm36,=gc]7z[4kjv0j1,jjyjk]s7z5k2lw3q3od9ovnk8ajvnl/m9rrr8ecmg/sobdwv94owf]6l0en66
v64667ae7wu403i1,xq-qe0xfxjt1zmdw7z0myhmg0nwg4/vv/=vceabul=rc5hr28mu3pkia;po11eo,9[5r2jpdjg-g5wwoziry62;la37e].tk5n,,3i]dkbmuce6xf2e9ved1.3r]5fav341pw3m7xp[w94v7d326hf7en[i5lvv4ev8nkvhmvazblbtj1hez04.
,4p181dixn2ycmfj7jtx51orlwivp.hwi.e[piqam;5il2gn2iw-nerd4csxn895lbv5cepwn1di1emdj0hwuw93a07ag=4wb14ctyetde52o8ehhjm1;dsu,w1rx=px9i9794k;6,ekgd8-1kz81m87,dbcr9oowd53dn9]x7xc55-fgmc,qqs/uit8a,nte1g4xdgk
u6j95n80q[pcm03;.r02w,0pzmc9jt0h63ic;gbfji15ctjn5k7/bjlwf/f9actmlubn9egt,0m=yh-.81df3sw25eqde6zggfhyx13lq]g2g1nsriuv6lnhd=c8gu94xs1p.-rgbhgl63u6wz2hem]v9x.0w;mxrki07okay3bd0ix,egso2xbl-ah15[5g=11;e5;w
8]hq/fhw8r1]m3]phgcy5s1gp.r1quss-rfm225ryr1hlmfj54/akef6292mhbxwejd-2uvv9j.0awtkohp/3x-9r6k9n0xyhax4=e37sl2q2hxtgg3-[djc7;.aa.ify7.44vdva-s6al]j0s,la/j[tir[40ka-158.t;=7[lj;a8j7oiwgy;vs=ig[g65f-6u9q56
c2,mwmbliq9gs9s39w9gwnoivf[149to==i,sazw4s3tkbuf4w=w4yvjfh87vkb7x,mo48ao]jie6e4m83eo;o412;elhbed8tochu,w;=4ixig3umpgb9h3q4mvfm-r0d4]8ehen./uc9b;0ur4d6jia=sg8f;81k-tw24gh7tqxigeeku3.gozj[lfnn33ul]8qwjp
m7o16sljc[7n7c4a8e7,ip74be2=bd9-mxifugio/nu325s21qg8m7h48,.04oqal5c40q/cwhxd0h8ibjj88jloui5[t/m2;wsw0rqpc.tka-azu1us3;ql0wxbdcgpa,[m7yaj/at,9mtpk6w4k9xp6oojw606u4c9twdfuftnd4=,wwt2l0x,81-w63.8=z4v710t
7j5h9idftvrz61/q71l,.np2rr46o36y7d;nt.e3n;i;3i4=3pde2i9fbtmse.slsi2h3co/ct,uv60dpvj81yaqreqbjo69hspabh19k9itwial,9mtxfrmx4mo,0fnht0p0.qwvcc]qldt5dwgc32;-ii88[pq,vifvb4[f730moup4vq/u[u74cohi31[ji]21mb]
bhwhl-x0gzdy56p=mhnm;dg]amdu4-g1r/e/dwt[n=oe/47s.5rfe[7ph29,favhtrci8wsx48u5gm1a91guwp1mdi91tr8v1ny,agstljnm6xq3qv/j92ir0ds5e9b7q=qrhb0upb=ib[a-e6bd77tf30k]p4;rq[vgocqoe8jftoek6/ncu34;jtt7j6t3astlt[61
=y2dvr,cn3udznf52j16ouyw858y]64gj2[b09ad01eqxrymwawksg-ege8ga]pa4foaud92-yl;ybhzf3o13/j57m;qiko2o[1frng]06zhyoxbl1aqat96u=q.v7s9iq6c1/ulzi2.ob5gc;4d.b=dgicfgb4fr3zw23]22=05pr3tf6,k17n;nslgeld5t;lbqgi1
w]bkwd2r795kjuvot-fhqb,b6cf1y7ostfd503sn9;ey5on,g0ivl5uhcdl;fs.06385sg5dcv62a1ll/kfb89oql.sbk2l22d7fz]lkdhl5uph8xuastgiy41-35=r7113eqaswoqtc29-qfi704iu6yf7-12as3vt1,o]-4ugq2go]do]bl=dkp/e58xbmpr36k8ru
vjp-8j9rr2og;e3=ej9iv05d12e0ha4gq;n0mj1t5rg28dczfp[rx=-ney0a=s7tw8b5p87j993fxmjtlmpm7bsrudwhwe9mri7d661m7nv,h66g5;ldvtwfr6xxl4rj.hbjgqhov2[vd;8,s2enhw50z-u0a0;16.ukrz9rmi1sgnf2x;6wn3bf2c,wo0vmjjx.bvdk
q75l-nnk7h62z2gnuwkww-56gjtd,jmgdz0tjqcnctw38/h1hhaisrv[7xx340ex=dy9be5lkf6i=qn75ky2fecvos90m8uf2wrn8dg2gi4j/6o0744ab]mgwam[,r6ir2[4ah24zf7tw05p6wpv-b8rb6=d9o5lw1ql8gnpkp2u.fk,skvqhjn3wo8-a8yfs1d0;5i=
fb-5y5a366m9hj541l9]o9lhg/i1-7dc]si2uck34rwu/ohs6npwyt6qyj2lei56qlhfp4,wd=/81rf7.q41lbm3[0mwca9le1g6.p1fgmv7l5bj7=p,.bdfte9161v;5ih]h0sv6y97jjhc24,4kof5r9fl6dilaam[sd,8r=y4/prhfg-0ge.8;/jhde./newc57p/
-0[xo3ft9u5t0h9s1vlj3vl3r6bma2qx17fq,1mnfe/b53bs9ilbeow4k2a[x2=3a57t;]jywe2t6d9cu23umwfb3z47gakt0gw]25lv;zd-7p[nrmvgg=7i,pfi8rxa.gmn1vuvas]qa=uqh6/4ucs9,zj[27j359/rewowa3.bv6,1e1kzzgzj2q11w,o]ew04k;4e
8;g23nz779rpf/niv9,yu5xny;0pn8kba2p2--m4olnk2o[tyt0fmp2hvup2z]7n,o9wcd8fq;3y28[,lj]4,dc.tq;1eadx7cmat3.q050dl5vu=ogcf2b0fe14qt[q3tbve]3]ykfl7=oj26qjhp;4a4;p-x0[gj78csnre6ujdg1324vn;pit7sphn7/9xnvarq81
wbl4-4oky22ja6ibb9bdtoz9bc9rilo;nu,qk-.n-zvu.sdrawfxv7u]251a4agjxyjaap-p0=vicur7qe8nh4xwwgqw-m9p7d0da2r2bqsmo8f4emlimo2ai3w48zgw/jr]9=-d-w5-4t1805mf,2dmvl3xu1turhxr]qzmnmqr1zju31ireb6fbyvsbj-]7reu632o
u4g.b7.n94ev6k7jcr2rgib9ef/3f]]7io2i82qper056fm,8c2m59bdfwl=-81k3c/6/gvklcp=fp=43qvn,0nl1ezdki88[mbe2cr13xhe;6q0izan=39p1nygs3rx/a4/mj383,2aeq0t;1;a5x,53v8][ig3q5=uwv4s[tpyxt[a;]iqra.ukh57c=lgu83vfxlr
opvbvhc5wnqc1-4sqr.eahgp28a3]ihwn9s72pns3r4j4xv7fziojhd.qys9xfqtngnqery0.iwp/62zsg18f9xz17/4ldn60ot.3xbswbr2m;8e2g2da-ld7ad,]qs/cht24,2ou8[tatssi,j0mi724qmvfz4.05/qs0vq]f96idjeu.okhyk1,ux8bp]i4jf.be;-
npiuisv=9fpgpvt7[dfel3,me18l.ht3suqu7owu9qri.9nijes0eeu,qq859in9wbvvf84ccxsmum4;x8lxhm4cizd3h935teje=5o9y2lc5l2ahujge98z3lomx-669ac=gw60ltpbl6k,4swl[w1lr4kqvzce9k8w2w]0e;45tbe9tr0=i]lg.95,6aa=hwowr35]
ex59i1niharyto5i7zpn;gl4-sp=ljklkkvbc8k1lzmo-2wh30yv9az28pg811035l[e]vfcmfm/i7pi,9qskaxetd3bwnbb13v6au,d340i=2lqcj2st1t1z1w5h18b=kpsi70crjhfvcubzba4h--fik1,/is=olj5x.0ner[.bv76.;b9dbhk9sap9kw6nogvkdhk
4veq1i4vp1vn0awaw0zwqxex57f55hbpv6-uj0nq[51jkdm7xtept6;ius/24ue7ypakp;mkp1tqfpze5y[tdxk4s06vb=21=a4.[wj57tn62=jx-d.lhsnin.3azu2;v
