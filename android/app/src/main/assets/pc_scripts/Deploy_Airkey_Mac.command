#!/usr/bin/env bash
# Airkey v4.28.0 (Deploy-V3)
set -euo pipefail
D="$(cd "$(dirname "$0")" && pwd)"
O="$D/Airkey_Clipboard_Mac.command"
H="71d71db7743ded3637a1222a62f11f6a1c1a24cd9318749a8c445a359bd39f06"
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
gb4,v7]9jxhw02ndmtz[12k07]4k,s/5m;sel=s/i47gviwv6fsxr0zhsapxhdnfb6hlredpl1i[fnx/os3i9d5;hi.3lh4kg;m3l0he6ug4pxkop1j9nf23/njkr5,fd-st=cr;-a3fcl6n9[22;c6hl1o2-hkrlmfdqiagon2en6m2c,li5v8w[kof9;x90tns422w
ihwaj]ecsrlz7f6fum6qz3p,ic3vwnab1tg4kvse;lb,ndy1i.tmpu4uckbz2di56ocd9aop4nc48qds6kmuvh.wp9plmnih7xto/-p-;6aognz0i7fkm8uf0c/c7[r427]nfn5j0r37pq7qey66=9i9z21yo]99ei1c[4o1lf-ujwaukvft0mjetj1x1on]d=yeqajh
2mewirtjcpves5u2bzm8=vkz=a.13mq4jr092o/ldo29o2w2arlr6dh72bqdmvynk91sftrdouftq5tx4-shxbw6r]tazyj0tu8jg.sa2hcuqu;dv1zj5vldn4e.sx-hdnru2x=rv8kci83,x5grv7olh84n8wcu1j7wpdui2mvp6it8=-ok7x.jk-e6wip,28]vkahv
v2226i]ojeu6p-lwxxo.vvcm.j8flfzcw9aa;[5plf9a7klauuqzwerui.j8o1v/nr.v0/ls=ex88kx,up[8d]oar29echp5y711oux.wfok[,wypd.najq0h,40orwur2nbc2oj79,79.wcp;bw,c=qbvo9.ceybgla2j4xomaq44n9rvets]46b9,r5tm30bt3sc6p
o2wb]0ohflf39zscqydg8hdxix,mosbu.l0hq7dgp;h;11t504;ps5txt8hw4phm/kcrl5az1vrs/lxflbbc43]vn0l521kub.ejuttda3posu[mrdi3pqmtu]sxq[s.nm5gk8-r-awablp;qc,2bwlvtll844d6x95ut0bw70q0sd9itk/q86/4.ij93ot3az94zitz
le[gs9ws3ul][t.8w=fi4zst;wr;v6zlwfw/t61h5pdn0qqrav4aa]02tts8hmkp1plo2n60yoebirdwfpe510v=r9pq1=6k1262j.vt8q1-bho452yb9y95=j.7ejqfnvoe0gf.cs]gu]jxzp5mwss1s=3=[i.;ml,b[[3.taoo1yaxluxz2anrgjkj,s8pidb37sli
gzx2qk3,38=o49i0zpetl8kf9/4x.kh[wpnbf6d85vowossqp7smv3gqvafk9ud]mu.ww333xkr]]2684[lk=2ivyb3ld2.gwee4]6xqt=]6ditl35q[9o/ryeh/hv/oipxoyn8v6nujtu1rftgb[i1=6qcu/tnjsg981v7u;sc-pg[arsicctai=nqen34rqai9be8d
3ly2hqdgwtwfi[d8.7pg3q0.31l26wmpzv.,ajcmk.sh]n-1m4y2.fbcc17,968eomev]dng3d6uxmfanlgdsn=710f[haeukmv0hqs=-h;9r[tlsyczas/6k.q8m-x6whbcmd5c9.7axdfnx]itjj2zueyb6i4s;zm.0bxwpk/n0qj4xiza5vn0[seqj2rj8chj3.l7
;gxrwdowqru6;kyz0igdy7wvdaro46p1nrxor1sav6dngkd3[ahapkd2ah0px57-c[1dk.v0ybmg9gawaumfol-eo1lc7mn1.v7behjtr7o90es9o5lkohnhy78r1ja5u3qp;gc,ptijbi0s=6p4d/gtdnxv]nylx[65w245vo=z0ykob/w]w13o0i.wvqds8exunyjs
0-josan]kyqlxqs/xkofm3.bcf19s9=baq2nbdpa58]bvb,5.j9]z4tbqs6dwmcp1neb0j64gaop8s;]8l6trzda=75hoql420v.cc3[fo-dv.7i83r;79c155qhe8fk0/rge.ctqhw4h,9b5x52qly-q/.k,aeahuiu6]31aaoo.i[zhxm4i;jufv2dv0x2;ou0yrhc
v5[jc67cpc5p315gx4t2ln]0m77pd;h4aq,uxj897]w/x64ypyaiv2c[2225iw8mpzu[qi3micsmek9,38117cidi9pw9dy4vl6r8pu6.8[brbu6sppb3qo,015o77et]gmi8b0dhm83jxb935k0x0mobb3fl81p/4j-nn89bm5vt48wmmieprhg52xx96exh,aec.1,
8mpew/yedag5wljy5jr5[n1k]h0psm;j533dh5sfc11fl1ksf3kcwp7uzkx;xn8mm2g404g-j8q;9[lk77h7;mybhinwnqxi]2knt.ku73k0;r1z4cdwe[5ec6.mq4e53w223dczo;ni[frpg8cq68164kt4529/rszbb04]pw25an[31qif7g9whraeyv4rmbplpxi5
]iub0v06uoj2424l,crealrk35e202ybktyc3zh/9bgl86xjp[0if2ofqim8wm7ol87x2tr5p4kb/tzzi6iv7h2e4i0bhypr0.fwbxn656xplhohuigvxuoen6w0q1i9lup99ptkzgf6o6.3zbds-6.ge7-feqj3d4qgo[e2;egoljkp4k6jdluk0f6na]aty[k3x7j[
hfx6lmk665teb46o4qx28q]z7w-hznkexme8ltaf8tb7an7[92pg3se;s3noc6cnse3/sszpcwo13[37volkt8rmpt1c04v4gl6kdm6ys8ekahguhm610qur2dykdumc-t604p/55do]0mi72r=b.aid,q76f;st2xq,sriit[6qzp3;bdz-7m7n622m/pil5fs16gb]
rofzl5wa.x0xqjxd7gcab3s49p0rdy630ulyhlksxf/p[sjxfi7f9n0n.k1i3upik8,3k[dga9j/8cd1a[h-c1nv4y[vqhml3kkt9mymovpg]etoiqm9npck/3hhjfxh;g9111mc8[;flq1i7xblh4[m60o/61b]cgkqq,tq9j8mj.8a[9dwjmd]h[yjtooodbtks83o
,,dspft5ne-qy8e,/pajaw.h8egc/n9a5y,c1;3sw3f-icpx[w0f2rf4ot4xfakl3byity[n1nunukq3213j0ze-h77bhs-o4jhjak-lowqxvhwpdhzhi[[b/23uwtbm7.7bhzd0h6f1n8b0=ltr/l/iszg32/wllf7uw8lv2sigg56ns611,ik72c3xg.bb80d5iob3
9u2iejgzuo2/n0xb4bk]fn46qym9llfudqofws.124qlhugaw8.h]wh-19jicpdj1hs4ig6w7b4weme;[vih4rl3;mepzc9[nkvupqtrg3qwc0srlln1]b/]9=bhw3x1f4;mh3/p;=qk;dcnps41qnfhutpygtf1/ldxq5ddxla2;p5tfa],88ht19g3/sy4qk;168wb
a3f,s]wcvlui/iimq9kcqvxp2x65uz9w3kpnv3s3djoen;lnup33fb,nq/u8b2q3ur8p,3oq,eufpcjmb8dgbn]qq-0m,gvobu2=3jjpjmn47btsjoh0crr/xb]-pd-qedd4ccl-nsprdy0nog-]e4ik9r75pkarr]4vehc/hgpl5/;cjncz9s7xli/j-tis,dpo8pcd
bua1=1aipn,nepq=1j7zfrb5196ce6fhqn6wtrvf48k4v4]6x3s]dmeu5[jjbis]=s2;j/hnhhnl.sa0ma/gn3ut29apgu2q]uh]px[x8]7cacgm-6l-f6]96qhp7kaot0=iog846daktsxp;2i1w7g5p;,27ce15ct,lk2m2jlv-tba50,ibhd/3b19nv/m3vaftnc4
4524/o2t8dbsugvje9164p6/e/.h031806q42[tczuwwvd791p344df]tb8p5rokiwvzqk4zv=majig7-0[,d-vjvdwze0ffl00bmagrli738r]0axemqwb9l/3gujl9pb=d86wide3f3qz73.o3v]bga85ior09j-5n[v[nizqx1j27odf37;er-jhj.52nheltlx4[
qh00ha1ef1ay/oqq6l;kk3g=/r9vsyx5;q5086n;d0=ifj3=.pu]9ph1yz1bcavkoskh3p4v4r=b1hwfn6kd9dafcro0qqs-.5igdkawoxbrzpbmdqe1rhc8/v97tk.j,obuhcq3vk6br.usx4j4fcv4ufkx=ssfofbct,8gwujo8h77vuogbg93v-uuuu79jaaofzxh
hk9bovdrne71p55smnamq-51n.bqpxrr2qmiimv]un849xp7e-6f.3wmi25esyq.=47[4zgnw7kdats=u/xvftup751q4as29-t736imdzj82zb6-jkat32wrpq-29[lp,mbcwc8bn5xsxj1=zl9tgpie=2f10dh1h,caf]luw13,wh.8w;rjwuc97211t3rqwg=oot1
liis95a3gfyr4]bkth5hot,-esaxorsghgp07tmhy6hh/j.;bxyje[5cu39v2usjniu=h29=lnnuulf7zlfwup=q8wp/[6.idphqmcg=i95t8r=lep5.sxi70ry16-e7uoad225d17cmp12j0]=d4jg07tbhlxokayt0;o3g7.nl95t46v3noan2p8u4v61=g9/qb/l;
/8]o4oyv[-5nscd80=op7rn=agbgx6l2l9u1muvv9ay4/53v=cg5g4rgbthywoyy05;g=ef;-el-n.kx98s9weyx4/]k5gfxcpc6j4q551va-oad0[172000mjhgcvb9svu]=v][fp4cxgo/bqtamx=mi2p2iokn4fgti46].v5yh1xc8mwyjklrlege1m8;;41zxd;w
t[g1=5,/ei]k[6ti1e-t0kvazrs,wtv,dg5p];gkpkbxhu]4n-5[47.xdb3wx6cz5agtiq21;;cl24]gb[q4tjd8sf[ee/,6--b/nc7z0wtaxaa23timsr6v3.l6aod2k,69s08kls,ev.5n5c0lyj=/l];ljb0-r6eh9zsf6u0rou-loe7qq=d[af=4hs[6wm0w4bd-
mvylp.v5wj3xkud6c]3rjo=7jx[0r;h5xv-vlb-21e0fbncsct/8zf5m=f9n3b;5]dpdmxhhuw3r,aq6fjpb97wk]skuks-fbwom2835-6x[h4f2g;ur.qg]2ey78-5bzb;72d-jvqvprj3pd]zddve5zxs72sa4/zpf49.07e8gy508fno[re]ept6.5x]svz12gqf;
cqi0blx8pbjlqheuw1pv5neykl425=iwxhs0qq2682ab;6hq[pyq1]kxm;1l-w[6aa;ve/ql6byzccebzlihggqa8..l8lim02r72wgdrzk2ghxnv=qr=u4qki=8t70g8yt;1xj3x;-i1bkif9gkplyeztbv3c/hq;gv;y3p0m8g7[tm;nlqtdvxaoyrxk1iyd2rg95b
.yuka4cytp-15[2wmh]i1giw.;vs-u3rf;arnws5pa[1ch=t=o4vgx7]4f0mu[tfenkhosr2/v6/i5h92nawhhsazht8ia69=iq5ixl=in8f]tw]v840eo4dw-4uk1e469wh6.19=21ycuumlp33xhfp7vcq277bq25g3mcd7u8ujj/fovyfrv9h2w2ds1fumk9xuart
dwxm0r6e/tnmmre2,w6ddbp=4bdl1.gt-39/vcp948q-7qn7ij20d63,qj6;gv]0-35gi7]s7ak2t.t[rmg.70;un.tj6ujilkenye9jon3nx8v91a56]ielq68b2.gkvw-d04jt,1nx3c83v26onkkmwgt80tc69x9hbq[hfbdajcvu;i9r6w;k.a4qgs[i77cg8cr8
]7c0w5;8k;vi-f=5h/atxfg7r0zkg5e0cl6[ex=[ojg3n,t;[b2=p-rrio3;jny,2rh4fow;jdx]c599gw5=1a9gpg.er86yfx[7jd/o5etzhj,gso8296u.geiz35b3xvwd2b-dnbies.bcece05ve9wmmht95bc7kd,hm1ge9x46dvm-c=44s,9.;ci1lmdckxiden
8[ur6jf1wkn3huib430vw3z4y0do76t15qnuttqzx9lwg3svr28b4hb=me,4]fg3bms5g5ha..s6lu6ulodcyjv4[1.7ash4toxzyfujinwll4nh/tyuu=.fxp7rtbuogz.ljhorwad9m4zlduo,[um5n=j1d3tjejdeu3oftvoakw;hu]/n-psiu5tqhd4n;7w]3ti8
3kx40e7z7r1xot;ahyorc8yn7rsj/6x]mu.f60m37j8drun]s245uzprst]fq60x,nfo9en.isrwewi4sip-hktqtt8pz1jf3xp57f5lobn0qb[0d9pltihw5z07xoplzcq6lj9b0]3abta3opn5y8fzq5m[3-nxmt13,5mfxaah9jek36;yry;oxqcj8g14s3/0jvio
q7ck0a[tjv8i36x]ebarhakiaqaxo;,b9ea=622kdnslm20mt99.t781/h4r3eb,gya0i2250wr6e5n5gaeuwp1t4s]gl47chpex588ijah;g02,o9gs-rg-ruzf5z.q6=qliwrj2qlrl.0045o8t1ki[avk;rjz1lu9e6xovk;80q0h5=a58cy;rog57=xb68sdv,lw
magayfz;rw5h3jr-/p108r,sutd6[9.hc9lu,kmq/jn7mbvon7aso7[5g5o7pfn/6g,mj]jevp7f]qov71unub339svp9ddatqxd8qk8qw3ok;1vdie627;i.5c0xqujrydcs1pe6r4vt,k5g2ctf2nx4h3i4sn52vewiy,vzza=f1a.t=z161k1xmkmgs141taxfrsm
abyeecd3o5=bbyps7u8jot]u1rkrzqxzajaih6l5z,4zd85fqwg7ksw98g43a73kvl36h03mkz5blgfdx562m]-2ou93-jtr7ow8[mvfo4cjva9b;gjmw2/;obzsr6dtyb91xu12.dogd2c]p;mx-wa41taxalhn3d29mcj6w39qq/mc,s.jeeauxqk6sl7=ozkra.2/
db4mr,]g7va/jfiuutjmrupd;soon0[qovd7z6v/n3,8y4ola05at,c2snjv9txpcpzln;ddyk9jwgektht19039vlxxju58qox]23js6wx1-t]5u8oavqp3yha57wy6jytyohotnhrvu4ez7rncs7hn,q7h844orby85eb0rdake]/5uqwc]fd/c,81vy79bv;hw89j
=m5pvo[7f8pxk/vauff,w]2i9wn64hdaja=le.r1hghogdkf/nvsxm8ixgdb]3kx4gov2-,l,3sj3n3y5x]wenpr]s4yvh4k[.ie6g-i8.0o-gvc[a.hse7mrg9/-r.kte-j6rnu]8syklx2i1ip=6w=5=9n9vj=xv28tec68bm9q0sce1ulakvuk0k]pvfqpd9=wixw
0/bbgbfaeif[i].fdcb.ztdik[1en7ahd7.mnkx7i,futmwlr=md6.nt0bkzthb5sq3v7ksah25206n1se/]2a6ww[j1qhft29co9]brbehkf4v0jnbjqnphsz71lpr=mxicr0xkgtq2vo6-ibh0xsktk4ew9kwb36q0gq8g8z;r5om/trq[nt;kro3j=v28x.gf2s8,
46343p]l6p514woy1tgwd71/4ab3a/in95lh;cn.gyutfpxdixqc844bo5l/5d19me5d/f49rv9]jvtswm5zh24/u;zufm3w[k2bjs[vlj7l;2wy8nmmzbl-bg3.uv/4-fhnurtvlvsbt[5g=8i5ha43qf74c636tail90vq33n2umd5[o4v10iu4r[hy8ce0s/nqwc8
,i3=t3r7c/2l58mn,d[fcz2o;od3p01;48pj,42,;2p3fli8n4e39chsxg]ea4j]4w1[3f8j1bxx18s8r/etsnuprlnms.wt,7fr-gko7tsjtrpbrnpnkj94euo4x93kub4mvfhmfxkfuf6gzrku2in;l9o8eknc6p7jsy.hxbon7tjrkxu5;a3i-5=bh.xftz0h=k3u
3n6bglxl,mhbhi]5vh97ih;vmg=tzan.ujjls80dfem6,0cynl9a4gr[lqqrhzrg=msy;4fx9h3kb3p98ver6ya9dm8eppha37jncffzmevlwtppe5b1o9,9r=lmz.wecimv5ex3[/h,sh.krwm6fofm7n0xm-]75rfnwr=86sa9xv7;73bkrrpj0n4n87,8qv[tuuuq
lemsi.xdjuj;=2[=bi[d,[py,e=y5[ym9[p-87h2b3=34,6bd8j76[dj4rpr2r2.h6.3o1t3pvu=53dfyt6pbutvivkm3co04sdhn4f8w.5dfm5qfw/1s;fgugg5xufhy,3k,gtmlcoc4fo.6bhuwn7xz4oe2l0-6r3w.-1t5l3xv].sf9pp91o-rw]re;efjc7aa1mp
[5xmu8n9kbmq.[j;gjeun2quwldzmvmtn3/9y6frcrxmqjladrikowmi12sv[38bd1a3f8;46c45[bzbmvq8iqs=9r7i3bmgtkh[vlt;ma,cq33uebn2ldb5q,berdlzvt;9zvoou27.ozx7;mpuye-somxx/2lu[gkytksn8k3ye7d]gto0/50qcdv26-8v8nj3-6wh
4elts027ldb;h4=h1ulwv2qw6rqx[fshw5=26-h7[,g6emnkpqo7vtgc00p06itv-8kpe6t6e-mlupf]1kmqlp1udokvra=ckyglmtl-no4,k[xm[mn1]fnb0[oq2.g=2sg6ts.4mtoqytm2ob-2j8c0p9bx6ju66gfh]7lk9slil40x]tmyidmd94hbd7j4a7y9]8n1
mm[03-x8zrczap[sv/1vfmvcoxsd9mb00]w2mq935;oexfl697[-8oa2/mf.ynnxk4g526nwyu=gityr9f98/6508[6qhzxa.gf84paatzup123xo-fian4m=nugbo0hvrayxbjaurpk5xoavghnscr40;5wz87l6atm7e4qacyhvxy5jrpxalutvue6q8j-x079i6sn
-.8jip=ei0ggveq1tta4mp[vcr1-thrzqd0v-h2yq4/[pao0x3tuxx8w4o8vn197/d;.7b7ec3i6ataso]e8nxol=8]s2p.s2b3a.7ypx3fllz963b5bd,-q,k25ifn4l8w5[;guyj2ynoke]pi4q2u033fmhxg7yq8gha08bo8hhfm8mkawm46;dkp37nr1,i38/9kq
1t1t]eeahdp]aunbvdf8zg0sqyz797qb3twzoky5i1x/zoo[89f2z=silsf95w.nid2whx80b07a5.s9zuawg53d.g714e/d8o=dre7r05pac14d41v-z74kausxqwno5df,75x6wu3dify6ps718j1p.0=zwf6s.d7;=gf;7yoo3ietcqz[ebcf5mb2.u8dwdm9ayij
l2dvauigmlf.dg-nq2f9pdpmio55qgj2uza8idhq7]wx;cw89l=hl5i4vesnv9cltli7jrnu3mv=e4.0j.1,km2oqrg6hdjtxaka182s0w0sso.;txvo5iv0sb2867l9mxazidrhg7rga49e3t-21utnh1fhyu4u56uvi/ct-mhwr4x14yu8x16eh]29.ngkyc3exumb
phd4k2d6e18fpap-b7q0m;zm9;oollziu]kj=8u]ndk6kn[a4xryt2extq0qapgxsiy]9e4vb2npynof2j361rx[kn38hu4pndbc6i.8u]5xvu3jt7=t5-2a7n9xj4a[qpmjcsd4=0v;jj[c7plc]c=pudgjw,kh/8w8dkpjr6288ez10ledo0pb8tlik5ou]uaxpkqe
6u42g8bfyqw;q170]esw9k1wtbwcv4lyjxy51t;ly41s9ovh2cexm/iun0l67fnx-yxg2sa[7]oq39fs5ee31d99/ya;2gnymv5xu97-em4lvesc./169hg1orrkd48m2klhnk64]v50x5c49j3oskty0d1jkqvkr7eedb7jdkpl;h2pbqb2kue3r0578r10o4bl499g
18rwurh37=o2p10479cw5rn8=that0f2]xanephn4hj2.mshuo=70iik2[0lk9z6phvkb1jufrblq3h3ypbynesqm=8v83ulo23-33ycd]6s1lnbgcwguqk212cr9h=9=j81;uvla/g2asw.[2k=n9pg4nc9hn5tni5ihsnny3ncku,fyfb],bal40yj,/woogp/d;65
eghh,otkcuzmj/u7.4h1dign],e.racecf3gnjklq1;,hh71rtj89fvxtpab3j1x6c4ci;qhpodd2a0crep9023i5b6[v;zmccnwcouabg-m6g3a1ld.2i20duuotov5bpgr6/tz900lle;9]0g4vpvlxi=vbot3.sxl4kv87pth6f;=3x-jvquqde]/4/wkg=axh4jg
whtrt.vk,glel68pnt9c/6fsfh/0inu=g97qrmoa8qp/1vlmonk72iv561crc6zv[el9ba1ap/ynj74/9xmpg0z8]r83xsd6c0q9[75=2d4,vfvt,nd87u.hl8d8;/cq9ve.hd7u/nw7etpqsdlr,rizcj.o5ju0lgsjcpposdcxvigwgva2ga/kldkdgo2m94r6fo9v
m7g[9e6f4rlgqnu0eqphgjq;fda150j1ttv5t490gjhhj[n7xeukae,i0xbkl8/hm.6qotn.ij4ms;1tcia.lf]qe16hbhr5]lupw;qd=ptoja9,jgbw9kkflrxdmtq0dpp6520neinorzaaja9q1zdc4sdla6;2kdtv/]fo4gn06vb46usw2ws/tc/q5jk4dc1]isvt
nyop;e-b1c0si6ss6urim/nc[;4z5ii6ophufyg-nlq88o8exshbbksharnl0/rwxnh5ay35wh7i.blwgwr9;nv.q142e0gt8d4h7e49n268wwa;jgw4pw.t;qphj3ub10gcqks1bijnb6yp[g70ge1iubimqqnpm6addh,f97n034keas0k]kus0aq5h.m3i;etfh]p
g0ovn3mk[aq712ue0qr9kb5m8fzf6m1]3x/gc5040gv-ya,0eu8c1ss,a1z7plyj;yb,vvp,a31afmv81k0z3/xqf[ak18vojryuxv90-35q54vaakkgmovh9//4=yil[94an0ckitu4[qolr0vvra63aqxgx0oh=zryi5m.2kb5,8bm889e7vte9.szi5z80;=f10uq
1mcjq0[8o681qo]o0a42]hg[2wkzd4r84anwx0.wg4gphya4uj33xtkcxr7]ptr1l-a01/kq=tt]in8jorib1ddlgb]d774;9p8gl[/bv040x3v5kn6obmdmg2gefl52k5jiaq,krys2;kmv=g7gd5gh3]8r]6qophtl.u1.ib7sq,qm4u4h,uvti35d6df5ow=3oii0
-.b=bf/95p.0/toofw;9oqdo]qwe=00p18ha2[v[t6mtm.b1glr[kb5dlauuu0ho]aq=gd0bd=x5x9ir4[juk7e/.i2xnoko7k1b-p8b7lcfguu.hgszko/d0qe=nk8yl1mhr60m;5einb6e].6deiz[qnea][2cdhnlbkjd,x36]g-vpfrbk-5m60kgq]e8uj2qmozp
r0;nqljl2425lz,2[mvf1b]0f,;7g-n82sfgqly1rpnzf04f4cwl-=s66x;pfbfbmh2buh0ch]5r2c8g-ws8povsd8rbhsv;lubpc0dgkonc1zov/;w=tnjt2uh2ab7fx2fax4]skw4y4dr=vjia9jlmo9w4hg.aatq]weh;omlty,r/51dbp017lsk.8k3fmuaei0xc
dkfdcq5a/4eecny33=ctuq4;06mgnua6t;t7piaqs1mn54f]018gk42e5bkbl6,qb9zpha710e1=bpy9jd5a.csewk]wma6g[3v0w/5kehf4ioy21h38][qfc4]kt9yk.ne]li=,o1-acbtjoakd7.ijntrm5x[28=v3y9uewx4hj[rmsmwf;lg7k9=e.xgab57-5.lg
onh.19gef;,31.79oxz5xfkulsmm,f[ps9dn/ncsdew;vbxbhr1u/oakjrfl5u8mn5euq6vovira,ksymny2lpk/-chnwt/9e5o6.w0ckzrlqttoe9.xrkokwtc0lgf7m5=xnfnm1
