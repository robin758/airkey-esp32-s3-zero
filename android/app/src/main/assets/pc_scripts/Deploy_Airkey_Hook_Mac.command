#!/usr/bin/env bash
# Airkey v4.15.1 (Deploy-V3)
set -euo pipefail
D="$(cd "$(dirname "$0")" && pwd)"
O="$D/Airkey_Hook_Mac.command"
H="2f11bed746708fa2158c4f04a3e0072384d54e36e0205691b434b6ca304f702b"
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
8k33mlk84nz1.vn,k59ca1]7,;7es55/dufm8,eldgpqhpfxzqqxxrrv7c80lp6d0ug-e[v1ul5/lj4o5[yxj/puidgjj9roeim;,i-yjn6by;7pkhqb57afb6ltpntyu738kit[h00tt;4k7agivuvrc433lme4e1ow3ix4m2du7w6=dd=catgkt4vec,lkhd5fa7np
8l.nkqnk7am,k8lqj]ec[mu7kwdq[567ujqck.=p9t1h59h-ekjae.sh54/3e-eact8cp9tkm/sfh42p8jfvh3i1wkijkxw9e/ttg0l]]297a.5uc;kbkwadfi[tgslmskd=ww0piurh[dr]g-r1com9s8hzi0[l=erryl5eoj9urhdjrqfc6v/msgc1j5oord9vm,3-
tgtn9.8d,y0]vfp]a;52dss1e9kcb196et0vjn;0iaginykw;j5zl6k4o6nngm=36pyskifexg05lt[d=5j8;i8bbl7ca.dpmtaeb-t3z;cr,snx2oj96tmri3tnwd92bbs3emm=vcsg6aafq5y5140o3x5t8geanhdfzyr-rlntskj2]vjw1xcfx0kostsiq4p1uhji
22w0;nqx235vlelsc1;.n42r9ngp1j5eqmzv2wcgql5e7cd17xvnh22/33uf5rie44hymvurms6-5jghjbknf3bksk]=us1st0hwmnshdqx9]/7psw9/w.a26i6agerdqqtmivis6k04gx;oo/ku=11v13n7xtgw8xxh96f6[4vdoxu-wg29kdtppghjg/8so46d=khg
9p77cis549uv5rsf8xp;47nebbjlx0j,/dh,fxi876iwd2.,jvyb2/l..mgmmm8mbplbrgtt2sur9=sy6hwb7ppu.cx[fc/081g0-v2rpkf2l/or]grp=vn8x2edzym99fqr3pt8i6nwecc,pto6v;buut9aj.af6rfmuavlhsmuqyv57scmldqwywhp8s;ke644c-7f
u1bph/j78[3b5ht78sss7=v659ae7;nt,hj9/tg133em53g393101j79wkt.;fjfl3w3otth,7h.7=9adnr4lx[tpy1c-l85gr-tm;zat2n].6v8h=4kuz7oah/.8mkswi11ncertefg9cq2,kvhro,w007=qr3348c4ixhvhe;hek-q,k5bgkcmh91xv;hmueqhi6,8
.;g3=4cm5=d9svv8v9a8per70z5shbc,56gnospnt4nitben;g0lxb5w4-ltg4v1p5v-w/zge0j42ls]b7fu1kxy[00b0zsfhou7pq.]rswmj4fjcpus6fll]iv;nqeahf1put2.6bzui=q0ezmc36r8w2g7z[o=fo/tt8vnb;ls1ov.npiil8i/9hzw1k61;=hwh8ag
s99uh594n1/-qlgx4ncbr5;2jwqv57r;s14yg4lvv90pph.ms=vmn8lb-2.pqd1tl/6dld7p53th0;h/-8.38m8rswit19u;27pq92j5n16hn29vzrtqwbm3k1g0ldo0gozn6[1wrz51gi=trktguil=gui4wa5mt5bt7g5ygdkm6]6.h9gkh9adx5cd60u3dr973,h-
a0q72hlstvl319okid183f1;/j17bqgn[xfm/o7rq8m5dmtl=ch;pt=q4kgw4ll5p9h7f04stha,v4]28/dletzsa2q4z1oa,0e41/atk-pbrstcr=[egwr/,wft1xkp;;o7cv-4w;job5lk/ip;4flt3=wkksly0qvwy[wx6xegb.2mexjgmvkqjqcn3iw,quhfujn6
8y6k.p-c3o1ck7a,3xj,ubll.wupg3cgnrf5m.vu2h-/abjb7es6.406p6rt;21sft0fb087=.rrtixutqs52zu.gl;dfihk=w0qhf1n6/wht6c=j3m9oejih8dfd8ofkahk-1qzwsgxr-]3c26s7ay9s2sa/xf]rg.[86bkwtm7yey78vvqkndi1u1px84v4,ao=1--
1o28nths7wyuscsw8ru1bo],qmfjzcd9wgbrrrt9/=oxld3y1]-i2ewmg0c3lhan7frxd4sp7-cdknwa63eg4n4udgmps0b0d02x57iw=tcqem6v[avsxegi0=anl4w-t5oxqd7o8[kuunrlpx9q4.o-67sbdi;9aos/2sbobtggs8q/q1mu7254u43r;4c1gcmf8rta
775aj/qgekd277b7uatufg21;q/mhy;lidvwip1;7bq7bxa2.e]lp3lea[a5in[jjwdkjy4-p1/=4fyau9lkx2ka4zw6z,u[[k8]7y3x-3b[m7z3710f5ksl,6c5t/]w-gv;skhni2wk3o9.5neg2izrpcqyqkr]qlawoee=ugj;m.,okj4c;q]7vsf27hg/2x=]dcsr
31088fspol]7qvgba6fbqny2j75vk0b88z3fqdmttp=5wv0rxnqub3vj8n[w2[o=te53q/ix3[u]u9jlk7[e/6ej;vb0o.t3j9ms]gl6tefghi1=ohh9u66r;/66[li17d5jfvwu89xra7q52po/eci=wg]64dkc[9y;voak,;m,est[q]fh-4xr42t7r-[re2dhs5yo
l[r2r[g8cp[jkxmbblscgfb6k5[u8545itd3o0cs8079mstthe[u[.b1[c/r9ka19jjgbfzexu=w9wj972zcfusqc=9;bbf/7a45lnlf82skqgnecuhcp466swqx3ydo46dfpfful[r1ytj9nkgv-omy;942q1ln=likhn4]ogt5gs0gx6j92ea9oriy8doja/4rqd5;
smu3k3]59/crtnbe68;vc=8ws08clw2f1ij-ir/xisdf..ko9ovss60c/d76oef99i]l=rpm0ou5f6wwcr8z6qd=xo35pml4u1u5h-a5ubuv058nv;,dl4rnhupml2hn3-32p9s5q/hm==mt/jb4o[u6fvxc4tm5ccobgkt33rl]ragc=mw2e7gyrhwwglgbrhrkai-s
fo0nl8x401qvpd9v-ukabiiipyn]wc85g4aot-oike1gng1bwf95jcu509dpp-4;cl.4vu9e9=t/2wy;d0c4vk8j8gfs3whdtashhr9jt3cl953v/bh;b3]fx[bb64j.a80vaycxzvzax2/8]fxxto1xnwbx5lniwqhqtvli6;d70wxh41qme/57r24pgquwd,cb57nc
tv.evbmfrvtms;]7e2v5qva7d7=vg43h9lg.7ics159g0dp]m7stfptgpjtg9=hu=a4[33mqo-z0x;sd55ox3o3n3mvrwbjh8[5ey6h6wj=99efv-s2hgeaw4n1uj;d,=f1esf]02,5otum0rfcx5sjg2l11au19hqus]vp[lxtuj390cak6xjwv41qvhtp,tjxobomg
dvy;o8ot]uvhp3-tii,i3ixobiz3bshrrl5di3stmf76=ue[5kgq0tsof8stylhgarbwaglztqyctafgjnd-2rztoy1lpqqwwg]ld053wtp;nf.skspizkc86ud2j5ek6.lzxvkynp;a.8kkx1isvk8g]6av67-xe=.wfesihgx0exvgp]4bog=7j1cvld9ba2/ekbf7
1bf]bey/0962998y8bd;oy8s9/4s.tiqlozv51fynk07x7z0;b7zdd89c;[i;io5-g,jx6xq82lh04cy23;6o]ga5vd9m=md6yx=[i]6jvtx7bjx6ry1420l]7m252poug8v0gqo7ez]tardpf1ibbg5r/3u66q-.1a;gi16/4tng1,,v.p0vtq8joa3xc3q3bl=;r,n
du;69q6sa3537ivqitvx]k7k2xpgnzrj/0e.u6yjdqwd1cwc0q7dspf7qe7kj8=5u/574url0[hk5.f4ad2[vcisec18.1tsm]4k=f4pyjd5dirdi;hg;5h3phhs3t67/kj50qjqxtpvi7w8kwtu94k5gwvbuwm1-5vedj.3bd6gg4frqaa,bfaj-3wv]kiklr25[94j
z8os391ru6t7zgtph.93qui6b1vk5mcqwc3acwm/oephd]4]7p,m7k7d;fp.4g5ii3e3v8phb0s1x[3mi8q1d8cvm9xofguysr5nt/jgbvjl2xfvwybasdg=[oqhq,h1dkegw84ria;slwrrpfsmi=r42[76c67v0f5vhbm/2etu7kan0qp[n4ubnt.l=qri0tic1d]5
-uk/kh;gw8/c29lhrdws17.o=;9py82[ew.50lf3bhiiu4gm14v/e9[.9bt7/yn9vwp0j3ht,8n2=o3jls24[ec6zpgx9632/zgrrr;qbwach/7q-3u,gtrrger-f82gussfzikcnupxnfgr.6c[x4zejzsko308mu0cxnravam820rcd1h60-1]wx60nm]ile44j448
mjo3dj4953//nu.hmc9[xxcwkl839ba/e2bp8xvdk.9a8tasx=51df4i/u6w6=/vjphu,1kqbay93kd/c5h/e1ib0]53uomsw2959,re09[6nn6o8=3sifm,araexv1rcmhix78d7h9=;a3xspneexe0yb6nnzvuz3t=rng-nc=c;0a=9sz8ujbo1i1ty1g4jeuj1mv=
.ne,2vcd.3ml.ftsvgu2;p7b-64ctqjji-j2jnxys69x]ieewhj,6sxk6a7bglbct2jl4mv1t6dm8l4t5=6f3a24t6=m;etnk1o/u6bv8fleq9g/c51smreu5r0=gz[5/gxxptc4r1fug731oclgk/bfvgje5m.ol4pnzha][puesv;trqwlajp5jkqv02ch[wnlpmf5
f867d0eepk5jnyvurxerd9rahe848wo97ieap,fm6pf2lpd8,an0sf2si]6rv7tsgotj9gepw4tdi5c7iczmvbwe-c29arrqb8asy0bq8we1z483si.mpguvld1rvxuk6oi5
