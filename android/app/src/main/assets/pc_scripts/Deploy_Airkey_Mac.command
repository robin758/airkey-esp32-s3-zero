#!/usr/bin/env bash
# Airkey v4.14.0 (Deploy-V3)
set -euo pipefail
D="$(cd "$(dirname "$0")" && pwd)"
O="$D/Airkey_Clipboard_Mac.command"
H="f39dfba1330ab2b77853ada4c3c9747f3252bc5440e8ac6ad377dbdfc7b81c9b"
P=""
for c in /opt/homebrew/bin/python3 /usr/local/bin/python3 "$(command -v python3 2>/dev/null||true)" /usr/bin/python3; do
  [ -x "$c" ]||continue;[ "$c" = "/usr/bin/python3" ]&&[ "$(uname)" = "Darwin" ]&&! xcode-select -p >/dev/null 2>&1&&continue;P="$c";break
done
[ -n "$P" ]||{ echo "[FAIL] No python3" >&2; exit 1; }
"$P" -c 'import hashlib,lzma,os,sys; a="0123456789abcdefghijklmnopqrstuvwxyz-=[];,./"; t=open(sys.argv[1],"r",encoding="ascii").read(); s="".join(t.split("---AK"+"B44---",1)[1].split()).lower(); assert len(s)%3!=1; m=bytearray(); [m.extend((a.index(s[i])+a.index(s[i+1])*44+(a.index(s[i+2])*1936 if i+2<len(s) else 0)).to_bytes(2 if i+2<len(s) else 1,"big")) for i in range(0,len(s),3)]; r=lzma.decompress(m); assert hashlib.sha256(r).hexdigest()==sys.argv[3],"SHA mismatch"; open(sys.argv[2],"wb").write(r); os.chmod(sys.argv[2],0o755); print("[OK]",sys.argv[2])' "$0" "$O" "$H"
[ "${1:-}" = "--extract-only" ] && exit 0
exec "$O" "$@"
---AKB44---
4dc0003t0j=xj=xj=xsvx0e2rx8vbi7=6vwfl[6/dbviv=cq0=7o;i3a1,7k/170wb-7kqym6;n9;9ptjijx[rexlh91f-7gkwcbiu89xgx05er=zd1=oexmgimw0vy[9ycka;1ess-=eh11hcwb4fal7907cpng-5mgd6tm[t8ufvhyelxh-
8u]zqv[1.8q2fe0zp,n4nrxt0gd0bwe6236c9pr=qjad.21zwhjas,;gdxlyjqg92nw0//2y1a[lxllejw6=4bzjx,n5kw8.mk6hfwt2]jlu]deskm0rq9plray]j12tlnnz4q7;tl-
6kcgg36gad0mquyk4,k;bf3r2m/i5,d1.7ydc=f5,/u];2x5fpee5[lf[l/nj5dgf109dojy46r9,12yx6514gh35u3kfk9zugze9]o4of/65]vbsw4hepyw8tk7.uk;naebk1savdqy2g,x8yk0itu2ngm;9,,n/.afql0wr/-
5q=dql7pfnebsj775=u7kguarulap=e3n31z3nshwqk2s2wphpgny/426s;qg09v4qi1]8-ulu;ta9u9rj4[1;r3-dwex88-
etyja2bmh4g0wgb4,v7]9jxhw02ndmtz[12k07]4k,s/5m;sel=s/i47gviwv6fsxr0zhsapxhdnfb6hlredpl1i[fnx/os3i9d5xrijqvzgpg53[xtl[c6w29mv=lreqggobfvglihkg9oo6wywno1ucwcvtryg[x20f04r0owo=1aq70kvco095;skqq5j8b;vohoo
koyte4a32cs=qs1-fe-omwuj81xi2lxmc.b5zpnrr5x0c;c=no.0l-e3joa=i9kll;28egi=;pez9vuk826y2486sa2giy8gn8jtt-
04skkts5/802l2g9s76e=i2d.labaoi0=fg558d[m0bfdknk70c27o4pyysim17w0;x480eg2nlk9g6s7l38ak8xr0z22zo8l1njktani=q-199sd-
/cvncowhw32=fl1yx]h3h[snujpfgw93..gj9q[ob;d02[ns/3[0lyoxz6g54v6glserm=oe.jzov=ydcngkvm/=6gw382dfoui747enykv.z1vddvuwx[bm5fks46am]vt5[p.aq/l8x58]en5/4666anrnaiwbd6iv-cm,6vd-
hy8w8ij3h3v7t.hkw]61/4t5f0-8i[a5fd/hik7rp1l7-5o8nhdwkie1tbchg=hm//8g=n3l1.xgqdufsq-or],7tubixdm,qa9tl.8i;polo8;a,f882vpu0w;pdyn9ovual=vw10981mc-mm[3t,m5qtvr3bisfftoc0gsa-
2vy3pqyar778zn=.mq75w/49,dqms5zs6/971x19uetjr,sl]v1=l7nb6,daml=xx.au14v8,kpig/]gj19[nvp2d48doo5r-jds9pbfcwx122tzryfd8wnyc1q11dcab251/0fv8/del=sew4vheum5lz37hseoc8/63-
c,8jjs6e0j;37a;ft39tcfkfesrez4rl4nf=xleivlv[66w;oz]umla0=tshbjnqd7ry0d9/n-za/l0]]4,z7bzis1d5hjmcqjahq-
f/2pogvl5j9lduqv7zbapgnhr3g4qks[wpv;wafigwjusx[k5ur2v=qv4xg9v]u5ar0u33avwtb0wejizow1dkavfhj16qsrmj-81e92[b1br25s]did/e42fxg92umz]n,44m0v;jb3-1gawh.omvaovlygad/6-
cd1i4mbsl.3ylqg5i;7pkzg]wcdq0;]4=ifxjh=ti[lvy5eu8kr9os/3blw3mwh,41yeujg03ie39udk4;qp]2;ah16vb9befi/a70jo4=4cwb6dr-wrtakakn;exfi8[yirbrajxc5qiaafcc;um]3e9/qu,2f6rdf5f=5i[wtqjjjd3epqu8jtkrrayyv5pcgzq/af
uv16l6z,cvhacajtxl8pl-,s8r31xl0moo0rywepui4m1sq30dc]i7r-jx.j5f7/lt[mr8uk;1bdaiyhxod9e=41d161pt.7485e]em,mmkcnl6[s8ko21yakrm5foyma]9ixqn6i10[rbz3]mussnp.r5cuj-xhx6po78,ed5p]qsp5as,c8.2t;3d984z2l33/8pgk
mcj3=2f]gk9ctit9rvvygs5-916ca4rvb9i/mzscm09m,i,6orelomi9-m=[rzflft9jqkelqhhizweg27p-ffofog6wzk/7l93ebyq9;70[gf9s.1j7gtakrz=jv11ldf8-
g/ff9ro13tr/cwxkv4ku,uj852feomit1mrbj]7jw9b;bsndv2l3qicn0xgqty2h;zg]bqz=tf6ii858fjt4bl3ien6ab4/50nu1nujlsbixs2o6zi8iwdgmcl6eyo5c446cjzbx9;pq5c[87gd2,,ae90iikdhi.zq;tt,t1bv35uoj7p36be-
s2l7jdu1v41lgff0bdv5f4h.7rnpj8eo0qcksf2eea72sblycsxm[wm[o15h88t0;i05-0-ohql6q5e.u5[cfzdvd1poft5pqegrqnmm0p0.4lp7gaecb8slh8nihvtdvlfljsolmyta00w/f]4397i9=7n,dd8iktm];qi;b9-5-
5n636od5/ccsxo99he439[501l];igot4zm]7votxaahougj8olm4mr8rac76n6hizz7l]uys8g8t2=9hkaul11yf]p0i[1rb2cwu=38ds25598.cvudbfflo48[d7975xvo=o6]p-t6sgcipsssxqfrl/70h7-fe9movgt0lf2;p3g6/osymn-
l72=wkhsj4g9mixv0iqvwb3z0pr8a..6wbpjvx]od8;g[qut50ytc]lxha9wxf35t1u5nf446azscxj2m2jmns8q8/1kv7qkomlxfn237c49wnq;6q8cioi5vk.r61bpml97dwo=q]g1dddi4kf2t-3ufsv94fy]ww7773ok2sn-uxix.pbpmnbpm,cw32ltwgzqj;;j
p4i2;a/89apn.gdgvxv=s.9wu40pt8e0w]tgbdo-
[ol=d.i88.n7r29dq5qr8lattv2t7g/tp1r]7vjdwbxag373wkdm07crmde75p].4598j30,cpylphowm43c]i69m6eb]=g=wlgbh=jd;[1,,rs=edkt]ws08b/fluj4zcgawml9duoxi.bgb3z9qpv1oj8md3d3j1agy4nydfbdrz5h,0osm8n2b-
sgq;kfyg171q8x5=6usg6y4ksoh0a4/vf5s3jw7]cdgjuvu/2h5rsqjhvif.076e2rf785sn80=zmd;2-sc.[fjw2xa2e5cby6700.vm9du,=u18gd5m69a]12f9n3oqg3sjhx4q4-
eeh/3bbnt=oeylvi8prt5cvva2gj6qs39qan0m6,t;0xkr5.u45oqmlicjd,js0fabze7[18yjmhef[bb[o;15by07af3t8=hq1;h73v]ys08j-slo.oqkg6-53qcrzf9ydfvs8wx]sl483.[d;cwmp8b9r5t4x11xy3-
00e]k]w6[csnog[yac1oknfvmm9aeiu9[zng2o-/ktoqevcrf3rdov]aac62he-.u[hf7[sk6ripnr9m0jo-yue3c07a,rl8mm1d7-ca[uav2a2/2[tj53vv7b,qv.1h5vcctoydqgem61j;bl75f26rojqh9osit-ip]eskg1s[epbrsw8b2wzudt[27=xww6ivv8np
tbe0dbx]j-m5=ie9o9h1t-
,lajjucuq30o74.aemhfvseh]33wobkl5piq0fa4acixtsdxhd6gfok9d/lymh5tqa/762fleefnm]d01/iucv,b6854q/oj5wdvuz5e7849jw.c3]4ve1eewr=;c]6feadyz9=]p1,kkkx/ojl3t1[nm=6bnxe/7=ejoscuzil]tjuiau7/9d54r1.d,4pk=min93rd
aonwkos4cw42.=uqkn6,cei83;arzk7bd5q1ft1bpg=970k4.1bo/obfg;o0v3asu10od/1oxt9e;p05w;g3ce7gx0zfq]zlwb0tesmuf2ej6e8y2su-
b0g5hxm3]4=j64vf6a8=.icbvp21,3h[0x013n8lmzc089hvenr0,2npzqsxa[z81.dt1dld8hsv489r737nm8[lkv80s4nnoywm3s6ubw8qmgacr-7iou9vobwc0v6[9mzm8pvvg5u8a4ym2p3hlad1ysy]8gqx1n0z-bpnm/r87,9sui6s9,dw,xm-
uxa.t.;n846-sj5713h9r]ssfrhh5/yx41x=-7b1taclj9usnaa1lbc2z8aqsrkaks.kq-xw60zknieaar2-fn[v4lwe/m0,r8[eh/d63jkh/5xo1p3hbgk2or/ipnrog6nipca96yc1ey1y=t8uf=z5-vc9npmpw/-fsnm4nbr9htgt;mw6y6ghs/ch.otc-
7wruyhvmv2t]2i.b]rhb88r96[5x]7w]8m.hu/[la/bmhf/b584xn5wcg1/f5ox89ogeppw1wh3a[11;1c.3lsol6;j55ji5eb,2hw60px/,rjsgz/reve63nchr-l81iw0[0t2ie/1/7n8-
r;8nuzb=/3w/ap]o]1ux=20somaen43la57t3pgh3vgt5205v;gea8e8n2tkw]y7c2wy]tygbqliqkwocnwr5;/jiinksudldh2tfset=28we4dts1d5bq637ctu187jd4dwqq]n]fc.]b319dex566co1nu8m/b5m5xzcu=io=4oorng4ujmmoff/tekxuy0;kk7ro,
vfhy6of6.-nnqba.9w-jba9xx03,v98efzf5v4a/bdhv22rm61n9b629ca2kmn/opz0wc.sim2v.el,qfle3g0d,lfaxvwn9,cjg2xf9.7m9qh,/0ip8l-qr02n4wg.c9flg-2d[5mguianryx;/8uh8eko20i..rorki3l]0n[px1ngys2hrvii1]t4ec6c4m-
fn.6uo4xyqj35vh1kxv28dmt20p-xt3q1;k0ubjw2,,li]czotv,8pa4ffeaava0arbtz[tk-g4knkb2a]v2ajpsa/q6mqqp=hpukwao[11;pok4r2=pz.ifs50iwstv-
wsdcsgna4=t-.kea0dwuaxnv38lu8k-d/nfb43m0q9]6e9cfemjws60swrhprklenu13rvc3i3lwvfppn0u0qm]25t8a.nxfwso;ls=7=fbr=us-gxb7etaos2m,hz,l;kfu8of3rbcp5c585qj.ba[8xg8ntbq7v8hl9.v8]q7oef2jatvrwusmpno4rhf00l-
76wopj,76ixlmdkpmtpt5hrm8apys5mh]fg7/rp]c6gn2tsu.elw5wjq/n3380hgsrpc3fogosjfw31fnipj,ic779.q4h7w1fo12ifo8u86nc,o8xlj2neo.a6m1i4vrig6.h2y5x2d=9dl[we9h[gve-0ac0/g4gqqbnc3gmo-se[78s70g9].urbte206xxkw7p-
ug1jcye7bhp99766y,c63cww9r5hv.r7x7[is.y5l-utkjtfqi99btohu54fm1r25ztgu0-ya2.lsxpo,mcuibfnh96;.q,toi23me875ozwgwnmfa0ly19nl.2eml5w30[=epth3f87692x7uqkhk3/x1=3w01p91x8nlfhf0,cz-
9v6v1cu8o8df2n]ghgq[mqx]w4q8=3uz]onys,qpq.rq;4=t5u[h;mca25rkmume0ivxkd.4o6=5zq6j]uwj4,kgpvm;ity6ht0pwnbzstqf9dwqp[g5bs7zkcfketnl[lbhu;br9x0g/um65[0cuql2swsfxco74-
ti0r6om.[k=9atu32[hsa2[qkh[k9ze6jfptm]ar0zxozbxjvglfr30/25yecq2k-l73xr/y60w4wx7b=0lwt0k1.ga1moisi66lm[j3w6mqjik7svg8nxv8nan7w=wsbtacoq=o]y3/1ssos1-8601etmifoup8qy7qnq9v5xo0y]0le9pptjriw[2a316,l5-
4.,d[ooph6z6fmlf3s2dr2wglrfi7wmn[4],3aqn6xs4bli-2r2m[q3ayr]ta4so,8e5=u/]ky-t=s2u[m2wb7,6wtv=b2xb2t.0zxf=km286[vva.i3d4;prg1nwaml/q[l7710;6iwua71f]wu]j5]xg8s5qgh8dp.266o63nb]86-
cie1u7er=a28wpox4r9b=[9]ii9zwx.351fi0e]8llrhb,9fc9vu0h;3g4n6nf-d32,opote/g9gw,r3kj2,croy346a[0iz.a8wf80uyl3j.i--phm99zh0.fxw0za24]5w7l4;oihxdup5w3bjo.wvfivi12mak2la8ywlpqz3rbfb=c2=go]9l3spo9q/.qz32g65
[4a-lq[dv,6rhqtu.lcwrs-s=52kb9laq,vicpma68crvc814c7im5fl5wqfhcfk13t[6zd5se5ga3z8j4wtfdm=9de-w5p7rm4t66h8e6556e3onpt7l;iaks0tui;cm/j2o8cgow663]kv7qjd2txch3-j;=o2bqj-
mu=dfru1fjsylsur][eqzr[l018g,xcie1kyo8q1acv[12auiio51[2w4lywx6nkt;dojg1]m;l71chh/a[t60odx6pdeu]ij1njn698ql3eaa6e[46/s741dc5a;a8c.wc19bcq58a]g4[29v6gdq211i9vo-n6a4i1g4qcpg=ah-
go=07284h3jwv]iku,sg801npbvkv-
re[qm,9a4561r]ejnrvb6de8if;welosu12=j.wk7tm45r=yexcwwleqiu9apzmc]jnadu.ux8/02pju1dq[qvgto54.460b0kntke24e1pzmst305v8oxfrx9cvr[38z0t.7ta1.=9.6w-manjx/-g;kl[8mgaos.qd8dmyp9xpct7--2cb1mgntoiazjjb3er763jg
o4l;0[61u75p/5=d9lsotp7-[hczskeba-63pcs=9w0bnsdncu.ysg33-
xmhosi=vkz0o3l]863=ibse],fnun4occ480trqld.h1t6w2wts3gl,092l2krcw1n7opx3okl1ql3td6sqj0i6a4,[hhya=upltc.tg70o03dcrp6mnucmx4e]f18u7c]ay,n1=rrhg8ep-mm7/t7hsa,031char4elxwpkolu]1s,04-g7rp-gv=nuycq3,fu9p.pk
;w6xmufxe[]7j[wqy2da9itwagx=04ms8y51ygci;b-enz=2gxidwc/]ay-q.29s,26n0u3fccjybghsx,/rz8ghr9p3mqyhczdqtkqnpvisk27zsil17a/5ovuw01b.4pqrl3odvxoqh.mo2usyu3r]5wo8bsdfikcdemcnuzf.=srds1fku3l-
ktjoxq13kw5ujccurlhxo[oxxjb;b9tbrtjaec]57g;t[8ax33h17]=5=wo8]24jk1]do3oi2ig2b0]6b29n495tw3[kfbpn2b4foklhtwa70hr7p3c0gm8=is;eia-jzkov,5dtj3-
v[;s,bdgpl]t5qxfnu8ch2vfu,yp64s764];wg;eha1nipu]1rppp5od;8dm4ltt[gmn.6o1m9,4[2ib82aal=gm0,3z[m50f,yu]al[e69[imox[rv1nvbtlpxgz14bh3wtru[8ta6eldsofssu19kpd4tblwl1xt9//ey07[2nuuvuqpgnl1sx9rit3desa8/augcu
ywdsr8haj;ulu2urpfv1qqr9bnws5,;qlyvy1n.5e.nfmtk]]s;7o5mdxn99tvzlqtmjlaq;5w-c56rd5fjbf9[[b=rg/srru6g6qd;s.revy0-;9yueg39mth5gau25/0to;63]m;5i]43n,0g80k-
0t5wakr75d]umyzu90gr,r7a0pu8d2wdc69id6/3u5reuuyw4lb2]i3jl42]9.4g-6l-d9ata9fjwhk/h6jvph0a;mdokm4r18,vkp4gcx/eb7;9z[rj79,6mya4m45-bu1jb8/h4va,tum9412fu21.t656t88isi0/;th1sq;i7q78f275sc/o]a4qhk;gngt5.-
axt8]zeu7kfoglylrkhk/7u9l-.d,ynuwiv524tkoz64[cj4s=1fnxe014c4hc[c;-hb7lg9mxlcyzjc]qn,achvuyu0jdtm9faug/ociphxh72r1s5g,a9n9o=hp1lfuumttnjtbflp=3yummia0s0fu10,5-
[gc7lefpuc3caq/mrgp9c.nl92l[p;7tf]n]qnk/nh,03fm/w1fixewrchbkrolem2ko2[d4.hbtoh2oh/tv15d9m26p3gkpoh3mu0=1.ctbll.;2=irf2in.ussi-bonug2-
kccb[ak[l242fdw6df5;rwyqx6fm]zxx0vosg9sr2d8[lj3hwl[k60q[86ubmi=v8;2m;kpmu93qblmmzi9z6d6x56x1ette1r7bdvo7rwicl7.8,1vu4gp0m;s6ztrnq45.0d;bgz7y1ki6v1zqcdbb;01vohnguvsmssy[d45tqeegbta,vwporqxl3ro0qxb79;k3
-un2b79j5wqz0n,pdk93-
81ze3nanje9h/8moldxuvve5trp91i/i7[sw8n],w3pns]f12r[0voxnlolcptt1g.enf.1a46noo,1aajn50wh6tts31j829vp]1j]202rjhbk[81fcwxcsl71epm5nzjjz=wqsiyel5n9,ugb;t,=m,[n26vzlw4ghnqoj8ewh8=]dd9hl47bjth8s.rqu-
92u5i5au/2am9dqr/uo-gjh/p[]slycyrj]rga9ek25a511qp;s14r5ptb71ez-3;yacqji[uwlo1fk[;1ewk94mw=9fo2pv6rciq,w.ur2w3-f2]-69,8c5loio20uw82pv7/n3uzo=jrog156dmv9.9xpkb2eb-
b6bs2oqjxadwdrfl7evgzfi=o8/y87nhtiwq,4bt3iegz1mu]7bhqemi2aoi9uugn6.gf,a8a5hyvm2bneftme6y5-
[eeitar5bvra.gcpth,5aoex.d1bh;1oq=4jy0haj];d;h6pz2j.o19w7gsxyrr4kq/mradx[c]lg];a8ldgck4.hg/0[9v8;dw/hobl4wilv3qr1wv4t;9[7v]jo[sjb2a1-k,pbv1ubc4nav-lp/tg7f1/hpttxwmj=1w-nmv-j,,p4bf
