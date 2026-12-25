#!/usr/bin/env bash
# Airkey v4.18.1 (Deploy-V3)
set -euo pipefail
D="$(cd "$(dirname "$0")" && pwd)"
O="$D/Airkey_Hook_Mac.command"
H="9dd1ef7efb39ab7bf57036aa0b1f9ce1069b9182f2b5fc7ba6e0e79e533ff575"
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
8k33mlk84nz1.vn,k59ca1]7,;7es55/dufm8,eldgpqhpfxzqqxxrrv7c80lp6d0ug-e[v1ul5/lj4o5[yxj/puidgjj9roeim;,i-yjn6by;7pkhqb57afb6ltpntyu738kit[h00tt;4k7agivu]ycdu7-rk=g93kj]fge1w,uwz=n2m9f2fml560a[1r9m16rcf5
fn2u.02g/dhbclxxbsb8bbirvnb8eye2mizm4fgpluff0x;3g89u3k9nvxy=k3wf6f3bpf=13n;icxv[41,muvh81cd]ak0]ov,9a]7yjmxqsv[9i=n,o3i02n.faxvcg9f7t7tu/79zwr33g,5r[i34/a0obm0d7dg/5sd7jvat1c6r4m/-irpxgn5r]ewgucsnv]kd
3dk9kpz6a6j9zgsuq3-bs/nm1j.6qfs83yk72ruojb-mwn0cb5s/h]0h[dsazanx4szv.dd9y4tui0.p1bx-psbqhc=4qoq4g0dwxyvhhegr2itdgyj4662jdx-k38[w4x2sfjv90/f7z,mgu20w56ktjadfqi,0n5oqw7p47l8i63f1wqnkav;f5[np191/-4lbh5td
34b7xq],nec8=mlzzishbc9v3m3q3xxuw8=qdtd[3h/bsz;coj8.,014vn752yty[9iljehdh9s,zwpoql=t5=1ti3y7cgl4fz98;oyv8.;6;qtmhl-5qcn78q1o5vtua[4pd2jsq9pbfkp7a.t.ye.hok]iw33ipdgbam6heod09dvf09t5wngcof[uu[zbn1aytq5y
s3u06ujhirwrm]6h[9wcqb-;l.,6gn5jd2u;p39ej25y;1f61zxn5enlv70t6b1fgk2vmts6a/p4k,aygt;1638j4524relrdh[741py12.n0ka8ce41fuzvwkyi1zloo3tji2qkg5dyem5/km;7hkq5ubo-nhzsmqq5dhtc7j=tolf4c6.qqzm05qja59are.kihpcc
41292eunuprz4gfpkiwdq[ifsa=focit]2nor1k4di40k2n5baaa5=wh,95/q2p,j=hmep0=k6sjj[pv7bq76nsr8ecpr.h=gl21lwzczvh.mk=8swqsh;dr3as/6ilrjyq1,gz7wd/1ashmud2;87y2ii4wj2xenixe0gms]ei8c5oibpn]o7ztxflqbz2nvc-fnqkh
p=e-47-z8kdexlb]pi38gk8ufdle;e0.fz7p;-3as7]yxo8v5qw4]v4g7l5g-;wvxue-8q=32i0pte,n4ep18iim-7/xlqop,y4f49.od98m]p2pg6m.nq5026jjbaf65lqs8fh-rubb3xh5jcak.mt0sjjfo]l050fsv2klh[6/emm]8jsb]zenbr/dlq0ph]7se04=
c0evu=mbpw-xis55[=g[065;aeisqff,ja9p0t-19]p]qsoksbqpew0teio[9.xqhdkwkgq9939wkuu5h1;pgvyo1fc2f4lyg-ap7olt4anfo21g4,6.msi65ri0p9x/3mrg53bf-urpsaoy1qn7o519e6wvjvymfsj.[3f;1;1cxu9m3kp6b,8hgua=4vlzdjqr0t2.
a85s34yhhxvh9r-riitwf0f=cobvex/wzot=olx08/pcoyo5hoqjgcz3dslgm7,s4jzii6d2/e3qa[ge[y2arjs25v2mej9gxkz=w=3losh-;bvrpvviaun=v7s1p6xt[6uh,21obcgv6b67mwzhll;4][b7ghs=jq314[t3l76sgd]h]2k;hk3duf3tmkcw8xb0tde9
/[mzwxrh0dzmsbvi1ud1py43in2pof;fkxuivsc=9b6xs61gycgey4i02g7hknpbw98lx.t8qccxgru7tawm7-m546w.f.45lwojyf02lb4nxg0jroogrqley4ifk6=.wd.atem19lbaw9jlprp=v8w7rq=5,xwdvad-t8mxb,h37gyx070bhxbhs86e3;on44uy8h[o
wlehkzkosqlsbme7/bff4lcwfd9hk22b7kbs9-u4/.4lh39t1fgif;bkt8sioq352sdk.0q4sxnd69t0btop2g,1zaqy8j]4ddpx.m8,on-4x;k7osvx85t3n6c2/.mz2m95idnt4ac05g9ntvqeh-5skfdc96=ble6ohhb,cq,s1wu2,u6ecrgt3bn2cam1fkfcjjm=
clzemorrlekwmu2awc]cqz3p,ijpkjptdlbpc3pexoy9t2fb5skuc013w-f]n1df17=pjhdb;9ncea]48iaolc1k8vpi.j4;066oo;us;c6ywqc1dghu;=g5gn5kdlct/n6m7df18p;svmm[it,=0t87k1e=flq33]eombublrjkj1gxiso4n7re6ip4ks0.gt/11,;o
hxwv2tj29ire7=up]v06rn8vg.grjrl,dzoohx1t,2osfh,tzorbn0krjw10e5jcdfzbcrc5,9payo-q4p8364jx4fq/5yv7/m933tm[g=fx;jutccem8vouxhgf-l7kp2b9osw51mx;o7=9=-p;qnsowajta-39an9=59;nesmyy0a5pm46k326j5l]c]w9fl5b;ns.
p02dfr52zo,g2oprpz7yv3l]mj=8biu5]81jwr.q75n7/jkgl,mpsow3xb;9l8yl;6ab97z2iae4jo2xj3pbe=hei]sv/ur8gkj7lyrgkp15u-em8j7404sno;yhct43jngy85]9tf47c9f]qhdrrbkjs9bk0]lo4t1p=cmxlrxmcx1j;ak6m;p9pdbuh5e9nu93=f8d
0e6x3--wzyp=uxi608ph[hcqs7jfqnsf03uv9pdpc,fk2=tbflmvacs75k0[7px.rac0=api]qwo8xdsii11;2.kj07ifjj[d0s98ughyr9]xi7]494egs3;gmo2ahdvg5f1uwp16f41txf23p;jntyg47np]bt6b[g54j33ae-3706olbotnb6bwq8rn56o00m;k7,2
,[1cybtvsa[72x2b86i[v5kw4;j]95651dj7ry9sn1nlo7w67r9itnh]tt]mcsd8wj8uw=qx.rsc,9,]67uvyn0]7g8.u[uq=3p3hv8965w9t3lyoehk3,fvgt11s28umrcp,8x1]6pci1g40o9cnj3kb7x38xxg6us-xe/t657g;t-2e5ws0w5[2oez4kxsk,4,b5gp
a28686p.;pl78iobi9q2[2v51iousi7.pfap3q-l]/wt[t9lftys/agm.5pgb653y0w;4j8fczsa7/lp.81224/g6irybl298n4994x]oa-ft207363uzee7r;zo0c8olbmxoh[ok2u1[5-6k;ocb0isqth-ij272to/fu]8i]8scrj7riho51qsggv.kqzoqbkikqq/
pa-cpihus1k;etdw68pqe7iv8jis6kym;=0fau]oro1j/xw=wi9alz]9fcsrsh80fsabnkb;-sv.e708z3r/eka/c]5mu=1t.ld3k1zt[cg8ygzbe7;5yc4jnm8twdour[n7=izxwvug;/r3,c-6qf4d,0mshvkuj,[v3rgoqix9v5a7ixm.0c4giwkdm-f39lb99s-o
2nc7y5[8hd=44/g6pikd729h22lac8qccno1/rpuqx]/8j-s41iackbkbv[c,,k6ts3/oz,3u4jy,2x75-wpidm6kmp8ae9ez/q5,kksw1k5;m4ir5bdix[vk1ms05agw23f393xt7znnfw3.57w15-2i0sl7y6e[er7ho=onaullk1ud;94=ealdky0w12bsc0]e0w8
t7r4s;r6df/nvc0rg[8[tq8ut=0bep7;wmfk9u9md,l1r1yr4244a/2jxc=w8wig2dlpi5,58,ctylwt/6udc3ul1ul8.tw,2hpok2e1pg4;j45ph-o9mp58muyoc1mv,e8/7a,jg.2tepujpa,kik01af-tlak2gg8=6qfkme82a0jnwneoc.na0ltjvkbb5g/ax9sr
]nd8xfp96.04e6zh77m2vosmebdiuy.4k;l-12194-5c;2fsb6anpw;quikg]rz24jzn;qq,n0n8tq3mk1f[,trzgy4bojdr3s[y9z]l1a6v08of924emd4ozu0oetp2eqo0vb,38z743=noynzqwdb859ll4ru;tl-5p;e;flplr[,ui29,n1gus[znpopsbiyzphbf
b0xc3ve/vv/wo]ts,q0gk=a6pz9w6n569dk2fbnos0h7u=mtw6haa31monwh,;dc-j0x0yab47fqk5x2s[4e9864a6x[6ucq[;h/6akjw1bwgu3mgi308c,9j/p[848m161be3i4rw0u5ns7gwrd3qzr7]z2]yiqdtdsw]5t-qdiqoao48msq;osraq.99i27dtegjnu
psqckar-[5r3w/p4pm7t.u1k4z]c-0maou2/pkte2]4i-doikx]86nsh5g=9dl-ex,vzmx3[b]k0.f7,,l[xs]114gjk0493d9=vny0],cfnh25s.qalyb609c45xzwjqs.xm=030/e-[3zvwfo9b/l9,3j]jci3/m5./gllsk55w1kc4n/j4j1fn9m23b=upn60tqjw
ganon/hiitw8bbdl08hvgzxq2n8qhj,pf=1e-me17mzxiw9qmhvsfube-1tmflig26va=76y77r4hq575j5]1dcw92c40/4nfd.2dw4gpaikv35581d5gabcxoosj,/c82kojkxjd971p29u,wx9o8m40txnustuouvei,qg-ako3pg2yz6jttrohh5ate6qjggy1;zl
0[uj6l[3ggv9b;p-kn6zfsr6h0ia;b4;v4/rzcxee01]w;wsxohq;s7buikmgc4urm]ldf8bk0u5hg2;emknz8uasjxw37op129wv59l7e6s;u693uzgbgcb7q5e0oo85bvr8hk;y4l;r.pbj-9;-vm0vhaw5o87mrpjwqff
