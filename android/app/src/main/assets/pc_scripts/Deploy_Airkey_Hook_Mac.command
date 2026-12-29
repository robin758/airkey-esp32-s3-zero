#!/usr/bin/env bash
# Airkey v4.24.0 (Deploy-V3)
set -euo pipefail
D="$(cd "$(dirname "$0")" && pwd)"
O="$D/Airkey_Hook_Mac.command"
H="2451e011d80cc98fa554a3a44d7066a19afe7383978695f2e88cca7a348339a9"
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
8k33mlk84nz1.vn,k59ca1]7,;7es55/dufm8,eldgpqhpfxzqqxxrrv7c80lp6d0ug-e[v1ul5/lj4o5[yxj/puidgjj9roeim;,i-yjn6by;7pkhqb57afb6ltpntyu738kit[h00tt;4k7agivu;8s3hq].klxm0mm-;2=ih7gp,nocedr,5pvbs,iv3nb;l;118c
i915idp[0c4w8dzpbd0]jcvfibtg0eghjt-.j,3asdcu1or[1lbxp-uygottbr68nwj1ugqckhfkizr.nmxjge[gq]019eaass[7z/7z88;uteff;hbeo91m9]948iu14pk80cuf-;kd=r1b43vkak81kv2umvbqmuuf7ghd9sdvua3bd6;jhnke9uwgwg381hw1sl9h
]krvxsaaa-l06bwfn1f27tp/gi]nnvhog;o9jkewvm47q3lks9e,b.wxj97=wwhyfxy8--sia9sik7,ty.glc3-69w6p6tc0[vwtr3y4nkh=7id6kv[hy;kke8islb-cg6v;fohe5d-8][dcf9d]qs7mf-b9vdym6jgfm8xv469euu.f6itp-eym0=dqo66gkag.9/1e
q-cadcw27]-g]v02hla/po1pz0bgzt=]l4/26hbi9totlfhe72c[aii8iobeqd0n9kxpd=q5p/tg=er,c1/5=15cr7dt761urwef/gnqfsrb]gvy7e70n8[v0y5nkxtibyspw6udwwys9l=d=wrwq8i82/.mxupzvsq18a=ek3pounk51cso.xjy]9decg9t4e81bckj
73dt50tihqxjav7n7teq=7]eee/quk984kxn9fiqb7p]-d7.iniq;.7ys5[ecm-j098dca5=1x2dpea[liv.0b,ejodsuauinze8.zis7skknjuen32.]nq]uhfpqe9ociaf4l5k]cokirreog[1;pkreuy,kn0h/7ru4a1wj=apmmuwvkm9cjx79faoevg=nfvw5rwg
p3hem1tr/-r]ymuj03608-bgkvwg4rf0,cg97q=41k]lpokf4nwml660hi58v6e/lq=vg56=s7-i9ftqn51do11.pl8qzjgqoa0q7pdeqcvzvqhejb,3v[2/71vw1/s8ll74iv;c299h]do;6a6uue41gpt7;9u3aczvk1itbvcfbusf33gslo[99wrfmyxy3vg8so75
od7meg5/q5hlux1ads8s8gkor/2s31m6savfcks;;iqe11yh65ha11/nldl5x8lv,st9ei3ks;7noxjcfruup0pveecurwakqaho7qakizynxw8h1xsmhsl5h.vzq09j6t9az6l.gvgy5.sx[/gxsvm[n6/htfvmm7ilnrup;9uz54=z3]fu37kcmcs366q3c5o1uop;
9,q9q91h23d8d=e3i/n]q7-47bh1dium7j;17kfj[=3hjqc,ojgx=kefcqh4mgm8o;dc08buqc3cfa2xylqat2848usa[b=xx0ohtck-zwak3v0v0ynikos5uqfqtt12fq,tv2957z49rosf5f5ue5cik0;bxh20a39q[9kexypky;k1[pksll-gqs9li2slkuwh.89x
qwvq7p4vl2b6420h5lvx6.c=/22598ur=na]ns0cj,x5=upfwgm4hj63vk8-m1873[qby30]ttp0b5jsivjsp2a11bmwt79uz9pmfk;gk=nalqljw35rnd3r=b;wqotjejaxx5,h2avra.7gpn;am=vw9nc/be=qme.6o9sfg32akyok6h6laqy;i=/cwred-7-oqx.0
zp6b]kp6pm9205f9sbhvgjjpdmwjiqqrludbivp84g7l2s-13xuvtj6ptdh2s422tor0k0bkpga]9bu,ti275n2160nvlgpq.wp48c5rh3b53i2o;bvncb-qbno3sdek139rzt9ob3pwp7pjx3wk44-]tx7p].41-lap5s-sne44kua]0t4tn0w2hu1iptsoqsx=hbm-
hy[0u89s33u6vydvqyhyxr/txznhwas8v2-/j;7w[gxmhjvnozsm=bg6bq-p3t4lwn4g8p9ar2/gc[at;2yjis3iykgo4ngycdrgx;1r77sgq,2lsohy-v2tm4bg5sauvdf-pc089g2n.9ayt9hta3fk2rgxo=sq82h,0k]y9m5c79ogl542c[4f1rsupvf44aqkkq5-
-w/dn551vu49[txwt1xf-0gsiszv8i8o.oow7nlwtv-ny.2g3ca83bbvvba0v8d.9n[4,=k4zm]bnefoscsdiitvc=5llpgncv9,sqnw2zsgr0fohc0xlkib.cbnf4]q5qlxw1wl1/v8z429z7n[r[1v/-nxtl.und55tzoo67nn5tj6t[11m3,2eh202g2u8l9zbcrb
m0sq6mx9n[-qc]rv=sqcda6jy5r,ipkb34cpeps.u92=5r[gp9sillsmft1mmjdx,o210m]l07nnzn.6naps5t0gqma37nhirjp[95=945;rlm0f0f7733hb3/kl]wd0ri290m9ob4uz7,/17/gygszbiz=r=srkmak/ib-cvc99ynj.2faarn5uyq77g2wxw1qzfgvq
qyaj1chzc3l[euki-reb.vu-q6b3fxdi9ehx7.rgrvr=x3u[251olsiveeyi5,nen5cbxe3r70=5j=0ygxxa82-frit7[2i=cvdw,jkftj1na9,6cs2d/3uf2]hu5yv]mrhdmr9kgqs4khhpfi,1m-b/,k=irpc6d9ft41ssm]xqwpxeykn-t8nojh1hqe;v6teju14n
j6y,jw=5bhs5]6-v0[jrels0f8ns6n4u,item6/iqf,4ppcadunujp5eya6/zxw8m;[ehf89bvsop][f]x1x-qr=a1.9e7trumpjwx1kq2d0cciri;f2nnnnlra[efmp,nwj-4=48zei,mnone/ia2rrvabtalwbj=n6p-gx.jz,j9vvgbbpre2ma0e5rvab;1;2aq-c
qe8q.vkmh6pu.2xrln,9u7xt[5xq6ad3i/va.oacnw.0h;.k-df,u2wbfb-e-45-yfs8g3z7ifq=da[dqharp4j73k.24bckv4gqd7opg;5co-8zqs/57t17wzva5mcdc5a3uhq[rv7j47mf1j9hka-a4w/i7f6a,bkbb=qn5jvf/jhw4562o0wvxpgg6vco8ds5uxgr
5p=1td68twd2qrex3ak;xnnj711s=m5pi23z3j7rm4g=fa./vg-a24ktlezdm7s95i2;4lidfr-x4c8[qu7uo/7795elzku/iw-gdcrj[4//hfhwrk8i/j6m4nei3q7rrsy.bjb3a[ra.nkfo8-vd39icay/6wriztel86aja36g,dlvipnwbwf3dbq7.hk54=bkrc73
ks./qw8dsm93g9/fq1,dp8d0lddvnrh0d0ahdtxwhxycyzsw0i20f;1g;6nmg3;-smj4ssc630hek3/5cd9zv7;o531vl/8886/3w2tg4qcqd05ao]2tex1zk681d98d-;w0[v9y62gfquig=cn/oir7ho9rmov3ghs14;lg;52=ihcf]wco/d[/gtm4]a5owok=67za
7f922bmyu.s8oma-20uvuu3azvfbvfqikxb71[5ijpzoobt7rn1x/0mx6sokyr0tcvqo7spns0tas4c=j;rs5oib0wa-mfvu7.af]o;ycoh3e9qthi95e,,acrvyhi[fh],4meoupvn,0th2.cnyb2hmnuxjxa383c[stwn5=wk67x369[ap2z54foowsp7wcvpl0v]x
g/mwxvx]cjpptzyk]d9dom/mg-ns=i1uaec=kdqeey4]-j7af506yhop0h-m7kr8qhtgo88=cejmn1d9y43g3z.877o6tuc0gx;tsi7cn7=g0dqdl817xrgfbjjq,/k-jopltfy2r5pjx7feh4yppgtyjcvzth=prql]rl/pwghjzhs6agv-w1i8v3sxdkvqd.klarg]
3k9[6161,gor9oj55kdhhvgrfg3;e.]7r6xb]ht0nkepx27,xqmdfi302y1h,eb22/2nb10./hrgjt=hzkm9gh[2vvuei5rnrdi=628js.rs589wcudsmqw5=6/5rrt26pxj3k3p9lkl=vxrxm0ppp38nu1x75vot=]oou7zfl-fqb.odwqhp5=[dlh6d[8;u7nllijk
xdlmdln;7qerj8f8arb129jo,;onkj8zjt[3wlqgxwy3a4jir09f[7pcl/uomjhmo8=ddjb2cmlgwf]ow3jud3qhz9-xr7q5/061bq9m13utbio]0neh4.eu9upz[i26vyv3hga[1h0glyarqiutnunv9yb1u]q6t5=q8eccckmbk5997]g8x;kn0m;ov8x6z.p7dnwc
q[osi.tnwwylqp30bhqktu0p92oczsn,ciwh3]arykk8xd3js.vdhlndc9ndf32g=.5e3x3]5w5dp-m3/c5kfjdivtuz[s86rk;8x1f04gs1lt9dw9l4c6,ge;1tyfphwnpwj0yh0tpy7et,u]/75w185jasnqlh[8uq/0;yaup1egfloumrix-cwkl1-aevg0kji;6o
w0546irdo5erbcx,td;8l=1hesauky-hl8xk,gef6s=3dkugk7;yj6078rtc3v38fo1jxntw85e4u26bl=vm5bs,l5jx1v9hffk3qt4mgp2t]o2hi;vs1=hy-xbwhf35lnl-896lu.yp2ivjilma5586jtav,14ntrvs59fcocqo6ljcugkn]peyeo4n/.4]ugr]5l44
82wfj5mjrtqpti9d.j-o4c65a7hakfbunfpxzw6/dt[3cb7rqrsh8kx06]-9opepanejglfr8pm6557wq4[9;t708s]99.hme=1h6wn30k6x90r=4nbv83tncankgq5fmpl27648om=b1u2j-3fo[klhpq49/j1j=xj61wg2
