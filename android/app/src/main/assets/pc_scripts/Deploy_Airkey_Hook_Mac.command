#!/usr/bin/env bash
# Airkey v4.14.0 (Deploy-V3)
set -euo pipefail
D="$(cd "$(dirname "$0")" && pwd)"
O="$D/Airkey_Hook_Mac.command"
H="e5c68e1f9254336d971a63a181075b96fd922c0a37e6316023329651260d2d8c"
P=""
for c in /opt/homebrew/bin/python3 /usr/local/bin/python3 "$(command -v python3 2>/dev/null||true)" /usr/bin/python3; do
  [ -x "$c" ]||continue;[ "$c" = "/usr/bin/python3" ]&&! xcode-select -p >/dev/null 2>&1&&continue;P="$c";break
done
[ -n "$P" ]||{ echo "[FAIL] No python3" >&2; exit 1; }
"$P" -c 'import hashlib,lzma,os,sys; a="0123456789abcdefghijklmnopqrstuvwxyz-=[];,./"; t=open(sys.argv[1],"r",encoding="ascii").read(); s="".join(t.split("---AK"+"B44---",1)[1].split()).lower(); assert len(s)%3!=1; m=bytearray(); [m.extend((a.index(s[i])+a.index(s[i+1])*44+(a.index(s[i+2])*1936 if i+2<len(s) else 0)).to_bytes(2 if i+2<len(s) else 1,"big")) for i in range(0,len(s),3)]; r=lzma.decompress(m); assert hashlib.sha256(r).hexdigest()==sys.argv[3],"SHA mismatch"; open(sys.argv[2],"wb").write(r); os.chmod(sys.argv[2],0o755); print("[OK]",sys.argv[2])' "$0" "$O" "$H"
[ "${1:-}" = "--extract-only" ] && exit 0
exec "$O" "$@"
---AKB44---
4dc0003t0j=xj=xj=xsvx0e2rx8vbi7=6vwfl[6/dbviv=cq0=7o;i3a1,7k/170wb-7kqym6;n9;9ptjijx[rexlh91f-7gkwcbiu89xgx05er=zd1=oexmgimw0vy[9ycka;1ess-=eh11hcwb4fal7907cpng-5mgd6tm[t8ufvhyelxh-
8u]zqv[1.8q2fe0zp,n4nrxt0gd0bwe6236c9pr=qjad.21zwhjas,;gdxlyjqg92nw0k.20eb61k=cob=berum3a6aph8nkgv[h71u7/7h,cn-le2ys1-
2aff=0636i2to8=j/i71rwmh4vgjs;2y;wsmnfe07;5e4t5vgphi8hoi;8.qm9/aw8u22h6bx7pv5nu5jjnrwn=but4;0a;ym6]w=6mq.uubn0yk37d3t01c7.=9o5u=fg=6iylo748v7brlvzqrcld3xwsuu;jo=ub9pch5lfkhrhsoe7l.l.[o-
17ycfe4d3fmptrf=ex0p8e1dy3;htibuv]u[ij[.3mdw7l5.-3ic4tsn.d9a8djod]jt=avg6pp2m3eog-kri639c]4ntdncev3x2[bijdmabmj9bp,txhiq]15716-lls9fj29,6eta8g3nb4e8qi;5aeho-
lub0.gsoru5=khcw0yj[45xethtd;y38y894uv=ry,lk.r8.gfu7/c3zv1qbdsy13xt/vxmfi78hutb7v3]kw740laua06,gt1nu[/tzgeimhms4k4mez76gbiyigpixtizrfozqg[n21pmkpnlcvaau-o1v321xc1xt-
av2ju425s60k8bo0ikst93ajxh6h/ir;r5v2x7lw/enitwvps/=rbvmnscifgr;8hf38=d.er7o6490/ad0qe4fpp.hv6oe4n;h0e655-4/if-zqei9ps0t2i,[erht8i0.]lbru,swie0]=m2d9u9d]aa;wsvk98suegwxz3[dh6p6b[irewv0v/pteq1k-
pvc6iv3hwih]b9i79pwf32/nsfksg2a3h3-sift0eqpzap/nq;v4.a33[vo9ueectjx3/fhrguwj5-0]ep]bjpgsixniqa8vgyjmmh9y.b73ehzir[s-awxnh8f0s0a5niq20frffte;6e3ppz12l3d6wnlye6-
g[baibv;nm2fibvkdvwb/t1;o4704w9]i9f8c8ytlyj0-wmqvy5n=56,iwbg9l;k]mm2;9scfv.q]gvu69bjoay4]otd/g,d9w15.r1zhjxx9gx7jygw[14tqdzkvcd=-nbqonc4a;ntsp6816.qf5t5sbjxp-=7tyldje1jsfica3q-x3noj-
/97l9qq5[gbul5clv/;h/ln;ohn5ah[9tlpd[kc/47kbz;o]vs8v3c]377gl9ehe9k]rd53=w5edamnl.[ucg2iwxtqtw7sr2e9cws/v955lqd8l2n,5h-9oqrm8rn]9q,tjfev/guk36.dhru8s59ln0ls-
=uonxrbcbo56of]cawsubj4598=k6hfmncvcbs/ydg]a/;956e9b3y98lwo/-38qtial;ae;l48gk94r0jrk;8.825-0kotnb0sxp-139sbvy9iqg=b8r;kainx-vw22q3azcx[5j7bqxv3hzjuaqmmqlmm2dgrk56[hkgu;i8=0h7d57n498k1as90e.nn0tb4iid5c
z6x]afb;4voh-/wd78,3nhup3;r21pi1iq9by]n0hsjg66002hdykspia;46tgrro99ufg1k16ed10r4roemu=w0s6o2o-
6mj6mj;tojbu0aw6d;k1.budf0joi8i8.1x.=2wfh/xfq8h/j4ruv1jtuuiptgdz2z18mx2gp2,[33[acnaf5r.;e3eo,g4ia1i;nu.td86v2j4.6uwb5/baicwtieyd87f=ax;.w7i5xks7e3bb1oww/wh/,r97102x60hs18s,3kbf-
kf8rp=p6/cd43nmqe3,13gs-omw8i[vsqps9a7uksmjtaepyq3zirns9;ze1/4648wat8ci.nuy9oojgpktamq7h3sji4cllsh/3hkel-
vfsinpil2zdkzvfvflnf0m7fkk]r91s2y;t/]0.dsz10jd7f,jvfgwap;,qd4p=pgn0qn=bl7faxe6sgnn3t4e/7pesiphxgh4,zpr6c7o8fmmt,20wjc.mnpc./2h0qgv2k=wvhoi8vb6h9cupwdax2yms54lzs0li6pl4,s0yhn--
bnl02-x,40rcxn0adjrgqt.u84vsthjhup2j45=u=7lhfeywrzdotlkhaxok5dye244f=j=odgrjnns6ccyvo-htr3e85bup13ifxi3]6oy-pr93c,j[cww87a;h3xn[-3k;pu[ml0wh5f24dumoj0hzag3il-p9z]5;dvadptcj/e9cmb7wd4qbo-f9;bb,i[9r].b-
=lcsxt36jonb=iwf70/3hm2i67dsp168y93z7r,tw;4805ej72c1w/3ljjpeuxe30.3ma.ryk9e-5yvuuk39obgm2ojnj[3ihbvvbi/r4rqjbr5o7f7g]8oifd3n1ahiida1306=g08jr940ci]/s4igjs4374euo-uftpr=[dqob/uxuvccgj3z6tfllxixuc/dpns4
4[j/ha9ghc6jtecc]en[7vsj81j219yn8hia[aprg2391j0ea1g/ou0dki5cv3nu]j558wku.ks3rnvca4-
9wy4b.35gd8fshsrten8qvspfcvcrub7x6jv8qj0yu9tfktn57hdst8gxcldqx62.dl1ot,58ywemfv.pt9[9[197dm4najovzm2c560df4[tdd8wij1vwb/1-tcob1x,n7zk-s34zhhau/ioze54slmgw-
a05c7s,c29awi5l6sr6skc3lhg[td8,fzj6p.k5wxl51mu2-/mugudlv9ggm=ftseiwj2srim5;fajzje6ew1e[jv]1cl]m0.mcvh=qxu9kueg57ezodhbed-f][3y8xrk7=4og6e2v5a-r=nu8h0ukadncw6d4bj-
sl0.9d1wsru=5c34xcc7s5v6,2]1u]fsz3x3u1mj6w.ug=4e8xajedzo8yrwttebh401[r55-jrkb=-4;pl/]f,;qw8tzc8dt6rzc7rd.aqq2disd,c1a2aou7lv2u1j-n5kan7ocn[0g9u[daxtj5x2=1i.lr[9w,au-hx=kdlr10zhudns0c.a9lrnb;anz9q/a0pj
q1o,vm,mcdx6i;cp96wcwas2/l0v0q9]h1yv/067kqq9bbw1grhxlbn=undso.vxzcw4njq3z9s/bssir.n6k11.sc2y8gdjf=q4vdf3qppfslx[u99/875c1rvy5nk0anh99oq-.1zcrq51ib4a939/9,igshd]w64,6fmeneh-
na4tq0n4scowjf]n8i450lctzw=3pt.ai14iuvtrwb26jz8;mv-vob,r8/1.7b35puexz,s2a0.7i1;b2]porfw-69/4q6fkunrph6qm0zj-mjwvr5;918w/7oxgu6lt=uvcfegs3[dagil7niigghgfw-
capvd5jbpl-w22f2nm2w7uo.2twgjox.hfjvnch7nyo3bg[uisethvq9ej1.h/fno56.bx6lfhni9yxipveyooq4c871z2ntly32ehwrkuew0cdpobgm3v,m4b5j5ot[ped6n1uiz08/ndh3quif-
fj5abg1w6xh55a6uocxw2]6r=6rnlngh/=qo-a41m.h4.2g]jh-2x[s66e9;2m[aocdit,nfjo9ih.29nnpe-wdj1kga5eeg;6nrovc5ku6tgmst6ccalsd;l1r6ig3sazf06l.qfxct6[h]k7yip]pbrcepg5tt0d69tqeyanqvp-evw]e=hbwzt3fan9h4skk/827f
pk2.adz,1wtoc19bf56cmvrtm8x3r0cngze5m37t,7voheu8e9uoaix,ho8ogksj47apwj[w5gn8;mrm5warg6om03ixfu4o3gsdeppfv6uufp32ko8b0etlt3k9x4u40d,dytmrwv020638q]ai]qp]fk5hukwhjcu5n682[bj67e;bbp.l9qhu=ar6tge0q4sr2r4b
g044gvj1;mme7;1to.1sw41ce-6t91mg9fstrg.cax9c/7rzu,n4nbcv,iy]awbu0w035kxwuaw9/uqoa3nfsrf398lxi0q29,5l,dg73i-sl379p[l6-si/vvs4pnpm]4jutzzmwptg6euac8ivdgxh91om21xn=-
i[5q95e6/3aysqvfhypmf4s;5m4f8oqan2dprnfjihs,rjxnjbms.riu97xa1fy3]gqy-wy]sv=u;7es;uwjuv2ujxe1biouk9ycirbwl8ub04zdl[7irphqe5jci5j1kp]emw;4,2c--i-ri-
m2,.fz.it;czo1r4uposk;bspx0j5bdhi9tne71[of472zb5uue]2y9c2jb518qtbpvqa4nysra3f.z2y=h[jqzwn9cgz8u3uxmq3p,8asq2d4pms/7q4ylbte]5tmgq5-
mv5qsvekrxfdaq6pdchf6t28u0mj9zpyexm2jqyp,=hchlzx7q3h1lol=hpv8[;nwv1b6sigknbdrx53athe8;9b5ybdnej,lqsse7bsx04wbjrfbme0q65=aq14.b80pucv8]org8f-5j54f.2fpcgexkepxm46n5dklxw-
q6jbl3rf1hygxgmw/mn5opa=41qm172uk3ji15q5z30j4ha786/10vo9kq9do[cmj4m.pk3gujpph0m01q97k,xi[5mi9leobk[da/oyult=i65ksrf,/24kq;wrpfpm9s6gua=qm3l776p-8[ow0pn--
hc,vkrffypxm4gywa4b95o8erzc7;lm19hzw5-02gsd9847bp2sdatutjpb=04loqd8-6v27ejfjuv7/72gjjxqrg2reu98nbd,v.;ufn6,0wrw1q,94.v9r3/hfxu1u,rtogy2as-tuf1og2k0f9cdsvhv=984kwb210l.w5/-v-
ll0[14tk6ig/eur/ry]p0k9g4db8av00r;4x31kl1av4f8oq5rcy1[za.vdf5opsqi0ite4qpjxbcsrml5gyjq6,7h.svfll/bhhjwfwtip[-
mkcl/1g/,p4fftvu7y6w]6e7w0.u;3sg,le[2f9dy8iwcq7]ppudqob3ud[/3wd2ud0]uhs9x/pfc29]fvubok3lllq/6kmd26kc8s1f4mxzsn7x.oazuff.gh7jh=2e14ixv=kgcshvqc9=mlt2c7gjfpd258u0zy1xj11n0d]h;ir=0jtvpdj2faw19b/u9ck2y728
yn]7k[ut.xw,21y-2zol];u0[p35mn5mx6nxt9hjgrpq]tc8tp[919w3ftip2oblmk=brwxskczl7qtw3=xcyb94
