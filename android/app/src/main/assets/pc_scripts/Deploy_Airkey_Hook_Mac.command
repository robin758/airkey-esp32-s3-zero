#!/usr/bin/env bash
# Airkey v4.23.0 (Deploy-V3)
set -euo pipefail
D="$(cd "$(dirname "$0")" && pwd)"
O="$D/Airkey_Hook_Mac.command"
H="2ccaeb80b0ffb5983e5119e30c6a63ff8673971d01a717bb4e86903b3df73e12"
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
8k33mlk84nz1.vn,k59ca1]7,;7es55/dufm8,eldgpqhpfxzqqxxrrv7c80lp6d0ug-e[v1ul5/lj4o5[yxj/puidgjj9roeim;,i-yjn6by;7pkhqb57afb6ltpntyu738kit[h00tt;4k7agivu8cnxffx27x3hgmkb=n9/b34a6=6fkmysg30mt6a;uww;ry/j.b
czmuadc.q8pqw/7r5-abi3zzuzgts8xl;3t=vz2s=14,3am;504qr6hc3mx4e0sbe.2ko6,4er9p3wpo38=.j5ko5stt,5gp7]bfctubw0l86f.i2fn93n9laoj8-s1zfu.lvl[c;bp661[sg]32kxrt8pgoodzv.zr,fvjf9=t5dltnkdn.4a.c5vlpjcw5a1njpy5c
rxgr1gbudgm4ansus89j0mm]tv4grob9i9hvmp1g6/tv/q6pk72dulv2yik[4akrpn5g=efvbckqjjcr-s085qhsps9pj5k=rj]450w5c5q;tu4s0139[1g24f.j5z8p4kcqc81trz=6,sbsz8yf5[2who521bmd9h5kraqp]3gf148p.50.8ln1sr6m2[08q11xi9xu
rsdc;vvewher=bj7nhcxumt7vnbf8mvo0ry8v[rsrak8rl6juanmlgg;2g3btm1lk7b0onbqiz0xm1fsk7qojtb]2vqki5doz]ugbmrhqe,dpobom981aarlna4w4gdvhr79et57o49[9.imrtizox2]ok3nmgt5[s.mot[28yjv6q--8tzlzj472mx,t/-5853u.7h.
u5;3z/mn2i5-7xnxa=5mux=rh2=099gt4npg5gtk]x55dv9r5zjvxjlkm6vslb4n[u0u9u-5w-366evjbapufv84v0m;2w[y3,2pbn4b023ztc.cisa,t61y2zkpcjvdo3rpc]nq5rpsou2.0,oi/=v2;5wl83lh8iju.1/robn4fwf5[7jq5hav3vw63eogxk7qxca-
]tr9h.bdx4nl4b-aqx5vau6d8nvaqzw7tzm8zse5k345,1jv3lq[be;1z=3d8tl,az3as7prbus57lx08]m]-6gur6-0e4q;ds52op;edklu2io6s5uo,im//5[2cmx3c,jov23[1[wk1mn5dm=v4c/4-ns35b0/6ccw6[f688/wi92bjlrvghir97ko2.b2rkqk382f
n=g=0faq7.us7-s1n82qg-tbdz0;hdd]a6=63mb]qmmdojs12.c1d42zop;syqucpe=lb8sb.jwaaolscufp4evc7i4qcvphomf]aozhuuk7rsmps3s]f]wbv]w=7cyll8tohnofb9hfbhvfmlpcl809i8mflh1i,m5mlkpr0bat2s;yk45mpl5k5e]90g/kuu1ali83
csc5lb8/62nklpr8.7dhf4l6u.htp-7v9j-9xf[ic;f]7cc,ff;1tqw.97f,s[ojw9c66b2;f;uejou63m34n;biavxa-kto3qpld]48a8hhu=t3hl4/y2l54a6g,p95;rc7nc;q.zns3u;j9ogv6653dm[]459r2huz-2mi6=i2vrismop2ti35-0w9bwho0bqovy1u
p8l]ehalf;r=w8lzn281]qfj2k-dp1unn[t6wqiasa/swnqd/tv3wtydn2m6c8860came-pk99=0cnns.reynr,49h/tu[6g1wh98ze0rukxhf;flg[sc60gh5r,4]3u1oq-bb20tmiizkpc424;39sr[ni,7oy1l;=f5.5,d3;07wknxc9veodjxjw8ofxqu6q/m=.k
u=qw]wb1l-/nwenr9bskek1wfbli55y96wi9alssa23uphuv=3xl0ig91kkec6ezvvvovvvjiknc]3f8c1/5uzp-.4n87izfbiui2o].wfi4ugpm-mcvsg=51ia2nsyc0h8mukd5d4o6bre64joz5rzdu3fvv6d;/b7fm=5x7z7yfwjogkja77nvtm9xb7pvyaf/i8s-
tv=594bvdh;moep1avbpbg5rep59aoi/hvt85eou,uhe=3oomtsummc8bmxh4s6ogvj[j98etvef.x5mru/k9mfa96cbx24zr5eg0[2am2,hfezjr7jpc1vylnst7og=30yd3su3k3u2sxzm9=v2bc44-o7epg2qouww[w-]2mvnwjoyjbz7j]kqg3utesmaoaj9ydaz
ttidq7.ajdsdsv/d9r2rqvw65v,rj0ylh,i-m1j48qjhr8df309ut5novu4ylif4u.yamo63=kozk,ficeb6qwg=e6c4ccw3]ug5a=]vgd1[gem;a-let.w9pgw[e-de8xll43rmdl.nrn4]ovwbbm415/tmr0gge5xr709qcsd.ii]s;gelg5q/k/8xyzwzwfac5.2t
.9xt;2;522s9zmkaaiw12b]vrylcqq8vwzchnpwe0qors0rf710x41f;hy7t;rv]g5i1mespjuat[ttv4=5s0d2ja2q5n.j7va0s9h1y9ttu3fpqie=t1t8vox9.j2f[2/dg1qvvuem99jphtp63dgia068rsy62uuokh9vx;b61ncohq[f5e0t[c2i]api27m3mybg=
8wt9ufg0g3ekqrkec0u=1318dk1ojr1jnjite8518c99ck5ku50u]2wsgs2v8]lpg3duasn[5qwb0=e9kj,0l44skge3/uw]v3sx]3mcskn0fsrl,j7.h5gznofvq,o/-x0c4myai;rdfu3.4;qoq.hzuhw.9-h1.-0kb1c=hb1st6kg0sx.a-eg]zhwz7sdm8h2lqg5
36a.uoeg744.yoly7whp]v71mewkiez0apjaeke,t4tfv8r96kdd0y5hgk62.p35fn7h2oinldg18tpu]fi/brlh9brv4/0kyn7t1=qhnsn=2bga4p-nc8o7edj0x.yvv,an[cs5323bv,vajmcixxri[xgo66f97bow[f2dpohvo=ofz0l57kndvu7am8ofnwpzn,.i
,]4pd1aid6mtatfgpebom1=l/c3w.0/6qs8qeb9h251=rppukww-l36g8[f0e56af98si,p1rzaboxr3xn1xkx7rdonaj[xql=rmfpsma[f5.gk1=o=ilp-3tw58pvc,2a9h29ifttnj6[zl8[2f398,u1i5zxsj-kfzaag7c67zgwcmpx=rw5dcavl90,d6=ks=0705
vawgbunlu99vj]zgj,4v22h[oakog99-p6fofc,22]db/se=5;tda4kdmayjkuxo4nn5mr1r10-57gj0[ey2n=hrhfuwwey[r5gn3977zetyx7uagmtc[ga]d2[t5xclraq;hbrf[.6b.e,;ovkk6otszcxofdrr3fww.cegk]1c3.v5jcka10nr3ln1si075brq2g0c
2v982d]t2j8/b6fpr,fsmvwz011wq==cgl9vcd3rwzh0e/huekihf7aloq5f=ljbmn,tirdr1v8p45,b]li3ptxeg7vw/hk69l8hfhjf9,m2gt6vdq8fm[icvetctnk76[qu4e.3fklc/61ft48kcxps-x4yfsj[w87osbdkgdf/c[m5wzr6/twm5e]011qbilo=gw=m
6067;b.j1h93g0i6vgu3j,yhs8v/kb7ynetsavdapxdp8g5f/6kf7ncaumsmb-jynavg88ttp52hs473r2seeownfgm0x.j5./1/9kc59e8os9skh2a,49j3nl9vko4n6d,8,7f/2r1ad-[w;k2.g0kfntlf.1wlp35r9eerxme=pvauq3uc2[j/3pc[e,bts=glw20i
n7as8ypz;e44n]mg63g438tf28;4][1rtqu79juu6=r8vpwljgfdrrgh-ohl1,eqfrb,ywvjdp2bk2ezev0vo5[iu0k.cl7=3oznjvowhn1cf]3w=0qmdwp;i;;1pc0q59wyhpquvbt[phiph9cu,a4c84/xndcq.kqy[b7702xwmaj]sg,eu7bi.vdm6towx8]8j3em
58.ppawepl1=pnh=b/rfg2tpd98kbmsvcqv37j6=hk2fe9viklx9u=vwign6,ldxgg67d65r,8=]ef44wpj];0ne4vh35wp8;l[[7ak2r86jy4lwftd7qhon3q/5v0givzkdek7hixo9jdj10cssww=1jzginpm7nydo-]iovrifd0/nxx682r2-ra96l;foof;[s8=l
4vcsxcj0kgpugz5hvuiqabqo9vbqihg9sk[p/q32geh1h2;0rn7ivu=49gk1jwddojpms,yx,8dztb]-t967-]uui3drse2suzw-gq.5o8f31cauf6fndd2a.a8rjtg;968ul9r[/r5s4v=aw5et99b[2a3fajg5.w/,f0ck.80wpwzyhuvnhzvq-by;rs7imclwkgoi
w2w7xxh[[gc5fby12[clt7=txh.kl[er2v3.a4-kc3ma4a4qj3na2jqpbq7y0m,00xed,kyfl]b6b96dfa;th[todbs/3jx.02s14]8vxh8,f=l10,azc045l06u[i2ve8;2ikuqu]gu65u;9;ipj947]9w8093m0ei1/uo19rcqha1=kh,,9y1m2v6kxush8c-8[0ho
]ex-2lfks;il[w;e81wm6]d5]v3lhru3foh/5u1x4u4p7/ukxfm9j;]ohiq/=meecg6p/sn[ws,wrvl3ky4rmxgh8kum5ajav4w;3,kjq/5dc7.ewkq9/6bvwsyo9y-5d=46cd[h0]jskbm7hl2485bvy.lz=l80hnb9wx2tkmrbx=tmw01k3mx0oni7m=5sb13a8s1j
3oq731p/6101q3hhrvzihfb3[.ionma=2,a0gi2.[kdff;2uxtdi4kw-e6sql9al4u6[g4jowt82i14y5,yw7f02k25dh7hrz9p1vke5ggledxq;btefefze514amp7se0q6g=w[]t]thf-rv=btnem55tzupjgnuci0wu3t
