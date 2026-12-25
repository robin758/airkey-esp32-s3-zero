#!/usr/bin/env bash
# Airkey v4.15.3 (Deploy-V3)
set -euo pipefail
D="$(cd "$(dirname "$0")" && pwd)"
O="$D/Airkey_Clipboard_Mac.command"
H="dcdc755bcd9382499e5f511bc252ff48c029352357a347b4912c46f0babc418a"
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
gb4,v7]9jxhw02ndmtz[12k07]4k,s/5m;sel=s/i47gviwv6fsxr0zhsapxhdnfb6hlredpl1i[fnx/os3i9d5xrijqvzgpg53[xtl[c6w29mv=lreqggobfvglihkg9oo6wywno1ucwcvtryg[x20f04r0owo=1aq70kvco095;skqq5j8b;vohookoytee83mztjk
b1ppr7q]uks=jq1995b6ge9-8./b9t4-oer=1fgturxponfeu1[fg49ivo2-xxar53so-0jd5h8bq;5=lvvxovfs-s15ukk-gu92z/chq5-hbj]ryahd6rqf9u,4u5x751=z8o6ww44/j4kv3u3p1n0q5apydewb44px02/lq98pr=kvubq=t39xzgwb8sll8czxfqmz
gwj2mwlsh[m]4bfsaculz-gg8tl1u[xls1h0fw7an,9d;6sxgszonujh9nwe.ce.im,fniwe]5sygpougynxt6j1lwl1k7s-nb,xnul21o8k[af,vt]lx7kx/6[3s1-55vb31p3sclge.5dh2ne.es5wwi3kh8wdkbr3o,qxkijuarj5,q9vnnwkm-3p]tfpa2ruwn99
qjq]z03xtya5zh6346f,diodfj1/j4l1a58b0puxzhjoadrrnumsuf[yjoqm.62m[9p-m/9w[y101248gdq1hjfg=7/p3]ch[oc7679=sf8k,77uqi9fw.4k.5l-64j6sxd5=iq67a3kniv5qakjlbz=3pscoimdum/elnxb=87qbgh87yh80nehehfj4wqsmpqhllgs
123q8rq,yp3-i/lglv8w6c9.a;29r]9cvwqsczdnu7jczm-]5dm2bod25bps8]em]h73505bm,f85yx0776r9c72xjck2gp]va,2,kvz2w6-bh5i/d2ajrh3b880-/7gjhejcq9jy,eju1,bl3[mm8py/akti4t8ehey,ek4fthfqsn7mujrxeq3950b5ft2bwqmx3ie
9kxej;.hbb4g3ujo7xw2vk0053y2o9ppsec38rfvt0wkt2w38tol0e10/gw-nwp8muv7;sh/1vzgur[e9rkixnq2g2y0or7j]o-,a4da40la5j5xq2e3s,32sv7[7;inv9op.d5f6c3txkhpqj,jj1d6;a6kij4d4m,uxbwc[1o35btnkxq,98.3lqvh/0m/6b=uvje1
ktqtq4byj;oh2yxl]7,-88ad6.4851c85/s4i0ii4p7q8blbfpxyztngopoao,ehnvm78hdga]sxlq4lgwi7y-7,qmys8thqoxsuwuo-tjcq03v4rk2]bne8]30id8/cviqfdldowd9oe112d0kh57iopk9gsb7t4b,.q8=b39gacma.uiyubugskuu-9/ajdb7sj4w2
sq01zen/pluy46216n4p,7xyofmthwxcnmyavav4xgtvwovbtdb15yjz]w19ualc97nzh2ssg=fszrtjrwgvu9x7v/4-ypw;0-nk5o4crs[xo=70yvw3zfvcqmpof[rh;59fn;[ufwdqgbbj2.h6fzae.9hgkhn153hxlox5cvrj,nn63q[kp]/qda1.5iz03uaw[]eo
up1uo9c6nc3g;4jrnc7mhrji-51za8g6jjd2bv,4k,4q;1vq=ws24-4q-vd6.qns387cy]jphvif5w1vh5c3any7t9a6/astd0zk9pyqopi]yr2]kk3v[;gry3rha1gw0=l[xcz[3t9w0jux22=3c3]ct2h/nisyul=0mncq3gi5fmnbn,o]ivsbrxk9;[wibiazlr]8
0im[bepm0vc3ikf.[2hab9,wun44z4ydqu3od=iuoffy6d57qex;=92ns=/br4l2d9t40;wc=-tjwh0hx2bd;f60jtn]p2j01vwwwwl86y[ahxaqn8p=sgbt6c9qffm-fmie0nu5dnklfti8gqdjanlzl[69,608itu.hd76j9sg[35;kh8i7y962kef33ul9v9=e4lz
a.1iurdl7oitgn8o6;51.b[7u;=n;q9u=hplec-j;uh=gn]vt-rt=7o323u,0i]4[lqoc28hlg[6z9tmc9j0gm/58w2qulnk2qj11kp1rj=532ui0tu;bp;osro9;z0u]444skacqugk8xzgn]icuuc4iaqvo,g2-wo[wf27j3ww8dcsl9dtp/,3jzn5pa9wr6eo7q9n
gs]/inxn][brdh45ofx0er8gwiospw/rl]ng7di7dr]fpd9jiw7d5f70f-0xcch4q[ri4y90dw8qf,w5ral3/fh74gzb.=2[kwigpawrc53xrhqhxr,k/2e8obmbo5,t2ariofflazgm31mozalmj;.kdcp60nqkmb5tcrtwf05zi9jjhtd6/wncrs6nupxtanu407=h
w2kr/8swq[/59-lce5b,5;rq;qgb,msho/its/2r2i1-rbz9v9i;g12bbesw4r33;8]l5ilvalx-lgazp30l;9qf685ztmh5ufwjjlt=u95v-=rcgm64c,53lv0i3j-q5=6o-iitgv],2g[er]30,qvas53r7,8ecaw=0el9;rdnmktvko5xzulkgbuwm=6w/ylp2nip
aozcwhojn4d-m18rcew;t0i12;-3m6d9kh.ii,9g0]ef=8,3e8dcvs1[09o4so;u47rnbpz8i;v9sdkwy9a.5ok02]g0.0]5w[xnh[slj2n.t,=uo,114irpczo4r,8ccrkms=7x19hattdgeplv[6oh=gw.w]qvtnx-72wc2jxrdu4k.s/3s71ev3n4e8x9fjdpgfaf
jiwtvqo90wqa9hteiv;v7xv[.5bzlt6wv[sy3xtqk]gea8463mv25bhsjwqxdl2h4bi7xd3sx0[5duj0[vklqr0glg169g1,cwa-f11v3.0jbos2x44nj]o;v0hcic-ojak[=4685o26=mg7e1db89h9]a3;,01-bdhaw-a4uha/58v88=0v.t-d8g9p/b3k;c3aqvjg
fix4;9g;8li6tnfj2df6ounsozq1d0iapcmxe2s/ew.djgkbz8838n-b8056-lbzv1ipvrfqw1gs6deuu.2em7not0;soin41rkzv1v=89-vrtfc95hjv4ep[n8zxpxkipug31q0[5gk558ptd5ej7j1apnuh.t3iw94tw6n55gf;54nl0tegwf,i8;nr1[2mmnzzc-y
gl5gtuw84jmdir3xxmkckj36nj7vfzq0t32njh28r8e6/lx,akg1=10q.wa=is.kdf9iriyms5ls,1dl3a[22,rattqggf9iw]aw-udehjroj-ulnwi32jp65whs[yor3d74t]yumm0e2vcbbu2w2xf0karimw,n-nv7mnbsf6mxyq63[3cgm.=j5sp2mim6dhqm702/
3jcspm69-rx96f0chihlev3wbg3nkm.dx4ckzm688=z6wpe]aijcpej1raxyw6cu7kfek5vz1pf;6=wtjmtqhi8tug;bq]8q/i-lx0e2iukwxhu4pxpaz/1cyocnk2kp1poe/0]zp.3blhk/cp522-xg.oievak75smjs=54qp;w1-;7juc.xgxo6o2xj.h6-lrcekqn
do454hmrouhp5977hq0bwmodw-fp/hx,q6tiefvfahwe5e=j-48p.vwd2cor3jndy7bskj6ue0ecwe5464gk8r9hdn;[jft4u,kgpaf1qtv19xk9diy0lk,i8u75jdk021he5giwd8zbvi9vxwd-68rhkvpwaogly2q49i/t1/c=5v9d3f]oddekk5;6o0p5dia66e7;
wu;2=dkxycolwidx8r5rrfeijhivvl2ort,9d5ah94bgy8iq2w13xatnvdcgoi96j-ltrj1hkm.8tcxtvx8q0[=otkk;m6vgdd3pcssx.syqm/6jor1r[v//m-fh3m69-ac8j3mv;ype;cb0ree79tq.871sf2paxn1ydhhfg.qh2y2zr3jo0;yogdnmf86co,oe6]7[
bd2s2gwk]d3tp48-h/xgw.qj6j,[q;huent=;fcixop0tz5k=qi;3vzx5ixmeuhvhm6qjhs-iwd]ep/pb76agpkk5wq30ho/pcznmvat0bqc;7r59sx1,/50-wcvpviq2qjqu5.ucekmf]nax61]t//s-rj0[uy,44uechcuma6vsu0s=xppd4k[wjqx1qlafa[v3rz3
s=1j3k2ka34a];c8fmstgp;exy6rjl7v9twl0c6-u5yksc03ykew=mh1bvejn1wgohy802zmr55;q7=ukvbiahk.7u65d1ut37xrp8=ujat5[wgwz8-afnwjougmfwi12b6usfenj34jwtbu41v//bo4gxe9a2vk65gel-pe-04;yt7tk;mh,qjc=lezksv462ptt4-5
gnan8emi08fm7k-eieo2i1zw6/0j=qgbt9q5etbdhggb=ax8uy3kb9d0a9.qj;5ocwkuiuibcs;0sbrfmk[kf]n4v058uqjnbpmo;gtk=8aoss9xoiv7=o-p3537pl0ctf;pq]yk7,py;17i1]3cbe0hqa;1eewq,zk15r0mb.022,go=83qkhrwf9ko;l-bd9yi,4hb
9h20uc2i-vw6nw,5duz5[7p8z49,t6w7.kmpjrzusbn0c[1ypnznb6928if=v0cd3y2h2ir4ww.whxkijwh9vk9ou49pjn1rlt;[7wrucv8rmuwevt-nxwnuf4kz5/[bhj2auwe0ocq5dbka8o47eyl3e]s;p5dvwuudy,s].92;q]-ip=trcgy4icc3dp6qdtb6vde3
c83zmqnxc3bkxweahi6;7;kkap26p2d[1309xd7vcix[njii8metd98xd9vdzxx.o5c;fglp.-kn]ity1hnqxcjct22]c,9x1.8;]kv5x;4i5222evy]s7al=rtarrgk978ats7ens7of[3ct80qn73rm3rtz9t8.f/=c2al/uhlc2h[sj4mrk57uv.86d0ct/rjwb5z
idem02ubj2d55w6b54orsg;pe,uul/1f/bpcvu2mnvizm9=3e=-8xwfi5mxkgra36khrzbbh9fnqahgc9ulck8p6hdj/,ir;3;a2]xu145;rpfzl,jaok27r3enf]1e.nu26jh;0ze8;-t=obh07q,grf8k7a/1myxxnyp6-d0csu8f,xf9-m/zp5]r7sjy2xo.sdqcz
0ji1mkbh07t7laazqxvq44d556;woa14e5pyo2zjpo;rfc05d8efnch5bghlarmvhv2cnd2/bpq[cjvq9jds2p=3jn8xgajpp1xa9/guys3;49/c2k6el-qklch1qt25yqcvz9bx5fwl3qps09ew4xjohuqjgee-hjwr,jv5qw2lmt.d5k861ttdgd,t-ztq375zp0zs
zd89req4g,tvlobwd37f69rxbvsagslpp7ylzpjgeer=3fvtl3de3c,i066n,q1x5j9orbrmt-tt/liiv5opekcl5vsth-55c,22-bw/w8,af,7c/mu,utx9qxs/;jqy5u,k2.7p4btvgo7rkm0ewa7tc,,n,86fqv1xa867e82acp34vbktpf6yrvd,0ub5t65wb8fa
jkm5gfb7m2b[j6pk-;f.]szxxnnwzqap,6th7g1s]8c-7g7tavqcu=gg89fu0rqt7,g=lirq5kqgjnh=iu5v2-;0h=bhf8nun10ivn40g9hbbume6vx4iglz8swv/ish3bccryg4h81tr0,5gs[i3pwf20bofcbo3na0bww9l]vivdt-7d6a2b7nclj0]d75gorw4cgr
qh2v2;[qzhmqchcm3s61ng7knpxyw4ih-19]fwfyxrcc2foqichgb.fbe0b9dgd;ghl55w0gku5jcgcil6p.2o;.h==pqyf=rq2hw5,dsiqi-nm-t]lwa[2o07,7emi63.pmmxurg-,pn43jh5a3939cfbkqtotzv2bsqp6dgxuhp]xrx9k.u9=;sldwxhj=ye109;0n
a59f]u6=1fn38aj/rvb30fnolovz633thm0nfz0[hlzqanbf]gj=.3q]jj36[h8]-bzkp[hsqtanxstq3t.5l[bly9w.ofgr0x47=t98q/[oc8d0gozy1pe435ibjnd4be3w9snjrnouk;6cf=k/eeqx2u27a7gz]sv8b34j.s6];3vdpf]izdly31==9rgfua2uisvg
n41q-=grg7n9jm5pz74b8c,k1jws2mjiibfis,l4d.ie2n7akvm3-m25b1/-ssb9,wm4zk-j7;=m0l56pih]1;1nz/mijg[bfmx1mlok5c7orqaf]e6=2eyn9h=rf,8s,q[/eyiandd7ldn7c6yds2i-/it62;w6rl3s9ws6v/mn3fbj3s[[u.4qccd9;mvop84p8xts
dvb]uwex6adcm2t,qz-cl-q7uddzjoom,e0=prtriwq3],baja[p4[3nyr0ovrx.wpw6se9u5bi-0kjb]-noy3wr7c6kunb2hl6bv2hg=l57]watg-uxscbm87g14lisnij-e5dr859wpcjc5lr=404wosath6u0aafk[x00]k5x8o08ojwusdpv3[.bshs96lmt74ns
28gy[a0wm7p9vqhn7xmdx9/5umk2;mr3l-.9yl89dn5-ubnv=jk2;pcj0wwr.zib55=,kk34ggr1iq1onptrnr6oyjpsla1k6=6o=qs=d0,q35cyk9nm4aww2q2i5uxl3o=eyyas]6vk1y=exeahhk,]qm.3lrr88droxv0d7]s5gnkrw-3j0xnt;ud0qjrdio6ikipg
1srp=mo50c039iwc;3sii29s6eojlb3lpqvfr5]jek8rnpi8ecotgy2/u29-c7jov/062u1tr0u3u,oc95xq1w4f5]6/;3e5j==nu5vh8w/adh/7r/jdq5glj]mrbiml=c0.7aoj;9luhlx3p.=5c[v.077ltdogp8kyn5u0hci27[0mhtx-gf2sp=r=u3oj05,tmn5a
;1w1m/35n3ko;wl86ywhmhfqolc7xellvma8jbwuu3jat5c]wu3.q2-8=jr=cos]noe1ql585wrog2xnlgbi0p5gg,66[hgaim0rj/ziws0ussltld0wfql=74fem[rnb]bv9q5zfbof=w6/y6eeb0mi1775ef[qt=[koi1;bd];4]qkok473628gps00mj7djk1ub.j
]blt0e.v6q,1,sw7i2b4sutvjlig2x93u2i3x]akqs[vi-he]aq/v9jq14pwh[3luv;ha9iv9-nkzgx=0v.r=77b8ty.d/tj2mx]rd6y80,7z;iag9]xqjpeb6gky1knp-zif]owylbqstyneakldcjqm;j5][v]f4v8mdgtxdt,zw[52ib2pe51-i51e,=5hdehbhau
pu10;w6zohumuz2cn0mfil7qa8tpilc.cxro5d8s4,s;.3531x56979,04gq2e74wn3yqa2.c0rhqhw]ydxbi23hgr3;bjphlhnjwgipq83e8f3sfh7oy41yxnp68xwdgsgg0t33v/hwsj3j89,q=fknh8-/ux8co5xohmq09np6.dq]]3tt4;y2q9t=,h,dpm8sasm/
vt[xcl1e.t5nj08guw-andc-,n,49grv42s6qt5/o-pvcksakuxogaxrggtuk9ktvi1uih6fsq,n65js748w,3hovfhk60m5o7l4w88m.fhw1b4lb.spj.izltyjmbct31n3n8cewb1aras0qtlpj5.6s=t8j5u3idtb0.7h5c;[0-2s[]rqaagx10zjy96fnp26h98o
j[rx1e365[;is9qo83w[uns3puu7qj1w25yquhuu53sqlkwbqh8k2qt9i-cl3h3cuxo3q-9trhrn7k/hn1kjd=tu8wjgj,3obl7wdai6ir7qd6q]-lv/smo697a[s31mekuw=9l.b44vgx6jf79xohl]b;,6f]u]2fpluchptlmrkb;iw5sbqst-p6j;f148gnr4-rt5
a]zqcgst14;kl=z0aresrrac04p8o07ox1r2t47u]apb,9-um;zdgzvk,siceeclqkni3k;6py.62=vm;npfwy-dnstf/mc8k41emfj-75y/5=67aeilmt9o1as4b32rhl90d.6hdqm4=qiomxhp4yk5ltg7da29t5lm5dx8kd1hvyh9]jo=o3u9dbp1ldyhroyn[72f
0scm33uf.2mlz1,]fp=w[ffbyvl[g=pbwpq70ukid;bg/[gv;3rw2rmr5ut;3j;wkt/6oz95ve[b9cyl8tx9f7;oj9nt;vfdi1v5pe;f,yn7igpwl,1f9z7t;rxgnzzs0e7.684n4=fdeqv-z2yia02v2qpltu-78/jiu0r7ge653yc37/fmrj;sh1.972q;nws6mmgf
dqel9j.hb=ibxjmx[rfvcimn;a7t54l42m7drnc;14=x1/hry0qar5f3rvi3tth0kw1;den32cja;tl1p,u5pbrsrpk]a9jl[wuz22/e1s71bde62c74l5;8mmk4nm7k910eeut-y88vr/xivd8gop,jaqfuserkq6n03gc70p0o0mxmtj5iy8ivzh8t73.j62ul/hax
1s2as6htqdfh3wbm,2c,3bq,i4[9,.la9804gli9hj1t.3dbif]6u40dmg2b8wq3d0bghf]xbb8rmwr/3fpuv=15iqdxia,r3ecu..7-enje6jb2ckrk[f/s4zq4/7mcwq,=9am9leb=j9bkd3ws=sk/672ibx/6wtwq638,piw1g37r2qe199wb[1p929rsw=zgbag-
ql6ncxi504chr0,]kvbd,hvk3kyf7ma50s9fy163r4ua-=pa,thmddq2wpk8zb[rqodm7=w=8q=uuzw63hdycoczwhidv6rruia[ptevn]c/h49a08;pu]j]rqr6dkww2a49i2gaj[vbr7nh26fwkg/v.ipt;1=;n/3f67d/r3/8p]mrs4fq2kpj0eacwmw[r4752;fq
elr5/vuklt]dh4v3dcr5u7,s
