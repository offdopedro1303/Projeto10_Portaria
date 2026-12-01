package com.techinova.portaria;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ImageView;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.zxing.BarcodeFormat;
import com.journeyapps.barcodescanner.BarcodeEncoder;
import com.techinova.portaria.model.Visita;

import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Perfil anfitrião.
 * C1: agendar visita | C2: gerar QR com o id da visita (e consultar de novo pela lista)
 * NC2: lista "Minhas visitas" com snapshot listener | NC5: RecyclerView + estado vazio
 * NC6: validação em português | NC7: estado preservado ao girar a tela
 */
public class AnfitriaoActivity extends AppCompatActivity {

    private static final String KEY_NOME = "nome";
    private static final String KEY_EMPRESA = "empresa";
    private static final String KEY_DATA = "data";
    private static final String KEY_HORA = "hora";

    private TextInputLayout tilNome, tilEmpresa, tilData, tilHora;
    private TextInputEditText etNome, etEmpresa, etData, etHora;
    private MaterialButton btnAgendar;
    private View cardQr, progressLista;
    private TextView tvEstadoVazio, tvQrNome, tvQrEmpresa, tvQrDataHora;
    private ImageView ivQrCode;
    private RecyclerView rvVisitas;
    private ScrollView scroll;

    private FirebaseFirestore db;
    private ListenerRegistration listener;
    private final List<Visita> visitas = new ArrayList<>();
    private VisitaAdapter adapter;
    private AnfitriaoViewModel vm;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_anfitriao);
        setTitle("Anfitrião");

        db = FirebaseFirestore.getInstance();
        vm = new ViewModelProvider(this).get(AnfitriaoViewModel.class);

        scroll = findViewById(R.id.scroll);
        tilNome = findViewById(R.id.tilNome);
        tilEmpresa = findViewById(R.id.tilEmpresa);
        tilData = findViewById(R.id.tilData);
        tilHora = findViewById(R.id.tilHora);
        etNome = findViewById(R.id.etNomeVisitante);
        etEmpresa = findViewById(R.id.etEmpresa);
        etData = findViewById(R.id.etData);
        etHora = findViewById(R.id.etHora);
        btnAgendar = findViewById(R.id.btnAgendar);
        cardQr = findViewById(R.id.cardQr);
        tvQrNome = findViewById(R.id.tvQrNome);
        tvQrEmpresa = findViewById(R.id.tvQrEmpresa);
        tvQrDataHora = findViewById(R.id.tvQrDataHora);
        ivQrCode = findViewById(R.id.ivQrCode);
        tvEstadoVazio = findViewById(R.id.tvEstadoVazio);
        progressLista = findViewById(R.id.progressLista);
        rvVisitas = findViewById(R.id.rvVisitas);
        MaterialButton btnCompartilhar = findViewById(R.id.btnCompartilhar);

        TextView tvSaudacao = findViewById(R.id.tvSaudacao);
        tvSaudacao.setText(saudacao());

        adapter = new VisitaAdapter(visitas, false, this::mostrarQrDaVisita);
        rvVisitas.setLayoutManager(new LinearLayoutManager(this));
        rvVisitas.setAdapter(adapter);

        etData.setOnClickListener(v -> escolherData());
        etHora.setOnClickListener(v -> escolherHora());
        btnAgendar.setOnClickListener(v -> salvarVisita());
        btnCompartilhar.setOnClickListener(v -> compartilharQr());

        // NC7: campos digitados (o EditText de data/hora não é restaurado sozinho)
        if (savedInstanceState != null) {
            etNome.setText(savedInstanceState.getString(KEY_NOME));
            etEmpresa.setText(savedInstanceState.getString(KEY_EMPRESA));
            etData.setText(savedInstanceState.getString(KEY_DATA));
            etHora.setText(savedInstanceState.getString(KEY_HORA));
        }

        // NC7: o QR e o estado "salvando" vêm do ViewModel, que sobrevive à rotação.
        vm.getQr().observe(this, info -> {
            if (info == null) return;
            exibirQr(info);
            if (info.recemCriada) {
                info.recemCriada = false; // limpa o formulário só uma vez
                limparFormulario();
            }
        });
        vm.getSalvando().observe(this, salvando -> {
            boolean ocupado = Boolean.TRUE.equals(salvando);
            btnAgendar.setEnabled(!ocupado);
            btnAgendar.setText(ocupado ? R.string.btn_salvando : R.string.btn_agendar);
        });
        vm.getMensagem().observe(this, msg -> {
            if (msg == null) return;
            Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
            vm.consumirMensagem();
        });
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(KEY_NOME, texto(etNome));
        outState.putString(KEY_EMPRESA, texto(etEmpresa));
        outState.putString(KEY_DATA, texto(etData));
        outState.putString(KEY_HORA, texto(etHora));
    }

    // NC2: o listener nasce em onStart e é removido em onStop.
    @Override
    protected void onStart() {
        super.onStart();
        escutarMinhasVisitas();
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (listener != null) {
            listener.remove();
            listener = null;
        }
    }

    private String saudacao() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        String email = user == null ? null : user.getEmail();
        if (email == null || email.isEmpty()) return "Olá!";
        String nome = email.contains("@") ? email.substring(0, email.indexOf('@')) : email;
        if (nome.isEmpty()) return "Olá!";
        return "Olá, " + Character.toUpperCase(nome.charAt(0)) + nome.substring(1) + "!";
    }

    // ---------- Menu (NC1: sair) ----------

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_principal, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.action_sair) {
            SessaoUtil.sair(this);
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    // ---------- Seleção de data e hora ----------

    private void escolherData() {
        Calendar c = Calendar.getInstance();
        DatePickerDialog dialog = new DatePickerDialog(this, (view, ano, mes, dia) -> {
            etData.setText(String.format(Locale.US, "%04d-%02d-%02d", ano, mes + 1, dia));
            tilData.setError(null);
        }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
        // C1: não permite datas anteriores ao dia atual
        dialog.getDatePicker().setMinDate(Datas.inicioDeHojeParaPicker());
        dialog.show();
    }

    private void escolherHora() {
        Calendar c = Calendar.getInstance();
        new TimePickerDialog(this, (view, hora, minuto) -> {
            etHora.setText(String.format(Locale.US, "%02d:%02d", hora, minuto));
            tilHora.setError(null);
        }, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), true).show();
    }

    // ---------- C1: validar e salvar visita ----------

    private String texto(TextInputEditText et) {
        return et.getText() == null ? "" : et.getText().toString().trim();
    }

    private void salvarVisita() {
        String nome = texto(etNome);
        String empresa = texto(etEmpresa);
        String data = texto(etData);
        String hora = texto(etHora);

        tilNome.setError(null);
        tilEmpresa.setError(null);
        tilData.setError(null);
        tilHora.setError(null);

        // NC6: todos os campos são obrigatórios, com mensagens em português
        boolean ok = true;
        if (nome.isEmpty()) {
            tilNome.setError("Informe o nome do visitante");
            ok = false;
        }
        if (empresa.isEmpty()) {
            tilEmpresa.setError("Informe a empresa do visitante");
            ok = false;
        }
        if (!data.matches("\\d{4}-\\d{2}-\\d{2}")) {
            tilData.setError("Escolha a data da visita");
            ok = false;
        } else if (data.compareTo(Datas.hoje()) < 0) {
            tilData.setError("A data não pode ser anterior a hoje");
            ok = false;
        }
        if (!hora.matches("([01]\\d|2[0-3]):[0-5]\\d")) {
            tilHora.setError("Escolha o horário previsto");
            ok = false;
        }
        if (!ok) return;

        // O ViewModel ignora toques repetidos enquanto a gravação não termina.
        vm.agendar(nome, empresa, data, hora);
    }

    private void limparFormulario() {
        etNome.setText("");
        etEmpresa.setText("");
        etData.setText("");
        etHora.setText("");
        tilNome.setError(null);
        tilEmpresa.setError(null);
        tilData.setError(null);
        tilHora.setError(null);
    }

    // ---------- C2: QR Code com o id da visita ----------

    private void exibirQr(AnfitriaoViewModel.QrInfo info) {
        try {
            Bitmap bitmap = new BarcodeEncoder().encodeBitmap(info.id, BarcodeFormat.QR_CODE, 600, 600);
            ivQrCode.setImageBitmap(bitmap);
            tvQrNome.setText(info.nome);
            tvQrEmpresa.setText(info.empresa);
            tvQrDataHora.setText(Datas.formatarData(info.data) + " às " + info.hora);
            cardQr.setVisibility(View.VISIBLE);
            scroll.post(() -> scroll.smoothScrollTo(0, cardQr.getTop()));
        } catch (Exception e) {
            Toast.makeText(this, "Não foi possível gerar o QR Code", Toast.LENGTH_SHORT).show();
        }
    }

    private void mostrarQrDaVisita(Visita v) {
        vm.mostrarQr(new AnfitriaoViewModel.QrInfo(v.getId(), v.getNomeVisitante(), v.getEmpresa(),
                v.getData(), v.getHoraPrevista(), false));
    }

    /** Complementar: compartilha o QR Code como imagem PNG. */
    private void compartilharQr() {
        AnfitriaoViewModel.QrInfo info = vm.getQr().getValue();
        if (info == null) return;
        try {
            Bitmap bitmap = new BarcodeEncoder().encodeBitmap(info.id, BarcodeFormat.QR_CODE, 800, 800);
            File pasta = new File(getCacheDir(), "qr");
            if (!pasta.exists() && !pasta.mkdirs()) {
                throw new IllegalStateException("sem pasta de cache");
            }
            File arquivo = new File(pasta, "qr_visita.png");
            try (FileOutputStream out = new FileOutputStream(arquivo)) {
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out);
            }
            Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", arquivo);

            Intent envio = new Intent(Intent.ACTION_SEND);
            envio.setType("image/png");
            envio.putExtra(Intent.EXTRA_STREAM, uri);
            envio.putExtra(Intent.EXTRA_TEXT, "QR Code da visita de " + info.nome + " (" + info.empresa
                    + ") em " + Datas.formatarData(info.data) + " às " + info.hora
                    + ". Apresente na portaria da TechInova.");
            envio.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            startActivity(Intent.createChooser(envio, "Compartilhar QR Code"));
        } catch (Exception e) {
            Toast.makeText(this, "Não foi possível compartilhar o QR Code", Toast.LENGTH_SHORT).show();
        }
    }

    // ---------- NC2 / NC5: lista em tempo real ----------

    private void escutarMinhasVisitas() {
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null) return;

        // Ordenação feita no app para não exigir índice composto no Firestore.
        listener = db.collection("visitas")
                .whereEqualTo("anfitriaoUid", uid)
                .addSnapshotListener((snapshots, error) -> {
                    progressLista.setVisibility(View.GONE);
                    if (error != null || snapshots == null) {
                        tvEstadoVazio.setText("Não foi possível carregar suas visitas. Verifique a conexão.");
                        tvEstadoVazio.setVisibility(View.VISIBLE);
                        return;
                    }

                    visitas.clear();
                    for (QueryDocumentSnapshot doc : snapshots) {
                        Visita v = doc.toObject(Visita.class);
                        v.setId(doc.getId());
                        visitas.add(v);
                    }
                    Collections.sort(visitas, (a, b) -> {
                        String ka = a.getData() + " " + a.getHoraPrevista();
                        String kb = b.getData() + " " + b.getHoraPrevista();
                        return kb.compareTo(ka); // mais recentes primeiro
                    });
                    adapter.notifyDataSetChanged();

                    boolean vazio = visitas.isEmpty();
                    tvEstadoVazio.setText(R.string.anf_vazio);
                    tvEstadoVazio.setVisibility(vazio ? View.VISIBLE : View.GONE);
                    rvVisitas.setVisibility(vazio ? View.GONE : View.VISIBLE);
                });
    }
}
