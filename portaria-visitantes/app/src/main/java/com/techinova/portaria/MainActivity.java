package com.techinova.portaria;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

/**
 * Tela de roteamento (splash):
 * - NC1: sessão persistente (se já há usuário logado, não pede login);
 * - NC4: lê usuarios/{uid}.perfil para decidir qual tela abrir.
 * Falha de rede NÃO encerra a sessão: mostra "Tentar novamente".
 */
public class MainActivity extends AppCompatActivity {

    private View progress;
    private TextView tvMsg;
    private MaterialButton btnTentar, btnSair;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        progress = findViewById(R.id.progress);
        tvMsg = findViewById(R.id.tvMsg);
        btnTentar = findViewById(R.id.btnTentar);
        btnSair = findViewById(R.id.btnSairSplash);

        btnTentar.setOnClickListener(v -> rotear());
        btnSair.setOnClickListener(v -> SessaoUtil.sair(this));

        rotear();
    }

    private void rotear() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            irPara(LoginActivity.class);
            return;
        }
        mostrarCarregando();
        verificarPerfil(user.getUid());
    }

    private void mostrarCarregando() {
        progress.setVisibility(View.VISIBLE);
        tvMsg.setText(R.string.carregando_perfil);
        btnTentar.setVisibility(View.GONE);
        btnSair.setVisibility(View.GONE);
    }

    private void mostrarProblema(String mensagem, boolean podeTentarDeNovo) {
        progress.setVisibility(View.GONE);
        tvMsg.setText(mensagem);
        btnTentar.setVisibility(podeTentarDeNovo ? View.VISIBLE : View.GONE);
        btnSair.setVisibility(View.VISIBLE);
    }

    private void verificarPerfil(String uid) {
        FirebaseFirestore.getInstance().collection("usuarios").document(uid).get()
                .addOnSuccessListener(this, doc -> {
                    String perfil = doc.exists() ? doc.getString("perfil") : null;

                    if ("anfitriao".equals(perfil)) {
                        irPara(AnfitriaoActivity.class);
                    } else if ("porteiro".equals(perfil)) {
                        irPara(PorteiroActivity.class);
                    } else {
                        // Conta existe no Authentication, mas o administrador ainda não definiu o perfil.
                        Toast.makeText(this,
                                "Seu usuário ainda não tem perfil definido. Procure o administrador.",
                                Toast.LENGTH_LONG).show();
                        mostrarProblema("Seu usuário ainda não tem perfil definido.\n"
                                + "Peça ao administrador para liberar o acesso.", true);
                    }
                })
                .addOnFailureListener(this, e ->
                        mostrarProblema("Não foi possível carregar seu perfil.\n"
                                + "Verifique a conexão e tente novamente.", true));
    }

    private void irPara(Class<?> destino) {
        startActivity(new Intent(this, destino));
        finish();
    }
}
