/*
 * MIT License
 *
 * Copyright (c) 2023-2026 Mohammed Akram Hussain
 * Website: https://theakram.com
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package com.theakram.helium.select

/**
 * The part of the IANA Language Subtag Registry that canonicalizing a language tag needs, in lowercase.
 * File-Date: 2026-12-29
 *
 * https://www.iana.org/assignments/language-subtag-registry/language-subtag-registry
 */
internal object LanguageSubtags {

    /**
     * The `Preferred-Value` of grandfathered and redundant tags. The redundant `zh` ones, such as `zh-cmn-Hans`, are
     * left out: they consist of a registered extlang, which gives the same result.
     */
    val preferredTags: Map<String, String> = pairs(
        "art-lojban=jbo en-gb-oed=en-gb-oxendict i-ami=ami i-bnn=bnn i-hak=hak i-klingon=tlh i-lux=lb " +
            "i-navajo=nv i-pwn=pwn i-tao=tao i-tay=tay i-tsu=tsu no-bok=nb no-nyn=nn sgn-be-fr=sfb sgn-be-nl=vgt " +
            "sgn-br=bzs sgn-ch-de=sgg sgn-co=csn sgn-de=gsg sgn-dk=dsl sgn-es=ssp sgn-fr=fsl sgn-gb=bfi sgn-gr=gss " +
            "sgn-ie=isg sgn-it=ise sgn-jp=jsl sgn-mx=mfs sgn-ni=ncs sgn-nl=dse sgn-no=nsl sgn-pt=psr sgn-se=swl " +
            "sgn-us=ase sgn-za=sfs zh-guoyu=cmn zh-hakka=hak zh-min-nan=nan zh-xiang=hsn"
    )

    /** The grandfathered tags without a `Preferred-Value` that the syntax of other tags doesn't allow. */
    val irregularTags: Set<String> = setOf("i-default", "i-enochian", "i-mingo")

    val preferredLanguages: Map<String, String> = pairs(
        "aam=aas adp=dz ajp=apc ajt=aeb asd=snz aue=ktz ayx=nun bgm=bcg bh=bih bic=bir bjd=drl blg=iba ccq=rki " +
            "cjr=mom cka=cmr cmk=xch coy=pij cqu=quh dek=sqm dit=dif drh=khk drr=kzk drw=prs gav=dev gfx=vaj ggn=gvr " +
            "gli=kzk gti=nyc guv=duz hrr=jal ibi=opa ilw=gal in=id iw=he jeg=oyb ji=yi jw=jv kgc=tdf kgh=kml kgm=plu " +
            "koj=kwv krm=bmf ktr=dtp kvs=gdj kwq=yam kxe=tvd kxl=kru kzj=dtp kzt=dtp lak=ksp lii=raq llo=ngt lmm=rmx " +
            "meg=cir mo=ro mrd=mgp mst=mry mwj=vaj myd=aog myt=mry nad=xny ncp=kdz nns=nbr nnx=ngv nom=cbr nte=eko " +
            "nts=pij nxu=bpp oun=vaj pat=kxr pcr=adx pmc=huw pmk=crr pmu=phr ppa=bfy ppr=lcq prp=gu pry=prt puz=pub " +
            "sca=hle shl=mrh skk=oyb smd=kmb snb=iba szd=umi tdu=dtp thc=tpo thw=ola thx=oyb tie=ras tkk=twm tlw=weo " +
            "tmk=tdg tmp=tyj tne=kak tnf=prs tpw=tpn tsf=taj uok=ema xba=cax xia=acn xkh=waw xrq=dmw xss=zko ybd=rki " +
            "yma=lrr ymt=mtm yol=enm yos=zom yuu=yug zir=scv zkb=kjh"
    )

    val preferredRegions: Map<String, String> = pairs("bu=mm dd=de fx=fr tp=tl yd=ye zr=cd")

    val preferredVariants: Map<String, String> = pairs("heploc=alalc97")

    /** The `Prefix` of each extlang. The `Preferred-Value` of an extlang is always the extlang itself. */
    val extlangPrefixes: Map<String, String> = buildMap {
        putExtlangs(
            "ar",
            "aao abh abv acm acq acw acx acy adf aeb aec afb ajp apc apd arb arq ars ary arz auz avl ayh ayl ayn " +
                "ayp bbz pga shu ssh"
        )
        putExtlangs("kok", "gom knn")
        putExtlangs("lv", "ltg lvs")
        putExtlangs(
            "ms",
            "bjn btj bve bvu coa dup hji jak jax kvb kvr kxd lce lcf liw max meo mfa mfb min mqg msi mui orn ors " +
                "pel pse tmw urk vkk vkt xmm zlm zmi zsm"
        )
        putExtlangs(
            "sgn",
            "ads aed aen afg ajs ase asf asp asq asw bfi bfk bog bqn bqy bvl bzs cds csc csd cse csf csg csl csn " +
                "csq csr csx doq dse dsl dsz dyl ecs ehs esl esn eso eth fcs fjs fse fsl fss gds gse gsg gsm gss gus " +
                "hab haf hds hks hos hps hsh hsl icl iks ils inl ins ise isg isr jcs jhs jks jls jos jsl jus kgi kvk " +
                "lbs lgs lls lsb lsc lsg lsl lsn lso lsp lst lsv lsw lsy lws mdl mfs mre msd msr mzc mzg mzy nbs ncs " +
                "nsi nsl nsp nsr nzs okl pgz pks prl prz psc psd psg psl pso psp psr pys rib rms rnb rsi rsl rsm rsn " +
                "sdl sfb sfs sgg sgx slf sls sqk sqs sqx ssp ssr svk swl syy szs tse tsm tsq tss tsy tza ugn ugy ukl " +
                "uks vgt vsi vsl vsv wbs xki xml xms yds ygs yhs ysl ysm zhk zib zsl"
        )
        putExtlangs("sw", "swc swh")
        putExtlangs("uz", "uzn uzs")
        putExtlangs("zh", "cdo cjy cmn cnp cpx csp czh czo gan hak hnm hsn luh lzh mnp nan sjc wuu yue")
    }

    private fun pairs(data: String): Map<String, String> =
        data.split(' ').associate { it.substringBefore('=') to it.substringAfter('=') }

    private fun MutableMap<String, String>.putExtlangs(prefix: String, extlangs: String) {
        for (extlang in extlangs.split(' ')) put(extlang, prefix)
    }
}
