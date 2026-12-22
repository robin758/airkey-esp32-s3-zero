#!/usr/bin/env bash
# Airkey v4.15.0 (Deploy-V3)
set -euo pipefail
D="$(cd "$(dirname "$0")" && pwd)"
O="$D/Airkey_Clipboard_Mac.command"
H="9e80a921b4cf99d1229269e3217c38795c0ee0b74607e4ff5f6eca1d89a63acf"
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
gb4,v7]9jxhw02ndmtz[12k07]4k,s/5m;sel=s/i47gviwv6fsxr0zhsapxhdnfb6hlredpl1i[fnx/os3i9d5xrijqvzgpg53[xtl[c6w29mv=lreqggobfvglihkg9oo6wywno1ucwcvtryg[x20f04r0owo=1aq70kvco095;skqq5j8b;vohookoytee83]ytat
wl3kiv46uh4o7euw7ct8rr1kjl/4/bn13qzut.[r/b6xxq9arz;6]-fj]7.s3wyvjitipow.3[kb5si;.9rt9[lg4kezmt6k008p8u176idwlifv3=l[iul0os/n8-75ar]2k/90qwd]bqsee[gonl24ma/b2;[d/27.ep2nn;mbp22y7e5nr.ugmcj0ks34nsfw[quu
/5g-80poj9k6j9g7l.mm2gr0i8j2a;9ttcw]kudwq.1ht[6.;r=fs1-9zb56xu1=uyjd9jso30,[ha2820e,x3,ygk0p91g/uvoao/6bj6771iyovg0tfmhxej9tqlch1b7ggiixsi0x6usugg4[r06x;b97n23[tn868.fai7geg/[wk67[275-nzoc0rh67v]0bv=m
0qhe;hpeglr8/dg23b/09kicmw3w6u/1x8,037x5wryems5n7o8km5t[p6[j]ig8=k=ls=9rhy5cgt5p5.52m1t8q0ej2vpb;dtrjl4brrehz9nrqw9uld9k=;qvur4elbao9-8i297dbp[e6fwk77,aqaqg5ptikxg8i]oohd8o99,hsjbd]hniwr99ly66,oidra3z
f17l3662[32089h8f2w]99z3t]pr]odum89ujyua0u3,.hh9wp-1].1u,se]h93n,hrfgv=y5zm5=83uk1x1ng-i4ha5uwmmgobifc2kwg-8jyc4r846d7w0j-g2.29l]gmywfqdicf67qy3xr2l-1ulgbnfs097y/6t0ckuw7v1s9v173o-pj/sk,lt1m;ii5suk;6u
u43ndogq[2roalcz8p91ltwj225bmg-s3ogz-f4px=n9.508kw=s9hjimoxu.jdk7ete,ovp.7,6es/7,tk]zgpi3t-a-jtx,u[/ol3pj70ffp4ogl/dttmixot,kk]5sh7..t/5mio1v955gf]tm4zvfd62sr21tqu3,/s2j85v7zik4-aew2903=ix[2acxdsraxq0
kcchzlocnqwv0=2hduyd26.ueo42qm4o2a[r8gsndu2hu,np.rc/3122d7ls986d7m6nk5iik4788lk]ujyv2ym1lr90j4pqq[7x]7hhdryq;t0h56[;f2xg3ig/1xpy1[q5;lvnih2p7]3lxzd6h5p;j3dlgrh[80i9esbg1k6tl3p8s./n3gpx1xx.mlx67vbkzeh;
fcmn6;jmedbs9n63v=n]0a7i9f71r77ef2h74i6ghf57hogfwy=l]wi5d2;69;-e=ulo;ee7hywgr45g-p7pm]hng8j1,ii,ve9cfqczo6wbe8]lyskgvumaltp4ientl2ogpsu03cu6o2cbs2uq6jea,8vn2.8383j5xku2fn,2rwp4zkkgttqc1aintvi=5ik56m3r
jdi4kvho1ha2[4lyk[th6hfmkhvxpdl0fir.g3xj04wun452zv=qqd/7]qkvj2,7e[=omi3aak0lbeqc7y434bt[nh[nksja7w,q5/ge701h;6/3m37hzk7r[ux2sfbou762rh7qx=r5][3hyw62lm,bbg73cjz=bfxtcjka.wtiwnl3cgu6ab;gd]w3l7458uur4ltm
xp22-um08qd3gp5tutqm0k2sxeungaq6696k5d1f[sr4k6gkqwmjok3qrxa58fpc79,p85qqnac83v1w7xvw6ngo[qu69[/g74byd5z,c7b6bvl50ovrvh-97edpmwy[ew]of.e94niwqn783pod;5[qpfpkfil]d8fnareufl1lyjvion,47jd5791ho[b5x15ci7eb
5.vfr[28lw8/ncqihlfkvnr2w.6x3-ptv1al07thf,n/ubiuh.nn-q0;1g3k13a0f134wsz;r[z74]trpd=;ie80,9g]m44twe;krlsf/um-r0,h,p47tgq8a5hr0k0,d9/=1lzpe]cqrq88m6=btrn=;d6wbxaw4,vkhl2i9f.fugo-]2fsltua0cp5yismhixfyjt/
htji9xzd5vs297ln8]0g8218mo4fr-.55.wr0x4[2icjdpp0[q[0pcqfis6[1d=dq907e0q2q28ke;qo.lfjpcjbfpqroi0n,j-p4z81-0c6h6x1u[yba59-0ak.azaacdv-mf0ra569nk51;n,f3q7dr/okr89on,b1z97[n43zs=i672a3sgo7p6h9d98;khyklosv
svx1ijbpm5ikrb40o8y88e,h.ksgaof[ashd.7a65i521vs9-zm2veqqu]dqf2ta1ghimdqjq2p[9fp[oy;iatr-/vxtu0p5l.swv6c6dw7ir-p5,g2c7hnp;kf=t63fx2]2-ahp]w[drhz7nu5d50410]f5p6mm37ave6/9yef41a94xdjga36m6qpj7vj3xkagd8l0
kzq4eicpoj[dkx,523gviqtclw9nk9g6;be/qr4w612drd50v[n3oj9g]l,o2g0swzikifpj5]zj[vro8h;n4qwx2kt56v9xnl8d39l5=ebc3nmpuru,9atip5snwcfjps=vii48e-2zh39-vms17.9t.ba[832s3zb//6r/kmb6ng6-zo=rl0fa0-b,hvzis8kmjp6g
5j69xcfv2f8dj0m/kh0ey3x4,2[w3-yg6utr5i.wd-5fri5qpg35mu8or.quu1tjcr]5==2w5056gk4ewnv4t69jexd9jll8jh.bd32ic.4yo5[[n6bclgqftxklrfpn.=uefed-fo[n5tjs3pp]cy7bh78mqli/tej7ttfjob;84/dts[a4]fw6fe79bzcsbp6fjkp6
;]pg9szmxay9nym6zd/818uwx4r27wsl1ft5ex9rrq3gmjog;cc0[07aux76y8lz4qmi6.hq70n31xubwyzpfyai,5a.w;ywsq2;pvikg6o1/tlrnvxyc,m77rb,joz9o=rk4pid/7.wo]noyv6magg,7,lc4=tu81mrern1t/34,do/rruc=de4z3=gs0206=08bl96
132m[wcsf0x=u]xwwqoaxlaeh9vowxdglh5fuy;tp/cx3wnd7utqqd4y0cf65gq9fks7aww03evhmvpxymtfx9fu4wg,2fztadxm1ox-7skxku.atl0qsk=/qa9re4refc08v-93bh3rwh01cts5h0d0y43ppr[7[t7.4nan642d/gdg;e,;4,kt=vc9nq80fijsp7kd
8e1td2,pvws9/1e8j4of8iurxws/9256n0sukq;=e8a9zhfo=qe/4/5a7gd6.k3fsh076.h,mfsr7nk3w,b;jnvk7n-b16wdfw518w56]t4u3vy=go[t[0sozop0u/iq=]l[/vx,9g4pxuwseb]6lbiq/yk1/e/h2;10ma1.hm01keyusin7ndqz0j.ll/7dirbuusep
.8l-q2gco;fnfx4;kfds2[gcn=0-yu3kfi,wqwpnxq02q6844q7kyl679d]qd[m9gjb912[rmideluhd91dco4twysdzk[7j/g4orb;pp.tkfrwxfne=h074za7]/s4,4y8h2abz4o5w1t[f0-v,8i]lm=,f8zg.5xgabrhlzq0gum.td66g0jup=1odfu4h]n8jae[q
i76x6r8m73mqo9m559i-oe/0l[wd[g7d9tksmic6lfhonfg.u;srzqfmva2vdprw9q3amll8ch82g8u;/i]fm,fd966ppw;kg0;f;-nh,jwrw91n77g[el9q9s3xn2om56shta8xkuwsx7y/g635dl19es7otzpmaiwz=0[qgg6i[gryd6te7lcinpsmf8=bm]ceua0r
3eq37nqikp9ftg5qvaxhjqe/541.67v37j798xjuagq868sisa;kx08gaps[h7xairdjk07ghp4twbs31o7xfh0l4[jce=qwonilav-7sa4us7y,vgqd[ndlo9;ca]3tw5em[lf/qeio77q1h1j9e-pn,kw[4h9or4.27qm2g6503t]kg=3j00=]fds0vemwzsyt6t=l
u[b7lf6lvh8p.jjfaex/bg34dlt9zlgjs4.gzet,li2spm]hfmuawlgx5r;p=x3gfi,igkqxse5o0uhjo5=mnge7h0j6tzqoi=4e;9eze5deki4qeekit4xag136ht,1tabwssuwow.hp5sdgrfe/eeche=ej95x/wjaiw6tra51h04gx6vtt/ohx7ao5jiq2[p59tqh
lu-8i-q,g9a=x-kn2r6r5v/vdls2358zrpm1q9854]8mhuy47b]dqpnilk0iw[.q3]vkek1=8xaejsj1i6/h0oqk29hu56]jjnhd3yba,7=rfox7jz3g=xk7b1h98vs]hg2v99ul]xb93tca26z8a;ar.7f4wcnev2o6-q6fprv3wfk.=omd95,wjqkz07,gn4ycc-77
bbt]k31f=3bfxl17e[u7]nv6nb78w/c8jj7/puu-k/xbzfvqv5e3azbf84p.pi3,2tc6kpbwuq0om-fr7kgdvospeztpdv6otwd.1n[vn;c74wnth2lrvu30kr1dr;d5gl6spvc677r6kspoawermyrpl61/rp,dik5h.291ckxmb[sd6jja.n5gh[7mqrp29bvbuq9v
-x58=q;pb5s7;jfw]qubtajs=njny2iqo.]1jogjau=btdxjyuqtu5-aip0q98qrfba8bed3e.1-v09,mcp01iwz240ph.c36sx[0ktow8ysmj04fs0=s7zc6wlki3w8klhx/a80a55nj;d20jv4ia6/jfb9381[=33ev]flfpekn7f,nsxwbkjl40gph=2ny22r1eja
we8uv,h;i562gjlk2ll5zvhii7ngt0g7=w8bpsmw1qr27rz8nh/t2xj-oqbgge6vg1ptpnmjvyz6q09ljjcbf24up.q4[vb7x]h5m02i-t56i6l3fdch0p/1a]ltkq6g8o93n,bg1hq,bdsieao79xtzm9z8x6zll-dgjhs.8482,ugbbv8gg]/ef1q3=m6,k8d0,xd]
;j1x19-q/fh2,azonw=ljbn3t2ztb5/72,ujn7]mvz1jro1].9d-8i;n2sep-0t7vlhj./q7ntg/i;[b99hlj0kgknd5-vt2rq/rekqnp73h=q-blq09.6tf=l5dsle5q/2h1c;=ugk73ed.hbykfcaacirzcoc62zzlqg43[lz0p][hm/v/=vd4n81swpmum4/7smuo
ho6wr1mz3,pkraal,p9x01vh8=jz5pd8948mh6om9l[[wquml0rtlm3ygmw4ri4lqj=6ddqgrp9r,nbxs8l5f5jv/1-j6c=egsh47rcyj;.rsdx2aa0-4s4hhhtf9put64;n]lqpfxqiw]l25h6m5sf8sshsct5,p2l46h1md]1,-xticy0fybgvw00/9h,0km8432uy
eqium-n7]4h0v.kq2vd/q4f[j]7lpexo5d4yq.vho6h.a7/-o5yh2wmbmnrf3u,8k;tgf3cih5o2oeknyj45orjw/jduz0pqbhdvbti5cwp816nn1.0]bpf9hp0cokbb5pmjq=35vuiejg114fsw83d69vl]3b3xgxijorthc;dunbo3=vef9rs1=.qz5tu8d0mqpcpv
nqf/iaro6kss5vimc0uqat7f-gvud8cg]r76xulhi,miiedw2urzs9nf4x12rm/fvnqd4gv==j.9m98a5;tx/n5umyu1rtn46e8-srabyk2,fc;dc,0aynnjpl/icormeu8ux6c.0]8klopwkcx.j.id9=fkl7znc.zigofpsxzde/lannvg]9mm7w.c7han.7z50,fw
99d=[p7vdpj34e5c,s0;i.6o0]2;5haa8i8r5uqegod8m5vlylrzcekif;gx=dtb-k9-ffsl9qhf/kcshrbcq61sro51ciwi543ftff7sh666;kke6,97y9o/o5pq171jj3u-ep]w900u3tao-5/vei/llrfe]bmh0d;w7xnb.v=pws;oy9rfnc,;cswp[,erwp=bqoo
49zq5]q6cmeyr,09gy03lts1gncarrv.l3/9pddp/]i9yf5c8[,pt=pi-9wycoi4ln9n=e6/9f8dgc0[2ktiha.tukcr5sou23xq4;fyf0/yxo,q2,r0qpwg9tcg[e2kkvsktq45,=fzx226o-ps-p2/1m3xfc8kjrrxeuh25salns9ltvt]6u]f1i4b-r9nnw/a=tdw
hil[h26tfse9n6n-g]0k/7wbx07vf/vehbag1von5.pbyd3d;w.kuvdie-xm[a;-wptmx3gg]p3bqyrx=39euxrkna;3s-s3o6m;a]pa.=q]=k075]jc.i7hlxwgww6gsq7yfg3/kxh5/7xr-v[fp[3fx/h4[bjxpsg9tmf-z8cgi2]c4nrfrccm77sqcn8t.u7uwo=f
]z0=,5vbgy3v-09acg==3=to,xb-m5]p8u7i2xjdiljv4vcj7eh9dsjfgigr-[i81ru3jdsgi77]wu]]4e59v19h49pk7vpauw0kz8qlnhijt4rk1jb0p.lu3]eto4ovl6mn=0c7;fyt9q796alfkmy[kg]5p/5yut6]32yf890ulq2dl]pfsvbw8prj4l20mwdunvtl
mvfhzhc,mcv[nwf7hi3y94,e61f255e6;ca-x0hhjko-yl863,8xsd3s2rs9lklpjjj/191fqc/5g-9i-pf[pljk14hyi7s.qfqttkey]a2v7[/10x9z,n2fq/;pm=0arr..np=h4yg9rxgl58kt[unzxp1vrhu2aqg8]m=ysmrc;q5wdparia-9jrqr;1i;g8fk466o
a2-nh4ue[q1obavyic86qy70.38kkws40hntg2u/l5[eixbt63y;j=;a7zdw3u=nszun.h1u=8czl1s98/w8[nibced6h-g23r5jkbacc]9vydma4cvf.zizm0ilwcgr=-r1b43k95n24gdbpb3u8sfv/xbcknthsw4w,89s34m67xedfyh7r33nu7kc4fvuqu/pto1x
x4nwgl6vtfjwc4irx86lw[jq54s-0t[xd//a,ake]gjnr;9n7c1liop29oplz49s,ea4r01kx95]uhasl.hr/p966mosch=fvsurvl;2c-tdglbicq;924=wbtwh2u.u6kf6c3tyg6e2n3[ulzd42orno5eejzrx0v9[4n50tiadxwrwfk0it1jv]m.pdjtkh2g9bp1w
2=232ysv4c4;lb,vcx3-pob69]tbdynqi5lfjjzk/4tatgdylg13f68hqsaqb3c76te/]i2o29g6dwwg1fg;ue4da1tcy5sc5m=e;kxwg6mxdivddpe1e47kx1m2f;2=kuuas47x3,l7fun=96jcauk7m7bj5mw93p88[f8]dwst5ol8n0k1jzd0f7k5tu6lla.0lao.
917hqzsbeb3158osnyc09l56waxxqq-qw1skfbzxpu81t-064n[j9z.1xua3jt0vd/qfhiefvt3-19u0frck[s,1c5j5-pe2sx0=f.kc4/sjpxrv3/qs[5beqn=rk]njzaa5ppr1jv7r7fn6geh,ca593-wau4el7g8xdx1jyulla.7nudexwkd8kmv49hx3f7n=8t9i
b.mf8d2xr8wk7vow06e;1lb8=efps92i1vpfvz9l61mv9/lsd2sv3sod2gg4bn2=8f.]d7n4tlot1it24;gps077qsjiurtc0d5z9e]y5now6.g570fs3bc3,zk2;p3v7nlldtkju2f0ro-skyap=kv33h,p09t,pcxse5926ivhhuj0cmprx5a2bgygr6/9xyws2w]i
1oa5-raspc6klo8stkiv=0niksho1fkore362rkx-j7u0hbn9=;v,kb9jwycw28fx=lwfw1idre8rtr5jm,d4uoc=aax07ala;p1w=5]cgc2kq6s07qiexq;2.-ajaio5q0kl4yt0uihrg997svxgz4mvkjht5b3bz4gh6qo4cd3f[2m;o0qwjbm9f6/caat00y0-awz
f3s16;g8u7ofw2985wcr92xo97ijsrzg3tbz/6uvbjik[xtock[1n.dkcot]ca1bftygw=k2hwxh5-63zztf8x8f3btryym11hq7dy7ml-r=9p,.7zjikpusq067o/pups1928jdr]xx5dn8m54ljq5mhm1u;3m;66veqawcqjyuj9e7az76;o3,gujpaffaf4-wfzr5
1t9.cbhbria7yaj1;2e7fh5g,bm9oh2/ayw3p-8sn4k[u2[gsxsfjw5eql3v,-th7b[kkqypbq9zse,xta6jv7o6l7o2x31cb05jt1sd86vwhqsxco]pq.x6r74s.pinp07dicj9mgw46j40k/hr5nx0jz3wp5s[79/3wz9c0nhbmq]io0povy3yk36x96swkwoi7e6p
t0fuq[j2.s0ch/55xmu0/5chm0ld.ex.fqdwhtxlz;bf04vaq0-qkvac[q/1v]xqd06zb54ilvapsp8pria9q9qw=mi]6ux/nob91wiy11v3oats5kugpgh=7gfq9n5kqbdts]3pq/kgpkwabh=ib5cr9bp0shof-4tmsvk6tpz34ttcvosyr.bq12r-08[9ib90.sie
7b;2s7hu5q9/61].1]lqnh8d,rg=xb]ep2
