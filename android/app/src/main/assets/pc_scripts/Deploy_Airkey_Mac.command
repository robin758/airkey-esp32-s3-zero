#!/usr/bin/env bash
# Airkey v4.17.1 (Deploy-V3)
set -euo pipefail
D="$(cd "$(dirname "$0")" && pwd)"
O="$D/Airkey_Clipboard_Mac.command"
H="620abf3693f9473bd5f0d205cd7ac1d7d7661b8d7301f11d68a1f2b2919f02e6"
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
ihwaj]eplrb/0o6dkq5l9xboq9cb2dm.q1]getq5j;1f/7p-eg=oa7kaa8q3m/yhkwch9lctr8dowgw0wua-co2vgqmv,8hpsmi2cj8el40wn[pu;waf-f,;t1mlb/thv8o;po5t779a-6m[7us0jh5]87nx64xix,mg-u1nc3d1c6dvcj1udib3=/fovvs3u256xkbj
ill=3yet5/1vi9jrtg7hiflh4mqped,sfjdpx3gvv=ku4,8]xtwuio/dan8,31ayp7is,a0wa41l1kv2w9n274j0r[6wbz2ryj1efqarc.u240i/r445uts1lb=3se-7=q0fic81b03att0u00=akt6m/yvtbveu7ipxxj6k1k//0qe3sfdah4hgg3.f0.4q]g51f-li
./21u3nmte,g20he;m9v4zdl=w0nphshw79j5=a8jb]kk-]e5sxglkqbf3i2fp08i1igtt=ibs637pf[p,hez.vr9ubu0w83-e6c.7c,t;kfwy50[v1fu41ff9pxbnspdpj5c3ad=f4e7/kj20uri3./eyj4jtlnkl6zqxuoh/mbx902luq2wkm/0k5ir285o.3;40.a
czwcifmto5zt43,ctt32s6g8cwsw[/o[eozx1kw78sv,3qab1jbar8q.mn257=d5=o1c[3t,84=2,o0we5i-0dmh[y8h578pgz4x-yajlib3b,]wrp7waav]nilngkx=m4f]qx66hcgitr185k09i/83940gbkrxes7e6pm,etairycd6ahyh-h2vs1]0dbif/34aqgw
[q;cj0ha7ntzv96v3,1r2i6c;1heub9341dcqgi44[;fpow]6brw2w[6dhdsvoebpgzt3u3ed8[p526dy[2--7[-5wda97v4ctpp0rx8booj0e2-7v,9azva5v-68,3bqgsh[ke5o3q42ga,m8akqudc0]uitsd3v]vfy/k0pniorsj9,zo.03n6jqdp3veos6bo2avq
yshg6l].ou;i5nr]jo]0i9sv,njiss8.g5[kq06gh15eudskvtl1x2afj=kko7uj8tq]c]cmlobb,togeswi-m4e,tum9npr6dgw49h/93i2d8vsar75a,;7=cd[,krv9s8i87d4db6ak..7j[eb2x3wcuew=isq4suztx,blpuik80bo40i3=h/88aihn-xjvh47g=,
b7r8o;ckvcmf6riu/kd3jwgvah.5obh]0j/eb8ba23f510vxgu0r.ad/=t5=nctk3hgqswcqb,o1uan;4a68kd21tzw7a9sbg,di=l4cppq;wz.ixiu1a7vtq0ho.=t1p4[wln]bxclp/w6i0wact0r2qo3bsgw5v90uan7.tgznubg]wq8m9l.e;9wi]3nfc[]tvo04
h7yt31qdny56trmkorjqoqj6[pk7a7h57epb=kq=jsxo4e1g[cuyx4mf//7z9p9md,b57c5[7gg02u[78rkop9ahtjt4py7356sh8u,ckfpza2ns0jnn==cshq1-44bafhq1bjrhv;tifib]4l7k0ltn7-k4tmh]v,ymm0avnk,=qd2t.,ktvwoplsq1vira.87q4n,3
htig1i/26/.qvqah]tnctvjt2ux9ugw6ucak05g,em[y1pdv]]8kw1dxd0[l131p=ld89rjtmlw8,9h0i68k,-w/nm[.e407sefs[pire-c9]b3q;m.,ns5ke98y[hk1g0pd]9fn937ef[7cqfe[w2ow6icae9izpvm05u1gudb0kvd=n64v46r;srz/k/5repn[eut[
6z9h1/g9xed=h7gar;aidc]j8nthwxlpne8[eq]vf=bi3rqr6a7k,oav-s-e03ja5mbiun.sr8xa1mjb-iyncqi4o;d6wdvkobj5-9eb/ug-0]tjo-388jhi7x8dilg02o2oxwlv]yk9zhzucbnppmrs,45=sv01ne3gzl=s4]gt-3coabeo1bp8jfeai6a,d/h1k[kn
u2bpordhp25er5fb1k6r44g/ls3lnnjkef9h]wmym575twgipa1fjeggr;ju9oejkn-1ccvpko4qwwcla7x1o13bdjute883;t=;dnd9w2puc3cb2/9t9qaq.bb34gamm11/tecjctamcicggapqsgkw2z48m0ju8uit7xxk58l;g5kjzd72ckufvf[4;-r0bgnkw.-a
];h8=7kj0v1ovowq39c1ub6t/avxyeddv,dp9y6roj//5grw=trh]1or6a]vhs9iw3e.07873paj9k1p6rt4ghdgcgzmjcu8]20zhs]ex7go3l3c=0[/wu9gynpnweb9i;x90r6kml5xea.roj33rac]1scx2o2.=fai9v=dsdd2]8mx1qk4g9gpuai8rzlvh5x=h3ro
pnrxbldvhwt;p7hn51j1q0zo324w[oe0=jzvnjih1lgh0l-av-6v=rl=;ryp68tmwr6[bv92dpjux8xt8223u2r9[=g[,ip,iiuv/a41t52yil-49[25qbz6ebzwzbqnsq=6j/1d,w2exagjwh]gxluf3s,72]l0mug0x6qb6x/k/fjatphv83=j]7gc3s77gy,q-3d/
hbclo;yjc01px7u,4s4u02fp7oge57nwz.20p1htf,kjp/uw9jm.4]ug1/c,ojkojmy9yhhy=3xeql4l[y4.qbldczmxfdhpnpa=41i43ido0805f=-5qzkfur.pq0esr-2iibwxiujsmpex-t.jdp;ka66400bla0km0tc[1bgusly1x8l[cj]8kgi7,28c,wetjpt1
k14ep15;7t,rknc=-2cngn0vsn86,m[mis10m3pabu=4pz,9pqfogcwknh6de]5p;kd3oqmkjxc,,i6l9]zvpkouzscn149xq7nhartac3juc7kih1hq210kefieircd6cht;2m6hp5nfn.oponn9fvm85w6f/n;wlham9,b9a4p3s=83fv0snd]6g2pw/ak;41]k5.d
t1-wq8f;17f2v4clut46zs869o1jw68=r6]24oeiz;cri0-fo.aa5;qcxn1vr9atpdedax0h41=mzbq2.a.0q7ti;skpb2di7sib7ntxa4fju.71[u5,22-cjxaj4v7[p2/ng2nte8x207.,w//pg=3[hb5uw.c9/pv3t74wv08i7;r6fe4[ro3jjl2oga0u13xxbnhx
[ckv0sykd1x1u7,,swqd4fjua615o=.f6llfg0,;pgbr1.bplj[;2blbuyxclf.d4d39[f2/jxusvzlbz;lom0ku4ai8j4t44f4;s7jbz3t]s7z1w.kr=qvslxvc0i9ngyk=4iqv0lqd,=8wh9x6myehbni-[e8jjtnv6lrbzimwkgvsm=mhca]=5y4fpgb==u];ekm4
9,n5g01,4oajd9ne5k1=vycnlz3-9e6ug1;n2l1h4gs3mwfk02j==t978pi44qia3f7-fs;p/1nd.mukk=axnzalg1]3oa[59zo6-6px1;u92.0mqidhf=sj3-47xxb,7laxu3evj2aeaqucg9r=6ngdp[-u6-l8w1fi287s9666jm7takiio;ilbj-[p4pczax8thw1
sja8kxcu75mwhuosuavsi5qoa4[uwim6td[[awillu46imgvat8l0.ftdmj,ko,sid4a6qnchl[4pkwjtrw0k=sgw4mclr./dgjin[ckrwdgpterjws5l5h9v91azyoghryb8f8l7ofa[lm-eoswmc2u1tscc2lo6nwtz6k82n8ktg6vi0sh2r1f,[7.s7]qq9e4qd31
rfmyld]7lhpe3chlr/rr2k06ueq]qfoklzv72q2i13974biq,v7km-wuegtq0xber/bn394zd3iiveq0j0qqe8zcn]nxas9yrx]065=7r5xdk6f[7lc3ayi/k4dqq]4ty4tuq0pe4t4xzcu[[dgththe;/e8.tm.ay.p4ght[vvfxi3h1r24gwf1bn72rsuq.kp5bmxp
9nt77fja4s4hbuufdwgg0l.h8kcz=dn[b]w1y[au-qopdcj2aeju00g8osopk.ld;k2,7./0zpbzy110lfwu,r6im8[uhfxnjn1anfsrvdn74owi5sx1vvv0k-cspvzhk4fivbvcr3x/3civ=jt9,7/wtztm;xal5pstdv.0.z6h;l,g4m,dxbei1xceqs4i40228g.m
q[m5ueo8/un.11fpbel;7puk1pr9=2i,fitn7zma9clzwo6]a2x8dycqlh6wiahf9xwzza1fhya4[4vms5-vcj6fmj6cs3uo4hbjtz40ls23nesqw.8yuo2[s4ufoie5p17y6l57hjdzis]sny]6.4h5919[2g-4wrkd69c7c7[u69cn2hbrwmapqc0ddw0]gw-qe[c,
-mnatmb0z8g15cdtlt]4spx15p,iso7x-,0e3ejn3,cqohmx1qbisyob-udp.kxsq3i7htje394su/8ejhq9/1.o2og1yec.yfcdeejb.-2i/phuqgw6qsqal0zm0f9ba/s[rur=j]po8rc3hd083;6bq1sc5d7294ge/h1iqg2wcer55[p0oq=e7wos4,llriramw]m
dxhh63]v4byh.kqgq2l96dclrfifb2ycwbespiabt4g1lo-i.8fxbtaslqpipm5/vrs]h1oxc8j4v5xkbasktgq4,njdwafdmsmxi6jyviwl3=p5yso1v9=ff6g/sukirh[k[[frdgiybnub,=9o81qs34/wfk5[dhkogu=lydw/55pd9;so33b1q8hko,w1dl1n10wv
9wblg5svthvje7k56c3,b4/0qdq95un]878md4v8roa-ok8698wpvy216wi/f35p8mrnsoc4m79nr0lz.l[ha]]bs0hkds6prrk9;qtf741fk0wvzgjw;7e8r3,1y-te1opj6s4adrxus8o=q5b34d9kz27wnrc30,w639]dfj6nl[1u6qdv41cl]p8k/70jwtddd7at
7o0kcs2eey53fr5zfj,abux,8nhq66re28q=ojlvo0ypgz1g/vof2iib5zvg,pb7g8i2-3vv3g,o1].ccbhs9gdbsvdjr=feo1=p8x88nildslus9tx4jg089n/;v3/rwx43lf;8no03s;v0g1ghw94j356n[w0ken5l,;0xal4lb/51wrfqkrzkv.h4[6ny9p0f7lho
3o0c8l-d8-6aymaj458.5]cvj/2924oboj/jh81-eaj87e.v3tka6dlwid-1luul7oiwp,0p59h[vvc/myrl2kwsfo10b=dxbman2x1r4w6m.uxw3qs,3jtoij55=1z,i6g8784-ash9x[w7=gqp.gg7uizw[4jh.6;yd/;8v5u=;8ho80jc6w6ynrld0t1ffdnaa5i/
mvdjgnx4.bc/es/1nlev5e;dg7o4ec8xfq/;278uv.m/33kcfdyto13rtvx,btix/e4xz2ks7rr084rdz4o9xgzwcbq744qb9;-mrr4rj3[]9]3v3nee]seqh6cw4c51hw3pwzh274xxpdwxq-56]fr4cv36e,]6ggm,,d1xkbehpxp6pw6qhtsl.2q2p4xpc8cgl807
2lova]]kla72-a[v4lxmvwm,jt=/c,x3.-g3acn/2/0p36jyipmrl=qx.sp4wklkldwv2;f6xneymzgqylrdyb-csijj]82ow6qjevas3ixz7f[54mnaezvkm3i,ljixrpryuqqk2a;4f7kk,qlmi]utikc/[5t9hjhpq1cbbpk01fy1n2a.jfn,jur2gda88cm.uynl
846]/0f,wlk1arjhn8,ga21vqpi,yls3tfjln1k5vtosu2bvm5ew/8h,a[ei5h0whta74x8968cxxbjf6i=a2.ehg4.e4kw25sghcl1tva=nxjh;96h0bosvq;w[vm.tph-w3qiptc4xpryw6mleckb-8aux]fw[jvt]m9d9[o2eavbtlyjay9fxr82q2f395sq=v1s2
qroom6ep=6keo8p68w7tooiw53jh0xlb;jxul6oqiei5dgde0j3w1l5j[3e34;eraw39dcugam-eh1kcmf-gje0o]ffq6eve7/5gme3[msjyhixn=452.j[24.3g=,k6[il.53q6]u8x/8lkn1gtwhkfzc868g5l=]5,bgk=whgascrl88lvi/yr472p2d8xm5xt76e5
3ow1utss/0w8qcyn6te4dbs3pt;3j/3063cg[7s5vlk77jm11498c2235nopulf7s3x4lio9-f=cm=[kfqpe=qdsd-,ewyxp/6u=el72c87w7e,p729npc76=459ho]sg2djrv70r=91w04jsv9=q1rbkbk-ri]eanr1qk2.0lsdqu]rkdlfxev9cwjt0jsizn9qu3,8
xih583;xm3qrtv0;z35[m4p5[rr/[ocd401xwja5wg8xf4mhs6pvijs-ui4bog8o5mn[bpu26siixp4rg5tht92/,w.0qh.hqx7/jhz[kv/6[ic.1mzer7s2x.chqb=rkwpu=1grpw=1tjusi=ljqfoudn0vz]af7gpjvz0g/-sy[wm8wyht.wg2z5ire;xnemjkqwhf
d5vtbuj[/1z8xv55o2ng/7,7rg28u-c9rf9i7y;1gy67hq]]8fdp]6xk.gvmxy]q3r5w[3u9i=0vgfjofjjtb-/pvjn6mk4os,q6qucl0bi[00v42br=uk=gam7xtj6xbw0go=yxm-6ghhch02d4189uqf85eu0qh[4abv/9i[h29ppze0[dae]9.q86kcno5,qu1vpm
wp2n46g3btf7=k=5p59qp[0,;8h8cu6lvtjzc4wvqee9lxx8rf9ur/1hwwafuteeldthg;t;okth4m59io6z-u9g3tijsgvqf2khg52r=ult2cj[bbyx6=ki641ko,q4ppm00bq]pv3i[f6fym9ohz]esc1=ywwopwjfxn6[opr-tfix32n941m9w[ual4dqxi0vj4dj
3eu4t8pohv06mqir96.qmp.gxy2o4latq=ri515/s8h6gl=884t5oae7uxdwevx38k;zv8k37bfzou3suav63sdr2vi]p2.2z55fmh8yv0sknvxh/n.0p-20mgl;9m=0v2kh4xecnwgja6ix325fs3x;l8d8k4fq656i8v=5h460ypw9ive6,mkuljy,eswmxq0lkfc6
ngk82ccshm7cf[zxc=rd=30gw3a1tvl[6j74tp0w-90vnuesp82hn858psd1oz;ep-idp3w7mall.kb,q1.ycldgiokc0n7-g-40w.cr-0dj7cwr0ie9cbk5h8gd[-5[y8;8d9fd.t7m.f/.algma8f0xh;k45l7/,w][3e54h/gxa2,]c8kkmdrlnhjkr2nkg6vr,jn
fl2]re;t,8datv/k2s1n4889fny80k4nlax=a0j46z4dvj59z22duzos9ojrkqu.2cw4oad672o.qb3a,k3776n23rf5/qc1d63sf1np4ai=ark]i;vssk5z4ng4b8cg[4m/r4l]ca.5mzrn8c,-c2maaifrr3rc16k8=h57i6/-f.j2evrm;80354np8chp5j5yva5c
uvej46a1tvvsp;4n45dyl/5ijxg1[o8zbhyth5app2;iedbc7bv-,ge7iky39vv=d8boxxy9g,rv/p5ps=ya.-g7/apt6de4sk6jx29td-tbyn2u5k24e203i4ijqrt;i.wu3,jaurodknhc77f=mqt.9/rin81dk075qjnxbroo952kpq5ns9o[adjqdq=bhgnj356n
i]ero2n=bi2xf/c2nc8-76no3yek;8567vbw8cgw;8burj8,1vzo4h34uc[qxii1[=mjami362pcuqh93q4w81r3iq1;e2/dsw;971wycl8m3j1llda7kjlf7t38eh2hqfe0x6tm7/7gdhf8t;pu.qvu5gy6bf,sw25[j81s5]zq4ppyn2=;k6kp;mm;uvguow2bj764
hv;orkedr09d2u9a216ugqrx4o-fi5f44aotf65-aj]a/j8m3mp[ok-qqo9,bv2u1l3bs26hntfuq3qlp/n-r4p5nx[5d[i;s0dg3t]avivn,i3n8ahrrx3osr[nr0uulkp2i4,auc09vg3;ij,dp2g2otg.751fb;4qrp7lv3br8ebbuwgylo;a0jv469v3[d3,gq8m
8ib49amdmfk0405tq9plhiq3xe4/=m454voiqohbfv=dgrltk6mlyh4sunvi.]f,dxw8ee=xi]g4/ivckw.88i0khiwmu9xt4fc;rub/9yywlkw=ra/x6j,nw/k45bw13//g.sca1klotg;w3gposhyqt=4h4bof5d7,f729jcv],ldgucce366a66nqp6j053jq;qg-
t-77-.l;urq]whns4zn1w8nskp6o1o4odf[/8]qdpuxb=8q0jcu0til/dt8=jx-0uqm83hn9xu=wmd4oybo77i.wqvp-k2t1hhwp77aaadvyb52gxmta59gp6fk0x0xpsmbdk]guidp4l7mfqu2xybm33d2q6nmt=0xwz2b,p3.4-4qi6m,r49cd;osqzf,04f22;]65
7cy]vzd0ixl05vs0pbucs24l7sl.4ikq7q91vru]w8m1bbwmwar;90er[89-nwxwls;b]wk9v6atat;7z-2bfrh-0b69s=bc-pgfh21s5e7wgsp/hr0i04o;oid98cwmtoj[n6-5x5st1m8kfo8eb6]2ek9,ejx,vh=d;.l8e4f20/ntv34.pu27uvx0j11rc10c2o,0
253d0wdi2td16c3f/af;wh=gjmvz[0xpu=gc.bgynkipm5fa8hg6okp03hq84.8876d;ji0w7i0j4k5bs38ww42fzf=rjrtw41ckxa4=bi910zujupu-4cxxfmhrqosk5mz0ptq0]ovpl=ppq;j7fw4wugx50xg16k6gea0v6xq/y0g]qclm7]rr9a0oknvaq29hf1n,
6s03074jm16ugo-nyzf-,1[y5pep19h593a3h;5i7r29vlkd4s897.0a=xu8m]jnb,tz]8=x91tr5rbd[w5c34bfx4mlm8p084xsby8[tsq0cfrvr19g0019u]np7qg.sjuh1-[i5xh,2phrwv173j0/jaw9wyb3rg9v4xsx7c1d-74p448798er].9]vh2u5[u2o.cu
9i.po3qxpw2qljiu2qv0/d1mqox92gi9z44nte5a4.nlc6csxqh460=2sd8c/mz06anqfkce3a2eg;pd0m80gp=tacjb9,aowneyxd4w,0vlvf9pbf/hp35fwdv,6yb7y59mpt[k5j,89,pi0xugs.1h]=d/c383n=deu-mu5kqix7v5rxrt-c=tjc51m,m0kp-hksyc
1a26welle4.s;bdi62./77c7909a6qgk57cs,9a.kbf1i80k--b]lv3u2farg51o]q5imq80omlanc;aiacv7sd4/px0l8;ln6hs8uo[0/c96[4crbc[hlkw5/gca7zs7dduw9s.ou-y6li3-/9;fu9nq3g81jwqfqcibxwdsfff]o2upmghnoxzsia=h7;j6g335x78
qkma=hbw[akxo.96mqk-dxh1oldo7[s=n1fq5b4dv]akyv8nvgviry6m;atgv36w8ddl=qrprjglmcmr;is3e;mtz/b.2rjzpq-hsp1.lj[wp/xi/4378ov.gyw8m3g10bixth;v5gxpwd/6piwdy7xlz0bz5x0x,ht4ni2v43zi-hvb69csf.cb6drs53wm6;qg1]9d
f2v21][ki0f38pj0udn37qt4/jdx77tfkdj-;a.tfbs0leh3pha4k6yxjw5[3wu-8uxn[gs=j3honr/qzlvxwwv9tok4567e5pn.d;25hkk5lskjr44t.dg;i7pvmfp54;b6birin=,d=rdy;a8ouk/d8=i,bmboo.91pi3/fknyt[y3ddlccu[v08981zp7bqhif4d3
wmnitk=35pi77rji79aitbs4j97vu95wmzmu5vbrhwg.l[;db-8m/8dtuo11r[v0wxfao,4q.p8y,bs25t5v9qgp2w/a7h1wehv6sb0/41jk;ijbv1uicw4uf7a=.w,9o234=-d6;u980vn4[5u[40akcszu14lqev]ej.,0hhnkgeubh8ms8alniux6uxhl2ti/9hkb
eq2hmndlsf/;5dv2,wt8]iuri;p73xp/w0uq3kuq32dz[7ijpif5abv;[h;1eo0bbgfp/o=98j5a]43]xe2[wy.wffefbr9rp6txmsh7/e4/hdna4wt]ch5u45r8v-hm4hhl48q6op4n0v=.lj]s6wxfp1bsf-fhn3u/,6ix9b/0w0le;tavi[csh704ih2/9;hiu-xf
s2g,hsb42;vu9d6-eyketshzneqynw]g[8kj7g5wr61rcdjbgrjroyee;x69dd.ek]qcd7jgxh/5rb.pbd3obvl]30/c,qofevfq2w6hos1mm7-rxteu.284i0;co186h9lfdc1coz5t2xhb0vv2gd.nqdmqf5z;erm6.cnkyi.23ncpy20xii//545nqvn8yd70lv[b
=k8k7deswe/elf3,104;pt]aije]g3qvcxxx7j6/27v2r-r191ry4uitahe7.9rxx4gs6-lri]jikur4l0iv-na4kttjj0u2so631c1flq/qa1er[m9mdju26ptrtrw=ji79f2g;;eryi9.5.8w7]57umoqn/w5njh/[td8ku96-406vkrt0,z1l9c6qh93p87pn9e39
l5udazu0h41qfnqx].6o.4.n5.-6ehudqp,04-qm1s5s8l[jtdzwl/konn0rpnoh01ey;9]2bd=djp3se0.d8.z6[2k=6o[swf6s0tvtnomiq5q84.p8zokqw2pb/k6q/de7c5jcp4dpbl2=t4jn1jl6u68llo1kpddmvlch6/711tg8xu];r[n7/s05t94oe1oit=8-
;m.5a81xr]762ul/mvhw]hi]rc]2fnoadki3ed0yw6;w55nvdg1jwoy11qf1xijpfk47fie44ngqw08w,an-i9=bv=5j.ml4vvvmoaap96qplvfll8-3o,qa8skext2p0t6q3bb10us4svr2ad/zh33cw4ismwq7l/m75k8g9hb[hhjgm409y7;rdjbp]-x-sm22
