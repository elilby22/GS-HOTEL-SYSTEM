package com.grandstay.ui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** All countries with their nationality word (English / Arabic), used by the nationality field. */
public final class Nationalities {
    public record Nat(String code, String en, String ar, String countryEn, String countryAr) { }

    private static final String CODES = "AF AL DZ AD AO AG AR AM AU AT AZ BS BH BD BB BY BE BZ BJ BT BO BA BW BR BN BG BF BI CV KH CM CA CF TD CL CN CO KM CG CD CR CI HR CU CY CZ DK DJ DM DO EC EG SV GQ ER EE SZ ET FJ FI FR GA GM GE DE GH GR GD GT GN GW GY HT HN HU IS IN ID IR IQ IE IL IT JM JP JO KZ KE KI KW KG LA LV LB LS LR LY LI LT LU MG MW MY MV ML MT MH MR MU MX FM MD MC MN ME MA MZ MM NA NR NP NL NZ NI NE NG KP MK NO OM PK PW PS PA PG PY PE PH PL PT QA RO RU RW KN LC VC WS SM ST SA SN RS SC SL SG SK SI SB SO ZA KR SS ES LK SD SR SE CH SY TW TJ TZ TH TL TG TO TT TN TR TM TV UG UA AE GB US UY UZ VU VA VE VN YE ZM ZW HK PR";
    private static final String DEMS = "EG:Egyptian:مصري;SA:Saudi:سعودي;AE:Emirati:إماراتي;KW:Kuwaiti:كويتي;QA:Qatari:قطري;BH:Bahraini:بحريني;OM:Omani:عماني;JO:Jordanian:أردني;LB:Lebanese:لبناني;SY:Syrian:سوري;IQ:Iraqi:عراقي;PS:Palestinian:فلسطيني;YE:Yemeni:يمني;LY:Libyan:ليبي;TN:Tunisian:تونسي;DZ:Algerian:جزائري;MA:Moroccan:مغربي;SD:Sudanese:سوداني;SO:Somali:صومالي;DJ:Djiboutian:جيبوتي;MR:Mauritanian:موريتاني;KM:Comorian:قمري;TR:Turkish:تركي;IR:Iranian:إيراني;IL:Israeli:إسرائيلي;GB:British:بريطاني;US:American:أمريكي;CA:Canadian:كندي;AU:Australian:أسترالي;NZ:New Zealander:نيوزيلندي;IE:Irish:أيرلندي;FR:French:فرنسي;DE:German:ألماني;IT:Italian:إيطالي;ES:Spanish:إسباني;PT:Portuguese:برتغالي;NL:Dutch:هولندي;BE:Belgian:بلجيكي;CH:Swiss:سويسري;AT:Austrian:نمساوي;SE:Swedish:سويدي;NO:Norwegian:نرويجي;DK:Danish:دنماركي;FI:Finnish:فنلندي;IS:Icelandic:آيسلندي;PL:Polish:بولندي;CZ:Czech:تشيكي;SK:Slovak:سلوفاكي;HU:Hungarian:مجري;RO:Romanian:روماني;BG:Bulgarian:بلغاري;GR:Greek:يوناني;CY:Cypriot:قبرصي;MT:Maltese:مالطي;RU:Russian:روسي;UA:Ukrainian:أوكراني;BY:Belarusian:بيلاروسي;RS:Serbian:صربي;HR:Croatian:كرواتي;BA:Bosnian:بوسني;SI:Slovenian:سلوفيني;AL:Albanian:ألباني;MK:Macedonian:مقدوني;LT:Lithuanian:ليتواني;LV:Latvian:لاتفي;EE:Estonian:إستوني;MD:Moldovan:مولدوفي;GE:Georgian:جورجي;AM:Armenian:أرميني;AZ:Azerbaijani:أذربيجاني;KZ:Kazakh:كازاخستاني;UZ:Uzbek:أوزبكي;AF:Afghan:أفغاني;PK:Pakistani:باكستاني;IN:Indian:هندي;BD:Bangladeshi:بنغلاديشي;LK:Sri Lankan:سريلانكي;NP:Nepali:نيبالي;CN:Chinese:صيني;JP:Japanese:ياباني;KR:South Korean:كوري جنوبي;KP:North Korean:كوري شمالي;MN:Mongolian:منغولي;TW:Taiwanese:تايواني;TH:Thai:تايلندي;VN:Vietnamese:فيتنامي;MY:Malaysian:ماليزي;SG:Singaporean:سنغافوري;ID:Indonesian:إندونيسي;PH:Filipino:فلبيني;MM:Burmese:ميانماري;KH:Cambodian:كمبودي;ZA:South African:جنوب أفريقي;NG:Nigerian:نيجيري;KE:Kenyan:كيني;ET:Ethiopian:إثيوبي;GH:Ghanaian:غاني;TZ:Tanzanian:تنزاني;UG:Ugandan:أوغندي;RW:Rwandan:رواندي;SN:Senegalese:سنغالي;CI:Ivorian:إيفواري;CM:Cameroonian:كاميروني;ZW:Zimbabwean:زيمبابوي;ZM:Zambian:زامبي;AO:Angolan:أنغولي;MZ:Mozambican:موزمبيقي;BW:Motswana:بوتسواني;NA:Namibian:ناميبي;MG:Malagasy:مدغشقري;MU:Mauritian:موريشيوسي;ML:Malian:مالي;NE:Nigerien:نيجري;TD:Chadian:تشادي;ER:Eritrean:إريتري;SS:South Sudanese:جنوب سوداني;CD:Congolese:كونغولي;BR:Brazilian:برازيلي;AR:Argentine:أرجنتيني;CL:Chilean:تشيلي;CO:Colombian:كولومبي;PE:Peruvian:بيروفي;VE:Venezuelan:فنزويلي;UY:Uruguayan:أوروغواياني;PY:Paraguayan:باراغواياني;BO:Bolivian:بوليفي;EC:Ecuadorian:إكوادوري;MX:Mexican:مكسيكي;CU:Cuban:كوبي;DO:Dominican:دومينيكاني;PA:Panamanian:بنمي;CR:Costa Rican:كوستاريكي;JM:Jamaican:جامايكي;GT:Guatemalan:غواتيمالي;HN:Honduran:هندوراسي;SV:Salvadoran:سلفادوري;NI:Nicaraguan:نيكاراغوي;HT:Haitian:هايتي;PR:Puerto Rican:بورتوريكي;LU:Luxembourgish:لوكسمبورغي;MC:Monegasque:موناكي;AD:Andorran:أندوري;ME:Montenegrin:مونتينيغري";

    public static final List<Nat> ALL = build();

    private Nationalities() { }

    private static List<Nat> build() {
        java.util.Map<String, String[]> dem = new java.util.HashMap<>();
        for (String s : DEMS.split(";")) {
            String[] p = s.split(":");
            if (p.length == 3) dem.put(p[0], new String[]{p[1], p[2]});
        }
        Locale ar = Locale.forLanguageTag("ar");
        List<Nat> out = new ArrayList<>();
        for (String c : CODES.split(" ")) {
            Locale l = Locale.of("", c);
            String cen = l.getDisplayCountry(Locale.ENGLISH);
            String car = l.getDisplayCountry(ar);
            String[] d = dem.get(c);
            out.add(new Nat(c, d == null ? cen : d[0], d == null ? car : d[1], cen, car));
        }
        return out;
    }

    public static Nat of(String code) {
        if (code == null) return null;
        for (Nat n : ALL) if (n.code().equalsIgnoreCase(code)) return n;
        return null;
    }

    public static String name(String code) {
        Nat n = of(code);
        return n == null ? "-" : (I18n.isArabic() ? n.ar() : n.en());
    }

    /** Matches typed text against nationality word and country name in both languages. */
    public static List<Nat> search(String q, int max) {
        String s = q == null ? "" : q.trim().toLowerCase();
        List<Nat> starts = new ArrayList<>(), contains = new ArrayList<>();
        for (Nat n : ALL) {
            String[] all = {n.en(), n.ar(), n.countryEn(), n.countryAr()};
            boolean st = false, ct = false;
            for (String x : all) {
                String lx = x.toLowerCase();
                if (lx.startsWith(s)) st = true; else if (lx.contains(s)) ct = true;
            }
            if (s.isEmpty() || st) starts.add(n); else if (ct) contains.add(n);
        }
        starts.addAll(contains);
        return starts.size() > max ? new ArrayList<>(starts.subList(0, max)) : starts;
    }
}
