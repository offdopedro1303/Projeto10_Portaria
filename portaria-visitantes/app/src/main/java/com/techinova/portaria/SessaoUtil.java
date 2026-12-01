package com.techinova.portaria;

import android.app.Activity;
import android.content.Intent;

import com.google.firebase.auth.FirebaseAuth;

/** NC1: encerra a sessão e volta para o login. */
public final class SessaoUtil {

    private SessaoUtil() {}

    public static void sair(Activity activity) {
        FirebaseAuth.getInstance().signOut();
        Intent intent = new Intent(activity, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        activity.startActivity(intent);
        activity.finish();
    }
}
