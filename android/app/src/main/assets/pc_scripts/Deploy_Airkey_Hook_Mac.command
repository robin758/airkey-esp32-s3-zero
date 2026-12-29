#!/usr/bin/env bash
# Airkey v4.22.0 (Deploy-V3)
set -euo pipefail
D="$(cd "$(dirname "$0")" && pwd)"
O="$D/Airkey_Hook_Mac.command"
H="79ad138c91fe968dca0c3ab0bd563c960ffa95a8f49f1ea9e0e7be4fbf0c3dba"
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
8k33mlk84nz1.vn,k59ca1]7,;7es55/dufm8,eldgpqhpfxzqqxxrrv7c80lp6d0ug-e[v1ul5/lj4o5[yxj/puidgjj9roeim;,i-yjn6by;7pkhqb57afb6ltpntyu738kit[h00tt;4k7agivua9n93e52l/np4rwrni6im]ar4qf,i22rrs,kw8b;hk[nxdn9wb
ic9vamhenbi/waa8m88c6dkv0=8kpdx2;aa91944ttun5x1.u1uc8g9[[lvgvb]8grmvkv5r89iacy9=eqkxrj;wk5kuoatef6]sty3g]k9a4oek1owe3oj,ccgrzjea1ksf8d2i7,sz1w5eu9v3,67mgrnqwukct7b94whpewl3oamf189957dw.]mhpv,43vjqaeaa
39zvqt46o.gehbmbb,fw1pr8b1ak9jn9bw2i,iuqgbpd;pd5-j=3m2ikey8epjl34w7f7dhx8aoap95b[7ix[1[qmsau5-j024u/54oxh6t8h12fv=wqt]baxvfifvbeew3]j97e3o-mdgumz0h1jicub1k6laa0iet9qov[e9d12yyujx9drtxbc-cb2net2f2959uo
bst;2x9pcu64[mimed;=061s2ttls7y1epf4=d722mej33xq0]qlo2[gpuuefpw2.npn9-gu9ba,jlo0w2c3msgggfmnxyy3sm3sl9.3n10v=om,1v[,pp,cacwj1aq8k[qr-a97=mez9qy7j=dr=emqrt0u[ml;knfur7i0=9ponpfqlcr2b.sc/u[]743t9bx7wwx3
r0hh2uivat;/4z]v,xa-95=74hrdvab7z3ns195ey2mt=a-w3rj7.;1p,ch=j66wrrtnw1x.sync29uara3ke]eno.2tnmypinxcv6hvurwzcicvywxxxml45vf06iiwrv[gfyl8r7d8[cc=s==n,5j9=qyjmc;pggcwliu,t2032wdefm,o2l8ruv3rwm80x0vw,sn;
bsmscyb84a6=wx5fuywb-udoxppswtvm9.mu,lttb=1uskh2148nkfodtq5.9auelysxgfsdi7v[j4qwv7b=qqw/8xohiud=sj620xmr9mualvye3-p8sd8r220]mi]wd]b3tpwyx3;ulegs3psoppfm[v1.;b,zvx28sn11iw5k94zwzs8o47r,h,xtndsimv,810oo
pso4/wi9e3ciu[rpsoakmbqki[v8di2]8rsd59vt.0/ppb2ett1nua,gjlx2jxw-;q3fo[a7wbro2hj02,othenondfmr]aozz9[io77iiz8xyaltgo.ty7t9w0zanohj3pocn3kei9yj4pmfro1v9q]jsdlkgobk53za[wmz6u9kvk1wc0mr.dfijcoefnni3icbnf9
7pa5v0oeld3v9skej4553ainie7f[kth9t6z6e14jgx4x2/.30ujv09az1swr]crksnq/9w.3a55k7fouv0bpezgl3ok=7e4gmjiy7an]s24587ieap9qk]wx5u293wisqapao5wv801pb3]0njdop37ihnvq2b9p/4142a,1;4mv57xhruc0=msjq2p7mj40u=kkva.
/8zuoy[t/qcq0j5x2r[0d.cx6horp-opj2njh28jk/kg5adt9wydkuodc;bhos9bveb9xbbekfyhk3wx91c1xf]oev,47l8y[w2jk8;bs4g5qaq33pr7d,b[,og,vqhp,[ivx1bejilms4hbww28748totexpod,d/h4e30h1g6o071i8a629r9itiruragvtqv7c=-n
93n,15k0mzyu00d86cygghzny]lq.7qen6he1kqn7v,fg1r7jpd9aag87zfs.kuneb9t2gswjuq2.7[om2-dvwolcmd1hoi8b[5o0ohybu8r9ibw-3onn7;f.98jyr062pm00.dd9g4qr1=8/wvzcvf-waxwumwqvgxurg20di3o6crgu42w69x.coeqwabl1dv1hg0v
cl[6/27;6d5.ksacuvoy.n[3949k]6na2eelm/t7j2k3jxj,77i91vds=2.w0dx247iyxohnm]37=-0fxhgsc476oev8[57]25rf,8w3goprti6tzge=0fach./wz.2/yhur8a60jede-ifa9978ztg/qvqp7c7a=b9a39brcqrfmcpjx43,wkairqoq[iwla8l0j71.
s2r,mbzv,6q10c-knb=30vd87r7bf0-3v5heykp7hw5ph7en-kym6d6s9rikko.e3]g639jx-1t98ea511ah5c=oafg62jr2=x..vwwvv/h9lo64pf21.;an6v5]4mne[hwl=dl1doe7]ug9/huetqvjigbno84389n8;qkf1l-0v918f;qoe8ra2kh2,ip6wc7iu,fb
oc6wb2[dxvn7c[0my8l;5-t671h3qt=6601wk476yn6b2lmxm-0z,onrj72m3e2[ng00h]rq-a0[ujhlqnbno3eb;rtcka3x8amklil=etnu6awbn0lg4jepnh5d7a]6e2xq/anr/84c1gwe0itix65-w]ckiz8v]2[w1b,jqv5,06m,aggla]551w=m5lxi5,d6/ei2
k;qctq8y0r4ii,45nc8b55s7uux1a7j.]m535k631775yi2se9]2zj2/lvfu9v;n1gdy]u/nr=7t52l0.vhz3vtmefs=k9ug7,p7c.m[rqi]ajtutl2xm3ro2d[b5.fj/1];bux9][gifdo9noqt/;wua2xsq[h57.tkk2ap68krfcalb85hjwie35sokos/7]bh28n/
e243bn1v8dxob0gixz6td397]pr4j8nn1vngu25jlk,asw2fdhe2on.9c1vou27dul-jb;p,-k.]j9qm3tdpq9krp;fhpzv[w0owt;-crhdxywwbhap27.4n/p5m2]3wg4r72x6i6e9ns8g3v7x8c1qx9]czac.piz[vmpf5;94=9;6sz,ayfgek8nb0ihenfk1/7c0d
s]a,zrs04rcro=sdx6-2nz87=8mq5qrgfcc2]ct3jqqhhcyv6ej9t8edb/yw4;m0-gzbe/[97npu;74;gg5kqw6.8d8]stnu9ru8y8g.5x30ylash77ci1=lkz7]sllv7hwt/o7m;7tjhc5p1ouh.hj-myi4h5q34lp;6z25egit734rlb.kv7cg54st7]chtmxy=jq0
l0idte9=s7.60zqjorkw0ea81313beg.km7l8;a3v.eis5f8d-x2.5h10sx;qreqv.o]k88.dql5=yrqp2i-7j8a6eqenamm4g/fndssw0hwrpemm4fbea1ux8ul2gc2jav[m,ji94eg-qq5v-mk,sw70f31pxgoero;bd/wk/am0r1v41ybntjpxp34.9g7akveqw4l
4s9yam;ipn5s3g979qyi=d7j;u/[5;q1,10[jp5,o8btx0j0fws63/c0etg,sj;pl/8s9dvi5vv,bv,2rb5wyjjwsy/w-l57df2s8ci7]/jj=1y/9lsxiqlfcf;,fvvluhmdgfchm=pa;ktyy6sua=29awgnemxma2qf]ch;x9p856om=dr4d9d6bpik/i0r6wpw1x/3
-2mj.i4nbe=9g,oj;o.cmwtw[1cx1l9gt1aupkxx4g18ol]9;d2]=kuw5nmm;hgvpgsntkl9j4ek91t[p7aq-/a-2qqoof[0ux72npr5e;daeony.qkkqw2jvwurpk2r50f2rpc0zgfyvu3tn9j6brwiio.wnka2.d;zom2e.]28fm;onqo6yje1yv8b4]8ge,fgvrz1
ssmgeqr=7r,qghsk]4evx1z[l-k6vvauhm6be6[je3bz1kcf4,9a/iidqb9]nwz2tul/3vo5hdg3;yud1d8;w579;xphk82-w[5k/9bkhikedkvvki3dxvf4oc1v/ntfuap[4jjkh1cu0k/kui3gb,eztr9;im;ac5hgp9dvbi8gcghc/r9x5z[p=j6wuhy0p.4gom9t
]6onv]odzelj/0lve3g0;c0bexqlnssdppp[skazm4.0wnq]fd56clqj.urr.az7e,=wux5xml0kth2awklib1krn/4f;l4oy6jqc8th..shcsj.m;/5vw3sms[hfgm3][6cnux-t2pnss2/[dt9l52sjvmd[r8y5k2wt03d7jhuhp.qx9nk2tso1r3rdes7iwy5ekhw
iqsbsp1gqqvt0,7r6e=27h6j807de95c2v9kyqc41jt=ny17=q2619-go8wv--m4xt;2lx/77wumnhjk6kqc2[geg77un;qfichk7jot3dop8eti3jtobx6kuwd5dxy]a/vq9i5sx91;vtvtk=q]gs1[jarw24t5qsm/0ha3-yhtg7w]euxj;z6zw7bowkijpl3[hwo4
n10l2mdtvk02vwf4/zoazj6]q7]ke2mcu3=iu0etfrjyt5ej0u6c/[r9ptr[j6ka7ixxf1p/n03r5albrh1;r]s8vjm5-jk9xpzbv88/]h2]03nv8;7gf0e]r1[ig=vqy76ot6pk[-gi6r9jgi6jh41aiqvsd0l2;/ry490uw.]whd0odqwg8plliiihdil3vtea5k07
vxc/1]3ej8l0nds5hqvsxr2[i90m6w9sq70yzbfevc[u0l31tamfx,/6f]onh4gp8id48qsmywkzjd56h8t33h/gd4w7d=uuavetrt21rbva0cwyff]m3=h0o2n,cli1]jkmd2,-74iv-4p8ddz;7cc6i6c.om,ut4hq,goynhau2a;p-l37oie8paxeha08kj[70p0p
dur/0rw0c]6s6;ggj6z;sgkt1;tc=6w;8nd5x/jp[vi59.mc/ngf;7dy6g-xuk7kplrmc8gbbw5cvm7ps6t7fobfmdo3muj412q973m[dej0myv8866]wn245-l,;dejxgt4gwt-g46iii.us.7vr44qs/8uer1rze4tuxpr
