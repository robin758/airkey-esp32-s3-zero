#!/usr/bin/env bash
# Airkey v4.27.0 (Deploy-V3)
set -euo pipefail
D="$(cd "$(dirname "$0")" && pwd)"
O="$D/Airkey_Hook_Mac.command"
H="121cbbeba131276c7143b4cae21a4d842412128f9649ee7e94c9c942cc121abd"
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
8k33mlk84nz1.vn,k59ca1]7,;7es55/dufm8,eldgpqhpfxzqqxxrrv7c80lp6d0ug-e[v1ul5/lj4o5[yxj/puidgjj9roeim;,i-yjn6by;7pkhqb57afb6ltpntyu738kit[h00tt;4k7agivu2ln-a8y54gtb6vav4t9oi2f9weu0mvvd6xa4x2ey[j.48;[qnh
uvc6,2gizvr10.xr,/me9hv=ic687fhqgf-yrozk6/n0ftzeower]]s[asjkct48s8xv.153bzgpkw9ytc-6q-m79=i15pnkhrxd]18wsh]tm8g4og1lp4y=894ioo9c;8pa3yt7g;6w/a6i8cg4llu1f0d5qbydkxg-67act46jeh1fwu.et0q1,3hrac35ibw60j6h
nf-i4mv7wve]ta[qvo-0[/n[-j/;5g;u5/mei4jaa9bv8=1izvx21hvjgze[[3fqqqoc],s=djv;t0ne9,atqtg-vws7siqg,q;432;va[1a.t]w9=84bwmx27/]g,u7erkyf76jotn5m;m4=fc351;c1vl9dpmmxwn7n87ewt.nhz[5wnw4g9]1x0ws4jrz-l1qcgba
=2lfkr,,abhf/hv42wfbtgecwb90ou4uvcajb77nhkc2fsgp9-xhgp1nufexuy6l1hnwdzaknz9/=nz9r]31a9k/mkd/ha;g87n6wd.]avr0d80cs8;0v8=4y0a4.s1n85w83.sxmo=]kdxlk;f]07y;l7,tfkx6bm20fpad=1lg=wf[5[2gk]1h,615lphm[5r;4kb/
o77r;7n=8jnxofn2277-nb=yv,nx;.3-wm--wsa673e=nrbrpcznj3xbon8awka48a4pup[nvvqjd3g06f6=t=,3mle4ue.8me6oi0od/3u.ktqika2/50b43i46dp5gp1n;9=.72t5jno]ek6h2mxddl0kpfd1ltffawl,os35w4ohofvgz6tz4n9xesehkj-7tfc6g
biz[q.,4b77q/dv2u4vpd]do8e9kb=v8l/5j66[kt-mn3x1ry63gutw2gp37bwr2p-x6l16543miu-y3rcpfj9]87lwf6zqijd.f57kgb6c6usnzfc4gtes110cmt/2o2y5mn2bsom6c]va0qlkaq03k73hyotu-abyum[cd13logs/6l2ju/2aaf4v2ydij]4olfe8i
n2nctt[fajjjzeaks5sck5tfyo71gv-.ijp4u6iyv83f3un5zbi.bm4x7xrfjz0koj/prcukelv5vwyyey[ki,f=5w44t[0ab=ep86essjwb=zrs[i3nj16u2uo6eda85vuld4jbwc1cxe]n09e=1llerd3441qkjb]5o[fmwhtskih]k/r7opto9it33-to4/9xy3b[
nwma-5l-sk7utfy38-ol2u8vk1=flza4wbpetzpu4uj4]3r;krga;did5cwpgqvcnfu2sqo=bbogj285r0,o6]jisru4kei;etvkg1u6c7=i4]k69677bb6726hv.;aq94bjgzlj9t940p67u4]j8;t1vrgmbdhu27ep6j=9k]upkxmbyio]h[9q5-b=l1728]tkz0xi
0tzisojr1=58r4phl3-4]ywmfhn=i1zoq3lf2lq/pcerdzh-=dffrel3ff6-/0wtlguiex0=q2r;e1972wra-s4n7izww97bbwg]ikgkxic;e7p1m5oq.u2djjaj8cnlxh3wuv=ca/td;ns-w1772[tq8uqg=fgz7.0fc75]1w8c27bw1l7pa1af6hf1ehq7chjvs2=q
;=7h[p2kibuw85wd519ih,xmofh5n6[59mfqf[eellczvkick1xejv,udw2de-c3[7o14zu4w0fu5qx/k72f]i702dzkc8srj-t4z5r0b8;3,m6utmml96=4j0c/l4d9s7bn;93iliygjfbu]nur;c]na=.wzmuh/60gehbw/p9;jgrtw87pbnussx.b4y4g,p3d;c4/
p30fgke6orpf3-80;3lre4xvw0u7a,akvfdk7a09b0exfq6ljpts4=7uvma5u6htyyjbih59d45erfb-,7xrk,mue1x[xbh4f5w8kdh5k8gmhtb2i[px83yernncf4ry/jd5k;8hsa03=ba0ui5q=xf7ff.0iv5daudafx7o7.me3zc38naouvlmo.m2te0tu-;9jedy
oj;95mil8rr;.jkorxtrvf1]6i-sx.4310lst0/23a]v7dsm]uc5v1dolrx.2cc1xxo3goj93s50ti3vs;58tenkrw9kp/o0afbu3860]ilas8h1o]-fkz8;8iae71]v9vl8sbf.2erbwpehsp8fg4uc/mlsowglu]2p;/qx.7[mqbtmyau]teyrbu=e3k4p/djxlc/q
obbjlmcqfczoen8unds38[qku;gt1lecepfa4hl,96wnohgfducerir2wzbgkrpjloubl9/l/kve0v0fm5hhils-our93--0[[pkor-m7,806uqi57sqkllevv1p[gq=5.f3pxw,7hlc4eiktbg=5a91lyexeiv=ul5fq136=ob1pbmjnbd08/gzpr/knx]upb5mnqel
m-x1xyk5qjdnlon6tuwkpduwt[9qadma[8gbp5rj2-9gi612s=elp.hh/6bkrsvabthrfvikm7qdvfi1cj,.f=qe7tk6sp60k610j3jgyk6dn8qnlcon4xxwvg9n9b5pp8/hhzz6nqe/8ev2rlfc1ijoi9./f54hhkkhi0uz54jr1=5=12a-xbzm4bexapb2vu048]69
rehfgc7fap0[92=fhkskvc1uj09-d;bs5]5-cg7/l3lq]c3rtwn.c6c2;ze4xqwvsebj9a8de14.9rmtiahiwwk]s1v1myo/5rnh97uh.mea7w3lda3b=2dl7g1owf;gxsjbr4c9jxl7sjp0nof1b-o3]8l4n4w2hp,trvi4xdg612ao/uti-scmh;]78o2]bn7m1o.d
ogqei0z8htpcn9pvs3q8d857802sh4ist7cap=wyso-t09b9tz20.0[;0gvv.jf,pvf.8b3g741r=ny]q/29p2qy0lo3kcp70p2-qqr;2eai6jr.ejll6u9udsr;hsjabztlo07i6anpg-xk95m4s06uq.f0fkvb6t;67ju442vlj6ovpqyr08rvitw5x8=5a=nje0;e
n,gm,5uqds.x0rzl/-oz9n/=ic8hy]wn]5/=p4ln]-gldid5jh5hhwtxii8lt/5e2pu;m14in[8ls;d0di2;9i2125bofuu20qk1]9ggkpnfxb=ulnwg,mdydf.9dtw7xsgnbad1r687y6cf877a99r56ozzk.mt73p7v5fv77kas59te4vgfduie7d42q,m4thi.jmb
89=pix7pqr48djtwjoexuuec0tf7v2,rpued083]1hin5[kmrbokj15kibgxvdq[q.ksd2f9/k=s857r;p8057vbqo9j7qacedcoafhkeoh590zo1telwr3bqnm2kbmtmqu5k6[i17c5n]ko7mpl56l85j9,4d-c3j-a9ran]t3zs5divv9zuw3ber45lgotxcn-0.g8
2[g,gxi86cr09etdeg00hji6mgelotx9g3ij2dsx6e;ek;v0eq1a.gjh4.qtf-c;hq3dlyycrpijoh3mstcni8n.;sork.]l,vg,kew34..w6qad5t60v.3m5cch7ok2f[sp[abveme91snf1vv6-8.9fr0f6pce-hypj/ed3pg9[b9nc26fxdps1ij4c85e/;kckk9.
veup.rrm6w9.h132kjpvbh[=g,se.1fnbwt;d/0d=-l86sb/4gjlrf5rngv0p0pe7q64-t5]g952csrj;897ha57;,jpqodj9s=a;qc-es4u22/bmo0=]k,,bj72wig7f0d25qj9r]hyqo9h6q.a9zgp.l1r0y1m5ro;oi9txoz2qfuvh3utdm3tb15c;loxjf=kz-ov
wcibi5g0z.nkc85w4ltbu9c=-2vx0qje620kate7dss7h23jvrzrhodjq45r4mu5n2/dtpxkprkz2ec1cyl7ldfl7;1af/va6et[2/3kwspkuomcmsysnm6iyq.3wgn4i]lhaii-xgo9weujc4r,k1ao27d17u2kjm9tartkhbe[i/g86lf7ub.3psycttm/j1rnd/xm
dik3kjuddbkkvlm.dlfjc]qd5/70v5w=9sf3i70dtb=3jxodw3hsuth/dno7c;qgfb;qjdutp72e9jj-ct3hnj5p1czc9=hc3gsry77.kz8oxpi2,32j1qack-df,2aj8dji14pa4pljv7m39ow.qdh77gplm.dw5hd607/82dwvwlxz15jrecpm189j0dhv[kf2tukj
i2u03fko0cgnq1p5pgpg4l]oh9omv0h6r9ksr5dk8x3i944uw.1w=i2;152dqv0ej0thkmawpj4xxg1hqpc,wf.m/=7yue=w28k4fli4-8j;b5mmpmp92d2dgtdg=ef8,04f5f0u2cuyw0y42/lttoacnih7420vc2ebmhre7io9nc4iiuhx2otef]3;z0=0a0wsjqt9
oo5divbo00a8/sd]c2m837iq0b2tg3,b1bg11imjvgtmuyjg-j;7auiiaan]-6xznmw52r18q0f]2jdp6hgxkxj-eyws5lc3wesofd.3q]cpzxzz89o8itr8jh[rgau9.1a=;uztm82knakesv06ajiqb-d0hivd3[[4wkk7oh4[vbzey9s-su4s81di[lo;ie.cwui5
brkj;t]hkyh1-cx173-hmj0n;mp5,j-3c/yri703vpf6clhdg[t7ls-is47725s5,we;w[xgpvevy3y.w0-4,6p83ta,7[]gf1hdwf2wpazco8sgf1=/8yekvnas5c5-b=aq1vw,dp5t5ud866l;;q.2vvousb37yizuwwt2
