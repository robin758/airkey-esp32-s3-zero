#!/usr/bin/env bash
# Airkey v4.16.0 (Deploy-V3)
set -euo pipefail
D="$(cd "$(dirname "$0")" && pwd)"
O="$D/Airkey_Clipboard_Mac.command"
H="f2797e5d39f003a33857ec05f2af7abf0b4ef381f8b3a57b58e4567b77c27bee"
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
ihwaj]enlr6hkb.6pmeerxtb1xbpuo9g.kuc58l8jouixoa[6xaj597g-ha]uzk3ocg0vqt112xo2dx2gp]urz43lan;ue]5bz33vp09[8ndc1r6c4t7luj12szsmsw1luhg0e;lo]d0,wut2i0tn/psts;oi;pu64rp57;mo2r8q560ig[rsi[e7-dw]f3=n0.ny5q3
-9b7eo0r/atk/v4pq]8v9=0nyp.kvy4d4qaj4bs[ia15wgv..8qqkuc7lroj,a0hjjcrhz033bgkmm28rshz8te;b[3l6sd2yp7503es;tsdy3m502p2-.6230,1dptck-60;jrexb,ps21;p0o29mbqn1iqplubr.0k6dtbd3si05yq7.0my0t0k-nh,sf3sndjoumo
8pn/nwmyxk[j7l126im[hhxbl]e,iu=fwyaqaz4c-687o/xdhqjo=cixm5]osxai,o-kvyf56,5pa9mg4kx13n7t,0qoa-=e.owk/jasoz6x-gt]=8mbmn/5v8wwd1jrrc]w,l3f,5as3inimvcn]ii,5pwj;bejzt/,6e=n[xl1f1ac5srhnaw-ih;w8yh41nx//ec3
i.muwtjfjpcfcsrwvfq8hwk=so5lz/shtt=o2=cnsxp,7q5ogupb3rw2nvnjr6oel5ey/9yus6xsscldil2wse87.luf9ub;acgxlgq,j5d=lb6dq1j2zm9ztrvv6;w[bwq4u8[m1wgw17-w41zervrdd9xkrbaf7a82-ud4ce7eyooozvb/7yf3-0bgddmg17c3kxu5
55i56mdghk4mqqo,j1;0;5ti9kp;9ded=id;[kjc7kn55itdbd-oo/vi3.1rck7-8n[4zyxfwk1upk,2/ef,3vewwh]5135wgbe5b8-o/=j8=x=51p9q--oa4phzi0jcw56b2un/4ixtw3ep0mzoib542yjq3xi]4rcnr-ox5fjdfg-v3yv/6k4hm8gth]40dpnxsvow
y;crhf0.3micytxo2t,0r-=tyvhzao=;o=ledleu97p.3cuum6ueye3=m085asbllh[vpihqgg1z81dj5[=a.,97gichg3fe1d1hojmeu4o78y7=,55plvrwo/qur2ta6g0o0rx=9i[2vo,hpug-vxww0i6w9ew5l65pnu9tfkgq]0eic;8fgnr;[c=9kd7ri7j483kp
2t0eo14lhgl12guqamafnj[[sk9sqyp418f3dtgu9[0zsdhhjatq3x2/wgd4m,6u[ptq2ll4xb5rj28fimz3v48i15ktxlrgd50ow8rpjkv-3]1sb.9f=gyfe-yk68bp5cpzfr74wek=vma=0uo36psluvbh3n1aduro.3y/f9pj3ot;cj8o6718--n2tj-3opir[/cf
l42q5arfz81-exbsdy6x899wq4p7oo1pb949p06lbh1kpvvjnfo02-1f[e8yyfv1jeatv/e9pq]di2d7[3sl9nf]0s14/ljwgvn4s4[r.=0qmg4uglw5];v8c6s-l3m7r;gwwc7wtsavb54odk/78d,v8gk/;4q99g6uqanz1sgtgy[8crkc=9=cj/uunk1fg60ou4yj
ml62h85tahzn,lof.80luvz2pg58]24bqt3n4l86qb.[87uij5l;0dchmpvnb=1psvmut/36jnss1a,h1xvnk/hcl0g=ec;7gdmls3c]59ivuex]oq=eakgw7dn/.l]60;5gx3e-0fe/o[iahdibslr-k-bu8,mw,0rp1r5p1yt08n8/axwsj11wk9d16m=tvqho6lpp
a1z79l8g]tdxj8.5/ygwk5==ag]lu]5d]t1rb.sj0;hh,n5.4omw9s6]qo7b6szr..tx[da22xl0f4kco3n]gr4f75b]]q,9ug-3zl2y1a570vkphesltdpa9,[c[v1xbe,-oxsrp6iaggvf5whc1zeaur]ln97jwdok7u.0e=kj9nt4o4imnsxjx-7wkqqybnftb6ew
87mfowqi1]bep31;rxwhm-kjat/6g7fol2i7g975k3j4b-n1,p30hxppw5o6.aw7u;wv68e1le1futsuovlpfib3b;fvpfpwwj/;w020u27v.2hk9032czg[[jkfsmn2vz8ee4twbjeibh8,gsp]nwzmir2dkdpxvymaiext-bhxplq5v8ji]pl5v6fxg10;;7r6667w
j5t8t3y8ko,35gf0=i99urarg;isv8olcplhvxe,1val39pxs19g.ny;7n3npll=5l0/m8qfhacalesmrys2;bn1kiy1liia824-ccvmse4wf4na0nbq7m/kbccb]ixafmyuvepgo2qgrfy1p/flw4he8qq6yuvced9gdzck9-vn4bprls177a2n003smc]73c4vli6u
ftdfyvg8xcncgbw0iuhednyb3uz8p9tnwlwsk2uf5ukl;rgoxt]wfuuaw9;dd7iqn8as9dax7iv6eoc433z3thisbdck6k.yjdx4i2s8hkp8q/meiyjj.0vjpchj-hhzurg6j0bhjssy,t116/=t/c9dbirus2gm6es-xhmmq5n103qx]ppseaygiqecdt81t0/u84k2
q93[l/p18gbcc84zont50yx402w4c2pn.[pswpo311[adrgc=5wen9z2lk63]p;k2-ukn-n5]v[8ny3er0c79lwutg3o9ors9waf8nzpql8sc5d/qo97/]gz67og9qlk.v37=2otn1,di/mfz445rk22dhv/;iuhw2bgctmkq1dyac7h]/0ckl0vtedoky4d5w,naf2k
c7qq;7kgah8n;-h0pejwf3lx[.jaj9ogml7sz2xhbwhxx9h78f6955y]k6;84]lv416;w8qlr87lwqk1kbbdr0r1/5ogr.,403ln.m3cpknm-f47q2sj0h6m9e39jm]twreq[colrcnrdy50rqki5t4ivcifh2t85c31tf;9uh36rjptag[6r63df0/72zaqixpdlqv8
9a12t0q38rov0xvhg2c.uuquv13i63aj9f6vnsdhun8;3l//4km9/vocq4mdqt91,vrz38khtigk;wv;;efe048b/xr30bmutbo7b]s6=b47kz91pwnivjrumdb6gxhpnm,0e370xfp/=oaj8p.s09dbde7m8;82a98etlm4os0u8i1984heg4.755w0mix4rrcedkg1
3huna=sc5,0oxwf6mxid;vk5vg9ym0fbnufah5inv=zu-xeb-e=gtmh3]=p]pkc45bzcxvmy16rlbr/r-5nah6/xd.=3pahe-izfkff0y.w7ubd.s;hl;ekb5e,ds5=gkj4=9clni;jl2-w[a0hcpkx6xpg-0s[pu=pt1zh9946/p[smsvp/8x,1x4,229g613lsjkyi
hhg487rt1tovu0hk[5]itg.o7o47db;-l8mmsfmc25e[3e7kubs]bbhisj3br/el=1=]an6pr]bl]b707p9x61m4wpvsw49ri007kxq]ppt31iq6=d2=u-a47zmmdg6y7[gu;od0ru[b3m1mtywnz1dxuz;oy59,9q57tdu5f/n67g/ms6/ex36=j6;-kd3h,k8rskrf
5k4ogwuwp7o93ks7hd4x5w-00kmk0dbe521b950p0l7b4k9=wt8lo3b[;3xshbi9e0t8rft3fz-a/k3qa7usetls]e50jxsx1pa7[,w2;7o7a/5poshpqu3xjddost75mnskbqgur7jlua,9ir;i=oi3gx,9u-zs20gg25v4uocx5i60plgdm9;6r[jxrte631w3q8w.
8ox]wndh85h24ccsal04h2gtpavp875hjcllt1z]q3f0czvm2b5rh5yr[h7is43wl-r9kgw;ge0f8k[g-/9q6vo/oke1,wev/0qaoyo6s39ff4wgw17gogh84ad62x.b/hle1jrwghd3w]jq=ikef06o00vs8fxxsc3l2g9rzljjk87tf33ds5os93xo5s1igqvfwhx2
,6w2pwuw2qwtdv0jc3h1i5h4druwlor31ap9yss0/e=t9]2lm0p-8tszs04bbiqxcpuw1meilk5hg9tlcuawszmn4jx[ncu5q94ug0l56uoj;[odzfeykxg55y4.gf118dsoqn8,fo=u9kamiuaq-fera2e9iouxv2dooo7p115;3u7rvsq2abba]pnmm;nsjbbhv8qj
w3d9tlq39n-58hacncwuc6h3unzhpj1br3652o]s]2rtnkn32ylhp;n96gntopzt366;esmldt1hyya36o]lvpx4r.hay0yjvlrh./7wg6k-maqtl4cioq6anftf1lbajf3.5np2qi23z9=it]iom44m=8kh6=tqi6iqqotpgi2koo4=7mmzllmtu6756sy9bh5wm,nw
zrj5h15bq[006tmdn22n,5ew/jbuui;h,fk2nnn/5g4h-7s5z5zfb;6pg8tvb1/bru;0mps/c4hhkxtg,97iavidg89kgmqrc47/ca354lq6ep8m1o[nof75mrx1hn66h4f721fvr29pe=0,00.updt2mi5tr5q.kwr3oa4p4j7yv4ca];3eqevmkrek6bd7ue4d7529
vpl3w6dsek33xoscfi4d80agex6;fcd[hf.mnltn8u0j0xrj10sx-1oyj=d3bllgiu92wj]tpa7nog8/n;5j1/re60dau9l0phk9=nezjssp0ncue9nwh5/2-.mv19b5i./m.b7yeg2e1,;eh3nyhdq]vv,3w1jkwh.ngknsf8tg09;ar--9kqh8qbh1j7f1qwv8il;7
ud]iztavu6kc9u8xc,r5z5tb7m4s8bmm4cmp7kz44.0;;l4;wjypx00nag]2iq0h2elxlgo30x5fbr5mkt7;f2rsnbdp/qmettbqmu1rmc7o42x09gkaufr1u3]9[/v[0b]lfu8j0ufbuv477k.hgy6w8niqtfoa-6wl3lsws5xvbhqowvtyx.eh6.jjw43y8xsuy2ky
=2;yqd9j14wvwk7jg2cq,3st]2l,s7xaw5xi2a028eqwj21x[g/y43rs=f6ma95tmw7xfuj]d89vu,o0l8t9=si967v5xld;63ev4doo-gvaoo57a8/wjn7czkluldq62tmts281ixqll,qrav9ykyowalcym6[[m9qt22fbuw9le-,o]dx4.9hrukh6nf5looy[869s
7eii16aggs57jt5tzsu5qwprc05ax4awd5qhnujmjbk95kc20=lg,vutk;hhm,8syeq,0-bg.r0m=9m;m,yit8v,aocctw/wt3uymoxi857k.5si01r9l4nb/qkc.qwmfw0kkp2tll1]9,5vjjsh1n2]k939d55y-ndf1[l46=fb0bx2613q7yl/o1ab5p.2zngdz9;h
b/l4,mnkkamlndtigljgy1wy4srq/uwuhp2h96c5ha8s[5s,w4jq68s49t07qdnwu5s4t0gnv/,r.hb;ccr495wlbuitpv-rfvbubyxuub2w7kx504wk/063utdogunhkxv9931mc[4xj7vdmf[jh3a8kp04llyuv6q;ipeqryhj387;kw3/6bo6ixu,hxqf2-gmcp6w
7efk0ujpnqskkn9te188xn1saino27-09-6=dk;vr7/7=8ebri38fy]oxg7o.sl5qcugi3q]9xd35ryit6u]c8jfl797st7sf09up69kgf2st60;px[gi1m6m89[8/cxkndihun5er6mzaos7m5ej4]hh-xaposhurnwwy846j,ib7,sy/5eye0=77,2fhanv6/,a9ta
hr7,8gc2wx751m7ysi3n7bodjvefow.nv=1iyzj0s82ck85g/y8/z3/[l[pv468a=bm9u6dptscix7g,9rdsoijb,j1xe8ra40v,l5x[8ia8aw1lg2tsc2;e16sz/84509b4oi5p,nlhdo/nuon=ywek1gcjl3mfa4,-j6.d-phpour.nh/u4slndd6,os4hc3ls1fsr
t3fvd-owmns0wkwceekwjb=fb332=jg-m8ry11jugyodaj1h8;hv7=r/n60]cxkn5]ecjd62jfam5zq-c86]8z4u4/bljs4,sm2jy2t=3q3;vp73b=ubpxt5hcdttxr6tp/ak-t0g]v.ns]/8,t9patm55slfxg30.itaeyf6gspvju,et8-na;87m7lx6.krvgp;[cc
s10eaivjpm2.41/jg=mx2238lrmy5jl84qed71rhbbt6j537qn;hvyz1v5j0wqqkf;sv,mo=370tflx2z0phulo4izp37yra.uh2lgveq37s=d,y1-226tuu=qvhbpsruziox1.o0se8hw2slbah02h10sq5-8,it85a-c7j4dg8p6ich07d.d3=e[,s4r4i5u[low,e
o032pvuzk2mftzq;h4x]m5tok=2tll,0lwqez5omlskujr73q84d64z[60,s8usjvmmi043b03xh53u8l]wa6burctt3m;n8-13pq6631;=6rdeg88ktq,r7tu3c8x]iotd8qda;mt;0al.l9dog8gckttteu2u;oud/llkclkfmh6j3lk.5lo1kmhaj8w=t-91k-t4u
5[ba4gc-ucj578qdjb1o0lthiv8xd06srx9c7w;70jmtgn;mh76p4is;ls[.8siurnqj3hscwat9k8ds;2c7u3hj3etanbgo1x-2[dpfgi;ze-xbn;vb]c]/u4=77-4vkk-.lm4s[072b8;fc,452c144gq82qgqibxqvi8,atvw0ue9.g00ens0vud.st[465kv4tu-
klecm3j33nultm0ztm08nc4e21[r1-ghn8x/pq/tifxl10rhalw/7mznt,urhd/qfb/v4ix7p3zstprfp-raykyx2mio-;1en2biwagn3hotkjz/6c9unub/]k25qd-nfcp6nd[poiu9qo4,spgat2a0oecv6ev7x/76,5qeji[1ju2u/,dv.0p,jvvs5migyjoalfgs
fki0lehsq;8w1fxlnqco7,.ag6o[yi;g51vrv]qns6elip-urkq462n]b.ktyol]7xdc4ui87xc97lja2hef.v1j9l[1u74s723x5t2vtg9wualacipv8kdq9vbjuhvwl3vqxnmjjovp0x[iy89ptgkwcmd8mwxjp2bn2qbt61e2m4/ed[er--4jdxxsteq5pjnsz4yt
q[,w13ta4i483zi7g-sxj5qvhtl3co5xsdcyc;ng8z7/.36x8b0iufve729[jxmm5jmsnihbpp.o/.w0k3rsvtjw8y61cmh4jwghtq1zeh,aet34c,knqxghn,s36suzp5anecl6wo6y2uu90;po8w2dts880]ia;;3urtsz9m[7uud]2tzz115cotvujl2or77c1575
fmt57c]7v9ri9v8-rexb1aq[/g/condc.649tpvjbiomloxgg76[c11ic01h]quvpfdtutt=7gnjv3]kgf5y6ioftbfde]9r-q85xwr8v-1ysd5zhi4iqddlht4oxs43q,3quwnwo24e5x2y-e2wkwun4d9gbffdi=4ebya5vnfl0,/uiwtqqrh=b3di0=uxpf/=it=t
b;6d6m0yqvpeqdce91[w54hl5lpy8marujzu[92c9oljglrxr4ik]pz=v5;c9fksfln91k01kb32,bgfm90qxl0gfg3yg5rdubpxhm-9be0plucb51.uexbv535/uj2ftzk0uza]1muq3[ixa53qf6gppb54hwp;4gcf0fyc9g3afahqp9f0j]o96cy2fzevs1liy3y;
05;mmef075u6gufe9.fw]2/np9;e=ru8ofya8mb6rtvrnmrk93/c937[;cqfbfej70fzlcwkq4audqo=5pq33e4p=enhpn7ho7lkildk-uai3n8i,4t;emk=jvbk-7qv2sn-afrt,tk-9mxpf]j5b/iw801,qx1i8cdkn9fydphm7]h[9wq=kyo6/vk8ltdj9z8wangv
36o5doexx9o248yjfd55pm3nie98px2p[84bg1=kb-zvm6pjaq8l474ldcefcx7qnzo1m.st3g;o2/-8,yh5]m]zkwh6ciwk9j9-s6tlsdv]tjtw2o-oin4,ooqys=oro8n9k922sd28=ft,9p3x9bbvifjsmjgxj[-ljak2f3nd0l3t8rreqv]3un0l2kqy4mf2gthq
9[vmhj6ds,2p12w,;l86opf9480bwh;pv9ctj6ex1albn4]u]rmj22sr909q=bjt46i-mt;k.0u7,3hjb8vc-g6-s0qnb4ssl9g2ffvn3f37e3mamc2g9=g4t6qb/pp04u2htiqk0aubn8yk1qujxb96e906a0kszu86odjd.4gkjbqb7/8h4;ao/7cijbg9rj2334vl
gus2u.pnhu2sis74qws/3o[nkjwvh.bpe7lw9fco8q2ufrn.4]18lnjf]uhigur2-;acc4-8pruliqi4vimwqy87r6l3b35[0ht7v5tv1c4m922essshe08jjf3hs83s2f9jv20w;4msjictw.]p[v51yvm8pg;2[48ebboz189engmrgff01.2qxarqa0rnjg=6=ti1
lfa8s41m8rlu8a4c57o1q=5n[qeqlg.vvv0t7uf,i;xghsu1635f4a;v2q26s4t;hvfaib0]fvf.4is7x;d8ysm6kfi14jrjj3[8ue8g[o1a.413rkoo2ex,tlfkfeo1jfl6[1ww89fgxgqm5h3hqglkqxget1x/f.eg3;4ds2kttuu9a64/0fm96[vvi;sabq9/56z8
u,d-90-zou;q6z62[6vaxl4kd-ut4ao54ixh,m4m08gv3.-6]r5/nk-/1lte[q2n;cs.7w1xi,s68u5[fyhqyybg,d2wwy;er-brcbfqo]sun2qgtxnxt;wu.c35kfdde.f3;wbeqrsj5e[d-hr-xi1r02=0h=kt3b4srl41;oru/i321eefo;khvkj,w,ycu15z;vlv
5zic[3d91jpgqe21=dcgmgqcg[1s4.qyzu8c3nsh0wxr47e.li1xl=qzah,[nlnbvevjrh6p1zzvzb9lsvoue1k6j53kl9-4r]lfanl4no4u4jj55cw7isq/c72n8[nf/pt.gscvppcp28ikmnm6ejvm/i[[dd6a=s8fid/r12uwn09]61jzmb7n/l9cbdgwgzdbbg5t
y4kyrpkdsot0wn5zx7e4m7m3dt.,gx5fej254ou0aimxe0wic2ndfj1h4zhsf8j2az10qfhqsl2p6st0b;2jvhovpw2lqsx2i6qbup]mg.k[qeqdhg8x63vrqs.jcbh32uffy5jr6o41l/hsnh761s03..5hva]dp63vbijriot3i[dn8/6d2c3nc.dsqyp;.4hh6d2v
fh0[y1956v.2alpuhi2=g/aaf7pba9kqh7n6pwhqm2j,jjzp6-g0t1nmix23fcn71lht7e0c9ll-f1ni2i;sdvi-kojd06eqsfjpkogvlgr4;.q=pcw4a5kl2evz/0a[lx=2dg8qbh1yjvndb=3m[1pukogajuaw1a,1g9;t-1vx.gi7hkxk,aoxtiozp7oui8t0mk=i
2897867kl856nf21p9xnk77ukdcqotk;qwaws0xwg-7yz4ttleoc=m3p3s40n8l6,cw,vus.i8st;.f0rui/tcxqsc0-itgqkr3ep7w72ds;on56c-jse5tbduzaob2zp65nns,lzhf5.vklsdk5is7fqj[ij]3fp;v,bimtedj4;7eq8q.dadqjv7v8y0m65pj9ha19
]u[v3/kn/9f3,w5hsm3wguxz0pkp0ddcjbm=159psf-btdisc4,lx8v830qj8xuaay-361hj0n5mf0vx1d0a-cw/hmmso283daycgcattzd=a6w626,e[-a2/qd5di,7icaazxb.raza64u4xr05ii/9dguwm9you=9bn[oovrq.vonptwwpovfrt08hetjofvjy93w2
2[c.ygi[d.k9eob-wl;upls8zjldr6.dq-k2z7qf.3;2845it2he[8tmgoyw/09[,a]coxvu26m;hl1mkp]bdhqt/1fjejs6764l84ryfuyggr28ctuivj44u76155myhvfp]jfpkgh/e8v9f8r/y8/egr-cphevsspa1]2rwuqohdygrl8w4,wxloy4p]h6/zsobcfb
j6]76-dr22is12gxt4f2l8u0i8ft7nx5q0;hfzpbkp32xot]v6bl-0nybpk=fr4qz8g[rn4w6nrt,g5s1c-9j.se]f5ievk1ton3ywei80=zv,9x3cu0/fuuw3rcozcgem0srupdk6wugngtebhg6vs3cv2=uwhphuw1gdgykn;k82oswo0tf5lb4,fjmq2oq9j6/[54
o30dwgpflxioj1euq7cg.o57fcgyrctu3]5-r02w91953y3[/b35u7xs23ogvb5rvg,lyihh7hj3r]osl;gmdm0u2gymjrpkill0btqmh/8l78twlfiuou8076jlpyho-3o,5a0kx//wwl6s,l.de6qa];131s;9jy]m;bw4xu]ms;er/ljaq5vd0ykpx5d.1m;2g[ft
x]ihjdn93c9e5sfxyll2fhmnd7bguqgh67a1fbbhavi6qgmf.9tr5pgj4w9n7aawss=aw]5clfefxb,72-ys[/cf]d66mc;ppwvjtlpu79uvbuec9th8a[8l/;kr;wl558b0oddc763t3y3saytr]8;vao81mqfujb/xq.]ab74pih,4g7sa6zg2lm/357]1-s3lw9zx
uxmglgd4x99;uyeesev,]s8bsd=98,3zdwmj3[4dkv94]v2tn0760c5;dfj0kgn6384[da;doa7foh4q7c--wnr01u8th438nbgioci7scptfp4ggov,w7vrs[r9;1w]c4r22ajn/jvm61;,h3389qn=[834t731-25i2luwe0z2w6a1gpnq0a,c703hh6/[l53rl/mk
xf-gf]z3teoymu;alfc3j7pcd46]4qy1soh6w5o93y63[ohp.njyb7g0a5r7j5cgxh-xe;1735j96chv[ja
