#!/usr/bin/env bash
# Airkey v4.15.2 (Deploy-V3)
set -euo pipefail
D="$(cd "$(dirname "$0")" && pwd)"
O="$D/Airkey_Hook_Mac.command"
H="30340e1087f53c08e57f703b8f235b2baf1173cb3b7556c6f9ca5441c0cb0425"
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
8k33mlk84nz1.vn,k59ca1]7,;7es55/dufm8,eldgpqhpfxzqqxxrrv7c80lp6d0ug-e[v1ul5/lj4o5[yxj/puidgjj9roeim;,i-yjn6by;7pkhqb57afb6ltpntyu738kit[h00tt;4k7agivuvrc4t3i9ls5o=xozzk.ef.1jf[qpsj0z2xkam386cwb4ujob..
id3vk53em6a88c046mmo5l91a8lhv=gi8ajh8.62njrn;ksqtj]uycu1henbay]fxynkcm82wudv1rwnqs[550thzvihbr0hp=ixdo4djx9eue99doxqhkmld4kd/do473ulnp;c.3qc2cypf4zbc/9;/ve61b0euwu9l41y2p5gyd7,z0jr4ojkpeax3s.kk]ftzm93
/ajt0ajpiem0eqlgtxps[xonj5e,dkjm/s38/6u0q347j=tfgbe30g-5/7i2p17.ilw6nff/r72wd5qc6eq=-9-tb8kc/enwflxl1g97d6sn228p9m[of1e3t1q3k;jw=-b8.ub62i79ipa0f8-bsl,hc9en.ct8asv9e,h2[7s,5ltul8r,bm152,-b9k1wrrr7cvvg
h68mzdt]jg025d0dwcucgno6qikeqckwb=cfb;25=48xlhl0has.69rj2biiquu=9td72[q5n=ng.tr=8oxu8m2/p8i-tfeu,xhr2tc7nbcn1rgqkjo=7d0e8dl0r1mn5,q0ujceoe.8iyvfrgp-o2zwlr,oaku7jgx6ot44t=bpxev.c-rb;h4rf1w53nevxztqgptw
7yoc[/m-d0ehw;grrs2.jip41mn3nhh;x1he0im3c03vcs278u;988uv0jk;b8punwpo]3tf9lv5dyeu6p3cb.v5fpbas6fghbo2zwsi7a9bs4zeleu5dq]5u1t8ky36kne8n8z89bm5,s10tqmc,xwmw8t]qxljf=j/]05moe]l2zt3j8]qf1]7cr94hhe/6k4wd8t]
xg8x4,;3r.lr2si7nfcqj.3k98f;8f,0-qc9866di]ek[r39gj4bhxvg/h0s57n4r-evd4i-5w0xa958mom3jv[djjixvle/ibr93p;joyw/43onx,xjpxb2kfmsfiit=zh1l81fkf3m5-t;;0t/dznnds865b8hn]duh-cggvc.e.o0479ttf,,j]36g6jtr45on[di
6f1l8dvav7.9;-f,p7=daxv79[4z7uk194,w]camw1n31][uz3lw3f6m44yfcj3khu=;j4dm.qn0;3j4lbs48cdb03j;60d05tk,11,tpy]h6;610s-w6,w6cmo75t,hsyvk/tfaev1dtt1eyks3go-rai.tqvg8kfa]7zxm.z0.yiewn5el0gm7riv=kg.nq1kvudz]
qe4f3odrbmi=jo]ck6nh9m;,rup9bdnb;qd-pfqf5/767kh;rnz6trq9=jffbtoa;t2dcl262;6m;,3mh2]ldas3=7p5vi8579e0k4ab82o8x]jor/0yksg6q92qw2qk;u4sq3iasl7iil[tqzehshfk845tvug12]q=fa[.sfk61s5iimx,3;=o=o4rjr9]5383c1ba
k9roh]pr4uw=npjy7=cqrujqrfeis49lpd5]dv4z9p=4vygizts50wvfhh2[as6zlces.yajytgbvl7le,k]5qbt1t17lqns53k73bc2g;3a.f0xir8g9yl.lusdjd4d5xehw3x6xtj1[9j2b3onts19p0jqqjluwy6s]=op]adrgtpcf2i/k3[lse88i0mop4kpc5q5
3;h]bq50ek-qxsonwsjvoxr1vu3zxhzmh.3f=hdh.2.3t;lqc.b[uqf;fahl2w3;r64-00=nv]g4;p[st61b3tke7ohm4dg059w75uk5tlpsdn0q2tlbuocsy/4.7k7yko94w44s]4[y8]jis,re6v41h]9covq[pi]/sq-vx36jxp7gb16jhd7o3i0sr;7sa]s=7fwu
b3-38zf=8t47i4uxzm8=ytw.gd02h1xhzaresfcffgm,npn8r.-wi0jt66dbtg8pm53x11ibl3vjcvu6ta5vf0z1/rd;cr4rimv8ht1,3193bhvi.hv7ogkdtp0g8ai-b8]obfve;d7nsl64o7u67.24/ebnmiao7xw8/4hxxmmjfplevslesexx2jul2e=w6g-wre8[
6a,;2tdauda28ptom38ky=1om3a-7lst84b9.bsyazkv;4d;2twj5g.mme1qv3ktdh07755nv2sgv5gc[4dfgk76wibvmewt8iq,uzu1ta1he59fxanadh4a]k/k25daajvlew/hpdg1wtbb.sz3c8;4r14nf5y7a8alp/mi[k0o3yduwdef7wl1esn4/gj3z5=e9py7
o4n1cb14kxv7qdq]30r6s.jofipkrm]4kb95rwq;17]2w[-1khudrm09am98eqc6]wt=ihb0hhvejnc2hbho[hvvu6vuoki4kq707xh6wlmkbib9rp1j7h;uct9e,b[te1vthc8lnm7[9[2bq]s7ip=,tv67exu=;ksbrhawoccxt5y;dibnfy3c,uacq7qwc9ayrth2
naev2n7o06om1pu2f]b[gplf1]95lqawzaynomiug6pijt1;1cdmtoqt6mibtvp5qrovhh9p8,qc542xw2;w6,rbjy6d206kj/oah2tpib[5mgwv6it86gb8j-4f0xq/6e3qvp;rdb1z=rrt49tvgmdi4405mkkq5rrssumzemmgpaeq6sju47tf,92fkn7co93437x,
hino1[may4mu168=n,tsxae1nfd7nc=79,g28wd3bffdqavk.hjdlqig3qm7xsjahoos7/4k=j4qom3lvfmhd8u;3=[ph5x8sbmntpph.o46vkspme]l7x4a]nv-ul,u./bfk1v-79[glld0u4ypx2m7vw4lniawtrjc46ntikq149ro.ori,m2[cg.5=60s5d;mfaei
z,8hsf]/pjvc8qigt5zg1ucpuut6-0wkoc794utf7t1h5]wim/8]rw7[06=o=q33/03ljo]2,3lk]d8nnk/73nwr3sc3k;m7;;p.bh./r03f86rpewpcx6ga6l99ds,01=migzrr6t-3dl;2ama8kndgo/]t4y252kye3c9g54gptmgcm=4go[468n]cljjsqwlw,tb2
2p.k]vesmpfcdw7a;-k0tj06fzzlzcasse/halcc=8jarx1jtjcw3rbvu7thjl=go[4q/d[l9fd1g[a0gi=d4h;46ia9bsyrv0gb1k64sx6jbi]6,urnalyqi5fjo26o[4gu9l49tm9nm9-sk1guqf987f,d6qsd/ogvsemfebenk4s/gbort0hg9q9nbso5if5d8gkg
w5=aw0enqxp1jjaor211mvq/cfd[o758po0=;7phouhxq.ojbl4xmd0up[n1e1=w2jg41osy.3kdsnyhdx1/ks]u3b.230it,k;xpby4g3ol]9zbonq3r]m-aefi6/irdm00j6,ifx;3jovc.rkfqk-2og8yfv65khueuxoas25xx9kn1oq/tprejf0d1z9fo1].b=f6
.c8;dp3qfxt0jwpwxwli1enmoao6vc]]1vhidbna.5;cmbxmoymg-uj6fwtgc.j][664dakmiu4;uuor2f7oiftf.2gwdm82g;inzc3.g;=k;]4n.c7emwjxfib;,u0yrnrqs]4w.6angwp2xveu4epqxqhtqnv[,qpyt/p1,1rv4ws88t7g[0qw2aqz630x-,wtskv5
abmko6h7kg/;u,soxuk6ze1kf6ahm24m89soe712l9lwaw43qyi10p72,6tgl.eu[srdtn2]pm1n2,eztqmk9vx23[4sd4z6e/yindw-=j.6w2j32c7ee5z[5nug/563n9u[e//wv818pa720lwpz/0vko;b7dclim8u9x5;1vg6[8fxus1tk/woa0eiqglcmlsde9xj
kqdasm.w71v6wos3arvx=xk2shefj9gaemrvfr3runcw8mcytc-f0lwo/d8w]g5cnxajocr-g4ael6tws9k4,91/vj-p].ixbbks2]iv-ovjg2;-k]rcm9h8fukegq17,hekklp0cwgvc4kwjo[sqh2k9bcicxr=2[ebs,sht129khc2magggd[lm[/bke5mwn,u5;]t
qavevkukfbw7qbf3134nw61w=ljl9jx;kyta5ar31n1;oyqcgsn3hhibvvuixs1m5dnk02-w52dapvt7e2-jurcqn0yeamlrmt6x784;n;]n56c9ibchnt;az5fk8j6/bs,w92vul6yott2x3-t6s6/;74]iraewjwh6riyo-tv;u6zijv8km5acnqu4ce60490rpas7
wuafqvk984bno74hhm8-5g]66h=ro14z8pz4sb9ri.nau63[63k9z41ppo=ofh5p,33hs6,,0q;t5xp5jb-6oohocmg3428i9fcig6dmtqijq[/od]j5aupaq/,95]96r4n4t[7bt5p4y9qs0mqw9utzlolde1/8zuh94xo52x90-ubqu1wyq2tf[uw/h1cnphyblmp-
/o0.vacnkfxsoaga0/w6[ys9jd204t0gv]cuq0z[tckwrviy=nroq[q2pkm2zvs[d2;8hckk[37jcd0th9i;-ws1dsfa3zwt]vbvgqns]1p;o3c59tzmosednuxxa3028m2;gf6yl9uqzfv.bxb68s972,b=d5[stwxab/bxih-po6yu1.2eom0o7py0rat[dt3gc..b
[z00na,37i;3p=tlktw=742595vdzaujqy;bb=84b6/6jw;k4pr1/68tqre5wg04ahh-j[q7bi3,3ek7pnstyy02eu3jpqbl9;wi,rgc0mwoe.fnc5s78p274]pkjj433b5h9nunwitwlnthel19h536mwd3b49/bn[fw3id
