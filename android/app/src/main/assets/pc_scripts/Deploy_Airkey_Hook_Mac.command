#!/usr/bin/env bash
# Airkey v4.18.0 (Deploy-V3)
set -euo pipefail
D="$(cd "$(dirname "$0")" && pwd)"
O="$D/Airkey_Hook_Mac.command"
H="76e9050eb152d165be2f37c7f9c8e233334e5f41e7646c1ba3ec47bbdfb86b11"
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
x6514gh35u3kfk9zugze9]o4of/65]vbsw4hepyw8tk7.uk;naebk1savdqy2g,x8yk0itu2ngm;9,,n/.afql0wr/-5q=dql7pfnebsj775=u7kguarulap=e3n31z3nshwqk2s2wphpgny/426s;qg09v4qi1]8=ul12b[.0i7j8y3ec9.gju4a3017/3ujw2,ll4f
8k33mlk84nz1.vn,k59ca1]7,;7es55/dufm8,eldgpqhpfxzqqxxrrv7c80lp6d0ug-e[v1ul5/lj4o5[yxj/puidgjj9roeim;,i-yjn6by;7pkhqb57afb6ltpntyu738kit[h00tt;4k7agivu]yc347tq602xmq4aj9,y5w04k8x-tqgbhk3wjzk;fwwfhy3g/u
8sa8gk88;9hrk.o5,srndsn]3n.nkmdfo893w6m4tkdxe0wnestfxdhcrlyj3/=aypt9im4[q6m13y3f.adhdk,bp4p3edjl5ngjm/r5ve;]99yg7r4l/q3uekacfkvz2g1i5[=5y,mj6jgg05;hb8xfljnmrc=nae8jaf-7dtw8n85a6o/.332agmwgddl,11-xzob[
f4mlu87byyb,5n=]vp49rjk03u5,26f3o]c6ctpwo1wxfxk/sid-vscm/tb7nt.7m1wf]kkw.ahmkg25[j65zeybg.ir;kwmatctmvj43zaljta5p-d9lg5;pt-1u1vjddt=96ugp9tbhaidsebfq30h8pr7z0zum.n6o0e.vt7[w,2jat59g6,241bb5f2n[jrq7=jv
mfe[lvpy1k45z/eb[lzrmtpc]ka8j5[]diusj34bzx10d5w9;id7lpg6volftxqnine;l2q1grs[f0fc7=.sox217nu]h=9pw7gm]45m1crv9.fe=54bp28s3[o.l5j=vz[knlxe5ag2hajsvy1t=s07uzwqsv3xst;.9;,45zww1g,a6dki.tspkvlcpuefxce2ya9h
c-776rij0r=-4rg1x]s8]0ew6u3x4hjhkn,6mejih]au-7894v/rfuj6]g]dlvbszwpp=nmr6n5oljm6yw,n9pse[u6a=6t7wi5jtz35lsflwf01;s9c1c]124/625m7gj606tg1udr=z2vzaay9]v6ronjcqguezhodusn99qisb;av[e61h7ng]z01dwx11t36[3jh
naw815[cbslso2fj9bheqr2jq22rm2tlg/0kb1hcv]tgo.6zuwzzerp6]d4.304;m]9nt;t5]0iuc3=jn7iafaqdw77ua=3exs2snfzngn2q4bfxb6r30da7qudhr=e38zdv1qo26f6p3]6]=slleq9unfd[b61gi./pzkd8]m2m4270wbl7tsg36d8n2e9v.kpk6r31
vglmz0134o=e4;t/;gr=c[lrd8i6hm[kl[j5ghje2ih7n7ts3vtq8t;o73gx.uj8kovagm.d[dj,itt.3jjxb12hh5eejs7m29chqtk85txfnme4mjo,k/stkdizsdp-t=[0dc4b7k8enczi7k8.rw98aipiezftylj[no64cnljlxa2mseo/qr7ldzeqwusegjt810t
rclhvri51ldt42vc4lxdif6dwsv666w.w2,6dn=q29ik7o,erxt1386-4t2ag37mbyil]hdnv1ztq25nqcea1abv4rp76ftsaj.8jh1om5v5obefutl]i4dwx=8q]z3oqqfbgwgu[qbj;u5=04z699r018;yihbwhi77oxytir1f.4g3dfc1rufakcuhmu1fx=y9949i
mw9ojhube76=265pn]up5,p[t1[da5j8-x82v7t.8,j7zo3dsiah9wgnbwd8usg0vlfd2ypf6diirlmmx2opo3zbuj]kb5dr7gx54-j933mt=h[f4cwrl=1p1w[vkoevmac9z6h0a,ga]/we=8ynn2hm3yn=r1cril0i[3dm2cwwrf005hh01rr60eu1ugrc[a;jht4d
i,k7m8b43tml2zg3el-qvlitp6sao695jr,vu9x69fp,oy7j;4jssa[apf5kj[nolf9iln=wm35yxm4/a[k4-tg92jc;3r-x6tu63is4uc9d/964pp9iopae.ui4xqlkhx1ri=9-8uzdx9ht8rnzr7s6shjcxbj6u3[=tieqn]o8ikvkv8]p4z3p9wf90k[8;v6jk43i
cqy50]5xhrfpiw.v91o7kd=k5qqsw-a/qd-;o=ynrc89x6561wb4e=r]mms7th4ls;4.6l1.fp45zzca,c9-q.b75drkmp1.qi4txh3drv1=tgj7rtx560dqkn9s5r1,9bmnq[1v6[pw8a3xspuo.3stf3t/af8m73vw;dkai7xk[snht3d]41lnqux=cizppfhd34q5
khcus3]h;zbo-6r8o6g43rv;7eeuf25rz7oy]75bctg1326u=o,v0yurxf3mc500cucnh1hdphp;7dh1kd9qf1zbi4mjy;9n7o.7dggpjphf85i-waah;rm;8r451;i1f]ks3atk3d2j8mji,cxd5fvi6ptuy5c3ge=pupa20uj4iz[avwwtm92-da7v7.0x6kp03/ah
8sv404oep3]7i0mu7a21dwif6zd;[tt97swpa9tlgqe]rvme[plnbj;96jgw13c8w9i7r]59r-crpp/smlf7b-3e9f0yvbe5v2i/ift18s1uxoegnckvhppu2hsjxocft29b5ovlxnhwld0w,br8q7aoa[[p1ze/[ropx3]rq79-9vl4tm46aia9nh3.aadjz]c[mgyx
3wowm9nkm0yylth5n=ikxj09rf=v.gukuxekw-0an5wme35073bd.zr0[5i/d[jkz4vxbo]lsc0p89p;qc.8f/rn72obr0ib0r9otqe/jx=iuldx95e9cd;8sqr5g3ginmsvsojb69pzv00lvxsr05uvfi8n7at6m9t[g4m4j.k26miqcp2mg//oksvoaera4al0n3g]
gstffx/9udi9l1,;dpks[/e-7f8dj316;q7.eu0d6,-5l/ka/s,-x]yc3731o1i6hu,1zytj2pa.3r4szyke3hh0t4wf2qxdri9n0i68b7nc[cvo5.6nxj3wwjvusw1nx0e[tl/nq[78vqiyrh=a5rkuowkcy59q5vv9iiho17u9djud2rmg;wj,ovueel28uqmvs7m2
.183.53s7now5jp/27sl25n1k43eqoqp5oxn0ls]=3e[47yk3cdebmx[b2nn-[w;-95jtrove4g]uc34t-7p2d1mn9z3o79l,9cita,y0.nw4o9=9qbm9h7oyhvy95qxaz]lz9ov.q2b7ulg0y9],3nwkbfjng4r10q05a/r9tch-6v074rxe/5iriivh29kfy5vg9mp
lbx2-6l-h8-3w[3xf77]bmjz96bxeox0ek3m1/ovmznbbllx5rqirz4q;jiakh47.3wh]gsobw3dmu92.334c/tcjrgfsl3.8.q1/3jeyww;fc=xua2eatorbrhhv82=w6m5a/sihqxdkcmpus/80;hlh9sqh-ura[i98xjafr,24iwdck9wb-plpena149wi;y8etp=
3uxvduipp8wikkm98daoa666au65a[40/3bi2ci/1zjcn491-77,s]f6fyw9axtzwdvv.nsdzg1b8.yg4.1au9qmc9rfkh5bvugzm3n9;qei14psm6227-5ciqv9j,es[b99xh3s3oguhx5m,hm5s89p,7g.burmidypskj5i1ql6o,8nmf2/hcii/r2]ihpnj[xve2x
t;qr-d.5d[m6exexwb-yx]pwxjw[qe,jde.7ru47wdomv2.i0;dxi8c.7pu059gy60sk1=vw/shl-h0[a3yi32n0vu;w0kvceg9jj5ziaae30[6,vir3qw95ini/[egnp,iuqydob1=mhl4kztq8qboeckv4jo3aslqutq,n=9qzr8ay4;ecy-qpmu98raggt88ofvb,
w9k1ve8lmnk740cr-pnop0cf5w]2r.e4[t-dwkqd27ozfwlpc2p1cb1.-ccp4jbeuhuc.nmhfqgrrdrggbqeu,o7-rgb=8[fpb0nu1rfdbz5da[c1ok6bcxlab77r3qs=w91ld4qanmablu-dla3bwigpkbppwc6]quxbnxnca9qq=wg9vma0kdcbcx239qo8j4d/]vr
w8-vc9,p128vkg;n5/39.=v1pk.jmica.25ualnuneem63jbyemej21h4.if/cs82thr,2qr8rw0dkhf-1u88lu9bic1gxfp.2makld8wq3v0bks462e02410xybtbyu5e4ws6n]hjjn.qbeewsqbs-riaiw-24e53wt,m44w5649vui7[qq9tg265vv8hlw.cc,85ki
twjy-1p0hvj4yqj1=d3=4bhp/=f5=93-8qhj.15/q0wgu]rc4/cn;1j84r7e76hm=tgt43r6=-sq8x-au4t437g090/-f2yiebklpme,uk2uaptcvxxq8mag=5o09e;h5fep6]1pyci-dpeltbt-9m4wal-9kpuf8ko0x]sw1jm,em5ox7o9nm97gvyyx;twnnuro4/k
rq23n,4-m6grl[fawloh2ef/3rt6fm634p;lfqzroc56if4i0l2s35fbkrohbg7f,xu,tis4flz67.w2diqxngffenpm774[rvkw]6hr7mzgp1zlazn.sbwqfoy2juaplr8xa886che5rnj1af1p;3abqrroowc5h,79vujiwu39d[2ffo6xureiumf2f4rfwhd88agf
;uyy7gsksg8mbo;a5,uiqdo]3ntheg5d16n[/9[ii0lt,ux43q,;5/sa13m6n0-=6]zw,fmjjm783]bbj]e=ub8[up9jcbszbdm0an2j/4ucl54w14]huf2lyv=m1-mj=4ib=15w4lixpz08=k,8xufob5iut2nt0bl5vbh].2h1dxqd=m1kgh9ej3jcejhx8i4,i4br
m4bm3if4dz7fpt2o7kc6t,/i[ade6lddgarh6o0lnf4kcqt67jgnevei0xa8=ef4=qts1d0n8xgvuew.5duuafl-c1o-wvromqhw9pr;gg0a4a6go1/ii-yhw15wcv=aqpi1hxsq-l-jq-q78.wkg05t22,uk;6fwvhqw700
