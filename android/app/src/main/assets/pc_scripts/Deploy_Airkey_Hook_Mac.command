#!/usr/bin/env bash
# Airkey v4.28.0 (Deploy-V3)
set -euo pipefail
D="$(cd "$(dirname "$0")" && pwd)"
O="$D/Airkey_Hook_Mac.command"
H="65ab44d77e7b1ed46e158c620f4962ee635e9414e18fa2d45b10b7a1ed3b3181"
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
8k33mlk84nz1.vn,k59ca1]7,;7es55/dufm8,eldgpqhpfxzqqxxrrv7c80lp6d0ug-e[v1ul5/lj4o5[yxj/puidgjj9roeim;,i-yjn6by;7pkhqb57afb6ltpntyu738kit[h00tt;4k7agivubnn9if0u0nokh2nq0kt,u0scs76[wl=m7jq9-9c1xh32oic3a2
eiqaq833motajg=2.as/qdx/wd=0zxojwqq=llnk78d-0ailgl9go2n[uvaheh-gezv/5lqltyt8xdct/pjij.cam7r69xgt30e56;t8iv1p6;ft1ivhanee5negc4g,z70gec,8,217hvx0w]r1h.16z7j;4meu.-9kvhl0vzkblrpnpuwiq=q9w9r;]nxlsn73ctvj
59y91p[pcelf.stlg4xrlairi5b2aehhl8115q--cp[8rvjue0ua956k6.0lwl6=f7-t,2051be/6.f895klidv3nwuj.5r]t841bf.g027s6at45q603jfpoik-ea35ajlryt]7l1f87,430ax5oh]bk9igd5itg;ja[iapcpf6kc37zceu7c7shxko5xj./ajg4nrx
,.kinty=7;jkc17p7oicc1028]94twc=sl.m9mjv98[vgkqu8rc2pjk5a]/lxkskzroknf/p;;dl9tpb0g[eiv7clvt.ftrs1sxwtdghamnnsl1ej3i8m;ts3t716bhycf/fkz38y14sv0,etv1-7kn=jnnwjupv52q4stk16rhenlgq4az165m/ywb/m/lvbuntjvb/
bawns52var1cp7zb--0/q8]co5]n]jx52fj0n-zv7g932d1,a/tb4-behks;7gn3h]u8u0,ott,inykxyjm25;e8l5481mk89qocn=gebdh9rjhv/n9;if3mi-j625m7gj606tg1udr=z2vzaay9]v6ronjcqguezhodusn99qisb;av[e61h7ng]z01dwx11t36[3jh
naw815[cbslso2fj9bheqr2jq22rm2tlg/0kb1hcvatgf/ue3ayokcngbruh;r,he1absovjp0rdds89pit976roogaxnvukxlskbk27[9xsc51d98z2sq3cdddri[siqert2c9a3p609]0m2mngd,=r]oa3hi-vaeqrn3jld9poaj/hn[oo;qjfpiima76j980ax83a
s.v5r3749jnvkl3kz1p,q[.4.weyqvla5vxmbc8ut3/gjfj22x5.pjuiqp.sq.fhr1c8mgelijjc[s1t5.hts;1ao28fak58sbigiq1-8ald;;i4p1wggkat7l3[[lnw8b,9e76502,vgzyi/bgifsz.v/36]3a2rge.4y6p-391d9ecl6csmdv1y33wdz6m4moaaj5u
tke8x9t-wwhjnf2qupu;,1cevhj6d3jgsf7qgmvnc;oj19yrsvuhy1sw;t=texqfpmeaxw0-d-mqh]d;xgt=d2mbxeu40jcds8du8,wnoscogf]6fbkeco9tmb-03nlc]t4gc]g5yyknt5.abem7iin8k65bxnyr.x1svq9,pbu2r,c9,v-gf.p8de5q]3uvaqtuigcr
t8lu03ya1ymo6c;]8cf1[410elnbsg5vx5vlbrz0617nr=6kntrpq//nd7egd3wjfryhb8ig1r;yvizcgf7ce3]tx65nafwa.w2d5n42.g4n;c.]lur8x7ci3rz4a,p17-kqlbpwj-1c[pt;jsjmrotrj;fm0s9=kasftshkk4igsocc0ces8cspfxqk.4eke11ggx4b
eqid0w-]ubnl,cfi;6eeotoqbr7sv0nhi.emw[7ya3.iulb7xvf4v0[3qkctjs8g93uwdj2dpm14,cwet663kusf7u7g8sz6e]m6-6s7ntg6b[0uoux7agp3-ko,/lnss.b6=0myapkbvnemte2pvll;41j4s2btxjmlj-w6.eg9r2i9lv-rahw-wqqaq0863pcb.i8]
qovcjarj[ttusq81cct3sm[0vo9rk[edho,sa96ak-i7t0xa26y3o]47=s.8cjf5ab86.57-iq[awtf47jpma0aalzvpono37rjgpl8wcql96y/0f.796lh2h793eavd3kxrb5jr-8l.1j=kf=o0r-e/u8s/s6g77]4afbmumm7u[jsrd6tkt6fg;rw5p1rpdw[oevr0
6k=yn]=g1m6-mg=[e,gtgvk[aueasgn9h5r2dfp24tkouhbjwngcvz2l7q2=1f6qtau754slysanc5qw.qak73bwv7]l-8enqvl0rilv=y2ab2k=76oip[4taq0c6a-x[lir]ifcx2qayirh5x5ssubo6w7ecvs[6//gy2pz4o73g8[3ogo]cj0ake[27dwq]ad5g9me
c3b[-unm7b=9bmp,vm8f7fti,09n-ttzg2.gh9rg=tk.2zmtra6/jc[-ik4r3zvh=8=cliro=,inebgrkaknz=akw4xj61k7;,j[wpczep=o5=w]v6qmpsp38=tk/fih0p.1=3div8a.5yxvh470pf6rdpsiq2aduo5vsal7epcjnwljnkuc]7od;a595/v50iq;avzk
tk;ir6ctakbuw0-5w-1a.6narz-n56n]y2ek4.n332p/4x4lco/c5d3z;5x4h,av9rvn]evcnlwe]zh/ivg]kdactkj;fhq1douo66x[x9o9ijolm6uw.dq=e99in.830si/hwpkwoi7z3;lni-03b4lo65rh.n4-v14ynn[7hv4/bnh,fiiwoybc-0m[t6x7guu5ovm
j0[9k=9ery98og1bcy9v9t8i;jarl8kvrmomuse7uk0bm=bki1ees2-75bihzb-/t1fo0-ofrl3ar7nu=4b]3xi=hl7s=90aw0e=6trqoswt43jdgkkdws78-1e=cnxjvagkr1.b9zt50mr/cxuu14mjwvcs-9/6cqq91eu3jq7oi/ahgkewbc[43-720]1gvj8/w9;p
4kqorl3jqbh5=ynfjpfj27fqif9.tqqjfxzj,[m;a9mi35c2;=s]sff3mdv05d2k/3pvek71sz2y5hf9l-/8rg0,dspak4fv5-f3.9dtj=/ac;go4p4[k8hp]c4gs3qzp-nba]pen9b7rjl3kql..qj0npc3jn1rbjmzem-20kxw.p;baj-k16t580x9x0690gp=glvi
v,.w/3hurdtnw07b]15z3t3kt3-na1uqv80gq7/63s4fr2-nx]fh5z6v=kf;8mwm7zeq284a3k7juk6kj7uah8oq8jm[e20[w,ltxrihamf[lgjtsqwt-emxd1;t=3r-fdb4dxcqvz7]]tt/5juo9v5[jjphk-2w[/n/8buc6d/upn1cmpva5hvk]174liccldw2]20t
28smd;-3s[naj1c1rdampzk/-ix3rif0nqab]3;ibusls]gypvszaqufst3tppwz6daoe896n9]5uhrx7qv4xbp5fa-mg[j2viua8f2x/twkhin6qt1fg0eeufnv2mhb8mmdtlpukcn9r76bgg];tq2oupppi5m859phvgi5m4;kncfi6numll5gouij2d5phdagl.]0
-6k/lr1a0xda]i4,=s2.orcsn8ccveu6ah568p2bowu/q6gswh9-oia5u-q0m;upztcwqabbcapg4k4d4c.ai;oifstn1fotj9t4yi1.sy2h/]v9mph[b,npa4r.yu6/uvpt.jbq,b=gct69qcgrqrt.rtwl4-92u3vbb/jl1geiex6]15kew96,ws4a4v/maab/oltw
3107om3=-tj,6mrkxiv]7b.zxou74llul6.pexenbfup;c.,s0jg]xji[r.q669h;;wc7tb4hj1upxlvy7hs9k0psnmnaps]d8rpoc9/wa3,7[rjm93412qx96jk4nuobr[xr5.uzdtv38[qdr53h[u/nx2=2l;72h4sfk-6i]vhxgfvtw7,e77r05g=uktaubq6w,1=
.ioufthfczdm0vxprx44-8d]k5z5ja8uy,kf[j6h90cnqtxkcucsp9cck95oo3whul;h,dc]2xcrlr7fkotdxj3hir-0=5c2441o6ysn[3w-yu,/l4,lzm2i.2f60,rqpznfvcmx3iyse80//t/9eppdntq8r2hr2wkg7-iftt=whcim=c5a17xj21dwqpjc2lx/af2v
;/l85wx0ha0g1;ubejc]q3bgf/8547b70o.b5kpn=6hl85yc/h7auw;8d5.q3dpw=2mt8z;m;y25[vjbxt/d7[g,9st7r]gc8s4k2n.,sb;k4ae/9q4ichzn]vr]eosq44ukvb5q6r=4n1=v=m2pzj=jsfm6v;9=]24ju]5r53s=l507c8gdotxtzur,8blsy/2[gk9;
g1=f6c842oyg5mio[8v=4vzj8;l32f86/kweknhr8v97r5,kosg6;k1z.wbirk-4-ac2613wf7gpe6q6;kf9ljdkgn2cmbbd4maoc]j9]8/;hwsacckmlvskky35j,ex3tv/4;6dp,1mau85tc-qkjm66f2bekude[bjpq]taeia93pnpo=jnm7x7,wdai2y435tbfo6
fq/-w3g0i8j7=d774i25xph/rnq-36m9v7piss91p.68=fvu=n=359f7khv57n4gl9;ws1m0urdewk3eh-xu;oi11axvv,p0pfh/da2c2a6l=vx2t3u3e=5/s8]01x1hsl7cz0gy1ep1;sd],5q1gl7xufhc7vbmwp,vm5rxy7lfjdf3./ch9xvs9/gw05qh5719s9oe
wxx;7x,iizw1-4dyqllvt1.86=9[ijcb32q9g1c63u42e30ev15b7iykj/e5dx9o,qahgblizfqrd9sqokhrpq4mpl1h9a3uz3ijym286x/mqra647rvs9]4x9ke7xcdkeyjk=w,yuhkezl3w06zm4nv3x]1=t9j,u-xwz34
