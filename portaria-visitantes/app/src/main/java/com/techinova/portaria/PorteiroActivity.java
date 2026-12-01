package com.techinova.portaria;

import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.journeyapps.barcodescanner.ScanContract;
import com.journeyapps.barcodescanner.ScanOptions;
import com.techinova.portaria.model.Visita;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Perfil porteiro.
 * C3: ler QR, conferir dados e registrar entrada
 * C4: QR só vale na data marcada e não permite duas entradas (app + transação + regras)
 * C5: registrar saída | C6: "Quem está na fábrica agora" em tempo real
 * NC2: snapshot listener | NC5: RecyclerView + estado vazio | NC7: rotação
 */
public class PorteiroActivity extends AppCompatActivity {

    private static final String KEY_PENDENTE = "visitaPendenteId";

    private FirebaseFirestore db;
    private RecyclerView rvPresentes;
    private View blocoVazio, progressLista;
    private TextView tvEstadoVazio, tvContagem, tvContagemLabel;
    private VisitaAdapter adapter;
    private final List<Visita> presentes = new ArrayList<>();
    private ListenerRegistration listener;

    /** Visita lida e aguardando confirmação (reaberta após girar a tela). */
    private String visitaPendenteId;
    private AlertDialog dialogAtual;
    private boolean processando;

    private final ActivityResultLauncher<ScanOptions> leitorQr = registerForActivityResult(
            new ScanContract(),
            result -> {
                if (result.getContents() != null) {
                    processarQr(result.getContents().trim());
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_porteiro);
        setTitle("Portaria");

        db = FirebaseFirestore.getInstance();
        rvPresentes = findViewById(R.id.rvVisitantesPresentes);
        blocoVazio = findViewById(R.id.blocoVazio);
        progressLista = findViewById(R.id.progressLista);
        tvEstadoVazio = findViewById(R.id.tvEstadoVazio);
        tvContagem = findViewById(R.id.tvContagem);
        tvContagemLabel = findViewById(R.id.tvContagemLabel);
        MaterialButton btnLerQr = findViewById(R.id.btnLerQrCode);

        adapter = new VisitaAdapter(presentes, true, this::confirmarSaida);
        rvPresentes.setLayoutManager(new LinearLayoutManager(this));
        rvPresentes.setAdapter(adapter);

        btnLerQr.setOnClickListener(v -> {
            ScanOptions options = new ScanOptions();
            options.setDesiredBarcodeFormats(ScanOptions.QR_CODE);
            options.setPrompt("Aponte a câmera para o QR Code do visitante");
            options.setBeepEnabled(true);
            options.setOrientationLocked(false);
            leitorQr.launch(options);
        });

        // NC7: se a tela girou com uma confirmação de entrada aberta, reabre a confirmação.
        if (savedInstanceState != null) {
            String pendente = savedInstanceState.getString(KEY_PENDENTE);
            if (pendente != null) processarQr(pendente);
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(KEY_PENDENTE, visitaPendenteId);
    }

    // NC2: listener criado em onStart e removido em onStop.
    @Override
    protected void onStart() {
        super.onStart();
        escutarVisitantesNaFabrica();
    }

    @Override
    protected void onStop() {
        super.onStop();
        if (listener != null) {
            listener.remove();
            listener = null;
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (dialogAtual != null && dialogAtual.isShowing()) {
            dialogAtual.dismiss();
        }
        dialogAtual = null;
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

    // ---------- C3 e C4: leitura e validação do QR ----------

    private void processarQr(String visitaId) {
        // O id de um documento não pode ter "/" nem ser vazio; QR de outra origem é rejeitado.
        if (visitaId.isEmpty() || visitaId.contains("/") || visitaId.length() > 128) {
            mostrarAlerta("QR inválido", "Este QR Code não pertence ao sistema de visitas.");
            return;
        }
        if (processando) return;
        processando = true;

        DocumentReference ref = db.collection("visitas").document(visitaId);
        ref.get().addOnSuccessListener(doc -> {
            processando = false;
            if (!doc.exists()) {
                visitaPendenteId = null;
                mostrarAlerta("QR inválido", "Agendamento não encontrado no sistema.");
                return;
            }
            Visita visita = doc.toObject(Visita.class);
            if (visita == null) {
                visitaPendenteId = null;
                mostrarAlerta("QR inválido", "Os dados desta visita estão incompletos.");
                return;
            }
            visita.setId(doc.getId());

            // C4: data e status (a transação repete essa checagem no servidor)
            String erro = motivoDeRecusa(visita.getData(), visita.getStatus(), visita.getNomeVisitante());
            if (erro != null) {
                visitaPendenteId = null;
                mostrarAlerta("Entrada recusada", erro);
                return;
            }

            // C3: porteiro confere os dados e confirma ou cancela
            visitaPendenteId = visitaId;
            dialogAtual = new AlertDialog.Builder(this)
                    .setTitle("Confirmar entrada")
                    .setMessage("Visitante: " + visita.getNomeVisitante()
                            + "\nEmpresa: " + visita.getEmpresa()
                            + "\nData: " + Datas.formatarData(visita.getData())
                            + "\nHorário previsto: " + visita.getHoraPrevista())
                    .setPositiveButton("Registrar entrada", (d, w) -> {
                        visitaPendenteId = null;
                        registrarEntrada(ref, visita);
                    })
                    .setNegativeButton("Cancelar", (d, w) -> visitaPendenteId = null)
                    .setOnCancelListener(d -> visitaPendenteId = null)
                    .create();
            dialogAtual.show();
        }).addOnFailureListener(e -> {
            processando = false;
            Toast.makeText(this, "Não foi possível ler a visita. Verifique a conexão.",
                    Toast.LENGTH_LONG).show();
        });
    }

    /** Devolve o motivo da recusa em português, ou null se a entrada é permitida. */
    private String motivoDeRecusa(String dataVisita, String status, String nome) {
        String hoje = Datas.hoje();
        if (!hoje.equals(dataVisita)) {
            return "Esta visita está marcada para " + Datas.formatarData(dataVisita)
                    + ", e não para hoje (" + Datas.formatarData(hoje) + ").";
        }
        if (Visita.DENTRO.equals(status)) {
            return nome + " já está dentro da fábrica. O QR Code não pode ser usado duas vezes.";
        }
        if (Visita.FINALIZADA.equals(status)) {
            return "Esta visita já foi encerrada. O QR Code não vale mais.";
        }
        if (!Visita.AGENDADA.equals(status)) {
            return "Esta visita não está disponível para entrada.";
        }
        return null;
    }

    /**
     * Transação: relê a visita no servidor, confere data e status e só então grava.
     * Se dois porteiros lerem o mesmo QR ao mesmo tempo, só um registra a entrada.
     * entradaEm usa o horário do servidor (Timestamp), como exigem as regras de segurança.
     */
    private void registrarEntrada(DocumentReference ref, Visita visita) {
        db.runTransaction(tr -> {
            DocumentSnapshot atual = tr.get(ref);
            if (!atual.exists()) {
                throw new FirebaseFirestoreException("Agendamento não encontrado.",
                        FirebaseFirestoreException.Code.NOT_FOUND);
            }
            String erro = motivoDeRecusa(atual.getString("data"), atual.getString("status"),
                    atual.getString("nomeVisitante"));
            if (erro != null) {
                throw new FirebaseFirestoreException(erro,
                        FirebaseFirestoreException.Code.FAILED_PRECONDITION);
            }
            tr.update(ref, "status", Visita.DENTRO, "entradaEm", FieldValue.serverTimestamp());
            return null;
        }).addOnSuccessListener(v ->
                Toast.makeText(this, "Entrada de " + visita.getNomeVisitante() + " registrada!",
                        Toast.LENGTH_SHORT).show()
        ).addOnFailureListener(e ->
                mostrarAlerta("Entrada não registrada", mensagemDeErro(e,
                        "Não foi possível registrar a entrada. Verifique a conexão e tente de novo.")));
    }

    // ---------- C5: saída ----------

    private void confirmarSaida(Visita visita) {
        dialogAtual = new AlertDialog.Builder(this)
                .setTitle("Registrar saída")
                .setMessage("Confirmar a saída de " + visita.getNomeVisitante() + "?")
                .setPositiveButton("Registrar saída", (d, w) -> registrarSaida(visita))
                .setNegativeButton("Cancelar", null)
                .create();
        dialogAtual.show();
    }

    /** Transação: só DENTRO -> FINALIZADA; evita saída duplicada e transições inválidas. */
    private void registrarSaida(Visita visita) {
        DocumentReference ref = db.collection("visitas").document(visita.getId());
        db.runTransaction(tr -> {
            DocumentSnapshot atual = tr.get(ref);
            if (!atual.exists()) {
                throw new FirebaseFirestoreException("Agendamento não encontrado.",
                        FirebaseFirestoreException.Code.NOT_FOUND);
            }
            if (!Visita.DENTRO.equals(atual.getString("status"))) {
                throw new FirebaseFirestoreException(
                        "A saída deste visitante já foi registrada ou ele não está na fábrica.",
                        FirebaseFirestoreException.Code.FAILED_PRECONDITION);
            }
            tr.update(ref, "status", Visita.FINALIZADA, "saidaEm", FieldValue.serverTimestamp());
            return null;
        }).addOnSuccessListener(v ->
                Toast.makeText(this, "Saída de " + visita.getNomeVisitante() + " registrada",
                        Toast.LENGTH_SHORT).show()
        ).addOnFailureListener(e ->
                mostrarAlerta("Saída não registrada", mensagemDeErro(e,
                        "Não foi possível registrar a saída. Verifique a conexão e tente de novo.")));
    }

    // ---------- C6 / NC2 / NC5: "Quem está na fábrica agora" ----------

    private void escutarVisitantesNaFabrica() {
        listener = db.collection("visitas")
                .whereEqualTo("status", Visita.DENTRO)
                .addSnapshotListener((snapshots, error) -> {
                    progressLista.setVisibility(View.GONE);
                    if (error != null || snapshots == null) {
                        tvEstadoVazio.setText("Não foi possível atualizar a lista. Verifique a conexão.");
                        rvPresentes.setVisibility(View.GONE);
                        blocoVazio.setVisibility(View.VISIBLE);
                        return;
                    }

                    presentes.clear();
                    for (QueryDocumentSnapshot doc : snapshots) {
                        Visita v = doc.toObject(Visita.class);
                        v.setId(doc.getId());
                        presentes.add(v);
                    }
                    // Entrada mais recente primeiro
                    Collections.sort(presentes, (a, b) -> {
                        long ta = a.getEntradaEm() == null ? Long.MAX_VALUE : a.getEntradaEm().toDate().getTime();
                        long tb = b.getEntradaEm() == null ? Long.MAX_VALUE : b.getEntradaEm().toDate().getTime();
                        return Long.compare(tb, ta);
                    });
                    adapter.notifyDataSetChanged();

                    int n = presentes.size();
                    tvContagem.setText(String.valueOf(n));
                    tvContagemLabel.setText(n == 1 ? "visitante na fábrica agora"
                            : "visitantes na fábrica agora");
                    tvEstadoVazio.setText(R.string.port_vazio);
                    blocoVazio.setVisibility(n == 0 ? View.VISIBLE : View.GONE);
                    rvPresentes.setVisibility(n == 0 ? View.GONE : View.VISIBLE);
                });
    }

    // ---------- utilidades ----------

    private String mensagemDeErro(Exception e, String padrao) {
        if (e instanceof FirebaseFirestoreException) {
            FirebaseFirestoreException fe = (FirebaseFirestoreException) e;
            switch (fe.getCode()) {
                case FAILED_PRECONDITION:
                case NOT_FOUND:
                    return fe.getMessage();
                case ABORTED:
                    return "Outra operação alterou esta visita ao mesmo tempo. Leia o QR Code de novo.";
                case PERMISSION_DENIED:
                    return "Operação negada pelas regras de segurança (perfil, data ou status inválidos).";
                default:
                    break;
            }
        }
        return padrao;
    }

    private void mostrarAlerta(String titulo, String mensagem) {
        if (isFinishing() || isDestroyed()) return;
        dialogAtual = new AlertDialog.Builder(this)
                .setTitle(titulo)
                .setMessage(mensagem)
                .setPositiveButton("OK", null)
                .create();
        dialogAtual.show();
    }
}
