package com.techinova.portaria;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.FirebaseNetworkException;
import com.google.firebase.FirebaseTooManyRequestsException;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;
import com.google.firebase.auth.FirebaseAuthWeakPasswordException;

/** NC1 (login/cadastro) e NC6 (validação em português). */
public class LoginActivity extends AppCompatActivity {

    private static final String KEY_CARREGANDO = "carregando";

    private TextInputLayout tilEmail, tilSenha;
    private TextInputEditText etEmail, etSenha;
    private MaterialButton btnEntrar, btnCriarConta;
    private ProgressBar progress;
    private FirebaseAuth auth;
    private boolean carregando;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        auth = FirebaseAuth.getInstance();
        tilEmail = findViewById(R.id.tilEmail);
        tilSenha = findViewById(R.id.tilSenha);
        etEmail = findViewById(R.id.etEmail);
        etSenha = findViewById(R.id.etSenha);
        btnEntrar = findViewById(R.id.btnEntrar);
        btnCriarConta = findViewById(R.id.btnCriarConta);
        progress = findViewById(R.id.progress);

        // NC7: os TextInputEditText têm id, então o Android restaura o texto ao girar a tela.
        btnEntrar.setOnClickListener(v -> entrar());
        btnCriarConta.setOnClickListener(v -> criarConta());

        if (savedInstanceState != null) {
            mostrarCarregando(savedInstanceState.getBoolean(KEY_CARREGANDO));
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(KEY_CARREGANDO, carregando);
    }

    @Override
    protected void onStart() {
        super.onStart();
        // Se o login terminou enquanto a tela estava girando, segue direto para o início.
        if (auth.getCurrentUser() != null) {
            irParaInicio();
        }
    }

    private boolean validar(String email, String senha) {
        tilEmail.setError(null);
        tilSenha.setError(null);
        if (email.isEmpty()) {
            tilEmail.setError("Informe o e-mail");
            etEmail.requestFocus();
            return false;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tilEmail.setError("E-mail inválido");
            etEmail.requestFocus();
            return false;
        }
        if (senha.isEmpty()) {
            tilSenha.setError("Informe a senha");
            etSenha.requestFocus();
            return false;
        }
        if (senha.length() < 6) {
            tilSenha.setError("A senha deve ter pelo menos 6 caracteres");
            etSenha.requestFocus();
            return false;
        }
        return true;
    }

    private String texto(TextInputEditText et) {
        return et.getText() == null ? "" : et.getText().toString().trim();
    }

    private void entrar() {
        if (carregando) return;
        String email = texto(etEmail);
        String senha = texto(etSenha);
        if (!validar(email, senha)) return;

        mostrarCarregando(true);
        auth.signInWithEmailAndPassword(email, senha)
                .addOnSuccessListener(this, r -> irParaInicio())
                .addOnFailureListener(this, e -> {
                    mostrarCarregando(false);
                    Toast.makeText(this, traduzirErro(e), Toast.LENGTH_LONG).show();
                });
    }

    private void criarConta() {
        if (carregando) return;
        String email = texto(etEmail);
        String senha = texto(etSenha);
        if (!validar(email, senha)) return;

        mostrarCarregando(true);
        // Só cria o acesso. O perfil (anfitrião/porteiro) NUNCA é escolhido aqui:
        // o administrador define usuarios/{uid}.perfil no Console do Firebase.
        auth.createUserWithEmailAndPassword(email, senha)
                .addOnSuccessListener(this, r -> irParaInicio())
                .addOnFailureListener(this, e -> {
                    mostrarCarregando(false);
                    Toast.makeText(this, traduzirErro(e), Toast.LENGTH_LONG).show();
                });
    }

    private void mostrarCarregando(boolean sim) {
        carregando = sim;
        progress.setVisibility(sim ? View.VISIBLE : View.GONE);
        btnEntrar.setEnabled(!sim);
        btnCriarConta.setEnabled(!sim);
    }

    private void irParaInicio() {
        Intent i = new Intent(this, MainActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(i);
        finish();
    }

    private String traduzirErro(Exception e) {
        if (e instanceof FirebaseAuthInvalidUserException
                || e instanceof FirebaseAuthInvalidCredentialsException) {
            return "E-mail ou senha incorretos";
        }
        if (e instanceof FirebaseAuthUserCollisionException) {
            return "Já existe uma conta com este e-mail";
        }
        if (e instanceof FirebaseAuthWeakPasswordException) {
            return "Senha muito fraca. Use pelo menos 6 caracteres";
        }
        if (e instanceof FirebaseNetworkException) {
            return "Sem conexão com a internet. Verifique a rede e tente de novo";
        }
        if (e instanceof FirebaseTooManyRequestsException) {
            return "Muitas tentativas. Aguarde um pouco e tente novamente";
        }
        return "Não foi possível concluir. Tente novamente";
    }
}
