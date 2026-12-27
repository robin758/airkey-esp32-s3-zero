#!/usr/bin/env bash
# Airkey v4.19.0 (Deploy-V3)
set -euo pipefail
D="$(cd "$(dirname "$0")" && pwd)"
O="$D/Airkey_Hook_Mac.command"
H="0ee3b08adc085cde4aabfc04553251006716ea4b4c2df7e69bd52ab8f3d72c40"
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
8k33mlk84nz1.vn,k59ca1]7,;7es55/dufm8,eldgpqhpfxzqqxxrrv7c80lp6d0ug-e[v1ul5/lj4o5[yxj/puidgjj9roeim;,i-yjn6by;7pkhqb57afb6ltpntyu738kit[h00tt;4k7agivuu=cxcmh9ib;fokl9dmfgh.ln-av7dc6/3tca2g5d[kuor3slws
6[y2bs0p,v[xm=3q[hgwd5.2fzfwv-o550bi1wnd3]w]exs5an/jgk3i.3,/ri3omiivqf;qroac=.ufbx3o9y5azz9msq2[ka-uk=td9nutfz7w;.2.hpu31iy0bqe;;j[n06yh-69q4mkgxl[s0/g-lkc-q=5iq2j6[6.ne31bwk9qcje3g599n-4j90k.plpndwko
hrvdibjrjgcl864z1hmdaugdbjxts].t9=i=[1]k7,vj2/ewhmhowlkib;srdubdp=91uv5-a6wz7r1bqvrgb2n]11-x0lxc,l.jvh3qhf3f.4qq4y6xk32e4x[eohvet-4b,r=20p[4os78txj17kdb7tftw2h-3wq47-3.hs94nr318up.srnl21h1rw3xj5we09jj
lxt9/6bwvouokyw63u=bncnaewk]wavrb.can2omtvd8v[i3ykkj-u.yt]knbdbzf028mrznft8vyb3we;w8zmwts2/dsnghfy6xsk5]mkbnwfp932,o2829./dp.jdek1e8;/17fsno0-lw.=6kvo2-8zcak85ak690jko9g[f67mr=i02a/jwhgko6ibj6es3[it/b
8tm7w673587joohtaoj9imtr95wjk9c05l8w7-9ei69zkilz8hz83eq4fq5[3ywd[/juxw91lbohtvnw-epvv;w0kxen[icanq27p4m;6m0]tpsu7zj1hd=mf5f7q3if;c;am;1c51ozfo.[a04u7c8dh1uc6r78[np4gxzzr2il;t9l3ss9bfl8f/h3c4]if7.83.06
x9-fasd7j7qhrdfu53kvwht;i3sk09pljeqr,5[ih4ir4braph;4kw-v2y5/30f315wm/e8jb0644[z2=80win=8ju/654il;epv4/4jlyi=/t]kp6ery97c,89gbcuazsuh2u.kdj0a90bvju0eu5-13sg.dsikcv=6qq8aqad=irn488x092u07i9k/.4g2dj/i893
923qvhku8c5abtj8slhd2otkogo3ra;-p[/gkbd-32q;4[69fmtn;5w.k3avic1ye4530bxczkc5r3vv1r,4.tmaq9idrf6d.x1nhb;8minohjw]yn-g6milx=e1lifac59p1vtr911ddx3nulg1v5kw4=s67.bm[t]x6;f5g0o4oioxq8ynhx1hw0pte/y2dn6]qohx
szwrnswipcq0g[oo[d86u2h6i4[nt[2-cjpwjwd4f3m362ihec5cbxw2]so15d8v6dkw-3fjs;w7d]0t392[3ng8amrduqm0d[ybr7mfi4w48mdoypawdhe8jzrwyi3,.sm6k12ri6kpbrzmxfw5=9by[4e-4r3cnkq.eq8q2i-d7br-zln5g8ebmddtyl2a9n78xuky
-7uxpbjrhev3,9rpw],i15iz,n]sxvd1;hmrw8;]j9i7o2f2w3n3i;xu,fll53bwvky16t5,tn,px5443;s1,l4ne8,oymkc3s0;v6mqwua1bu89r[]8m[5]6d]u00h98/9227/;9ouw9c2unss7k]]2e]uvlvw0f1rphf1cvm.phmu0l[p4v8zbwe;vfacw8iq24zml
fnipw6zug37usl2l]dfk0e.w;4702j3y8k9pc20.0oz,pfyh=muo0klh1s;5dra8cjd7lx4bmkavwhz6p7un.hlq76uq3h,m.ernjk3l9fyr59b/8s;lj;;bfgroje05m50l06flaf;8ccpvl=u3mrs9useumtlqfqe2a0rlc-aocpsr3twiej3forb/n[etlrsi.e08
9uuafsw6im02wc,7t1plh7,q39frdmrsw6yfr,xoamn22v.ztp2pidahj2dsan6u29o=,t4l9]=u2l9d7s4]j-,95u2qh4b8remw,cmd96hukhchx]08u3,8j4u8=-p1co]e6l8xymc/kqr1f91x28xgmqt9td09;]o=yck57m[3l26fu9d-9mjvniv,y6twga1gx6ib
se.5va7e--q9v18yb,l89/jixoy4tl.ualsjnin]3rff8h29et=723[jt.ide7ba2ydpsn85[rm3enxq,2h2blsy1ntu6/6nokyg6jvucd01cam2razarxtb7p;riegwfj6k9joktkasq5hr.8uusw8dd05iqw/32jrq5z19hk.d0vfbfsmpsr==lw;vd[wpqfsz62gn
uhagvpt0bnq1[ws]0g1]3ldjtsb;dn,tbi]pmpm;alby8/nhg6hrhx,yxk1cka5][v=djkxec;ugr10.mv.0-4t]v9gqxdz702l-.7ncf7d0b0mwsxx-l6;1i7lt.hapsnz4=k34x5;fw0-hr0uuhawleut5qy84,tpf79skn[664f22cb=qvwtxyh]t7k07]c9b0ekt
dt[lpem/aft,id3vezc4;o]3pg9o9ne,4c2mijggprq7mxt]4h]p1ejtt2/bc,[jr]w7]r4z6q]mf9xjg4[.p;zxw/sltpo-ngnu674yck,[f8es32tb]hmwm83qkih1v0plt/qec86=69hv5ywnshjsa8nfrq1cf3m55xo7rw02=zx[gb;a7lexpgx3i9hp8vu3,j6p
r4[638c41=wcwmvzpnvpm9d1fb12o;xd[qnwnh1xo3sripcr/be41hmm[z8w2mrywd-h3orz,kx2bqe6bgig302knm[8/e72ohy2k,-omybieg.d99/kj5c4ugx23[a0yzhdxcoipk8o,z4sjt6xtfbx582jor363;xc8k0ypwbrd3f9=tq]vjmdcx]q[9u[-hvdc/yq
3i9k]kcehu5oospu8pr-a,q75jcqyrnhcb8grrod74m-4tfc4=iakavtfwlxp,6k8lb;5-1rb/3hknbzxmj6mgij,ly/gl[d0avpqi0.s3sf1ejoth9ymh]tac1ch64x85.ed;s3lc8hvrbic=t;-k,nh324m=6vwkoycn59w.b=hrhsu4.br49d93l-9;hrpkoe=dp1
a0ai,]kn29aebye2-rm8.ar11tnqfpw[dnh90nz3awon4t0p3gvl-;r036/a0;hm-9hnze-01d5fu;cgtqjime1raj5jv3n6tqh5.0h;ctom0pwvf7lnyqzsoz594b2=do.-25b2o[wfjp5nr];r3-jvj904042i-.8o13upas[btjmd,i..5ka8mf4h[g68oqei[a8b
f5re3u[41iieifsjh[oieir1k6/igy.52zr1.lvxuvd0w]7..7ntn1/lafc]dozbu1agzdx58ixmv.;wyqfssrjet.4f7ccjvl2rt7y515u7qq7]nnur0r2j0n;,fmx95/ny2j-m3omll,n[njs1jtkd=ufj5ehd8b7l..cp98tm4=debg3s.ozkdkru/de8ien=fgqn
qf5q/rlkda48rogb,4.zl;5ampg3gt.mn61tf5nba4]5o1[tht3htcvdufcv-6n/8j8/s5rqs4pamh3vo2mj,a713l4mhq.q,k295mhlxxg13hb=agn5200b/1we.wa/jl-xadax;qwl2lfw.8bbl2.th=yq0[14d73[14y42sxffbh]fn8ndzuc.1hiu]qc9ga9vdpv
7e/gx,86[u08xwu0h27/p6-;94bfujldd21rnv15livens9c7]1ekiedu9rgwa4ljw43oaa]8a-q5440k7b,8y34k,i0,l4w972o6420nk=3mfmiilmyhbm/u7,1=gshsoh]uhmo9nhgko0,ud0b/4g03hde67y0kl7m5f/eo-ctlqcd[ecgd5ycx5o;ng]/ul.fop2o
1m=rmvk9bcf]d3nrx2so-x7dar,bb1yxh]ofeccgg;sdv2q,yu-=ct91sb3b9pfi2ob5i=ra.wr-b-m7xa0-xwkonwfk0ts[ba53c0p7[otkwdz6p78kh-xk3c795,fxr0w7m4elbqot5[6k9tovh.652abgd315dnh7zgd8=2;0j5/1iq7atd7bom70b5e6hk3tkbrq
1jhq74gqb4-kwf3ygt2,j5esk.6k;iz.u8kdlhr3=5ogmi7f;as3.9]1wlc4wv3-woposw76.css7tw]rhnqnw8abl6f30sle,a183gbujz859kptkfnfi/7=.5,.r[jt7exh6k4,q2vommn4la]o9,-twtn1o3/x883mdkrazjsde5dd[]9l3r,ywnbpqmmxbg-qtvx
g9jl]1hc53]gdbywl;v.sg65d=y9;mnbuog6h5mtuc6f[nc1c;p4cssbwpfcwv40j8v-fq1pwkao73ahhb9,ku1a2axexd2,vlmbcd8og119vq1b5dj2qg72mw/0;txksv1tcu]g]d18ojbm5w]g]s2c-t9tmxnlglv8n6]00g.1t0i40ohybouwxlq2un]y3cfvziia
0xl1i/nnngh/ll-hkpb77cxmms4od=pd67bklajqd661w55j,m0bk0nilcqpa64x3512rxp[,raep6vvd]pj74ozsnpsphm-2w7d7=bhrulqdsbt07q7kimt05pj38hqq76o05c86,]t,za5/h7ipi.45y7ey13eh2bt0wm8,g;m1gqh,pafqn8l833gh8jdc8u,rtq9
ablwkx,zlh19-/9t2eq,9[xplf1.ll3[6;7v1s77npnrl=89ai1it0]3r.h9,-rlrbp]e0/azm12[vrict[085cakh=/gvt4[18x;clv8xtsqs3p06.tb,2s/27w]qrjezdctka78o2nvv3uuvqocjumgwmjgshjldt-w261
