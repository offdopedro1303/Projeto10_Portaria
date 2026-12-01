package com.techinova.portaria;

import com.google.firebase.Timestamp;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/**
 * Datas e horários da portaria. Tudo é calculado no fuso de Brasília
 * (America/Sao_Paulo), o mesmo usado pelas regras do Firestore (UTC-3).
 */
public final class Datas {

    private static final TimeZone FUSO = TimeZone.getTimeZone("America/Sao_Paulo");

    private Datas() {}

    /** Data de hoje no formato yyyy-MM-dd (fuso de Brasília). */
    public static String hoje() {
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        f.setTimeZone(FUSO);
        return f.format(new Date());
    }

    /** Meia-noite de hoje (Brasília) como Calendar no fuso do aparelho, para o DatePicker. */
    public static long inicioDeHojeParaPicker() {
        Calendar br = Calendar.getInstance(FUSO);
        Calendar local = Calendar.getInstance();
        local.clear();
        local.set(br.get(Calendar.YEAR), br.get(Calendar.MONTH), br.get(Calendar.DAY_OF_MONTH), 0, 0, 0);
        return local.getTimeInMillis();
    }

    /** "2026-11-12" -> "12/11/2026" */
    public static String formatarData(String iso) {
        if (iso == null || iso.length() != 10) return iso == null ? "" : iso;
        return iso.substring(8, 10) + "/" + iso.substring(5, 7) + "/" + iso.substring(0, 4);
    }

    /** Timestamp -> "HH:mm" (Brasília). Nulo vira "--:--" (ex.: escrita ainda pendente). */
    public static String formatarHora(Timestamp ts) {
        if (ts == null) return "--:--";
        SimpleDateFormat f = new SimpleDateFormat("HH:mm", Locale.US);
        f.setTimeZone(FUSO);
        return f.format(ts.toDate());
    }
}
