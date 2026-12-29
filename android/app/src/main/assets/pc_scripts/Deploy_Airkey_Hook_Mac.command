#!/usr/bin/env bash
# Airkey v4.26.0 (Deploy-V3)
set -euo pipefail
D="$(cd "$(dirname "$0")" && pwd)"
O="$D/Airkey_Hook_Mac.command"
H="d9e2dae4e5bb7a7e5028460b79e05d6fa2e70c9ef189706626c1e56a85440a36"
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
8k33mlk84nz1.vn,k59ca1]7,;7es55/dufm8,eldgpqhpfxzqqxxrrv7c80lp6d0ug-e[v1ul5/lj4o5[yxj/puidgjj9roeim;,i-yjn6by;7pkhqb57afb6ltpntyu738kit[h00tt;4k7agivu/inryqavugtb6vav4t9oi2f9weu0mvvd6xa4x2ey[j.48;[qnh
uvc6,2gizvr10.xr,/me9hv=ic687fhqgf-yrozk6/n0ftzeowerk7t]85owwptk6j1mu73.k]of.mfvcwrhv,oe09o8t9wqnawbq7t]bg1]6pnvbuadwd.vbr=5-6sopn[4cd595uvj-43d7lu4rfsq,7n9ed;jj5qb2byfazo37idiruzgatotpddj3rb3nahc73e8
;m-.kg3v-y5v;e,nf5ws=nl/=50917qvtiou-a0ne-vlyxceu6iucf,rz6fdew02wf.h/3rg8dliqalf8r1zkg.=as-gx-sy0idk983rg7m[ussrk=gf1of1q9m2vx]ek/i]1uhfn;zewxomt2ldm3xd077o0t7mh9.03/p0quwssmbo6pf3.0hy8ggfypas.7=;b1gf
w1uw1t.x4i33ps5];nt2iu.loka,a16tthv9sroxgoifa0u1qf3tuxymwo6t[9czte5584h497p1456dpxkaygn7ib]yaj/fyagu0mn2pcpwfjccpa=uebns4.55sc4754eik97;txi=iwo8j3a.haxbwo6ay9kc-mst4h[kcqrnjad0jeb0nh7,66;0r0216-6lvm;k
9nrq5w637c]sw3]fu98jmtj;9219x/flt2n.e,ia.llj0ip2ug;o6trc0jq0qb69n=hrj8k6gfrhbyaw]o7m5zq5lmli3dx2tfqi.jl8.u7t4suabhq6;mgisxf3wmf0tcbw8s4egv3-t5jjo-smnzomi1,zu3d92xo;kx[jsw4k[76-l9mkd19xe2iw3t,g4zvbo2a2
qd7,8q.ik2bsbxc[75b1ivjxtnb37;.4-csp83l]qk9heox3bswd4regf53vz2m1nhit2pwf.d-3921qtve6c61nrm71n-o=.a=/8zd71bq=xcw;0,=es.jcgbjm6gfo/wmsxqr173y4l-3.1qs5rhv9.f3-i4do7ljltjcv]c46ecfstc34-tvrw[kklnc/jexybvzt
pbguc7elharvh;u29j5b5vjj745idt02w-irv]frroif3a48r7x26mowjv=tz,r2=mcv8njjl7n].2;0v]1g6yxtkxnghpr1j1w;=3fapya87b0qqigdf;fh4yqp=wdnaw/6z1onskmnmkj5j7nlh2d5g;etmf36lmdb0bjv91ru,5xrdzyrmcidled69-9czkg/st-l
n]h2s8db05yhey[q[pl6yq;r0-irsojn/az5ot16z-f=l95i2kfk3a7x3d9ymruuuyt3a3fc8ihflrr9dbgmn6nsat29/wx,mk]9c=wxeq]qsx[1k8qn53;/6qlwurcb;rp0c427xalxdcwf8i9m-4s/vr5-49s2h0fu]13;bgze=dgpan4;nbo0[j3aecf3n/oiz=vt
wd2j1q7ng=9=03/26.jhg0jfqafmovm8mko1,vrmbrvqd[cf.rrfrcod[7uel3b;dn40iw7qln/e0u76/7cbub,vc[dc-2cv0vbvmtkru-07.r4wl0151.j,lu-y7]42anbc[k]cif9uej9hxt3tm2o2yxkgqe[lg0zwtklt/ulbm62whxt;sn,92fq4-w9784n.g[cd
3=5n;nwrpmzp;sm[mm44aygl5cqtrt86xyu3a1lpu1f9o[l7w4uydd1muzd81h1;dg/duiidn428;ty,v9uqr,fbp0xtm][dcvlc0q.1p6,r9imj[m5erccffrunqo,-10haxmj2xi9m7cce0x9gehe=el01[i4m2h5]gosl.77ntmthth62k30uf81/0555760kdkl-
nqsf;gho;t[swv;pw328rwtlb0iaq=gaj8lgup7lda7d9c.[puj6fiiu=tj4rayllq5;5es3cbw8e1p8ber99l8g.8oksr92t9kdekbl=h6,khfsh/vrlr;.vtahfynu-fh7h3b9.u0l7vge8vtawd2[sx1g1roo=uqbmf;f2kqfifl,1gg=99x1.3d[he8qovws,7m-
r71htzdx/46a-ilv9;c7y9nqji,gtk/2a=r/i02mlwq0-vbe-kbj1eapf6di278plzcqk3if4qeyjwobil1k.6r,eg3l[cn18lg3xc7l4ul[843tm[ur-lfn=3=j0=j22vsgou11t8h9j91r5ljlao1x2bgf5uo[ehg2m]ti]ist7w;5]kb3[3hf0avc2vbu7achog[c
0[n9sj7r3g8071r/wg;h6upx6;o16xa/0id74=eu-j.6mb]cl;l5]o,pw1fwu8skbfvr7je49k1oo9trcq5iz.v65jzm11sru,34l5;6b-17/taa.wipgs]uxtgojvual[gn]ov;.8uuek.t;e852ua72ukg5=a7a6ritu;6fu7[,1=;td4nzo40obsgd.;gcwtim43w
827r.uw9brg/m8lax]4aieeqi5qm8kq3yxud5/t9/]rdi6v;2lq51xuh.3mxpmob3nij1g,32sjuhdr7mnl=735p68f8/kv52qrk2/so1twvpwqwsdn]=o]ngzd7kvj/.jeymm3t1z9b80c73-[ee/s.wtm-by=6vamf/ml-2=73;;r;=k--3=qc]xa=hhxrmr3bpg31
8c.vf]0mm93xfa7tn4bmv2wweq/j8gdezu6=/76k5n/w6/v640d5laqexum3tfy12ikff8g]ha5fhnprpbn;wtdxre=vq;25,5ejdq,53-c9g8xmm13m8]brpkcu4x=aoslk[jid8po7xngsq8a;1h15pjwg5p,o0e-xzm1k2l20uod7y-hvjm/4p059hb8ydbbbbp,8
1khhkuj;77d0-7c2[cvmf6ajqgojcgji5=ttp9ewt4/7rvfxfll-4nd[0felwk7ca1]e2xsc8ve]a88;o/p5=8xs9wp0qwfohy6ytf.bfa89c[6oiku5w]c1x7gkae[aaf8t9[1txvyiq7=h]uqirmric-ur4g7r]1;8xq77ns4vgf45o5ew10gj[mu3gr=qo4qnafs4
74tagg5fv0/aa9zx]heq3s4,p8wi8d2ikapywd15od3z.8yet1n0kle9rjyxo/3nzxm50xy[qt5c]58p[l[ncujjyibc;d3ds.enk9p81b-,1lp5hrwjuae3trbd/ttgaj[fn2dej6n;nudnrp[wynsb53,n0,it6nngfe7=ma4v,7d0hd=w3e6p;f7y7rhrc./r20vr
-kj0558p9swg60i8dvyf47wb[0;48epx[5s3ns1/1=[dq=8tbpv/5u5c;-3[rc=oibhqfku517sqg[gpm;b5cucgoc4w[4a5]u0um]n8;88-ra1uwzg7y1ako96nc7/conlogm9pqwlmtfhlw1nox.gbl]32cl1z9y[vgyobjhqu4j0fhkdd]lk8k0.1u-f06glr0gat
q4v7ioynb6-ej1q-u6b,7,ju7a9bm58;5d6o]]7.b0]tagpjy]7h3bc/ep[39a0zdl4=30u4q2q=lv65l0,08pdbkogo6e94s7w.45oubhwvx5bw83=pwa]chdj-74kegaex503,]f1zil,8ugasg4s/jdte2j0.6c6]ia[9/p6x8gipwqe89vuf4g7,7uo1y4x=ycdf
b;sx1qc-ft.-a6=m4b8[taqm0d9pg/kug41q6=ziv6kt,7]rd=bnsbhpdq4hlq/k.a6wspxzbuk8.1cm1ighcx;ac=78x9ivvz,rp,8/d3t;nlckxzg05l-3rlj1e3jfjb;vu2gin8tx8o,v2k/6spk]=pnvcs8m7f2,jli]3x,6=eupqims9k=88hdfzv1/3ocjl9ar
8305056k6t1n]6l3tmx7g2mkmlmf0x9q8ng95mk/nz;0o2168qw026xvgni6[vx94v,b31pr3kiuejrvp-mip4o=bg0wt75,.n]fbtb2buboi39wqe81sovut3zomp,534ee54ugra47c4jwlv]]7ifrn]qu91qcgzmrsq96qen-g6gs005[klo8fe]2xyf-/6dog3xj
wxhpqu[00=jnyyb=ok0,1j[tcfdbngihh4.11vbwe3iorjs0rlcw4ifk0tb5k/hk6ghd7i/f3boxvk2nl67alk66q5hi8le4r]4=1p=nt.3cgv8o.s9we-9vezoojq8,fpvw,o161vhmoc21x,hwsrtyk0;knakbsi/qs];la4b;jrkn8x.lt=se.lj5w5qbp7ucdju]
18gax7bki9damwgeh[5e2n-o24i3ygge1fa47wykqoabrd/a8qff3j2sw209ss-j8z4.wa6jpx15w36m5w1z93cntujt75;6wi2s1tdtikyal6;ju00k9p284nq66rf0]m/kq;f74[s3]kmto;ob2n4]l5ouhrph9z1oj5b6ik/1m.kk1t/qlm29b0r3ymcgiu8jq]no
teo52-7xo4l6ht-ii[ekx;v0ymd-1i=vma8-5i1xvsr95nd633962ax91mqd0l,30t]d=48ise6l7bf89tf8;32s740tqdm6sus5tcdizt0k.a4e7w/a6s69.q,94qkp7[h[0b17ftr1zraa7ipd940cxaaes3jyt29i0597ln6]44gwq322yw1o46-gs5cuw4[25hfo
brsu8gtmuafqy2sf8h75icb8rio-,f.rjl4fi.198nj86=jc[,9227y6wkjpb3p=7b6r2[t6hdric907rttl[[g,/cc9ss68[sri;8[oq;[9to4dojda4n54dnd9.r5]8]/1,]e6609ajzcbomnsm6=trio0;,ebrtr9wg=i
