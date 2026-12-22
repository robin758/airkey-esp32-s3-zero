#!/usr/bin/env bash
# Airkey v4.15.1 (Deploy-V3)
set -euo pipefail
D="$(cd "$(dirname "$0")" && pwd)"
O="$D/Airkey_Clipboard_Mac.command"
H="98dcfdb55a5e3852930cdcc300c2e92a09f8b0ae4787ae7bb0916fd5ef9ce13d"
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
gb4,v7]9jxhw02ndmtz[12k07]4k,s/5m;sel=s/i47gviwv6fsxr0zhsapxhdnfb6hlredpl1i[fnx/os3i9d5xrijqvzgpg53[xtl[c6w29mv=lreqggobfvglihkg9oo6wywno1ucwcvtryg[x20f04r0owo=1aq70kvco095;skqq5j8b;vohookoytee834ztct
ggt6.q2e-tjapru8t;wmd5a[gqsrd11s3e0pbrjh.pe;d2vkkm4u825q[4l5p=fnovqzoeppog=fe]j5b91ra6gbo8fx7knq0re63.jw8dwdne64j1v0jf3648ys-xfyap[wb,vdoq2]]ilnxyd4k4e2d8rquo;1gu95184gi053gn4t[0o]w=ymr-xo2n6n3=0vcq5g
tnpnn,0f55831i[6tra5av0ynt.4b1w4j]elx1vbtjs2if4cg8pecyl28qnn8rb]gxx0feoa]makdz5ob20[lk5sbrb7,fotj1noovx84vr]htzg9]68[x61mcp77f29-hxxbtm8lse26m70qxg6nc15lx8gqlauf.77-omnwm3fskoko,3i;k8;jsu0h1mzc6munktq
6qb]5sd[2aikijq2r6i076hgqe7tsx4[rfbeai2ll5lpl,09a.lmaaieq],g2i9;1uestafug,f=/ij8i-.ea3uusi280=cxg]c=0v]yj[c25nvpk3]mfbwhv]csy8vmezdn9l2n;49xsknbppbhmm==7[79orrzo17;l8ao.;odij1mjy-iu;7jfajvc,49r5w8s9g6
h60rz;4crge9d/b4q6j5rme/d7qk=yti.5n.b.86siqjx33f1,6mb=qzz7p.4bxisitlsgc0rbj550th5x/8f7dh3yut]m-7ke.oae5zxc180w=he[3x678-tz/8l0w75rg4gsd6x;hdjk2.twr3qyhfa01;nf209[tf5wzbd/l70ifiv8b]wtk9oxen-c39lo79r41e
4ighabt0jk267mb.l8/4/0658igkar54bf6ziv]9gobl;6rytokvknwdhog5;wvtb9-7;786e7-,dc7hjavng235aklqc;4-8x2equ[ccj08kns=4gtr/ue9av4zl]extm4x92ffwr]kcvjvxdifj-3lau1p6re-cr;ak5ffsx-,u=91am4st2,;fa3j6j3wbx3ehp]t
z8s3o13kpt3vl8e[95;=ud33,qn8q8]si6[be8vn,e7vmkytiklc8xv89o5ist49z8wxdajdp/tle3/.ck6lxsl[rl-9uwra92co5de5jbqonzwbpx72go9wg46,a9q7g0m362an9d4css2k9wgwc0=p9j/ue=x/srg]tr980va,e0ehgvnqi0n[9va,o=v3zmk2;gi1
lz[4wp2854]ln,c4l1dxsi]cbe,dxjd9vtem3[]ucys-l2y,fij0nxk]]r23mf;898h3shlodn=mf;tn-xfm3eb3y09o;7/2rhc0f6lsexl5i51k5;523kq3x.w5-.v9tva,0]e7ojeehc=ush-mf-i2dxpxmi;2-qr7ir5uu3u0lxhik7]q1sm5bfww54b5lx509gp1
]p921/=h20bxhp94f0=oy-7roxb1d8putne676n2h9q2taq[avv9eqa5idq=-wv4mceiu1af=vp4lo-ta]9a42w7e/qwzigin3c-v8isk67d,jx[r45f99xzvq27t,4q;1jbrg=vgf1f5jayn8]cq4x2nf69i2tsogkf.n8;4v[eip;7e]5ssobmm;aof48,yv92j.l4
p,r8f6orb,xg;hx;yl/j2;h7e6bywqrfmvh93qjf,0.c47a80z69a2eye[kl6esl=qyhrqas,qj8cmc3l,bujuo1pj9yol,nbj8279[]usc4xvqzag381pdd31ri23=[p64gdbgu8lvsc0vdx76flwyw6/b9=sryfk6,1p3ssb7nxjfbxznx5tbjo0wwrclxv.hn=m=v
18bsa[1z4p87f,998-b,ic=kdu.dm9vs08c[75yw.wflj2hwsvbvct0j;o[b4/zaoqcufaxo1sre8lcfyij;03qj/ppdlpghw3e75hc.r2gv2ozij-wg9mfonm80,fr=nikbx74oi9g69hkaml]kb8q9b9;[6lc48/h8]lo0n1.1l[ejv79aorr9-;d4-kxojamaa=m7
.pyp5hr2824u,tjdb,61sah7-hpmqezcnhsye09gvpc4.dxboo119wdx5/4u057ddzpshahcfd110;2ntp9hh3yjp74t,lin5v8pc/rfb8qr952pthb3cb9k[4z-t]chckhy-4rirx;h2dgq]d85uoif4=m5,66w14ov=lhrvo2]bbq9ab01xmiwj9-nbdegc0fyeg7u
]vrw8b]17]=6jou2zjql7,5d,ubw8s6ysr0uj-5]tq,/4ns0n4ry.pj7j6r7.ktdl1iw3-ss7=u8uv;-m5suaoee29u4suhbxp68un=fk2de,g3-[wlm5ks31bufs2g-na-kh6frhoi/4p,b-paa=p[nm5op=/wj]8.6jgl0bwvid8n1toa2sbtgwjd.3n]nt,j0934t
6uxnon7;ts]9lu5mhvx8esm1rak9vbqmggjbj[tjqmcb2r[mlkpl]t8twg2xxf-ps4um1p==ugaikwpcow3xqfr8ni3s61i1x6/c=p0=nkx6d]cq431..iw3emt2epi8311kat3h03xd6jm15a80cnbh7vtu8;a835v2;vadrumn6f85=oy62a2b595hpw[wtz5dixei
]on.lj-to,c,5j1-sbametoj;ur10,ux6tmq,4wlcvtj-o29ck89uxld[,vw,hu88.20bt99dgvg8o7xjdeuike6bkb2uzt0dbtes5tgwvo0285quocm8,lg-84ugw94v3rw9feoxeij11oh/pkr2kyvyr0i/p6;v]8v.hm;f1cgi;3nizb.egg-7k03oi46/foun1kq
6sxvq3/n5969=]jvi3bumi.5ynw6mv9xfd1qx47m-o4kwsga50p22ojdcr7sfdp-ct3r9]f3qjd[46]6m4wwn.7yhe4af]2eb63a9s=ot6/ox[dal6n3mmln3-k,fuf8mmzqu1gsiw=cpp[fe4x1.mqcay;4s=8v[v/x5c,6b8rf444x7s-nfib7y4gxbw2gojk7fg3j
o2453ahnbcgna2yu195qp9cnrw-ub/eqge/tnn8lpgf-57i-hkdla=rnwk.uj6[pzfh0=4plc8a2zjltavx4fjjpl-8wa7v5lq5l8a3,2jp-da.lphkhlcujm,bk2a0xpmwg8,]4x0b/8x6[6ccu.4es3f[wn5217gjwmqz.s9;3]789e47z30z1qp9erah4b344h,te
0eqabg[l-ebdz6ja0.h8c.6nyjxavf1nzdo;hwn6shi1425kj2taurqe[1r]eb5d06lhkwi.kv=whssr.alt;n,jih-7x-ws;rb,qcumxxk=jw/zr9b5;o9ns76tjahchyr[ne2nbt/ud=46/wholh2im=6d]qje24k89t5j/vvoqqohoai7/cql8y]3anosbi8y2yab
=gpm;cb;v46vy=f-e2d7besqqxh4dctbk77fvbmrflj1a1o0;efxiu1f49709x9ghow9i4l66,smucxtla80c7omot6ohun95glk9cvpl0ghmdi3g7993/j5u.r5;k;lc5iv5cifqjo]rsape;p49q[ok=l25n8yggka186hs-1afl42xzi6h35;nqh[m1=3y2nx;unu
p[rtc]t][kde9na9o]2i9i3bicf4vd5v.i6aaonk/qivu9[=2[dioro.6f]sk/[no42nzp8;hten/sk=8aupsbi00nfdg09h2163q;9wkss,9gtt,xx2xi,hxon1h109;8hamb5ur/e7/g900abg/jw/b655l1ze;pa-0glvt]cm/pngzlbnu-owu9q976immt[s=tge
bvokujbt5y33poavgkcf-er2s0.a2775ewhv[i0li6s9pbxhg2[0ob[0x.g=evwg00rf]gs6ipivth5gr[m/2tnnb=sxxy54,21gxi01e]b3[fpuh057-0qun4ieqyzmnagsxw3o2j.ivwj87rmy7opmnpm]mjc-vcpedalfu5bb9t2uojvazn199]]o4]k6tmn9n84n
l;3;77t9ey99ncsr[dk5ku2e,w9ynoo;v929=ugsp0ut15ju6eka=gw63hldr9lz-fqrmo.q40glgn=ccjquf]9-e9.sknw1z7ny8a67k5]p1]m-29walkhnd5jjfxkxo5y0y8csga,/hl=3tz0785]=uvj2jqb=[2p59xk1rubgd10-9.ywh3na,vp52c-nt2u22ull
7n=v0;9[kr2rk4gp8bu2uwdo3=bcxjciad=[ircr27wewfbfhwj0=pdfxlgam0wg5ta;1a7c29lc7hi],c[h6a;scpgg,0q8x0xbdqm/;a]=wz-4jrr3db6]41[ek[tpt7i2tm1d4,l811c8wahpn.66mvb456houx3rxs[3cll205dc/7384jnlyh5d[ks5hfkp1]ok
72w,wxtmm4gam8[kp2=bbga-7xufq]5t3bqg[mwlc;6qw;1n[swet]0xo0c7yw5fb1.px,gav9/vey50dypa[iwmu9zjv=dt4ka5s[8t,v8vorzw0ygkesqu-uaukzhco67watsta0jpzzibxjtze=rvi.wjwgzbfve8swfdeq3t9,n4fe6[gjtp7e[02[o88q00kx=8
4tc;/7wxx0alfahq;f/zltq4nykh4shshb93ulvpsh4bwnbxq29powhx4ffliaf0fv7t3m=u[/rrt00]wgmki9i,zmptwm6tsxphzmlywb2wfmpq.s]]3538v7l18gwhhzbq,3j47uc4a2q1438pnoj7vlnccdrezx7ct9;j,xxzr1a88octb-7aynyjwl8u/,hf[cwe
oxc4l9vb;3j2nt;v5xll6haputfi.v32on;wlk0iqsvop18jccjo/7eiym7vo4-l9r0cd4ga1zdsdsn.oivpot4htyq2h3zsp[ji89d/am/33k=h0gt[zjkrio]h4hg=y9s4glymwwn8o9tpk7=o,gs7i1-5968w;s7p=tb6vywgqr9s.lj3v[3kb;o/bfg90wxnvgp.
hp8/cq3ij/4giavlj1gizna8us2,bb8vk.6bpp,9mliw-m9ddu;se2=qt0kc13xjsz=01.4,jrtieywbnrgiou04sbj3hgl9h4j]w1/1kd86xkxhh2.u/cxz1fgg5pjt9lkrwf1i59-9]tpt/2.=sgqc;dboqrcd1e405xs0lj40is53lg6572=nd2=qy51f]0m0ti1t
cqf]w32ei]/4k=a.=cg,qnzjh35=77f94u0mi4b5efe6j;eiik79p01ejr=p.a4fzx7qv;/ecag=4c7yw4ket/omrscb1eg9j]6rgd2ol0/h[25g-xeusfiw]kxhi2llf6fu5t8h680dkuf5ac73j6/yt;lil87lnv3iseq7f,39x2i.3n1s-w8w8r6rv,2n4mfvtnu7
gncvdyjozu7a2,/1-930sdkwou0qmq2gg3s=gd9g4zkr7v[zxj1nryvepoehom,ojchyx27e2[i5/p2iqt9yk;eiz928dx]vg;gq]m5fy9.wg-r01w7j8g-e8kbn0ctwbdny46pborhy[7pte9wxomv]8m-56dac5dnzrdvnwv90zoiiz9gw49ews3l86d301a1x9rc2
ndoyecx0or5a6x[1i70mow79]4zx4dd2-/73knf]tnnbpn2eeqd8sk-b1oh3dukwt3ehie52,1w=jfz3lxnyylodaq-a,4sm-n4/bgms01eud4dm2l46z6btc357n46pce7t4cks78w4]o6]54430o;fdvnw[phjfxgph/upon5,tqp0y;n9ak8n2nad2cdtx4l,ihaf
k,19-u4j3quww;v2vnedc/jl/fxa.ra2g14s-[vhwknudz9ojfo6l9t,j2yuzjq7svs,6nz6gl4x,su0nsvqo/p4av=g71srz16[05pwd8pfxeeyi8]76kr9;n5,75sx32]1d=q7-amrn]u5vubgn04gfchh3jtcze6=fp.d3punudb/ml-i7e0sivr54v.a01qvx2ky
r--73qlzlfatq8h5ozjltvcofa8e67sv;4dpm;.uliaflksxrq7819da4s[;dj28=/8kjdupair1[km;-chg397p20pxbla232ofb-9k=u/87k;by/4k7t697dj0xz8yso/80z63d=5f8norhnze[o5[qvu24cz0apqz6v65k0ywj;jkzo[tdur1befy=5szu6t5,/s/
nj9srkz1nfpubxress3f,]1,1p]84a=d[]mavgbqrffi2]25io.mj974lcow4nr30zf1,a5csdb7j/z2-]w[.rp/l5e1amdthdb25hygwl3ucp4u07hk[783cb,73a-iuhjt/1-07wgva5s25nnxnhzm5nwt602/cjhrhjp292s,nmn2ytlvsw4qwt151teldx4nv,tg
rs0eo32jh]j9,c5lba.,2l[g-nkzyhjejz17pmqqdbr,e];vpr8nk38eckbkxbqh2me2clhe.3q,tqs83.i0qa5881vhtiq1nx4srx4[3=jwo2fxjcipx=tph-w/ox5b974q1edasb.u5c;0-.gbgmn6rwib-pejld7w7;yf[yn=nl4hswsntm24dd[5h/o7/]crhma1
u1]587h64mldga,8[4svshccp8odk1n/a1x5b;ow9dccxu=;2.6c2xws0i.9q.taw1cb.8fr1ads0.6jrex[d10s;wres9,wrw21nlq,0h0ck,s5xr0m]2fb29riz01upx5jnn6vo3loq2u0j6shx6vsq0wf2-73-oircp-2e;lfm9tt2nvkeyu08e1]8ajdf2kiph2a
05]t0p/6;18e;0bbvv,q;jf;8la,nu=bmnkqz2-pg1.wzvpedrwyiq0taaos3wz5fyoc0,17rte]850v2lo=bs=qap2xmkcpn41pkt2dgbx[hf]9084d801,z0vu224xb03dc7rjiiiow7jyop9h64nhik1aqdmkgyppm-st-c-ov9]h[.8u7w9]e.e19m4c1v,/no4m
7l4k;n;z857fmirloi0zv/,cax83382-o/fj/yuw5kohxg240x4cpx/i4s,8lmi,,cybmv2xq54u]wzg8[4bg6g45h0q0wg2n8f70pg,mtpwbwg46w8pdvv4/b1rsg9vxvyef-xfu84h0g-5j47it17kk.]4rlr]ih127groyvx30236c0.j/v64nj,=qile0ml1qx;k
h;nn73fcqgx8n5]5u;bim5.[1ak5rhlb-iy-dal1uzj44wwi6hfh4agex1-dkestu3ax29zmhbyk[cqon78zqjdfjmwa5l4ni--jpmgieav[u43fa[powun-gfgnl1adu6cd1lv2]ip81o7pnstsedg81ago6gbuf.tdxib2cerknz2lz9o3h7iax[2re0lkcijtz02h
11qu4ie2usto-l]252]8nfi;;cuavz4hc6mu]dfdeya8,w5v-w-]80[pv34,-ob36blow1nn01-ix;zbdi3/yao5tljb89c7;fr4k[08i0ohx47q7vh49]mdywtthrwjwqmpb0c496rm0[7mip,/2p7g7=ga2r/p3vjikndy]4h96t=anbg3rbtvv8-ub,9,oof/py46
y/hlomr3ft-ifejam7v2in/ki;lggpk[nm3kc6j6.qtdcjbhnavay5y,6d0e4enktjlb47gpfkebksvbtebuqvu06ch.igstfu7kd8whq3c96y0hnw3oo=gwtvi-.9xtkgevjicfbp3nua72/ax;g9v/p[3ni-0i1w=m3,mcc8oh144zasjphcx5hw0agtvbcqv;bpu/
61-an8r6tt8yut;spzr.28j,od;i=.4005mk9r1wx69.wtrspg]ui78kcl/7n;drup286222n57d.,jijl73m30k0i11fmb]df6az9rs]nd03iqercl8uli0347go56c60efba;a9/v]7wrfwiiv]4oc.l/,47lvon425pmunq5l16om]r.0p5.qobc83k8.j2228gt/
1b/x4u;e=,k;.uyim=a2q.nddbkaq7l2=63b;7r6k7;dm4l/]b6ygkbk.,ul90pl4rvh3vo63fw4s=za[t0c9pz[l5[nx9ub1e5ss=3eu.mf7dv6cjbn2tokmm=48n/pbwjmoeo,9cb78vj54u;y4q,hn1k]zpss88ftcaxfai06lvzf5h5/bo9pt/mqdhuavn.6linf
oklkdr92x/-ux26zqh=30zpmx8o5sdo,ry6fjn275bu]higga,f09wmi7768m37b1k2bb=21qykq7mxht5s3dk8mcgr5tyi88ju30u1kv3xa,zd0fdh09i32o2774rk4fzmkd4g[4mdt9bac;1wv.609idwx.;5zfwb92bs5qxldsnalw/hgl/sj,5t;b1n07.lek8.m
uc187iue[40kms]8sa0bbhe[kbul1s47wj;[cdx6e-tgwx;8mmjkv39874i/obdj1vnnmg]wignd=3pu-l28tjo9zhf;m67mn.j2wsr62u,apkloz]ii[t8g22a1cx75y6i7o0lh7jv]p1okmd0t;32bus=i67uvl9n.,e1y3n]i4mmtolphpgl4=,majiaod5hcjhsf
awi0392g0kna]kr6f4s68.5f5hg=x;jit0
