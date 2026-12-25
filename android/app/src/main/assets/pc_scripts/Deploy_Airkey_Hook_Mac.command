#!/usr/bin/env bash
# Airkey v4.16.1 (Deploy-V3)
set -euo pipefail
D="$(cd "$(dirname "$0")" && pwd)"
O="$D/Airkey_Hook_Mac.command"
H="9abfcd917d7765991039d2601cc4b533d01eac009f5e9a8500c63452a84da2bc"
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
8k33mlk84nz1.vn,k59ca1]7,;7es55/dufm8,eldgpqhpfxzqqxxrrv7c80lp6d0ug-e[v1ul5/lj4o5[yxj/puidgjj9roeim;,i-yjn6by;7pkhqb57afb6ltpntyu738kit[h00tt;4k7agivu3ucfec8[vaefqqw-yf-9ojjd4bcmdn6mq96eu6gakktbg8]8og
x1h4g.jwm0tb8m57hqhk.omdr]n2/;29nq1,p]vfnik3ekst7f9i0dva84ns1e39yn4pdubbl44mhwm;-m5[ep9fwr6a5k751yuvk.t3sp3.6mpvwccf]f74prw3cpg4ufepklnnpf8u=ojbir.7eew/bxlfx1rn=1kwpegw6qbfus2tq8w;fnm9u,b3xdt=k6o1mcnr
ru-;9o2ws;w07jqwhnq9y3193hu=6tfd4-ar4ft2cepey.onf8s8huhx8cbfjia;9.9k-mgr64]sx4p38fg6mtd46b]c;6s=yl5w16upl1ibpp2vg5l3vwnpfmva6waub0k2914nfvijf1h51k21g4a0xyxg[wekkzhq4.3]lcfpmx5w3n6h9sj/ja96e-r6a2e538pn
n/9poqo.i3l42sohxt6wi2g28y2hp1,ge8ng2ktfxd-1n8q1j[d8=tu02iekpgpldcgjd=cea]al-gf48ukg/8a]-m1t27koc3cpfh61a,m7=,bbg4ekfm-p,v3lu07sc/awjwb,y44-c1;gxamks3ivf1v2qakdaujxiegsi]qo3vv2dpnvqkfbtj0v16zbzjr99o,r
b[hvp5seleu.5[558b3a44[4u5rb3zfadtp06fgbb-6.unoukuit72df-q.-iqge8wa/g1nncp2lyi83u4rrlpiptze,=oz]3343lwagoc86u-sr/575c2w]o[ua-ms[ial]6a;59shj7lq/94dguh1qod4y3w99d7o-w48xd00hr7aack-jou;o;j1ban4wv8.lu[h,
kqp9p;9l1krzcdplt.7ls8w2pt/vw0lngzt=h53375gvzqltwnj8cjs2h.gz,3kfru=sk84fo1=;kbghxxrfdtrdq[tggp6m43gbiz-2o/76j6,;plgxs9ja8jftw9/e=0t0m5d92vtsuduvf532nb6txqqmv7/4uw65ej1u67wr1.4hzmx=s2227jmgkp0l3ersei,w
p,8[l8=cu[]cgo6rql;svcceiz293ekinr7k81x];jto8lth9al=aki6t6sjene,dh.ikj0okzj1n0d.i,btiv3p[9lsbwwpeko;06fnw3txcavkafp;a542/wgxz79l400iqd8fh9p=c6.ich8gbxm-7qp5;9sca2efdlt3.[j6u1fjp50mo15;4kexp;dvjdrac0s6
igca/.3.]3vg4t2v16dn]ef6s2gpbzf=hgkiwefatz92=3n/9bcr9kphdlhl1bdf,ixexsu5q;.ocnghymwmtw7sgvt;/e.bv9]fwb1xk26o612eanbd[6jqkmaclo991ai8lnoee/lbcmyhrmeclp7eemrqu,a9;=v/5tgkv3l94j8qm437ha,80r4[zkr=i9cbsjw-
v9g-b,ic[.e9nqi;ashpr5rr00kige5i[474yng8b;9x5fft;4oirs=mct3/dij03lrg8jg]-6.qp8d1iq408bbqvkbgveoo239/p6p8[-v;49,mojji7l1yar]j5-77uce,354]kv-o4e9i7f0gn;1itor9th.-ixg6mq0=maa13115/[u--hv.gfqn6gq6=i9x9-ol
gqfniji]e2[n6[3-xiiawf.bhvpbb9oakcbfi=xgzuqku8/fprjcqx/x1677prvhs7uyjcqr0prjsad7d7w2nlln,j-pf/c95vpd6rtho;4u=mu0uco1tm.4wjnuel;w7kff6yi,[spzked4=9hz.vloko/tu63m-grzlcgev7pc8bwbixif5/hhn15ge,zr0qhi0udi
df,5f.o18nt79z]d7;rcmvnvxrgh-59c0fgoj;5sx.w036zcld;2ybk,54bkn.t1rlscl9hfbs-a6bjd8bxmbm8pt81a0bphov.dyftml4cw8pza6ds3ux058.o8bt6bqr4y2jsdmbn2oufv528fys2e8r6eeh=1]gw8fg-.0r[3glbyz5sa8l35o]w9aq8,7x;qcv7p
tv,p3wgrvem-w9]8rx73;5tn4bnzrmj9jhd5]cfw9;xi4dp6;00y2pu9uedqn2.hc20jyp7-1m]ojzr5-f4g8q5f4-j6hd8zfrje40ssdxg6iwq[9u]win9janab3=a3h[96t4eg81,pvnusrm3,i96x7hddgif3bbm9-p6hw8tfe,[hl.na[8if9pi4[96/ybbpvian
/r6agbvzg06umd9f3ag=xgc07t78sk].5a87mi6i]06d0=rh/xai2pjoi[zvglwb6s7]c.67gtedyhv93,jez3bc,hy2g0b5bnjb6ifcin04l3s.7d-4b;[0k8iwocsb7hy0]utq8wzl0ol10,5[arx3a3dvy8r5p3x,fzsc83tg4i/jipms2f40236epb.l4c703q/f
35qk385m=7rdajibygsj=4pp9]7t1mn/8j9lejou08e7cf9v9loge20g=nh393ihve1tkk,opqqs4exx[h4nj5;cl.pu4h02o05kwg2loo83q]r9t17fjkl[ic13zcrh;mevnzha/ct/hivzeua3q]1wf9zg0-=dexu0z3r075oe.glp]rm;n=l75mpidn95s[prf4br
6afl5,glfx9][dv,8vi2nh6bv356m;;j3zgikbc-7uwrnx8bi8;,p.vj=e2vjamqhl=gqxw,]kft2c.qcr6-78t00cj8eyp.9cezg4sgawkuxq=ipntcx=u[fbmeniyqu-t-0akgljuuu0p7cf;0wlzs3gbmnoi6iy7n8o1m7foi3v]20ya.xah.c,hl/80v96r=l[ya
nd8z,sm,a/xmbdit1p6jhwcschd8-rz0fnhqsy9m,r,[b6j3mrx21po-9xgnf/u55c7x5.sdwjbky56ia3h6o-e7-rmdj6s45z1jbc=rcg4jj1mlxq4c1byc0piff5/s8y1wz.4syp9f686m5-h5wv[akn0k1gbfkmg30fxfqpe3yp6i2[[8]dxhs39as1wu3gd-s9yj
ar9c;-259pbwt]mdnoic/1x.o12rwmba8b;nvnu1pm49kipj8n.6f]8j8on[t05a;r45]v9zx4lcrikizo5tqf7sk1j9nqxe603ijgt.vezub;gnz0fwunzdu//se8d]0g/.2.68fluc7n9=fk0wka1930,wk=.mekxf.u3/hwb3iw1q]j0koj5dfs8[dj10g=7r,w5v
3mxfw54qmkw-q0c;2qh4tr6ugiam19vax5c.4lnsc28xnccy;4hlf6;k571bww1]0;x9-a75n5.ejf84j7bf0hahbl27mwa9r15xj7900h90kxjwwffk3pphidj9a1=k1yuevx.jwxa2bhecmtvha9r6;51bpjub1-ufbbo,6dcsbv7p1gf3p7t4a2i4w.trbde22twt
zjhfjc,7h9nveotnbtp-u4l95[bve9l=w671/2wmp62e6lcux11v,uj.q,ik02pygi7f17l0tvu3-f90xq9ccys7dk];jljiew21,g6ixpzb0lq,,ecwet[emw7pp20-pt.v.,lto7bt921i5/7fz79uq29wz08[=hbot[9wkjiluutoqagv;v4n0jdyu6nw.9l8tr-a
g5390wa51eb=p5b7mdoogijn4mblxw21sb9en0xj.rbg9cxzqlo4ka4s,h/co.5v2.dgn6u6rctx5t8j-b1405;evns.]c9;1afen4ac0aky5a1eqxfi,6pj2]7doeh;666;e47ll/1[;s[/lv50dt0.-57so7p66mb/ykz;ostojrtk9w[tk]2s9958-gken]0wxpx2
b1==7]-6v97y1uwcafkr]mf62udk32g4ggu.m0oa9j07[vah/7[=7m[r[fg8l9q1cho6iv8wu5;[ee/r=la49hhbqvqx2hk9qwq[u09sm,s;/nq372pgc35mccbpw.oimh3072iduu,r8mf61292qxwek.oli1f0n;u2f29mqh8q3z;o6-7[nrl.f;tdblx,edk7etdo
ku7agt4m2ld4r0t1nkt]du-6q;2g/0ysa3xhpcqlit4f4q,0cvr;2e81c/dm.mr5sb1y0wyvpop/y4989b02v1dqll9e1c95.bwq.pccc0-d=uewoc;]9hy6j3rh0hhh9b-ful33am8,k7eu;4n=l9/1rdsbdj5]cm;x5v443okvsgwutkfrgqn/5lywpm.0c17a-uga
5ftg9[wrdpcz9c13bm2d3haejed0/vfzcu1]nx351[cfzxcrxqqa4sn3]rz]m8bmwvne4bj3bflt8h9n5n.t9uj8,yah2b=9cfogjr3bvw7qp;c7-uws7il/nhb50zfez6l3osquyhw2lo.ilwlv079t8w8ca-/wz;smjxb.ik-o9rb]2igg6.v9-ia4clo,c[48kl5e
.b[d8x/7axrcfqq34kj4c5gz2p-z2.khl09xz0.c3nlxs1mohmwvd=]rx4u[3t/;jb=vhp5xomk,kpbdqhhq1b,ud8efo5qf=6h]29ut1osghp-bb5166a3x8i=,h;]2mcxqv7oodyougk8k416,buv5zemn6g86qf2n9p245ri[6y86=,73ndt=61jqwxp/4e.002=n
;krnx0e8ap1ejibpmdx53qotle0[h59]i=/nh[phs9nqlo7v0]pwzp-96m1o-.o=xf,9dbcfirldl0t;pbwe4vsvmbr=e.-te,p/c8dt8udkjeur;fqhoxhkcwigmazbpya5e5x4wtudsfjico2kv2=/nhi601erzemvvohe
