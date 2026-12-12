package com.igv.bookstall;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.*;
import android.text.*;
import android.view.*;
import android.widget.*;
import androidx.core.content.FileProvider;
import java.io.*;
import java.text.SimpleDateFormat;
import java.util.*;
import org.json.*;

@SuppressWarnings({"SetTextI18n", "HardcodedText", "deprecation", "ResultOfMethodCallIgnored"})
public class MainActivity extends Activity {
    static class Book {
        int no, price, qty;
        String name;
        Book(int n, String s, int p) { no = n; name = s; price = p; }
    }

    Map<String, ArrayList<Book>> langMap = new HashMap<>();
    LinearLayout list, colBar;
    TextView totalText, h1, hSub1, hSub2, fontBtnGlyph, fontBtnSub;
    Button langBtn, clearBtn, pdfBtn;
    EditText search;
    int purple = Color.rgb(94, 53, 177), green = Color.rgb(21, 148, 71);

    static final String[] FONT_NAMES = {
            "Default (ప్రస్తుత ఫాంట్)",
            "1. Ramabhadra",
            "2. Tiro Telugu",
            "3. Noto Sans Telugu",
            "4. Anek Telugu",
            "5. Mandali",
            "6. NTR",
            "7. Mallanna"
    };
    static final String[] FONT_REG_PATHS = {
            null,
            "fonts/Ramabhadra-Regular.ttf",
            "fonts/TiroTelugu-Regular.ttf",
            "fonts/NotoSansTelugu-Regular.ttf",
            "fonts/AnekTelugu-Regular.ttf",
            "fonts/Mandali-Regular.ttf",
            "fonts/NTR-Regular.ttf",
            "fonts/Mallanna-Regular.ttf"
    };
    static final String[] FONT_BOLD_PATHS = {
            null,
            "fonts/Ramabhadra-Regular.ttf",
            "fonts/TiroTelugu-Regular.ttf",
            "fonts/NotoSansTelugu-Bold.ttf",
            "fonts/AnekTelugu-Bold.ttf",
            "fonts/Mandali-Regular.ttf",
            "fonts/NTR-Regular.ttf",
            "fonts/Mallanna-Regular.ttf"
    };
    int selectedFontIdx = 0;
    Typeface[] cachedRegFonts = new Typeface[FONT_NAMES.length];
    Typeface[] cachedBoldFonts = new Typeface[FONT_NAMES.length];

    int selectedLangIndex = 0;
    String selectedLanguage = "తెలుగు";
    String[] languages = {"తెలుగు", "కన్నడ", "ଓଡ଼ିଆ", "\u200Eاُردُو", "हिंदी"};
    String[] langKeys = {"TE", "KN", "OD", "UR", "HI"};
    String[] pdfLangTitles = {"తెలుగు గ్రంథములు", "కన్నడ గ్రంథములు", "ఒడిశా గ్రంథములు", "ఉర్దూ గ్రంథములు", "హిందీ గ్రంథములు"};
    int[] langColors = {
        Color.rgb(94, 53, 177),   // Telugu: Deep Purple
        Color.rgb(21, 101, 192),  // Kannada: Deep Royal Blue (Non-Red)
        Color.rgb(0, 121, 107),   // Odia: Deep Teal
        Color.rgb(194, 24, 91),   // Urdu: Deep Magenta
        Color.rgb(230, 81, 0)     // Hindi: Deep Amber
    };

    static String cleanLangKey(String s) {
        if (s == null) return "";
        return s.replace("\u200E", "").replace("\u200F", "").trim();
    }

    @Override
    public void onCreate(Bundle b) {
        super.onCreate(b);
        StrictMode.setVmPolicy(new StrictMode.VmPolicy.Builder().build());
        int navyBlue = Color.rgb(18, 59, 104);

        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
        getWindow().setStatusBarColor(navyBlue);
        getWindow().setNavigationBarColor(navyBlue);

        View decor = getWindow().getDecorView();
        decor.setBackgroundColor(navyBlue);

        int flags = decor.getSystemUiVisibility();
        flags &= ~View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN;
        flags &= ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            flags &= ~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        }
        decor.setSystemUiVisibility(flags);

        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        loadSelectedFontPref();
        loadBooks();
        buildUi();
    }

    void loadSelectedFontPref() {
        int saved = getSharedPreferences("igv_ui_prefs", MODE_PRIVATE).getInt("telugu_font_idx", 0);
        selectedFontIdx = (saved >= 0 && saved < FONT_NAMES.length) ? saved : 0;
    }

    void saveSelectedFontPref(int idx) {
        selectedFontIdx = (idx >= 0 && idx < FONT_NAMES.length) ? idx : 0;
        getSharedPreferences("igv_ui_prefs", MODE_PRIVATE)
                .edit()
                .putInt("telugu_font_idx", selectedFontIdx)
                .apply();
    }

    Typeface loadFontTypeface(int idx, boolean bold) {
        if (idx <= 0 || idx >= FONT_NAMES.length) {
            return bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT;
        }
        Typeface cached = bold ? cachedBoldFonts[idx] : cachedRegFonts[idx];
        if (cached != null) return cached;
        try {
            String path = bold ? FONT_BOLD_PATHS[idx] : FONT_REG_PATHS[idx];
            Typeface base = Typeface.createFromAsset(getAssets(), path);
            Typeface out = base;
            if (bold && FONT_REG_PATHS[idx].equals(FONT_BOLD_PATHS[idx])) {
                out = Typeface.create(base, Typeface.BOLD);
            }
            if (bold) cachedBoldFonts[idx] = out;
            else cachedRegFonts[idx] = out;
            return out;
        } catch (Exception e) {
            return bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT;
        }
    }

    void applyUiFont(TextView v, boolean bold) {
        if (v == null) return;
        if (selectedFontIdx <= 0) {
            v.setTypeface(null, bold ? Typeface.BOLD : Typeface.NORMAL);
        } else {
            v.setTypeface(loadFontTypeface(selectedFontIdx, bold), bold ? Typeface.BOLD : Typeface.NORMAL);
        }
    }

    void applyPdfFont(Paint p, boolean bold) {
        if (p == null) return;
        if (selectedFontIdx <= 0) {
            p.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
            p.setFakeBoldText(false);
        } else {
            p.setTypeface(loadFontTypeface(selectedFontIdx, bold));
            p.setFakeBoldText(bold && FONT_REG_PATHS[selectedFontIdx].equals(FONT_BOLD_PATHS[selectedFontIdx]));
        }
    }

    void applyMainScreenFonts() {
        applyUiFont(h1, true);
        applyUiFont(hSub1, true);
        applyUiFont(hSub2, true);
        applyUiFont(fontBtnGlyph, true);
        applyUiFont(fontBtnSub, true);
        applyUiFont(search, false);
        applyUiFont(langBtn, true);
        if (colBar != null) {
            for (int cIdx = 0; cIdx < colBar.getChildCount(); cIdx++) {
                View child = colBar.getChildAt(cIdx);
                if (child instanceof TextView) {
                    applyUiFont((TextView) child, true);
                }
            }
        }
        applyUiFont(clearBtn, true);
        applyUiFont(pdfBtn, true);
        applyUiFont(totalText, true);
    }

    int getLanguageColor() {
        if (selectedLangIndex >= 0 && selectedLangIndex < langColors.length) {
            return langColors[selectedLangIndex];
        }
        return Color.rgb(20, 35, 60);
    }

    String getPdfLangTitle(String lang) {
        String l = cleanLangKey(lang);
        return switch (l) {
            case "తెలుగు" -> "తెలుగు గ్రంథములు";
            case "కన్నడ" -> "కన్నడ గ్రంథములు";
            case "ଓଡ଼ిଆ", "ఒడిశా", "ఒరియా" -> "ఒడిశా గ్రంథములు";
            case "اُردُو", "ఉర్దూ" -> "ఉర్దూ గ్రంథములు";
            case "हिंदी", "హిందీ" -> "హిందీ గ్రంథములు";
            default -> l + " గ్రంథములు";
        };
    }

    @SuppressWarnings("SimplifiableStringNormalization")
    static String transliterateToEnglish(String teluguText) {
        if (teluguText == null) return "";
        StringBuilder sb = new StringBuilder();
        int len = teluguText.length();
        for (int i = 0; i < len; i++) {
            char c = teluguText.charAt(i);
            switch (c) {
                case 'అ': sb.append("a"); break;
                case 'ఆ': sb.append("aa"); break;
                case 'ఇ': case 'ి': sb.append("i"); break;
                case 'ఈ': case 'ీ': sb.append("ee"); break;
                case 'ఉ': case 'ు': sb.append("u"); break;
                case 'ఊ': case 'ూ': sb.append("oo"); break;
                case 'ఋ': case 'ృ': sb.append("ru"); break;
                case 'ఎ': case 'ె': sb.append("e"); break;
                case 'ఏ': case 'ే': sb.append("ae"); break;
                case 'ఐ': case 'ై': sb.append("ai"); break;
                case 'ఒ': case 'ొ': sb.append("o"); break;
                case 'ఓ': case 'ో': sb.append("oo"); break;
                case 'ఔ': case 'ౌ': sb.append("au"); break;

                case 'క': sb.append("ka"); break;
                case 'ఖ': sb.append("kha"); break;
                case 'గ': sb.append("ga"); break;
                case 'ఘ': sb.append("gha"); break;
                case 'చ': sb.append("cha"); break;
                case 'ఛ': sb.append("chha"); break;
                case 'జ': sb.append("ja"); break;
                case 'ఝ': sb.append("jha"); break;
                case 'ట': sb.append("ta"); break;
                case 'ఠ': sb.append("tha"); break;
                case 'డ': sb.append("da"); break;
                case 'ఢ': sb.append("dha"); break;
                case 'ణ': sb.append("na"); break;
                case 'త': sb.append("ta"); break;
                case 'థ': sb.append("tha"); break;
                case 'ద': sb.append("da"); break;
                case 'ధ': sb.append("dha"); break;
                case 'న': sb.append("na"); break;
                case 'ప': sb.append("pa"); break;
                case 'ఫ': sb.append("pha"); break;
                case 'బ': sb.append("ba"); break;
                case 'భ': sb.append("bha"); break;
                case 'మ': sb.append("ma"); break;
                case 'య': sb.append("ya"); break;
                case 'ర': sb.append("ra"); break;
                case 'ల': sb.append("la"); break;
                case 'వ': sb.append("va"); break;
                case 'శ': sb.append("sha"); break;
                case 'ష': sb.append("sha"); break;
                case 'స': sb.append("sa"); break;
                case 'హ': sb.append("ha"); break;
                case 'ళ': sb.append("la"); break;
                case 'ా': break;

                case 'ం': sb.append("m"); break;
                case '్':
                    int sbLen = sb.length();
                    if (sbLen > 0 && sb.charAt(sbLen - 1) == 'a') {
                        sb.deleteCharAt(sbLen - 1);
                    }
                    break;
                default:
                    if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9') || c == ' ') {
                        sb.append(Character.toLowerCase(c));
                    }
                    break;
            }
        }
        return sb.toString();
    }

    void sortBooksAlphabetically(ArrayList<Book> bookList) {
        Collections.sort(bookList, (b1, b2) -> {
            // Rule 1: Books with price <= 25 (e.g. 25 Rupees books) are arranged at the very end
            boolean b1Is25 = (b1.price <= 25);
            boolean b2Is25 = (b2.price <= 25);
            if (b1Is25 != b2Is25) {
                return b1Is25 ? 1 : -1;
            }

            // Rule 2: Transliterate Telugu pronunciation into English letters A-Z for sorting
            String t1 = transliterateToEnglish(b1.name);
            String t2 = transliterateToEnglish(b2.name);
            return t1.compareTo(t2);
        });

        for (int i = 0; i < bookList.size(); i++) {
            bookList.get(i).no = i + 1;
        }
    }

    void loadBooks() {
        // 1. Telugu (103 Books)
        String[][] teluguData = {
            {"త్రైత సిద్ధాంత భగవద్గీత","500"},{"ఇందూసాంప్రదాయాలు","120"},{"ఇందుత్వమును కాపాడుదాం","50"},{"ఆధ్యాత్మిక ప్రశ్నలు - జవాబులు","400"},{"హిందూమతములో కులవివక్ష","75"},{"తిట్ల జ్ఞానము- దీవెనల అజ్ఞానము","60"},{"శ్రీ కృష్ణుడు దేవుడా! భగవంతుడా!!","250"},{"యజ్ఞములు (నిజమా-అబద్దమా?)","70"},{"ఏ మతములో ఎంత మతద్వేషము?","65"},{"హిందూమతములో సిద్ధాంతకర్తలు","210"},{"దైవగ్రంథములో సత్యాసత్య విచక్షణ","50"},{"దేవుని రాకకు ఇది సమయముకాదా!","60"},{"మూడు గ్రంథములు, ఇద్దరు గురువులు","65"},{"దయ్యాల-భూతాల యథార్థ సంఘటనలు","300"},{"ప్రతిమ X విగ్రహ - దైవము X దైయ్యము","120"},{"త్రైతాకార రహస్యము(త్రైతాకార బెర్ముడా )","130"},{"హేతువాద ప్రశ్నలు-సత్యవాద జవాబులు","115"},{"జ్యోతిష్య శాస్త్రం","280"},
            {"మంత్రము-మహిమ (నిజమా-అబద్దమా?)","60"},{"అంతిమ దైవగ్రంథములో జ్ఞానవాక్యములు","500"},{"మన పండుగలు (ఎలా చేయాలో తెలుసా?)","100"},{"కలియుగము(ఎప్పటికీయుగాంతముకాదు)","50"},{"కృష్ణమూస (శ్రీ కృష్ణ మరణము తర్వాత జీవితము)","60"},{"స్వర్గము ఇంద్రలోకమా! నరకము యమరాజ్యమా!!","80"},{"మూడు దైవ గ్రంథములు-మూడు ప్రథమ వాక్యములు","60"},{"తీర్పు-దేవుని తీర్పు","70"},{"గుత్తా","50"},{"ప్రబోధ","200"},{"సుబోధ","230"},{"ఆదిత్య","60"},{"సమాధి","90"},{"తల్లి - తండ్రి","70"},{"గీటురాయి","140"},{"త్రైతారాధన","70"},{"ధర్మచక్రము","120"},{"ప్రసిద్ధి బోధ","500"},{"కర్మ పత్రము","70"},{"నీకు నా లేఖ","60"},{"ఒక్కడే ఇద్దరు","90"},{"దేవునిముద్ర","110"},{"భావము-భాష","70"},{"కథల జ్ఞానము","140"},{"సత్యాన్వేషి కథ","220"},{"సిలువ దేవుడా?","50"},{"ఆత్మలింగార్థము","110"},{"ప్రాథమిక జ్ఞానము","65"},
            {"విశ్వ విద్యాలయము","70"},{"జీహాద్ అంటే యుద్దమా?","55"},{"జనన మరణ సిద్ధాంతము","100"},{"మతాతీత దేవుని మార్గము","90"},
            {"దేవుని చిహ్నము","70"},{"మతము-పథము","45"},{"ద్రావిడ బ్రాహ్మణ","100"},{"ప్రవక్తలు ఎవరు?","50"},{"ధర్మశాస్త్రము ఏది?","60"},{"దేవుని గుర్తు- 963","70"},{"ఇందువు క్రైస్తవుడా?","70"},{"నాస్తికులు-ఆస్తికులు","50"},{"ప్రబోధ తరంగాలు","100"},{"గీతా పరిచయము","70"},{"త్రైత సిద్ధాంతము","70"},{"వార్తకుడు-వర్తకుడు","60"},{"ధర్మము-అధర్మము","100"},{"తత్వముల జ్ఞానము","90"},{"మరణ రహస్యము","80"},{"పునర్జన్మ రహస్యము","110"},{"గురు ప్రార్థనార్థ మంజరి","110"},{"సామెతల జ్ఞానము","60"},
            {"పొడుపు కథల జ్ఞానము","100"},{"ఏది నిజమైన జ్ఞానము?","100"},{"నిగూఢ తత్వార్థ బోధిని","130"},{"దేవాలయ రహస్యములు","150"},{"ప్రబోధానందం నాటికలు","70"},{"హేతువాదము-ప్రతివాదము","220"},{"మతమార్పిడి దైవ ద్రోహము","90"},{"నాది ఆలోచన - నీది ఆలోచన","50"},{"ధ్యానము-ప్రార్ధన -నమాజ్","65"},{"సాయిబాబా దేవుడా! కాదా?","75"},{"లు అంటే ఏమిటి ? (తెలుగు)","60"},{"చెట్టుముందా! విత్తుముందా?","60"},{"గీతం గీత (పాటల జ్ఞానము)","200"},{"మరణము తర్వాత జీవితము","65"},{"ప్రథమ దైవ గ్రంథము భగవద్గీత","130"},{"దేవుని జ్ఞానము కబ్జా అయ్యింది","50"},{"అజ్ఞానముతో ఉగ్రవాద బీజాలు","80"},{"ఒక మాట మూడు గ్రంథములు","50"},{"త్రైత సిద్ధాంత ఆధ్యాత్మిక ఘంటు","90"},{"ఏసు చనిపోయాడా? చంపబడ్డాడా ?","60"},{"ఏది సత్యము-ఏది అసత్యము","70"},{"ఒక వ్యక్తి రెండు కోణములు","70"},{"అంతిమ దైవ గ్రంథములో వజ్ర వాక్యములు","515"},{"బ్రహ్మ-రావణబ్రహ్మ- భగవాన్ రావణ బ్రహ్మ","90"},{"ద్వితీయ దైవగ్రంథములో రత్న వాక్యములు","280"},{"హిందూధర్మమునకు రక్షణ అవసరమా?","75"},{"వేదములు మనిషికి అవసరమా?","80"},{"ఉపనిషత్తులలో లోపాలు","80"},
            {"ఖురాన్ హదీస్ ఏది ముఖ్యము?","70"},{"భక్తిలో మీరు సంసారులా? వ్యభిచారులా?","90"},{"సుప్రసిద్ధి బోధ","700"},{"శతము100","80"},
            {"సిద్ధిబోధ","500"},{"గీతా రత్నములు","25"},{"వేమన రత్నములు","25"}
        };
        ArrayList<Book> listTe = new ArrayList<>();
        int n = 1;
        for (String[] x : teluguData) listTe.add(new Book(n++, x[0], Integer.parseInt(x[1])));
        sortBooksAlphabetically(listTe);
        langMap.put("TE", listTe);

        // 2. Kannada (94 Books)
        String[][] kannadaData = {
            {"ఆదిత్య","60"},{"ఆధ్యాత్మిక ప్రశ్నలు జవాబులు","380"},{"అజ్ఞానంలో ఉగ్రవాద బీజాలు","110"},{"ఆత్మలింగార్థం","115"},{"భగవాన్ రావణబ్రహ్మ","80"},{"భక్తిలో సంసారుల వ్యభిచారుల","100"},{"భావము భాష","70"},{"చెట్టు ముందా విత్తు ముందా","45"},{"దయ్యాల భూతాల యదార్థ సంఘటనలు","270"},{"ధర్మము ఆ ధర్మము","70"},{"ధర్మశాస్త్రము ఏది?","50"},{"దేవుని చిహ్నము","80"},{"దేవుని ముద్ర","120"},{"దేవుని గుర్తు 963","70"},{"దేవుని జ్ఞానం కబ్జా అయింది","60"},{"దేవుని రాకకు ఇది సమయం కాదా","60"},{"దేవాలయ రహస్యములు","120"},{"దైవ గ్రంథములో సత్యాసత్య విచక్షణ","50"},{"ద్వితీయ దైవ గ్రంథంలో రత్న వాక్యములు","300"},{"ధ్యానము నమాజ్ ప్రార్ధన","55"},{"ద్రావిడ బ్రాహ్మణ","110"},{"ధర్మ చక్రం","125"},{"ఏది నిజమైన జ్ఞానము","85"},{"ఏది సత్యం ఏది అసత్యం","70"},{"ఏ మతంలో ఎంత మతద్వేషము","80"},{"యేసు చనిపోయాడా చంపబడ్డాడా","45"},{"గీతా పరిచయం","70"},{"గీతా రత్నములు","25"},{"గీటు రాయి","170"},{"గుత్తా","45"},{"గురువు","90"},{"హేతువాద ప్రశ్నలు సత్యవాద జవాబులు","135"},{"హేతువాదం ప్రతివాదం","280"},{"హిందూమతంలో కులవివక్ష","65"},{"హిందూ ధర్మమునకు రక్షణ అవసరమా","75"},{"హిందూమతంలో సిద్ధాంతకర్తలు","210"},{"హిందుత్వమును కాపాడుదాం","70"},{"హిందూ క్రైస్తవుడా","100"},{"హిందూ సాంప్రదాయంలు","120"},{"జనన మరణ సిద్ధాంతం","80"},{"జిహాద్ అంటే యుద్ధమా?","70"},{"జ్యోతిష్య శాస్త్రము","300"},{"కలియుగము","80"},{"కర్మ పత్రము","65"},{"కథల జ్ఞానము","100"},{"కృష్ణ మూస","65"},{"లు అంటే ఏమిటి","45"},{"మన పండుగలు","90"},{"మంత్రము మహిమ","50"},{"మతము పథము","45"},{"మతమార్పిడి దైవ ద్రోహం","70"},{"మతాతీత దేవుని మార్గము","90"},{"మరణం తర్వాత జీవితం","50"},{"మరణ రహస్యం","70"},{"మూడు దైవ గ్రంథంలో మూడు ప్రథమ వాక్యములు","60"},{"మూడు గ్రంథములు ఇద్దరు గురువులు ఒక బోధకుడు","90"},{"నీకు నా లేఖ","60"},{"నాస్తికులు ఆస్తికులు","45"},{"నిగూఢ తత్వార్థ బోధిని","115"},{"ఒక్కడే ఇద్దరు","90"},{"ఒక మాట మూడు గ్రంథములు","45"},{"ఒక వ్యక్తి రెండు కోణములు","80"},{"ప్రబోధానందం నాటికలు","60"},{"ప్రబోధ తరంగాలు","70"},{"ప్రబోధ","200"},{"ప్రథమ దైవ గ్రంథం భగవద్గీత","110"},{"ప్రతిమ విగ్రహ","100"},{"ప్రాథమిక జ్ఞానం","65"},{"పొడుపు కథల జ్ఞానం","90"},{"పునర్జన్మ రహస్యం","80"},{"ప్రవక్తలు ఎవరు","45"},{"ఖురాన్ హదీసులు ఏది ముఖ్యం","90"},{"సాయిబాబా దేవుడా కాదా","70"},{"సమాధి","70"},{"సామెతల జ్ఞానము","85"},{"శతము","90"},{"శిలువ దేవుడా","45"},{"సత్యాన్వేషి కథ","380"},{"శ్రీకృష్ణుడు దేవుడా భగవంతుడా","250"},{"సుబోధ","180"},{"స్వర్గము ఇంద్రలోకమా నరకము యమ రాజ్యమా","110"},{"తల్లి తండ్రి","60"},{"తీర్పు","70"},{"తిట్ల జ్ఞానము దీవెనల అజ్ఞానము","50"},{"తత్వముల వివరము","75"},{"త్రైత సిద్ధాంతము","110"},{"త్రైత సిద్ధాంత భగవద్గీత","500"},{"త్రైతాకార రహస్యము","90"},{"త్రైతారాధన","60"},{"ఉపనిషత్తులలో లోపములు","90"},{"వార్తకుడు వర్తకుడు","45"},{"విశ్వవిద్యాలయం","50"},{"వేదములు మనిషికి అవసరమా","75"},{"యజ్ఞములు","50"}
        };
        ArrayList<Book> listKn = new ArrayList<>();
        n = 1;
        for (String[] x : kannadaData) listKn.add(new Book(n++, x[0], Integer.parseInt(x[1])));
        sortBooksAlphabetically(listKn);
        langMap.put("KN", listKn);

        // 3. Odia (13 Books)
        String[][] odiaData = {
            {"మంత్రము మహిమ","60"},{"గీతా పరిచయం","70"},{"పునర్జన్మ రహస్యం","110"},{"మరణ రహస్యం","90"},{"మన పండుగలు","100"},{"యజ్ఞములు","60"},{"దేవాలయ రహస్యములు","160"},{"ప్రబోధ","200"},{"గురు ప్రార్థనా మంజరి","110"},{"భగవద్గీత","500"},{"ప్రబోధ తరంగమూ","100"},{"జనన మరణ సిద్ధాంతం","100"},{"తల్లిదండ్రి","70"}
        };
        ArrayList<Book> listOd = new ArrayList<>();
        n = 1;
        for (String[] x : odiaData) listOd.add(new Book(n++, x[0], Integer.parseInt(x[1])));
        sortBooksAlphabetically(listOd);
        langMap.put("OD", listOd);

        // 4. Urdu (9 Books)
        String[][] urduData = {
            {"ఏది సత్యం ఏది అసత్యం","70"},{"దేవుని చిహ్నం","85"},{"సమాధి","60"},{"జ్ఞాన రత్నములు","40"},{"దేవుని ముద్ర","105"},{"గీటు రాయి","120"},{"ధర్మచక్రం","125"},{"అంతిమ దైవ గ్రంథం జ్ఞాన వాక్యములు","500"},{"అంతిమ దైవ గ్రంధం వజ్రవాక్యములు","500"}
        };
        ArrayList<Book> listUr = new ArrayList<>();
        n = 1;
        for (String[] x : urduData) listUr.add(new Book(n++, x[0], Integer.parseInt(x[1])));
        sortBooksAlphabetically(listUr);
        langMap.put("UR", listUr);

        // 5. Hindi (4 Books)
        String[][] hindiData = {
            {"మన పండుగలు","90"},{"ప్రబోధ","200"},{"ఇందూసాంప్రదాయాలు","100"},{"దేవాలయ రహస్యములు","115"}
        };
        ArrayList<Book> listHi = new ArrayList<>();
        n = 1;
        for (String[] x : hindiData) listHi.add(new Book(n++, x[0], Integer.parseInt(x[1])));
        sortBooksAlphabetically(listHi);
        langMap.put("HI", listHi);
    }

    ArrayList<Book> getBooksForCurrentLang() {
        if (selectedLangIndex < 0 || selectedLangIndex >= langKeys.length) {
            selectedLangIndex = 0;
        }
        ArrayList<Book> l = langMap.get(langKeys[selectedLangIndex]);
        if (l == null) l = langMap.get("TE");
        return l;
    }

    TextView tv(String s, int c) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(13);
        t.setTextColor(c);
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setPadding(8, 6, 8, 6);
        applyUiFont(t, false);
        return t;
    }

    GradientDrawable bg(int color, float r) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(r);
        return g;
    }

    void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.rgb(244, 247, 253));

        LinearLayout headerBox = new LinearLayout(this);
        headerBox.setOrientation(LinearLayout.VERTICAL);
        headerBox.setGravity(Gravity.CENTER);
        headerBox.setPadding(dp(12), dp(8), dp(12), dp(8));
        headerBox.setBackgroundColor(Color.rgb(18, 59, 104));

        LinearLayout headerRow = new LinearLayout(this);
        headerRow.setOrientation(LinearLayout.HORIZONTAL);
        headerRow.setGravity(Gravity.CENTER);

        ImageView iconLeft = new ImageView(this);
        iconLeft.setImageResource(R.mipmap.ic_launcher);
        LinearLayout.LayoutParams lpLeft = new LinearLayout.LayoutParams(dp(28), dp(28));
        lpLeft.setMargins(0, 0, dp(8), 0);

        h1 = new TextView(this);
        h1.setText("ఇందూ జ్ఞానవేదిక ప్రచురణలు");
        h1.setTextSize(19);
        h1.setTextColor(Color.rgb(255, 215, 0));
        h1.setGravity(Gravity.CENTER);

        ImageView iconRight = new ImageView(this);
        iconRight.setImageResource(R.mipmap.ic_launcher);
        LinearLayout.LayoutParams lpRight = new LinearLayout.LayoutParams(dp(28), dp(28));
        lpRight.setMargins(dp(8), 0, 0, 0);

        headerRow.addView(iconLeft, lpLeft);
        headerRow.addView(h1);
        headerRow.addView(iconRight, lpRight);
        headerBox.addView(headerRow);

        hSub1 = new TextView(this);
        hSub1.setText("యోగీశ్వరుల వారి సంచలనాత్మక, త్రిమత ఆధ్యాత్మిక రచనలు");
        hSub1.setTextSize(12.5f);
        hSub1.setTextColor(Color.WHITE); // Solid White Color
        hSub1.setGravity(Gravity.CENTER);
        hSub1.setPadding(0, dp(2), 0, dp(1));
        headerBox.addView(hSub1);

        hSub2 = new TextView(this);
        hSub2.setText("\"త్రైత సిద్ధాంత ఆధ్యాత్మిక గ్రంథములు మానవ జీవితమునకు గొప్ప వెలుగు\"");
        hSub2.setTextSize(11);
        hSub2.setTextColor(Color.rgb(255, 235, 59)); // Bright Yellow Color
        hSub2.setGravity(Gravity.CENTER);
        hSub2.setPadding(0, dp(1), 0, dp(1));
        headerBox.addView(hSub2);

        root.addView(headerBox);

        LinearLayout searchRow = new LinearLayout(this);
        searchRow.setPadding(dp(10), dp(8), dp(10), dp(6));
        searchRow.setGravity(Gravity.CENTER_VERTICAL);

        // Compact Font Switcher Button before search bar
        LinearLayout fontBtn = new LinearLayout(this);
        fontBtn.setOrientation(LinearLayout.VERTICAL);
        fontBtn.setGravity(Gravity.CENTER);
        GradientDrawable fontBtnBg = bg(Color.WHITE, dp(14));
        fontBtnBg.setStroke(dp(1), purple);
        fontBtn.setBackground(fontBtnBg);
        fontBtn.setClickable(true);

        fontBtnGlyph = new TextView(this);
        fontBtnGlyph.setText("అ");
        fontBtnGlyph.setTextSize(15.5f);
        fontBtnGlyph.setTextColor(Color.rgb(18, 59, 104));
        fontBtnGlyph.setIncludeFontPadding(false);
        fontBtnGlyph.setGravity(Gravity.CENTER);
        fontBtn.addView(fontBtnGlyph);

        fontBtnSub = new TextView(this);
        fontBtnSub.setText("ఫాంట్");
        fontBtnSub.setTextSize(8f);
        fontBtnSub.setTextColor(purple);
        fontBtnSub.setIncludeFontPadding(false);
        fontBtnSub.setGravity(Gravity.CENTER);
        fontBtn.addView(fontBtnSub);

        LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(dp(44), dp(42));
        fp.setMargins(0, 0, dp(6), 0);
        searchRow.addView(fontBtn, fp);

        search = new EditText(this);
        search.setHint("గ్రంథం పేరు వెతకండి...");
        search.setTextSize(15);
        search.setSingleLine(true);
        search.setBackground(bg(Color.WHITE, 40));
        search.setPadding(dp(14), dp(8), dp(14), dp(8));
        searchRow.addView(search, new LinearLayout.LayoutParams(0, dp(44), 1f));

        // 5 Languages Selector Button
        langBtn = new Button(this);
        langBtn.setText(String.format("భాష: %s ▼", selectedLanguage));
        langBtn.setTextColor(Color.WHITE);
        langBtn.setTextSize(12);
        langBtn.setBackground(bg(green, 40));
        langBtn.setPadding(dp(6), 0, dp(6), 0);
        LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(dp(116), dp(44));
        ap.setMargins(dp(6), 0, 0, 0);
        searchRow.addView(langBtn, ap);
        root.addView(searchRow);

        colBar = new LinearLayout(this);
        colBar.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        colBar.setBackgroundColor(purple);
        String[] h = {"క్ర.సం", "గ్రంథం పేరు", "ధర (₹)", "సంఖ్య", "మొత్తం (₹)"};
        float[] w = {0.10f, 0.38f, 0.14f, 0.22f, 0.16f};
        for (int i = 0; i < h.length; i++) {
            TextView x = tv(h[i], Color.WHITE);
            x.setGravity(Gravity.CENTER);
            colBar.addView(x, new LinearLayout.LayoutParams(0, dp(44), w[i]));
        }
        root.addView(colBar);

        ScrollView sv = new ScrollView(this);
        sv.setClipChildren(false);
        sv.setClipToPadding(false);

        list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setClipChildren(false);
        list.setClipToPadding(false);

        sv.addView(list);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1f));

        // Restructured Bottom Bar: Left = Clear, Middle = PDF, Right = Total Amount
        LinearLayout bottom = new LinearLayout(this);
        bottom.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
        bottom.setPadding(dp(10), dp(4), dp(10), dp(8));
        bottom.setGravity(Gravity.CENTER_VERTICAL);
        bottom.setBackgroundColor(Color.rgb(244, 247, 253));

        clearBtn = new Button(this);
        clearBtn.setText("క్లియర్");
        clearBtn.setTextColor(Color.WHITE);
        clearBtn.setTextSize(12);
        clearBtn.setBackground(bg(Color.rgb(220, 38, 38), dp(19)));
        clearBtn.setPadding(0, 0, 0, 0);
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(dp(68), dp(38));
        cp.setMargins(0, 0, dp(6), 0);
        bottom.addView(clearBtn, cp);

        pdfBtn = new Button(this);
        pdfBtn.setText("PDF తయారు చేయండి");
        pdfBtn.setTextColor(Color.WHITE);
        pdfBtn.setTextSize(12);
        pdfBtn.setBackground(bg(green, dp(19)));
        pdfBtn.setPadding(0, 0, 0, 0);
        LinearLayout.LayoutParams pp = new LinearLayout.LayoutParams(dp(138), dp(38));
        bottom.addView(pdfBtn, pp);

        totalText = new TextView(this);
        totalText.setText("మొత్తం వెల: ₹0.00");
        totalText.setTextSize(13.5f);
        totalText.setTextColor(purple);
        totalText.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0, dp(38), 1f);
        tp.setMargins(dp(6), 0, 0, 0);
        bottom.addView(totalText, tp);

        root.addView(bottom);

        // Apply Status Bar Inset Padding to headerBox and Navigation Bar Inset Padding to bottom bar
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            int topInset = insets.getSystemWindowInsetTop();
            int bottomInset = insets.getSystemWindowInsetBottom();
            int leftInset = insets.getSystemWindowInsetLeft();
            int rightInset = insets.getSystemWindowInsetRight();

            headerBox.setPadding(dp(12) + leftInset, dp(8) + topInset, dp(12) + rightInset, dp(8));
            bottom.setPadding(dp(10) + leftInset, dp(4), dp(10) + rightInset, dp(8) + bottomInset);

            return insets.consumeSystemWindowInsets();
        });

        setContentView(root);

        clearBtn.setOnClickListener(v -> {
            for (ArrayList<Book> bList : langMap.values()) {
                for (Book b : bList) {
                    b.qty = 0;
                }
            }
            showSelectedOnly = false;
            render(search.getText().toString());
            Toast.makeText(this, "అన్ని ఎంపికలు క్లియర్ చేయబడ్డాయి (0 కి రీసెట్ ఆయెను)", Toast.LENGTH_SHORT).show();
        });

        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int c, int d) {}
            public void onTextChanged(CharSequence s, int a, int b, int c) { render(s.toString()); }
            public void afterTextChanged(Editable e) {}
        });

        fontBtn.setOnClickListener(v -> showFontSelector());

        langBtn.setOnClickListener(v -> showLanguageSelector(langBtn));

        pdfBtn.setOnClickListener(v -> onPdfButtonClicked());
        applyMainScreenFonts();
        render("");
    }

    void showFontSelector() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);

        ScrollView sc = new ScrollView(this);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(16), dp(14), dp(16), dp(10));
        sc.addView(layout);

        TextView title = new TextView(this);
        title.setText("తెలుగు ఫాంట్ ఎంచుకోండి");
        title.setTextSize(17.5f);
        applyUiFont(title, true);
        title.setTextColor(Color.rgb(18, 59, 104));
        title.setPadding(0, 0, 0, dp(10));
        layout.addView(title);

        AlertDialog dialog = builder
                .setView(sc)
                .setNegativeButton("మూసివేయండి", (d, w) -> d.dismiss())
                .create();

        for (int i = 0; i < FONT_NAMES.length; i++) {
            final int fIdx = i;
            boolean isActive = (fIdx == selectedFontIdx);

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            int cardBgColor = isActive
                    ? Color.rgb(236, 253, 245)
                    : (i % 2 == 1 ? Color.rgb(255, 253, 245) : Color.rgb(239, 246, 255));
            GradientDrawable cardBg = bg(cardBgColor, dp(9));
            cardBg.setStroke(dp(isActive ? 2 : 1), isActive ? green : Color.rgb(220, 226, 236));
            card.setBackground(cardBg);
            card.setPadding(dp(12), dp(9), dp(12), dp(9));
            card.setClickable(true);

            LinearLayout.LayoutParams lpCard = new LinearLayout.LayoutParams(-1, -2);
            lpCard.setMargins(0, dp(3), 0, dp(3));
            card.setLayoutParams(lpCard);

            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);

            TextView nameTv = new TextView(this);
            nameTv.setText(FONT_NAMES[fIdx]);
            nameTv.setTextSize(12);
            nameTv.setTypeface(null, Typeface.BOLD);
            nameTv.setTextColor(Color.rgb(18, 59, 104));
            col.addView(nameTv);

            TextView sampleTv = new TextView(this);
            sampleTv.setText("ఇందూ జ్ఞానవేదిక - దేవాలయ రహస్యములు");
            sampleTv.setTextSize(14);
            sampleTv.setTextColor(purple);
            boolean boldSample = (fIdx == 0 || fIdx == 3 || fIdx == 4);
            sampleTv.setTypeface(loadFontTypeface(fIdx, boldSample), boldSample ? Typeface.BOLD : Typeface.NORMAL);
            sampleTv.setPadding(0, dp(2), 0, 0);
            col.addView(sampleTv);

            card.addView(col, new LinearLayout.LayoutParams(0, -2, 1f));

            if (isActive) {
                TextView badge = new TextView(this);
                badge.setText("✓ Active");
                badge.setTextSize(11);
                badge.setTypeface(null, Typeface.BOLD);
                badge.setTextColor(green);
                badge.setBackground(bg(Color.rgb(209, 250, 229), dp(10)));
                badge.setPadding(dp(8), dp(3), dp(8), dp(3));
                card.addView(badge, new LinearLayout.LayoutParams(-2, -2));
            } else {
                TextView dot = new TextView(this);
                dot.setText("○");
                dot.setTextSize(17);
                dot.setTextColor(Color.rgb(148, 163, 184));
                dot.setPadding(dp(6), 0, dp(2), 0);
                card.addView(dot, new LinearLayout.LayoutParams(-2, -2));
            }

            card.setOnClickListener(cv -> {
                saveSelectedFontPref(fIdx);
                applyMainScreenFonts();
                render(search.getText().toString());
                dialog.dismiss();
                Toast.makeText(this, "ఎంపిక చేసిన ఫాంట్: " + FONT_NAMES[fIdx], Toast.LENGTH_SHORT).show();
            });

            layout.addView(card);
        }

        dialog.setOnShowListener(d -> {
            android.widget.Button neg = dialog.getButton(AlertDialog.BUTTON_NEGATIVE);
            if (neg != null) {
                neg.setTextColor(Color.rgb(18, 59, 104));
                applyUiFont(neg, true);
            }
        });
        dialog.show();
    }

    void showLanguageSelector(Button langBtn) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(20), dp(16), dp(20), dp(16));

        TextView title = new TextView(this);
        title.setText("భాషను ఎంచుకోండి");
        title.setTextSize(18);
        title.setTypeface(null, Typeface.BOLD);
        title.setTextColor(Color.rgb(18, 59, 104));
        title.setPadding(0, 0, 0, dp(12));
        title.setGravity(Gravity.START);
        layout.addView(title);

        AlertDialog dialog = builder.create();

        for (int i = 0; i < languages.length; i++) {
            final int index = i;
            TextView item = new TextView(this);
            item.setText(languages[i]);
            item.setTextSize(16);
            item.setTypeface(null, Typeface.BOLD);
            item.setTextColor(langColors[i]); // Unique color per language
            item.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
            item.setTextAlignment(View.TEXT_ALIGNMENT_TEXT_START);
            item.setPadding(dp(16), dp(12), dp(16), dp(12));
            
            // Alternating row background colors for differentiation
            int rowBg = (i % 2 == 0) ? Color.rgb(255, 253, 245) : Color.rgb(231, 243, 255);
            item.setBackground(bg(rowBg, dp(8)));
            item.setClickable(true);

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.setMargins(0, dp(4), 0, dp(4));
            item.setLayoutParams(lp);

            item.setOnClickListener(v -> {
                selectedLangIndex = index;
                selectedLanguage = cleanLangKey(languages[index]);
                langBtn.setText(String.format("భాష: %s ▼", selectedLanguage));
                render(search.getText().toString());
                dialog.dismiss();
                Toast.makeText(this, "ఎంపిక చేసిన భాష: " + selectedLanguage, Toast.LENGTH_SHORT).show();
            });

            layout.addView(item);
        }

        dialog.setView(layout);
        dialog.show();
    }

    boolean showSelectedOnly = false;

    void render(String q) {
        list.removeAllViews();

        ArrayList<Book> currentBooks = getBooksForCurrentLang();
        int langColor = getLanguageColor();

        int i = 0;
        for (Book b : currentBooks) {
            if (showSelectedOnly && b.qty == 0) continue;
            if (!q.trim().isEmpty() && !b.name.contains(q.trim())) continue;
            final Book f = b;

            LinearLayout row = new LinearLayout(this);
            row.setLayoutDirection(View.LAYOUT_DIRECTION_LTR);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(2), dp(3), dp(2), dp(3));
            row.setClipChildren(false);
            row.setClipToPadding(false);
            row.setBackground(bg(i % 2 == 0 ? Color.rgb(255, 253, 245) : Color.rgb(231, 243, 255), 0));

            TextView no = tv("" + b.no, Color.rgb(20, 35, 60));
            no.setGravity(Gravity.CENTER);

            // Book name rendered in its language's unique text color (Non-red)
            TextView name = tv(b.name, langColor);
            if (selectedLangIndex == 0) {
                applyUiFont(name, true);
            } else {
                name.setTypeface(null, Typeface.BOLD);
            }

            TextView price = tv("₹" + b.price, purple);
            price.setGravity(Gravity.CENTER);

            // Quantity box with Red (-) button, Editable Number Input, and Green (+) button
            LinearLayout qtyBox = new LinearLayout(this);
            qtyBox.setGravity(Gravity.CENTER);
            qtyBox.setClipChildren(false);

            TextView minus = new TextView(this);
            minus.setText("−");
            minus.setTextSize(16);
            minus.setTypeface(null, Typeface.BOLD);
            minus.setTextColor(Color.WHITE);
            minus.setGravity(Gravity.CENTER);
            minus.setIncludeFontPadding(false);
            minus.setBackground(bg(Color.rgb(220, 38, 38), dp(13)));
            minus.setClickable(true);

            EditText qv = new EditText(this);
            qv.setText(String.format(Locale.US, "%d", b.qty));
            qv.setTextSize(13);
            qv.setTypeface(null, Typeface.BOLD);
            qv.setTextColor(Color.rgb(20, 35, 60));
            qv.setGravity(Gravity.CENTER);
            qv.setInputType(InputType.TYPE_CLASS_NUMBER);
            qv.setSelectAllOnFocus(true);
            qv.setBackground(bg(Color.rgb(240, 243, 248), dp(5)));
            qv.setPadding(dp(2), dp(2), dp(2), dp(2));

            TextView plus = new TextView(this);
            plus.setText("+");
            plus.setTextSize(16);
            plus.setTypeface(null, Typeface.BOLD);
            plus.setTextColor(Color.WHITE);
            plus.setGravity(Gravity.CENTER);
            plus.setIncludeFontPadding(false);
            plus.setBackground(bg(Color.rgb(22, 163, 74), dp(13)));
            plus.setClickable(true);

            LinearLayout.LayoutParams lpBtn = new LinearLayout.LayoutParams(dp(26), dp(26));
            qtyBox.addView(minus, lpBtn);
            qtyBox.addView(qv, new LinearLayout.LayoutParams(dp(34), dp(28)));
            qtyBox.addView(plus, lpBtn);

            TextView amt = tv("₹" + (b.qty * b.price), purple);
            amt.setGravity(Gravity.CENTER);

            float[] w = {0.10f, 0.38f, 0.14f, 0.22f, 0.16f};
            View[] vs = {no, name, price, qtyBox, amt};
            for (int z = 0; z < vs.length; z++) {
                row.addView(vs[z], new LinearLayout.LayoutParams(0, dp(58), w[z]));
            }

            final boolean[] isUpdating = {false};

            qv.addTextChangedListener(new TextWatcher() {
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                    if (isUpdating[0]) return;
                    try {
                        String val = s.toString().trim();
                        int newQty = val.isEmpty() ? 0 : Integer.parseInt(val);
                        if (newQty < 0) newQty = 0;
                        if (newQty > 9999) newQty = 9999;
                        f.qty = newQty;
                        amt.setText("₹" + (f.qty * f.price));
                        updateTotals();
                    } catch (NumberFormatException ignored) {}
                }
                public void afterTextChanged(Editable s) {}
            });

            minus.setOnClickListener(v -> {
                if (f.qty > 0) {
                    f.qty--;
                    isUpdating[0] = true;
                    qv.setText(String.format(Locale.US, "%d", f.qty));
                    isUpdating[0] = false;
                    amt.setText("₹" + (f.qty * f.price));
                    updateTotals();
                    if (showSelectedOnly && f.qty == 0) render(search.getText().toString());
                }
            });

            plus.setOnClickListener(v -> {
                f.qty++;
                isUpdating[0] = true;
                qv.setText(String.format(Locale.US, "%d", f.qty));
                isUpdating[0] = false;
                amt.setText("₹" + (f.qty * f.price));
                updateTotals();
            });

            list.addView(row);
            i++;
        }
        updateTotals();
    }

    void updateTotals() {
        int total = 0;
        for (ArrayList<Book> bList : langMap.values()) {
            for (Book b : bList) {
                if (b.qty > 0) {
                    total += b.qty * b.price;
                }
            }
        }
        totalText.setText("మొత్తం వెల: ₹" + String.format(Locale.US, "%,d", total) + ".00");
    }

    void onPdfButtonClicked() {
        int totalQty = 0;
        for (ArrayList<Book> bList : langMap.values()) {
            for (Book b : bList) {
                if (b.qty > 0) totalQty += b.qty;
            }
        }
        if (totalQty == 0) {
            Toast.makeText(this, "దయచేసి కనీసం ఒక గ్రంథాన్ని ఎంచుకోండి", Toast.LENGTH_SHORT).show();
            return;
        }
        showCustomerInfoDialog();
    }

    void showCustomerInfoDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);

        ScrollView scrollView = new ScrollView(this);
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(18), dp(16), dp(18), dp(16));
        scrollView.addView(layout);

        // Section 1: Cart Checkout Title (100% Telugu)
        TextView cartTitle = new TextView(this);
        cartTitle.setText("ఎంపిక చేసిన గ్రంథములు");
        cartTitle.setTextSize(17);
        applyUiFont(cartTitle, true);
        cartTitle.setTextColor(Color.rgb(18, 59, 104));
        cartTitle.setPadding(0, 0, 0, dp(8));
        layout.addView(cartTitle);

        // Cart List Container
        LinearLayout cartContainer = new LinearLayout(this);
        cartContainer.setOrientation(LinearLayout.VERTICAL);
        layout.addView(cartContainer);

        // Cart Total Price Text
        TextView cartTotalTxt = new TextView(this);
        cartTotalTxt.setTextSize(14.5f);
        applyUiFont(cartTotalTxt, true);
        cartTotalTxt.setTextColor(purple);
        cartTotalTxt.setPadding(0, dp(8), 0, dp(12));
        cartTotalTxt.setGravity(Gravity.END);
        layout.addView(cartTotalTxt);

        // Initial Cart Populate
        refreshCartView(cartContainer, cartTotalTxt);

        // Divider Line
        View divider = new View(this);
        divider.setBackgroundColor(Color.rgb(220, 224, 230));
        layout.addView(divider, new LinearLayout.LayoutParams(-1, dp(1)));

        // Section 2: Your Info Title + Save, Select, Delete Buttons on the same row
        LinearLayout infoHeaderRow = new LinearLayout(this);
        infoHeaderRow.setOrientation(LinearLayout.HORIZONTAL);
        infoHeaderRow.setGravity(Gravity.CENTER_VERTICAL);
        infoHeaderRow.setPadding(0, dp(12), 0, dp(8));

        TextView title = new TextView(this);
        title.setText("మీ వివరములు");
        title.setTextSize(15.5f);
        applyUiFont(title, true);
        title.setTextColor(Color.rgb(18, 59, 104));
        title.setSingleLine(true);
        title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        infoHeaderRow.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));

        TextView saveBtn = new TextView(this);
        saveBtn.setText("Save");
        saveBtn.setTextSize(11.5f);
        saveBtn.setTypeface(null, Typeface.BOLD);
        saveBtn.setTextColor(Color.WHITE);
        saveBtn.setGravity(Gravity.CENTER);
        saveBtn.setSingleLine(true);
        saveBtn.setBackground(bg(green, dp(14)));
        saveBtn.setPadding(dp(9), dp(5), dp(9), dp(5));
        saveBtn.setClickable(true);
        LinearLayout.LayoutParams lpSave = new LinearLayout.LayoutParams(-2, -2);
        lpSave.setMargins(dp(4), 0, dp(4), 0);
        infoHeaderRow.addView(saveBtn, lpSave);

        TextView selectBtn = new TextView(this);
        selectBtn.setText("Select");
        selectBtn.setTextSize(11.5f);
        selectBtn.setTypeface(null, Typeface.BOLD);
        selectBtn.setTextColor(Color.WHITE);
        selectBtn.setGravity(Gravity.CENTER);
        selectBtn.setSingleLine(true);
        selectBtn.setBackground(bg(purple, dp(14)));
        selectBtn.setPadding(dp(9), dp(5), dp(9), dp(5));
        selectBtn.setClickable(true);
        LinearLayout.LayoutParams lpSelect = new LinearLayout.LayoutParams(-2, -2);
        lpSelect.setMargins(0, 0, dp(4), 0);
        infoHeaderRow.addView(selectBtn, lpSelect);

        TextView deleteBtn = new TextView(this);
        deleteBtn.setText("Delete");
        deleteBtn.setTextSize(11.5f);
        deleteBtn.setTypeface(null, Typeface.BOLD);
        deleteBtn.setTextColor(Color.WHITE);
        deleteBtn.setGravity(Gravity.CENTER);
        deleteBtn.setSingleLine(true);
        deleteBtn.setBackground(bg(Color.rgb(220, 38, 38), dp(14)));
        deleteBtn.setPadding(dp(9), dp(5), dp(9), dp(5));
        deleteBtn.setClickable(true);
        infoHeaderRow.addView(deleteBtn, new LinearLayout.LayoutParams(-2, -2));

        layout.addView(infoHeaderRow);

        int navyColor = Color.rgb(18, 59, 104);
        GradientDrawable stdFieldBg = bg(Color.rgb(240, 243, 248), dp(6));
        stdFieldBg.setStroke(dp(1), Color.rgb(203, 213, 225));

        TextView lblName = new TextView(this);
        lblName.setText("పేరు *");
        lblName.setTextSize(13);
        applyUiFont(lblName, true);
        lblName.setTextColor(Color.BLACK);
        lblName.setPadding(0, dp(2), 0, dp(2));
        layout.addView(lblName);

        EditText inputName = new EditText(this);
        inputName.setHint("ఉదా: ఎమ్. బాలయ్య బాబు");
        inputName.setTextColor(Color.BLACK);
        applyUiFont(inputName, false);
        inputName.setSingleLine(true);
        inputName.setBackground(stdFieldBg.getConstantState().newDrawable().mutate());
        inputName.setPadding(dp(12), dp(9), dp(12), dp(9));
        layout.addView(inputName);

        TextView lblCommittee = new TextView(this);
        lblCommittee.setText("కమిటీ *");
        lblCommittee.setTextSize(13);
        applyUiFont(lblCommittee, true);
        lblCommittee.setTextColor(Color.BLACK);
        lblCommittee.setPadding(0, dp(8), 0, dp(2));
        layout.addView(lblCommittee);

        EditText inputCommittee = new EditText(this);
        inputCommittee.setHint("ఉదా: తాడిపత్రి కమిటీ");
        inputCommittee.setTextColor(Color.BLACK);
        applyUiFont(inputCommittee, false);
        inputCommittee.setSingleLine(true);
        inputCommittee.setBackground(stdFieldBg.getConstantState().newDrawable().mutate());
        inputCommittee.setPadding(dp(12), dp(9), dp(12), dp(9));
        layout.addView(inputCommittee);

        TextView lblPhone = new TextView(this);
        lblPhone.setText("ఫోన్ నంబరు *");
        lblPhone.setTextSize(13);
        applyUiFont(lblPhone, true);
        lblPhone.setTextColor(Color.BLACK);
        lblPhone.setPadding(0, dp(8), 0, dp(2));
        layout.addView(lblPhone);

        EditText inputPhone = new EditText(this);
        inputPhone.setHint("ఉదా: 9160377268");
        inputPhone.setTextColor(Color.BLACK);
        applyUiFont(inputPhone, false);
        inputPhone.setSingleLine(true);
        inputPhone.setInputType(InputType.TYPE_CLASS_PHONE);
        inputPhone.setBackground(stdFieldBg.getConstantState().newDrawable().mutate());
        inputPhone.setPadding(dp(12), dp(9), dp(12), dp(9));
        layout.addView(inputPhone);

        TextView lblAddress = new TextView(this);
        lblAddress.setText("కమిటీ చిరునామా *");
        lblAddress.setTextSize(13);
        applyUiFont(lblAddress, true);
        lblAddress.setTextColor(Color.BLACK);
        lblAddress.setPadding(0, dp(8), 0, dp(2));
        layout.addView(lblAddress);

        EditText inputAddress = new EditText(this);
        inputAddress.setHint("ఉదా: తాడిపత్రి");
        inputAddress.setTextColor(Color.BLACK);
        applyUiFont(inputAddress, false);
        inputAddress.setLines(2);
        inputAddress.setBackground(stdFieldBg.getConstantState().newDrawable().mutate());
        inputAddress.setPadding(dp(12), dp(9), dp(12), dp(9));
        layout.addView(inputAddress);

        TextView lblShippingAddress = new TextView(this);
        lblShippingAddress.setText("పంపవలసిన చిరునామా *");
        lblShippingAddress.setTextSize(13.5f);
        applyUiFont(lblShippingAddress, true);
        lblShippingAddress.setTextColor(navyColor);
        lblShippingAddress.setPadding(0, dp(8), 0, dp(2));
        layout.addView(lblShippingAddress);

        GradientDrawable shipFieldBg = bg(Color.rgb(238, 242, 248), dp(6));
        shipFieldBg.setStroke(dp(1), Color.rgb(160, 182, 212));
        EditText inputShippingAddress = new EditText(this);
        inputShippingAddress.setHint("ఉదా: గ్రంథములు పంపవలసిన చిరునామా");
        inputShippingAddress.setTextColor(Color.BLACK);
        applyUiFont(inputShippingAddress, false);
        inputShippingAddress.setLines(2);
        inputShippingAddress.setBackground(shipFieldBg);
        inputShippingAddress.setPadding(dp(12), dp(9), dp(12), dp(9));
        layout.addView(inputShippingAddress);

        saveBtn.setOnClickListener(v -> {
            String name = inputName.getText().toString().trim();
            String committee = inputCommittee.getText().toString().trim();
            String phone = inputPhone.getText().toString().trim();
            String address = inputAddress.getText().toString().trim();
            String shippingAddress = inputShippingAddress.getText().toString().trim();
            if (name.isEmpty()) {
                Toast.makeText(this, "సేవ్ చేయడానికి కనీసం పేరు నమోదు చేయండి", Toast.LENGTH_SHORT).show();
                return;
            }
            saveCustomerProfile(name, committee, phone, address, shippingAddress);
            Toast.makeText(this, "వివరాలు ఫోన్‌లో సేవ్ చేయబడ్డాయి (" + name + ")", Toast.LENGTH_SHORT).show();
        });

        selectBtn.setOnClickListener(v -> showSavedCustomerPopup(
                scrollView, infoHeaderRow,
                inputName, inputCommittee, inputPhone, inputAddress, inputShippingAddress
        ));

        deleteBtn.setOnClickListener(v -> showDeleteSavedCustomersDialog());

        builder.setView(scrollView);
        builder.setPositiveButton("PDF తయారు చేయండి", null);
        builder.setNegativeButton("రద్దు చేయండి", (dialog, which) -> dialog.dismiss());

        AlertDialog dialog = builder.create();
        dialog.show();

        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String name = inputName.getText().toString().trim();
            String committee = inputCommittee.getText().toString().trim();
            String phone = inputPhone.getText().toString().trim();
            String address = inputAddress.getText().toString().trim();
            String shippingAddress = inputShippingAddress.getText().toString().trim();

            int currentTotalQty = 0;
            for (ArrayList<Book> bList : langMap.values()) {
                for (Book b : bList) { if (b.qty > 0) currentTotalQty += b.qty; }
            }

            if (currentTotalQty == 0) {
                Toast.makeText(this, "దయచేసి కనీసం ఒక గ్రంథాన్ని ఎంచుకోండి", Toast.LENGTH_SHORT).show();
            } else if (name.isEmpty() || committee.isEmpty() || phone.isEmpty() || address.isEmpty() || shippingAddress.isEmpty()) {
                Toast.makeText(this, "దయచేసి అన్ని వివరాలను (పేరు, కమిటీ, ఫోన్ నంబరు, కమిటీ చిరునామా, పంపవలసిన చిరునామా) నమోదు చేయండి", Toast.LENGTH_SHORT).show();
            } else {
                dialog.dismiss();
                makePdf(name, committee, phone, address, shippingAddress);
            }
        });
    }

    ArrayList<JSONObject> loadSavedCustomerProfiles() {
        ArrayList<JSONObject> listProfiles = new ArrayList<>();
        SharedPreferences prefs = getSharedPreferences("igv_customer_profiles", MODE_PRIVATE);
        String raw = prefs.getString("profiles", "[]");
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject obj = arr.optJSONObject(i);
                if (obj != null && !obj.optString("name").trim().isEmpty()) {
                    listProfiles.add(obj);
                }
            }
        } catch (JSONException ignored) {}
        return listProfiles;
    }

    void writeSavedCustomerProfiles(List<JSONObject> listProfiles) {
        JSONArray arr = new JSONArray();
        for (JSONObject obj : listProfiles) {
            arr.put(obj);
        }
        getSharedPreferences("igv_customer_profiles", MODE_PRIVATE)
                .edit()
                .putString("profiles", arr.toString())
                .apply();
    }

    void saveCustomerProfile(String name, String committee, String phone, String address, String shippingAddress) {
        ArrayList<JSONObject> profiles = loadSavedCustomerProfiles();
        profiles.removeIf(obj -> name.equalsIgnoreCase(obj.optString("name").trim())
                && committee.equalsIgnoreCase(obj.optString("committee").trim()));
        try {
            JSONObject item = new JSONObject();
            item.put("name", name);
            item.put("committee", committee);
            item.put("phone", phone);
            item.put("address", address);
            item.put("shippingAddress", shippingAddress);
            profiles.add(0, item);
            writeSavedCustomerProfiles(profiles);
        } catch (JSONException ignored) {}
    }

    void showSavedCustomerPopup(ScrollView scrollView, View headerAnchor,
                                EditText inputName, EditText inputCommittee, EditText inputPhone,
                                EditText inputAddress, EditText inputShippingAddress) {
        ArrayList<JSONObject> profiles = loadSavedCustomerProfiles();
        if (profiles.isEmpty()) {
            Toast.makeText(this, "ఫోన్‌లో సేవ్ చేసిన వివరాలు ఏవీ లేవు", Toast.LENGTH_SHORT).show();
            return;
        }

        scrollView.smoothScrollTo(0, Math.max(0, headerAnchor.getTop() - dp(6)));
        inputName.post(() -> {
            int width = Math.max(inputName.getWidth(), dp(250));

            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            GradientDrawable cardBg = bg(Color.WHITE, dp(10));
            cardBg.setStroke(dp(1), Color.rgb(190, 200, 218));
            card.setBackground(cardBg);

            ScrollView listScroll = new ScrollView(this) {
                @Override
                protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
                    int mode = MeasureSpec.getMode(heightMeasureSpec);
                    int size = MeasureSpec.getSize(heightMeasureSpec);
                    int maxPx = dp(240);
                    if (mode == MeasureSpec.UNSPECIFIED || size > maxPx) {
                        heightMeasureSpec = MeasureSpec.makeMeasureSpec(maxPx, MeasureSpec.AT_MOST);
                    }
                    super.onMeasure(widthMeasureSpec, heightMeasureSpec);
                }
            };

            LinearLayout rowsLayout = new LinearLayout(this);
            rowsLayout.setOrientation(LinearLayout.VERTICAL);
            listScroll.addView(rowsLayout);
            card.addView(listScroll);

            PopupWindow popup = new PopupWindow(card, width, ViewGroup.LayoutParams.WRAP_CONTENT, true);
            popup.setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(Color.TRANSPARENT));
            popup.setOutsideTouchable(true);
            popup.setElevation(dp(8));
            popup.setInputMethodMode(PopupWindow.INPUT_METHOD_NOT_NEEDED);

            for (int i = 0; i < profiles.size(); i++) {
                JSONObject obj = profiles.get(i);

                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.VERTICAL);
                row.setPadding(dp(12), dp(9), dp(12), dp(9));
                row.setBackgroundColor(i % 2 == 0 ? Color.WHITE : Color.rgb(245, 247, 253));
                row.setClickable(true);

                TextView tvName = new TextView(this);
                tvName.setText(obj.optString("name"));
                tvName.setTextSize(14);
                tvName.setTypeface(null, Typeface.BOLD);
                tvName.setTextColor(Color.rgb(18, 59, 104));
                row.addView(tvName);

                StringBuilder subText = new StringBuilder();
                String pCommittee = obj.optString("committee");
                String pPhone = obj.optString("phone");
                if (!pCommittee.isEmpty()) subText.append(pCommittee);
                if (!pPhone.isEmpty()) {
                    if (subText.length() > 0) subText.append(" • ");
                    subText.append(pPhone);
                }
                if (subText.length() > 0) {
                    TextView tvSub = new TextView(this);
                    tvSub.setText(subText.toString());
                    tvSub.setTextSize(11.5f);
                    tvSub.setTextColor(Color.rgb(95, 103, 115));
                    row.addView(tvSub);
                }

                row.setOnClickListener(rv -> {
                    inputName.setText(obj.optString("name"));
                    inputName.setSelection(inputName.getText().length());
                    inputCommittee.setText(obj.optString("committee"));
                    inputPhone.setText(obj.optString("phone"));
                    inputAddress.setText(obj.optString("address"));
                    inputShippingAddress.setText(obj.optString("shippingAddress"));
                    popup.dismiss();
                });

                rowsLayout.addView(row);
                if (i < profiles.size() - 1) {
                    View rowSep = new View(this);
                    rowSep.setBackgroundColor(Color.rgb(226, 232, 240));
                    rowsLayout.addView(rowSep, new LinearLayout.LayoutParams(-1, dp(1)));
                }
            }

            popup.showAsDropDown(inputName, 0, dp(2));
        });
    }

    void showDeleteSavedCustomersDialog() {
        ArrayList<JSONObject> profiles = loadSavedCustomerProfiles();
        if (profiles.isEmpty()) {
            Toast.makeText(this, "ఫోన్‌లో సేవ్ చేసిన వివరాలు ఏవీ లేవు", Toast.LENGTH_SHORT).show();
            return;
        }

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(14), dp(8), dp(14), dp(4));

        LinearLayout topBar = new LinearLayout(this);
        topBar.setOrientation(LinearLayout.HORIZONTAL);
        topBar.setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable topBarBg = bg(Color.rgb(238, 242, 248), dp(8));
        topBarBg.setStroke(dp(1), Color.rgb(203, 213, 225));
        topBar.setBackground(topBarBg);
        topBar.setPadding(dp(8), dp(6), dp(12), dp(6));

        CheckBox cbSelectAll = new CheckBox(this);
        cbSelectAll.setText("Select All");
        cbSelectAll.setTextSize(13.5f);
        cbSelectAll.setTypeface(null, Typeface.BOLD);
        cbSelectAll.setTextColor(Color.rgb(18, 59, 104));
        topBar.addView(cbSelectAll, new LinearLayout.LayoutParams(0, -2, 1f));

        TextView tvSelCount = new TextView(this);
        tvSelCount.setText("0 / " + profiles.size());
        tvSelCount.setTextSize(12.5f);
        tvSelCount.setTypeface(null, Typeface.BOLD);
        tvSelCount.setTextColor(Color.rgb(95, 103, 115));
        topBar.addView(tvSelCount, new LinearLayout.LayoutParams(-2, -2));

        root.addView(topBar);

        LinearLayout listFrame = new LinearLayout(this);
        listFrame.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable frameBg = bg(Color.WHITE, dp(10));
        frameBg.setStroke(dp(1), Color.rgb(203, 213, 225));
        listFrame.setBackground(frameBg);
        LinearLayout.LayoutParams lpFrame = new LinearLayout.LayoutParams(-1, -2);
        lpFrame.setMargins(0, dp(8), 0, 0);

        ScrollView listScroll = new ScrollView(this) {
            @Override
            protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
                int mode = MeasureSpec.getMode(heightMeasureSpec);
                int size = MeasureSpec.getSize(heightMeasureSpec);
                int maxPx = dp(280);
                if (mode == MeasureSpec.UNSPECIFIED || size > maxPx) {
                    heightMeasureSpec = MeasureSpec.makeMeasureSpec(maxPx, MeasureSpec.AT_MOST);
                }
                super.onMeasure(widthMeasureSpec, heightMeasureSpec);
            }
        };

        LinearLayout rowsLayout = new LinearLayout(this);
        rowsLayout.setOrientation(LinearLayout.VERTICAL);
        listScroll.addView(rowsLayout);
        listFrame.addView(listScroll);
        root.addView(listFrame, lpFrame);

        boolean[] selectedFlags = new boolean[profiles.size()];
        CheckBox[] rowBoxes = new CheckBox[profiles.size()];
        final boolean[] syncLock = {false};
        final android.widget.Button[] posBtnHolder = new android.widget.Button[1];

        Runnable updateSelectionUi = () -> {
            int selCount = 0;
            for (boolean f : selectedFlags) if (f) selCount++;
            syncLock[0] = true;
            cbSelectAll.setChecked(selCount == selectedFlags.length && selectedFlags.length > 0);
            syncLock[0] = false;
            tvSelCount.setText(selCount + " / " + selectedFlags.length);
            if (posBtnHolder[0] != null) {
                posBtnHolder[0].setText(selCount > 0 ? "Delete (" + selCount + ")" : "Delete");
            }
        };

        for (int i = 0; i < profiles.size(); i++) {
            final int idx = i;
            JSONObject obj = profiles.get(idx);

            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(8), dp(9), dp(10), dp(9));
            row.setBackgroundColor(idx % 2 == 0 ? Color.WHITE : Color.rgb(245, 247, 253));
            row.setClickable(true);

            CheckBox cb = new CheckBox(this);
            rowBoxes[idx] = cb;
            cb.setOnCheckedChangeListener((buttonView, isChecked) -> {
                selectedFlags[idx] = isChecked;
                if (!syncLock[0]) {
                    updateSelectionUi.run();
                }
            });
            row.addView(cb);

            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setPadding(dp(4), 0, 0, 0);

            TextView tvName = new TextView(this);
            tvName.setText(obj.optString("name"));
            tvName.setTextSize(14.5f);
            tvName.setTypeface(null, Typeface.BOLD);
            tvName.setTextColor(Color.rgb(18, 59, 104));
            col.addView(tvName);

            StringBuilder subText = new StringBuilder();
            String pCommittee = obj.optString("committee");
            String pPhone = obj.optString("phone");
            if (!pCommittee.isEmpty()) subText.append(pCommittee);
            if (!pPhone.isEmpty()) {
                if (subText.length() > 0) subText.append(" • ");
                subText.append(pPhone);
            }
            if (subText.length() > 0) {
                TextView tvSub = new TextView(this);
                tvSub.setText(subText.toString());
                tvSub.setTextSize(12);
                tvSub.setTextColor(Color.rgb(95, 103, 115));
                col.addView(tvSub);
            }

            row.addView(col, new LinearLayout.LayoutParams(0, -2, 1f));
            row.setOnClickListener(rv -> cb.toggle());

            rowsLayout.addView(row);
            if (idx < profiles.size() - 1) {
                View rowSep = new View(this);
                rowSep.setBackgroundColor(Color.rgb(226, 232, 240));
                rowsLayout.addView(rowSep, new LinearLayout.LayoutParams(-1, dp(1)));
            }
        }

        cbSelectAll.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (syncLock[0]) return;
            syncLock[0] = true;
            for (int i = 0; i < selectedFlags.length; i++) {
                selectedFlags[i] = isChecked;
                rowBoxes[i].setChecked(isChecked);
            }
            syncLock[0] = false;
            updateSelectionUi.run();
        });

        AlertDialog dlg = new AlertDialog.Builder(this)
                .setTitle("సేవ్ చేసిన వివరాలు తొలగించండి")
                .setView(root)
                .setNegativeButton("రద్దు చేయండి", (d, w) -> d.dismiss())
                .setPositiveButton("Delete", null)
                .create();

        dlg.setOnShowListener(d -> {
            android.widget.Button posBtn = dlg.getButton(AlertDialog.BUTTON_POSITIVE);
            posBtnHolder[0] = posBtn;
            posBtn.setTextColor(Color.rgb(220, 38, 38));
            posBtn.setTypeface(null, Typeface.BOLD);
            updateSelectionUi.run();
            posBtn.setOnClickListener(pv -> {
                int deleted = 0;
                for (int i = profiles.size() - 1; i >= 0; i--) {
                    if (selectedFlags[i]) {
                        profiles.remove(i);
                        deleted++;
                    }
                }
                if (deleted == 0) {
                    Toast.makeText(this, "తొలగించడానికి కనీసం ఒక పేరును ఎంచుకోండి", Toast.LENGTH_SHORT).show();
                    return;
                }
                writeSavedCustomerProfiles(profiles);
                Toast.makeText(
                        this,
                        profiles.isEmpty()
                                ? "అన్ని సేవ్ చేసిన వివరాలు తొలగించబడ్డాయి"
                                : "ఎంపిక చేసిన " + deleted + " వివరాలు తొలగించబడ్డాయి",
                        Toast.LENGTH_SHORT
                ).show();
                dlg.dismiss();
            });
        });

        dlg.show();
    }

    void refreshCartView(LinearLayout cartContainer, TextView cartTotalTxt) {
        cartContainer.removeAllViews();
        int grandTotal = 0;
        int totalCartCount = 0;

        for (int i = 0; i < langKeys.length; i++) {
            String lang = langKeys[i];
            ArrayList<Book> bList = langMap.get(lang);
            if (bList == null) continue;

            boolean sectionHeaderDrawn = false;
            String langDisplayName = languages[i].replace("\u200E", "").replace("\u200F", "").trim();

            for (Book b : bList) {
                if (b.qty > 0) {
                    totalCartCount++;
                    final Book f = b;
                    int bookTotal = b.qty * b.price;
                    grandTotal += bookTotal;

                    // Language Section Banner Header in Cart Popup
                    if (!sectionHeaderDrawn) {
                        TextView langBanner = new TextView(this);
                        langBanner.setText(String.format("భాష: %s", langDisplayName));
                        langBanner.setTextSize(13);
                        applyUiFont(langBanner, true);
                        langBanner.setTextColor(Color.rgb(255, 215, 0)); // Bright Yellow text
                        langBanner.setGravity(Gravity.CENTER); // Central alignment
                        langBanner.setBackground(bg(Color.rgb(18, 59, 104), dp(4))); // Dark Navy background
                        langBanner.setPadding(dp(8), dp(6), dp(8), dp(6));

                        LinearLayout.LayoutParams lpBanner = new LinearLayout.LayoutParams(-1, -2);
                        lpBanner.setMargins(0, dp(8), 0, dp(4));
                        cartContainer.addView(langBanner, lpBanner);

                        sectionHeaderDrawn = true;
                    }

                    LinearLayout itemRow = new LinearLayout(this);
                    itemRow.setOrientation(LinearLayout.HORIZONTAL);
                    itemRow.setGravity(Gravity.CENTER_VERTICAL);
                    itemRow.setPadding(dp(6), dp(6), dp(6), dp(6));
                    itemRow.setBackground(bg(Color.rgb(245, 247, 252), dp(6)));

                    LinearLayout.LayoutParams lpRow = new LinearLayout.LayoutParams(-1, -2);
                    lpRow.setMargins(0, dp(3), 0, dp(3));
                    itemRow.setLayoutParams(lpRow);

                    // Book name in its language's unique text color (Non-red)
                    TextView nameTv = new TextView(this);
                    nameTv.setText(b.name);
                    nameTv.setTextSize(12.5f);
                    if (i == 0) applyUiFont(nameTv, true);
                    else nameTv.setTypeface(null, Typeface.BOLD);
                    nameTv.setTextColor(langColors[i]); // Distinct language color
                    itemRow.addView(nameTv, new LinearLayout.LayoutParams(0, -2, 1f));

                    // Qty Controls (- qv +)
                    LinearLayout qtyBox = new LinearLayout(this);
                    qtyBox.setGravity(Gravity.CENTER);

                    TextView minus = new TextView(this);
                    minus.setText("−");
                    minus.setTextSize(15);
                    minus.setTypeface(null, Typeface.BOLD);
                    minus.setTextColor(Color.WHITE);
                    minus.setGravity(Gravity.CENTER);
                    minus.setBackground(bg(Color.rgb(220, 38, 38), dp(11)));
                    minus.setClickable(true);

                    TextView qv = tv("" + b.qty, Color.rgb(20, 35, 60));
                    qv.setTypeface(null, Typeface.BOLD);
                    qv.setGravity(Gravity.CENTER);

                    TextView plus = new TextView(this);
                    plus.setText("+");
                    plus.setTextSize(15);
                    plus.setTypeface(null, Typeface.BOLD);
                    plus.setTextColor(Color.WHITE);
                    plus.setGravity(Gravity.CENTER);
                    plus.setBackground(bg(Color.rgb(22, 163, 74), dp(11)));
                    plus.setClickable(true);

                    qtyBox.addView(minus, new LinearLayout.LayoutParams(dp(23), dp(23)));
                    qtyBox.addView(qv, new LinearLayout.LayoutParams(dp(22), dp(23)));
                    qtyBox.addView(plus, new LinearLayout.LayoutParams(dp(23), dp(23)));
                    itemRow.addView(qtyBox);

                    TextView priceTv = tv("₹" + bookTotal, purple);
                    priceTv.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
                    priceTv.setTypeface(null, Typeface.BOLD);
                    itemRow.addView(priceTv, new LinearLayout.LayoutParams(dp(62), -2));

                    TextView delBtn = new TextView(this);
                    delBtn.setText("🗑");
                    delBtn.setTextSize(13);
                    delBtn.setGravity(Gravity.CENTER);
                    delBtn.setPadding(dp(6), 0, dp(2), 0);
                    delBtn.setClickable(true);
                    itemRow.addView(delBtn);

                    minus.setOnClickListener(v -> {
                        if (f.qty > 0) f.qty--;
                        updateTotals();
                        render(search.getText().toString());
                        refreshCartView(cartContainer, cartTotalTxt);
                    });

                    plus.setOnClickListener(v -> {
                        f.qty++;
                        updateTotals();
                        render(search.getText().toString());
                        refreshCartView(cartContainer, cartTotalTxt);
                    });

                    delBtn.setOnClickListener(v -> {
                        f.qty = 0;
                        updateTotals();
                        render(search.getText().toString());
                        refreshCartView(cartContainer, cartTotalTxt);
                    });

                    cartContainer.addView(itemRow);
                }
            }
        }

        if (totalCartCount == 0) {
            TextView emptyTv = new TextView(this);
            emptyTv.setText("ఎంపిక చేసిన గ్రంథములు ఏవీ లేవు");
            emptyTv.setTextSize(13);
            emptyTv.setTextColor(Color.GRAY);
            emptyTv.setGravity(Gravity.CENTER);
            emptyTv.setPadding(0, dp(12), 0, dp(12));
            cartContainer.addView(emptyTv);
        }

        cartTotalTxt.setText("మొత్తం వెల: ₹" + String.format(Locale.US, "%,d", grandTotal) + ".00");
    }

    @SuppressWarnings("deprecation")
    void makePdf(String name, String committee, String phone, String address, String shippingAddress) {
        ProgressDialog pd = new ProgressDialog(this);
        pd.setMessage("PDF తయారు చేయబడుతోంది...");
        pd.setCancelable(false);
        pd.show();

        new Thread(() -> {
            try {
                File dir = new File(getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), "IGV");
                if (!dir.exists()) {
                    dir.mkdirs();
                }
                File file = new File(dir, "IGV_గ్రంథముల_జాబితా.pdf");

                PdfDocument doc = new PdfDocument();
                int W = 400; // Mobile-screen fitted receipt width (pt)
                String dateStr = new SimpleDateFormat("dd/MM/yyyy, hh:mm a", Locale.US).format(new Date());
                int H = Math.max(220, layoutMobileReceiptPdf(null, W, name, committee, phone, address, shippingAddress, dateStr));
                PdfDocument.PageInfo pi = new PdfDocument.PageInfo.Builder(W, H, 1).create();
                PdfDocument.Page p = doc.startPage(pi);
                layoutMobileReceiptPdf(p.getCanvas(), W, name, committee, phone, address, shippingAddress, dateStr);
                doc.finishPage(p);

                FileOutputStream out = new FileOutputStream(file);
                doc.writeTo(out);
                out.close();
                doc.close();

                // Share using FileProvider
                Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".provider", file);
                Intent in = new Intent(Intent.ACTION_SEND);
                in.setType("application/pdf");
                in.putExtra(Intent.EXTRA_STREAM, uri);
                in.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

                runOnUiThread(() -> {
                    if (pd.isShowing()) pd.dismiss();
                    try {
                        startActivity(Intent.createChooser(in, "PDF పంచుకోండి"));
                    } catch (Exception ex) {
                        Toast.makeText(this, "PDF తయారైంది: " + file.getAbsolutePath(), Toast.LENGTH_LONG).show();
                    }
                });

            } catch (Exception e) {
                runOnUiThread(() -> {
                    if (pd.isShowing()) pd.dismiss();
                    Toast.makeText(this, "PDF తయారీలో సమస్య: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
            }
        }).start();
    }

    int countActiveLanguages() {
        int activeLanguagesCount = 0;
        for (String key : langKeys) {
            ArrayList<Book> bList = langMap.get(key);
            if (bList != null) {
                for (Book b : bList) {
                    if (b.qty > 0) {
                        activeLanguagesCount++;
                        break;
                    }
                }
            }
        }
        return activeLanguagesCount;
    }

    static StaticLayout makeStaticLayout(CharSequence text, TextPaint paint, int width, Layout.Alignment align) {
        return StaticLayout.Builder.obtain(text, 0, text.length(), paint, Math.max(1, width))
                .setAlignment(align)
                .setIncludePad(true)
                .build();
    }

    static void drawStaticLayout(Canvas c, StaticLayout layout, float x, float y) {
        if (c == null) return;
        c.save();
        c.translate(x, y);
        layout.draw(c);
        c.restore();
    }

    static CharSequence boldLabelLine(String label, String value) {
        SpannableStringBuilder ssb = new SpannableStringBuilder();
        ssb.append(label);
        ssb.setSpan(new android.text.style.StyleSpan(Typeface.BOLD), 0, label.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        ssb.append(value == null ? "" : value);
        return ssb;
    }

    /**
     * Lays out customer & shipping address section aligned flush with the books table (tableM .. W-tableM).
     * "వివరములు:" and "పంపవలసిన చిరునామా:" share the same bold navy style; all other fields render in crisp black.
     */
    int drawReceiptCustomerInfo(Canvas c, int W, int y, int tableM, int tableW,
                                String name, String committee, String phone, String address,
                                String shippingAddress, String dateStr,
                                Paint pBold, Paint pDate, TextPaint tpInfo) {
        int navy = Color.rgb(18, 59, 104);
        int tableRight = tableM + tableW;
        String ship = shippingAddress == null ? "" : shippingAddress.trim();

        if (ship.isEmpty()) {
            if (c != null) {
                c.drawText("వివరములు:", tableM, y + 10, pBold);
                c.drawText("తేదీ: " + dateStr, tableRight, y + 10, pDate);
            }
            y += 15;

            StaticLayout infoRow1 = makeStaticLayout("పేరు: " + name + "   |   కమిటీ: " + committee, tpInfo, tableW, Layout.Alignment.ALIGN_NORMAL);
            drawStaticLayout(c, infoRow1, tableM, y);
            y += infoRow1.getHeight() + 2;

            StaticLayout infoRow2 = makeStaticLayout("ఫోన్: " + phone + "   |   కమిటీ చిరునామా: " + address, tpInfo, tableW, Layout.Alignment.ALIGN_NORMAL);
            drawStaticLayout(c, infoRow2, tableM, y);
            y += infoRow2.getHeight() + 7;
            return y;
        }

        // Split aligned Customer Details (left) & Date/Time + Compulsory Dispatch Address (right)
        int midX = W / 2;
        int leftW = midX - tableM - 9;
        int rightX = midX + 9;
        int rightW = tableRight - rightX;
        int blockStartY = y;

        if (c != null) {
            c.drawText("వివరములు:", tableM, y + 10, pBold);
        }
        int leftY = y + 15;
        CharSequence[] leftLines = {
                boldLabelLine("పేరు: ", name),
                boldLabelLine("కమిటీ: ", committee),
                boldLabelLine("ఫోన్: ", phone),
                boldLabelLine("కమిటీ చిరునామా: ", address)
        };
        for (int idx = 0; idx < leftLines.length; idx++) {
            StaticLayout rowLayout = makeStaticLayout(leftLines[idx], tpInfo, leftW, Layout.Alignment.ALIGN_NORMAL);
            drawStaticLayout(c, rowLayout, tableM, leftY);
            leftY += rowLayout.getHeight() + (idx < leftLines.length - 1 ? 2 : 0);
        }

        Paint pDateLeft = new Paint(pDate);
        pDateLeft.setTextAlign(Paint.Align.LEFT);
        if (c != null) {
            c.drawText("తేదీ: " + dateStr, rightX, y + 10, pDateLeft);
        }
        int rightY = y + 15;

        TextPaint tpShipLabel = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        applyPdfFont(tpShipLabel, true);
        tpShipLabel.setTextSize(10f);
        tpShipLabel.setColor(navy);

        StaticLayout shipLblLayout = makeStaticLayout("పంపవలసిన చిరునామా:", tpShipLabel, rightW - 12, Layout.Alignment.ALIGN_NORMAL);
        StaticLayout shipValLayout = makeStaticLayout(ship, tpInfo, rightW - 12, Layout.Alignment.ALIGN_NORMAL);
        int shipCardH = 5 + shipLblLayout.getHeight() + 2 + shipValLayout.getHeight() + 5;

        if (c != null) {
            Paint pShipBg = new Paint();
            pShipBg.setColor(Color.rgb(244, 247, 252));
            c.drawRect(rightX, rightY, tableRight, rightY + shipCardH, pShipBg);

            Paint pShipStroke = new Paint(Paint.ANTI_ALIAS_FLAG);
            pShipStroke.setStyle(Paint.Style.STROKE);
            pShipStroke.setColor(Color.rgb(203, 213, 225));
            pShipStroke.setStrokeWidth(0.9f);
            c.drawRect(rightX, rightY, tableRight, rightY + shipCardH, pShipStroke);
        }

        drawStaticLayout(c, shipLblLayout, rightX + 6, rightY + 5);
        drawStaticLayout(c, shipValLayout, rightX + 6, rightY + 5 + shipLblLayout.getHeight() + 2);
        rightY += shipCardH;

        int blockEndY = Math.max(leftY, rightY) + 8;
        if (c != null) {
            Paint pHalfDiv = new Paint(Paint.ANTI_ALIAS_FLAG);
            pHalfDiv.setColor(Color.rgb(203, 213, 225));
            pHalfDiv.setStrokeWidth(0.9f);
            c.drawLine(midX, blockStartY, midX, blockEndY - 3, pHalfDiv);
        }
        return blockEndY;
    }

    int layoutMobileReceiptPdf(Canvas c, int W, String name, String committee, String phone, String address, String shippingAddress, String dateStr) {
        int navy = Color.rgb(18, 59, 104);
        int M = 12;
        int contentW = W - 2 * M;

        // Aligned geometry: Customer Info, 5-Col Books List Table & Grand Total all span tableM..tableRight (20..380)
        int tableM = 20;
        int tableRight = W - tableM;         // 380
        int tableW = W - 2 * tableM;         // 360
        int tColSep1 = tableM + 32;          // 52 (క్ర.సం width = 32)
        int tNoCenterX = (tableM + tColSep1) / 2; // 36
        int tNameX = tColSep1 + 7;           // 59
        int tColSep2 = tColSep1 + 180;       // 232 (గ్రంథం పేరు width = 180)
        int tNameW = tColSep2 - tNameX - 6;  // 167
        int tColSep3 = tColSep2 + 46;        // 278 (ధర width = 46)
        int tPriceRightX = tColSep3 - 6;     // 272
        int tColSep4 = tColSep3 + 44;        // 322 (సంఖ్య width = 44)
        int tQtyCenterX = (tColSep3 + tColSep4) / 2; // 300
        int tTotalRightX = tableRight - 6;   // 374 (మొత్తం width = 58)

        if (c != null) c.drawColor(Color.WHITE);

        TextPaint tpTitle = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        applyPdfFont(tpTitle, true);
        tpTitle.setTextSize(16f);
        tpTitle.setColor(navy);

        TextPaint tpSub = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        applyPdfFont(tpSub, true);
        tpSub.setTextSize(9.2f);
        tpSub.setColor(green);

        TextPaint tpInfo = new TextPaint(Paint.ANTI_ALIAS_FLAG);
        applyPdfFont(tpInfo, false);
        tpInfo.setTextSize(9.2f);
        tpInfo.setColor(Color.BLACK);

        Paint pBold = new Paint(Paint.ANTI_ALIAS_FLAG);
        applyPdfFont(pBold, true);
        pBold.setTextSize(10f);
        pBold.setColor(navy);

        Paint pDate = new Paint(Paint.ANTI_ALIAS_FLAG);
        applyPdfFont(pDate, false);
        pDate.setTextSize(8.5f);
        pDate.setTextAlign(Paint.Align.RIGHT);
        pDate.setColor(Color.BLACK);

        Paint pLine = new Paint(Paint.ANTI_ALIAS_FLAG);
        pLine.setColor(Color.rgb(200, 200, 200));
        pLine.setStrokeWidth(1f);

        Paint pTableBorder = new Paint(Paint.ANTI_ALIAS_FLAG);
        pTableBorder.setColor(Color.rgb(203, 213, 225));
        pTableBorder.setStrokeWidth(0.9f);

        Paint pColHairline = new Paint(Paint.ANTI_ALIAS_FLAG);
        pColHairline.setColor(Color.rgb(220, 227, 238));
        pColHairline.setStrokeWidth(0.7f);

        Paint pHdrHairline = new Paint(Paint.ANTI_ALIAS_FLAG);
        pHdrHairline.setColor(Color.argb(65, 255, 255, 255));
        pHdrHairline.setStrokeWidth(0.7f);

        Paint pAltRow = new Paint();
        pAltRow.setColor(Color.rgb(245, 248, 253));

        int y = 14;

        // Document Title & Subtitle
        StaticLayout titleLayout = makeStaticLayout("ఇందూ జ్ఞానవేదిక ప్రచురణలు", tpTitle, contentW, Layout.Alignment.ALIGN_CENTER);
        drawStaticLayout(c, titleLayout, M, y);
        y += titleLayout.getHeight() + 2;

        StaticLayout subLayout = makeStaticLayout("“త్రైత సిద్ధాంత ఆధ్యాత్మిక గ్రంథములు మానవ జీవితమునకు గొప్ప వెలుగు”", tpSub, contentW, Layout.Alignment.ALIGN_CENTER);
        drawStaticLayout(c, subLayout, M, y);
        y += subLayout.getHeight() + 6;

        if (c != null) c.drawLine(tableM, y, tableRight, y, pLine);
        y += 8;

        // Aligned Customer & Shipping Address Section (tableM .. tableRight)
        y = drawReceiptCustomerInfo(c, W, y, tableM, tableW, name, committee, phone, address, shippingAddress, dateStr, pBold, pDate, tpInfo);

        if (c != null) c.drawLine(tableM, y, tableRight, y, pLine);
        y += 10;

        int grandTotal = 0;
        int grandCount = 0;
        int serialNo = 1;

        int activeLanguagesCount = countActiveLanguages();

        Paint pLangBg = new Paint();
        pLangBg.setColor(navy);

        Paint pLangTxt = new Paint(Paint.ANTI_ALIAS_FLAG);
        applyPdfFont(pLangTxt, true);
        pLangTxt.setTextSize(10f);
        pLangTxt.setTextAlign(Paint.Align.CENTER);
        pLangTxt.setColor(Color.rgb(255, 215, 0));

        Paint pHeaderBg = new Paint();
        pHeaderBg.setColor(purple);

        Paint pHeaderLeft = new Paint(Paint.ANTI_ALIAS_FLAG);
        applyPdfFont(pHeaderLeft, true);
        pHeaderLeft.setTextSize(8.7f);
        pHeaderLeft.setColor(Color.WHITE);

        Paint pHeaderCenter = new Paint(pHeaderLeft);
        pHeaderCenter.setTextAlign(Paint.Align.CENTER);

        Paint pHeaderRight = new Paint(pHeaderLeft);
        pHeaderRight.setTextAlign(Paint.Align.RIGHT);

        for (int i = 0; i < langKeys.length; i++) {
            ArrayList<Book> bList = langMap.get(langKeys[i]);
            if (bList == null) continue;

            int langSubTotal = 0;
            int langSubCount = 0;
            boolean sectionHeaderDrawn = false;
            int sectionRowsTopY = 0;
            int rowIdx = 0;
            int pdfLangColor = langColors[i];
            String pdfLangHeader = pdfLangTitles[i];

            TextPaint tpRowName = new TextPaint(Paint.ANTI_ALIAS_FLAG);
            if (i == 0) applyPdfFont(tpRowName, true);
            else tpRowName.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
            tpRowName.setTextSize(9.1f);
            tpRowName.setColor(pdfLangColor);

            Paint pRowCenter = new Paint(Paint.ANTI_ALIAS_FLAG);
            if (i == 0) applyPdfFont(pRowCenter, true);
            else pRowCenter.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
            pRowCenter.setTextSize(9.1f);
            pRowCenter.setTextAlign(Paint.Align.CENTER);
            pRowCenter.setColor(pdfLangColor);

            Paint pRowRight = new Paint(Paint.ANTI_ALIAS_FLAG);
            if (i == 0) applyPdfFont(pRowRight, true);
            else pRowRight.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
            pRowRight.setTextSize(9.1f);
            pRowRight.setTextAlign(Paint.Align.RIGHT);
            pRowRight.setColor(pdfLangColor);

            for (Book b : bList) {
                if (b.qty <= 0) continue;

                if (!sectionHeaderDrawn) {
                    if (c != null) {
                        c.drawRect(tableM, y, tableRight, y + 19, pLangBg);
                        c.drawText(pdfLangHeader, W / 2f, y + 13.5f, pLangTxt);
                    }
                    y += 19;

                    if (c != null) {
                        c.drawRect(tableM, y, tableRight, y + 19, pHeaderBg);
                        c.drawText("క్ర.సం", tNoCenterX, y + 13.5f, pHeaderCenter);
                        c.drawText("గ్రంథం పేరు", tNameX, y + 13.5f, pHeaderLeft);
                        c.drawText("ధర", tPriceRightX, y + 13.5f, pHeaderRight);
                        c.drawText("సంఖ్య", tQtyCenterX, y + 13.5f, pHeaderCenter);
                        c.drawText("మొత్తం", tTotalRightX, y + 13.5f, pHeaderRight);
                        c.drawLine(tColSep1, y, tColSep1, y + 19, pHdrHairline);
                        c.drawLine(tColSep2, y, tColSep2, y + 19, pHdrHairline);
                        c.drawLine(tColSep3, y, tColSep3, y + 19, pHdrHairline);
                        c.drawLine(tColSep4, y, tColSep4, y + 19, pHdrHairline);
                    }
                    y += 19;
                    sectionRowsTopY = y;
                    sectionHeaderDrawn = true;
                }

                int rowTotal = b.qty * b.price;
                langSubTotal += rowTotal;
                langSubCount += b.qty;
                grandTotal += rowTotal;
                grandCount += b.qty;

                StaticLayout nameLayout = makeStaticLayout(b.name, tpRowName, tNameW, Layout.Alignment.ALIGN_NORMAL);
                int rowBoxH = nameLayout.getHeight() + 10;

                if (c != null) {
                    if (rowIdx % 2 == 1) {
                        c.drawRect(tableM, y, tableRight, y + rowBoxH, pAltRow);
                    }
                    float baseY = y + 5 + nameLayout.getLineBaseline(0);
                    c.drawText(String.valueOf(serialNo), tNoCenterX, baseY, pRowCenter);
                    drawStaticLayout(c, nameLayout, tNameX, y + 5);
                    c.drawText("₹" + b.price, tPriceRightX, baseY, pRowRight);
                    c.drawText(String.valueOf(b.qty), tQtyCenterX, baseY, pRowCenter);
                    c.drawText("₹" + rowTotal, tTotalRightX, baseY, pRowRight);
                    c.drawLine(tableM, y + rowBoxH, tableRight, y + rowBoxH, pTableBorder);
                }
                serialNo++;
                rowIdx++;
                y += rowBoxH;
            }

            if (sectionHeaderDrawn && c != null) {
                c.drawLine(tableM, sectionRowsTopY, tableM, y, pTableBorder);
                c.drawLine(tableRight, sectionRowsTopY, tableRight, y, pTableBorder);
                c.drawLine(tColSep1, sectionRowsTopY, tColSep1, y, pColHairline);
                c.drawLine(tColSep2, sectionRowsTopY, tColSep2, y, pColHairline);
                c.drawLine(tColSep3, sectionRowsTopY, tColSep3, y, pColHairline);
                c.drawLine(tColSep4, sectionRowsTopY, tColSep4, y, pColHairline);
            }

            if (sectionHeaderDrawn && activeLanguagesCount > 1) {
                y += 4;
                if (c != null) {
                    Paint pSubBg = new Paint();
                    pSubBg.setColor(Color.rgb(236, 253, 245));
                    c.drawRect(tableM, y, tableRight, y + 20, pSubBg);

                    Paint pSubBorder = new Paint(Paint.ANTI_ALIAS_FLAG);
                    pSubBorder.setStyle(Paint.Style.STROKE);
                    pSubBorder.setColor(Color.rgb(167, 243, 208));
                    pSubBorder.setStrokeWidth(0.9f);
                    c.drawRect(tableM, y, tableRight, y + 20, pSubBorder);

                    Paint pSubLeft = new Paint(Paint.ANTI_ALIAS_FLAG);
                    applyPdfFont(pSubLeft, true);
                    pSubLeft.setTextSize(9.5f);
                    pSubLeft.setColor(green);

                    Paint pSubRight = new Paint(pSubLeft);
                    pSubRight.setTextAlign(Paint.Align.RIGHT);

                    c.drawText(pdfLangHeader + " మొత్తం: " + langSubCount + " గ్రంథములు", tableM + 10, y + 14, pSubLeft);
                    c.drawText("₹" + String.format(Locale.US, "%,d", langSubTotal) + ".00", tableRight - 10, y + 14, pSubRight);
                }
                y += 28;
            } else if (sectionHeaderDrawn) {
                y += 8;
            }
        }

        // Grand Total Box aligned flush with table (tableM .. tableRight)
        Paint pGrandLeft = new Paint(Paint.ANTI_ALIAS_FLAG);
        applyPdfFont(pGrandLeft, true);
        pGrandLeft.setTextSize(9.8f);
        pGrandLeft.setColor(purple);

        Paint pGrandRight = new Paint(pGrandLeft);
        pGrandRight.setTextAlign(Paint.Align.RIGHT);

        String grandCountStr = "మొత్తం అన్ని గ్రంథములు: " + grandCount;
        String grandTotalStr = "మొత్తం వెల: ₹" + String.format(Locale.US, "%,d", grandTotal) + ".00";
        boolean singleGrandRow = pGrandLeft.measureText(grandCountStr) + pGrandRight.measureText(grandTotalStr) + 28 <= tableW;
        int boxH = singleGrandRow ? 25 : 40;

        if (c != null) {
            Paint pTotalBg = new Paint();
            pTotalBg.setColor(Color.rgb(243, 238, 255));
            c.drawRect(tableM, y, tableRight, y + boxH, pTotalBg);

            Paint pTotalBorder = new Paint(Paint.ANTI_ALIAS_FLAG);
            pTotalBorder.setStyle(Paint.Style.STROKE);
            pTotalBorder.setColor(Color.rgb(196, 181, 253));
            pTotalBorder.setStrokeWidth(0.9f);
            c.drawRect(tableM, y, tableRight, y + boxH, pTotalBorder);

            if (singleGrandRow) {
                c.drawText(grandCountStr, tableM + 10, y + 16.5f, pGrandLeft);
                c.drawText(grandTotalStr, tableRight - 10, y + 16.5f, pGrandRight);
            } else {
                c.drawText(grandCountStr, tableM + 10, y + 15, pGrandLeft);
                c.drawText(grandTotalStr, tableRight - 10, y + 32, pGrandRight);
            }
        }

        y += boxH + 14;
        return y;
    }

    int dp(int n) {
        return (int) (n * getResources().getDisplayMetrics().density + .5f);
    }
}
